package firefly.engine;

import firefly.data.Atlas;
import firefly.data.Branch;
import firefly.data.Difficulty;
import firefly.data.EnemyType;
import firefly.data.Loadout;
import firefly.data.Mechanism;
import firefly.data.Point;
import firefly.data.Relic;
import firefly.data.Spawn;
import firefly.data.SpiritType;
import firefly.data.Stage;
import firefly.data.Talent;
import firefly.data.TowerType;
import firefly.data.Trial;
import firefly.data.Waves;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import static firefly.engine.Fx.Kind;

/**
 * 单局模拟器。外部只能提交操作或推进一个逻辑帧，所有写入都在同一线程完成。
 * 模拟器不依赖 Swing、音频和系统时钟。相同初始配置及操作序列可重建同一局。
 */
public final class Game {
    public static final int TICKS_PER_SECOND = 30;
    private static final int EFFECT_LIMIT = 512;
    private static final int HEART_BONUS = 4;
    private static final int COIN_BONUS = 2;

    private final Stage stage;
    private final Trial trial;
    private final Difficulty difficulty;
    private final long seed;
    private final Loadout loadout;
    private final Barracks barracks = new Barracks(this);
    private final Combat combat;
    private final Random relicRandom;
    private final ArrayDeque<Fx> effects = new ArrayDeque<>();
    private final EnumSet<EnemyType> encounters = EnumSet.noneOf(EnemyType.class);
    private final Set<EnemyType> encounterView = Collections.unmodifiableSet(encounters);

    // 保持建塔顺序作为攻击的固定顺序，避免容器的迭代次序影响回放。
    private final List<Tower> towers = new ArrayList<>();
    private final List<Tower> towerView = Collections.unmodifiableList(towers);
    private final List<Relic> relics = new ArrayList<>();
    private final List<Relic> relicView = Collections.unmodifiableList(relics);
    private List<Relic> offers = List.of();
    private final int[] cooldowns = new int[Skill.values().length];

    private Phase phase = Phase.READY;
    private Spirit spirit;
    private List<Spawn> plan = List.of();
    private int tick;
    private int wave;
    private int waveTick;
    private int spawned;
    private int summoned;
    private int maxLives;
    private int lives;
    private int coins;
    private int kills;
    private int baseScore;

    public Game(Stage stage, Difficulty difficulty, long seed) {
        this(stage,difficulty,seed,new Loadout(stage.id(),stage.trial() ? 15 : 0, stage.trial()));
    }

    public Game(Stage stage, Difficulty difficulty, long seed, Loadout loadout) {
        this.loadout = Objects.requireNonNull(loadout);
        if (loadout.map() != stage.id() || loadout.trial() != stage.trial()) {
            throw new IllegalArgumentException("装备方案不属于当前地图");
        }
        this.stage = Objects.requireNonNull(stage);
        this.difficulty = Objects.requireNonNull(difficulty);
        this.seed = seed;
        trial = stage.trial() ? Trial.of(stage.id()) : null;
        if (trial != null) {
            if (!stage.equals(trial.stage()) || seed != trial.seed() || difficulty != Difficulty.NORMAL) {
                throw new IllegalArgumentException("试炼配置与地图不符");
            }
            if (trial.relic() != null) relics.add(trial.relic());
        }
        coins = stage.coins();
        lives = maxLives = stage.lives();

        // 战斗和遗物使用独立的随机数序列。多开一炮不会改变未来的三选一。
        relicRandom = new Random(seed);
        combat = new Combat(this, seed ^ 0x5EEDBEEFL);
    }

    public Stage stage() {
        return stage;
    }

    public Loadout loadout() {
        return loadout;
    }

    public Difficulty difficulty() {
        return difficulty;
    }

    public long seed() {
        return seed;
    }

    public Phase phase() {
        return phase;
    }

    public int tick() {
        return tick;
    }

    /** 开局为零，战斗中为当前波数，休整时为已完成波数。 */
    public int wave() {
        return wave;
    }

    public int lives() {
        return lives;
    }

    public int maxLives() {
        return maxLives;
    }

    public int coins() {
        return coins;
    }

    public int kills() {
        return kills;
    }

    public int score() {
        return difficulty == Difficulty.HARD ? baseScore * 3 / 2 : baseScore;
    }

    /** 波次剩余量包含两部分，场上存活的敌人和等待刷出的敌人。 */
    public int remaining() {
        return enemies().size() + plan.size() - spawned;
    }

    /** 与总剩余数口径相同，计入还未进入视野的编队和场上存活的影灵。 */
    public int remainingOn(int lane) {
        int count=0;
        for (int i=spawned;i<plan.size();i++) {
            if (plan.get(i).route()==lane) count++;
        }
        for (Enemy enemy:enemies()) {
            if (enemy.lane()==lane) count++;
        }
        return count;
    }

    public int spawned() {
        return spawned + summoned;
    }

    public int waveSize() {
        return plan.size() + summoned;
    }

    public int summoned() {
        return summoned;
    }

    /** 召唤物直接加入场上队列，不能改变时间表的读取游标 spawned。 */
    void onSummon(int count) {
        summoned += count;
        if (count > 0) encounters.add(EnemyType.WISP);
    }

    /** 当局实际出场过的种类，包括出生帧即被消灭的单位，不含仅在侦察中预览的敌人。 */
    public Set<EnemyType> encountered() {
        return encounterView;
    }

    public int cooldown(Skill skill) {
        return cooldowns[skill.ordinal()];
    }

    public int duration(Skill skill) {
        return owns(Relic.HOURGLASS) ? shortened(skill.cooldown()) : skill.cooldown();
    }

    /** 机关按地图中的位置编号，各自冷却，不受玩家法术冷却和沙漏影响。 */
    public int mechanismCooldown(int index) {
        MechanismState state = combat.mechanism(index);
        return state == null ? 0 : state.cooldown();
    }

    /** 怒潮三线的水闸和弩炮冷却减半。战场上的进度环和机关计时共用此值。 */
    public int mechanismDuration(Mechanism.Kind kind) {
        return trial == Trial.FLOOD ? kind.cooldown() / 2 : kind.cooldown();
    }

    public int mechanismActive(int index) {
        MechanismState state = combat.mechanism(index);
        return state == null ? 0 : state.active();
    }

    /** 界面亮灯和发动指令使用同一套有效目标判定。 */
    public boolean canActivate(int index) {
        MechanismState state = combat.mechanism(index);
        return phase == Phase.ACTIVE && state != null && state.canActivate();
    }

    /** 瞬发伤害也可能直接结束当前波，必须在接受下一条操作前结算。 */
    public boolean activate(int index) {
        if (phase != Phase.ACTIVE || !combat.activate(index)) return false;
        checkOutcome();
        return true;
    }

    /** 老录像中没有选灵指令，从始至终使用原有的战斗流程。 */
    public Spirit spirit() {
        return spirit;
    }

    /** 可在首波前自由选择、替换或撤回守护灵，不改变金币和出战塔种。 */
    public boolean selectSpirit(SpiritType type) {
        if (wave != 0 || phase != Phase.READY || type == (spirit == null ? null : spirit.type())) return false;
        spirit = type == null ? null : new Spirit(this, type, spirit);
        return true;
    }

    public boolean moveSpirit(int x, int y) {
        return spirit != null && (phase == Phase.READY || phase == Phase.ACTIVE)
                && inside(x, y) && spirit.move(x, y);
    }

    public boolean canInvokeSpirit() {
        return phase == Phase.ACTIVE && spirit != null && spirit.canInvoke(enemies());
    }

    public boolean invokeSpirit() {
        if (!canInvokeSpirit()) return false;
        combat.invoke(spirit);
        checkOutcome();
        return true;
    }

    public List<Relic> relics() {
        return relicView;
    }

    public List<Relic> offers() {
        return offers;
    }

    public List<Tower> towers() {
        return towerView;
    }

    public Tower tower(int slot) {
        for (Tower tower : towers) {
            if (tower.slot() == slot) {
                return tower;
            }
        }
        return null;
    }

    public List<Enemy> enemies() {
        return combat.enemies();
    }

    public List<Shot> shots() {
        return combat.shots();
    }

    public List<Guard> guards() {
        return barracks.guards();
    }

    void advanceGuards(Combat current) {
        barracks.advance(current);
    }

    /** 预览与实战使用同一套计算方法，面板展示基础伤害，不计随机暴击。 */
    public double range(TowerType type, int level) {
        return type.range(level) * (owns(Relic.LENS) ? 1.18 : 1.0);
    }

    public double damage(TowerType type, int level) {
        return type.damage(level) * (owns(Relic.SUN) ? 1.2 : 1.0);
    }

    public int interval(TowerType type, int level) {
        int ticks = type.interval(level);
        return owns(Relic.GEAR) ? Math.max(1, (int) Math.round(ticks * 0.82)) : ticks;
    }

    boolean owns(Relic relic) {
        return relics.contains(relic);
    }

    private boolean canManageTowers() {
        return phase == Phase.READY || phase == Phase.ACTIVE;
    }

    /** 交易先校验全部条件，拒绝无效请求时不扣款，也不产生动画事件。 */
    public boolean build(int slot, TowerType type) {
        if (!canManageTowers() || !loadout.allows(type) || coins < type.cost()) {
            return false;
        }
        if (slot < 0 || slot >= stage.slots().size() || tower(slot) != null) {
            return false;
        }
        Point center = stage.slots().get(slot);
        Tower tower = new Tower(slot,type,center);
        if (type == TowerType.CAMP && !barracks.recruit(tower)) {
            return false;
        }
        towers.add(tower);
        coins -= type.cost();
        emit(Fx.area(Kind.BUILD, center.x(), center.y(), 38));
        return true;
    }

    public boolean upgrade(int slot) {
        Tower tower = tower(slot);
        if (!canManageTowers() || tower == null || tower.level() != 1) {
            return false;
        }
        int cost = tower.type().upgrade(tower.level());
        if (coins < cost) {
            return false;
        }
        coins -= cost;
        tower.upgrade();
        if (tower.type() == TowerType.CAMP) barracks.promote(tower);
        emit(Fx.area(Kind.BUILD, tower.center().x(), tower.center().y(), 46));
        return true;
    }

    /** 进阶是独立于普通升级的一次交易。所有限制在扣款前由引擎再次校验。 */
    public boolean specialize(int slot, Branch branch) {
        Tower tower = tower(slot);
        if (!canManageTowers() || tower == null || tower.level() != 2 ||
                !loadout.allows(branch) || tower.type() != branch.type()) return false;
        int cost = tower.type().upgrade(2);
        if (coins < cost) return false;
        coins -= cost;
        tower.specialize(branch);
        if (tower.type() == TowerType.CAMP) barracks.promote(tower);
        emit(Fx.area(Kind.BUILD,tower.center().x(),tower.center().y(),59));
        return true;
    }

    /** 购买任一三级专长，不消耗另一项的名额。拒绝时不扣款、不增员、不产生事件。 */
    public boolean train(int slot, int index) {
        Tower tower = tower(slot);
        if (!canManageTowers() || tower == null || tower.level() != Tower.MAX_LEVEL
                || tower.branch() == null || index < 0 || index >= 2) return false;
        Talent talent = Talent.of(tower.branch(), index);
        int price = talent.cost(tower.rank(index));
        if (price == 0 || price > coins) return false;
        coins -= price;
        tower.train(index, price);
        if (talent == Talent.RECRUIT) barracks.reinforce(tower);
        emit(Fx.area(Kind.BUILD, tower.center().x(), tower.center().y(), 54));
        return true;
    }

    private boolean inside(int x, int y) {
        return x >= 0 && x < stage.width() && y >= 0 && y < stage.height();
    }

    public Point rallyPoint(int slot, int x, int y) {
        Tower tower = tower(slot);
        if (!canManageTowers() || tower == null || tower.type() != TowerType.CAMP ||
                !inside(x,y)) return null;
        return barracks.nearest(tower,new Point(x,y));
    }

    /** 战前侦察与实际建造复用同一套集结点算法。 */
    public Point defaultRally(int slot) {
        if (!loadout.allows(TowerType.CAMP) || slot < 0 ||
                slot >= stage.slots().size() || tower(slot) != null) return null;
        Tower preview = new Tower(slot,TowerType.CAMP,stage.slots().get(slot));
        return barracks.nearest(preview,null);
    }

    public static int guardRange(Branch branch) {
        return branch == Branch.HUNTER ? 118 : 77;
    }

    public boolean rally(int slot, int x, int y) {
        Point next = rallyPoint(slot,x,y);
        if (next == null) return false;
        Tower camp = tower(slot);
        if (camp.rally().equals(next)) return false;
        barracks.rally(camp,next);
        emit(Fx.area(Kind.BUILD,next.x(),next.y(),32));
        return true;
    }

    public boolean command(int slot) {
        Tower camp = tower(slot);
        return phase == Phase.ACTIVE && camp != null && camp.type() == TowerType.CAMP
                && barracks.command(camp);
    }

    public boolean sell(int slot) {
        Tower tower = tower(slot);
        if (!canManageTowers() || tower == null) {
            return false;
        }
        towers.remove(tower);
        if (tower.type() == TowerType.CAMP) barracks.disband(tower);
        coins += tower.refund();
        emit(Fx.change(Kind.REWARD, tower.center().x(), tower.center().y(), tower.refund()));
        return true;
    }

    public boolean target(int slot, Target mode) {
        Tower tower = tower(slot);
        if (!canManageTowers() || tower == null || mode == null || tower.target() == mode) {
            return false;
        }
        tower.target(mode);
        return true;
    }

    public boolean cast(Skill skill, int x, int y) {
        if (phase != Phase.ACTIVE || skill == null || cooldown(skill) > 0) {
            return false;
        }
        if (skill == Skill.NOVA && !inside(x,y)) {
            return false;
        }
        if (!combat.cast(skill, x, y)) {
            return false;
        }
        cooldowns[skill.ordinal()] = duration(skill);
        // 流星雨可能在下一次 step 前已消灭最后一个敌人。
        checkOutcome();
        return true;
    }

    public boolean startWave() {
        if (phase != Phase.READY || wave >= stage.waves()) {
            return false;
        }
        return beginWave(Waves.plan(stage, wave + 1, difficulty));
    }

    /** 演练使用独立战局和短编队，共用正式伤害、技能、弹丸和首领状态机。 */
    public static Game gardenTrial(Branch spore, Branch prism) {
        if (spore.type()!=TowerType.SPORE || prism.type()!=TowerType.PRISM)
            throw new IllegalArgumentException("需要分别选择孢菇和棱光进阶");
        Stage garden=Atlas.stage(5);
        Stage lesson=new Stage(5,garden.name(),garden.description(),garden.routes(),
                garden.slots(),1,2000,12);
        Game g=new Game(lesson,Difficulty.NORMAL,22);
        for (int slot : new int[]{0,1,5,8}) {
            Branch branch=slot==0 || slot==5 ? spore : prism;
            if (!g.build(slot,branch.type()) || !g.upgrade(slot) || !g.specialize(slot,branch))
                throw new IllegalStateException("演练阵容不可用");
        }
        g.drainEffects();
        g.beginWave(List.of(
                new Spawn(0,0,EnemyType.RAM,1.7),
                new Spawn(20,0,EnemyType.WICK,1.7),
                new Spawn(40,1,EnemyType.SHELL,1.7),
                new Spawn(72,0,EnemyType.REGENT,1.5),
                new Spawn(128,1,EnemyType.RAM,1.7),
                new Spawn(170,0,EnemyType.WICK,1.7)));
        return g;
    }

    private boolean beginWave(List<Spawn> events) {
        plan = List.copyOf(events);
        wave++;
        waveTick = 0;
        spawned = 0;
        summoned = 0;
        phase = Phase.ACTIVE;
        return true;
    }

    /**
     * 固定时间步，只有 ACTIVE 消耗游戏时间。相同出怪时间允许多个入口同时刷怪。
     * 先递减技能计时器，后处理出怪、战斗及胜负，使所有操作对应清晰的帧边界。
     */
    public void step() {
        if (phase != Phase.ACTIVE) {
            return;
        }
        for (int i = 0; i < cooldowns.length; i++) {
            if (cooldowns[i] > 0) {
                cooldowns[i]--;
            }
        }
        while (spawned < plan.size() && plan.get(spawned).tick() <= waveTick) {
            Spawn event = plan.get(spawned++);
            encounters.add(event.type());
            combat.spawn(event);
        }
        combat.advance();
        waveTick++;
        tick++;
        checkOutcome();
    }

    void onKill(Enemy enemy) {
        kills++;
        int base = enemy.type().reward();
        int amount = base == 0 || trial == Trial.VAULT ? 0 : base + (owns(Relic.COIN) ? COIN_BONUS : 0);
        coins += amount;
        baseScore += base * 10;
        if (amount > 0) emit(Fx.change(Kind.KILL, enemy.x(), enemy.y(), amount));
    }

    void onLeak(Enemy enemy) {
        int lost = Math.min(lives, enemy.type().leak());
        lives -= lost;
        if (lost > 0) {
            emit(Fx.change(Kind.LEAK, enemy.x(), enemy.y(), lost));
        }
    }

    /** 最后一只怪正好扣光生命时优先判负，不能同时领取过关奖励。 */
    private void checkOutcome() {
        if (lives > 0 && remaining() > 0) return;
        combat.endMechanisms();
        if (lives == 0) {
            phase = Phase.LOST;
            return;
        }

        combat.clearShots();
        barracks.regroup();
        if (spirit != null) spirit.regroup(wave);
        for (Tower tower : towers) {
            tower.reload();
        }
        int bonus = 18 + wave * 3;
        coins += bonus;
        baseScore += 100;
        emit(Fx.change(Kind.REWARD, stage.width() / 2.0, 120, bonus));

        if (wave == stage.waves()) {
            phase = Phase.WON;
            baseScore += 50 * lives;
        } else if (wave % 2 == 0 && relics.size() < Relic.values().length) {
            offers = drawRelics();
            phase = Phase.CHOICE;
        } else {
            phase = Phase.READY;
        }
    }

    /** 从未持有的遗物中无放回抽样，最多展示三个选项。 */
    private List<Relic> drawRelics() {
        List<Relic> pool = new ArrayList<>(List.of(Relic.values()));
        pool.removeAll(relics);
        // 试炼以初始生命判定无伤，禁用回血；金库的击杀不产金币，移除无效钱袋。
        if (trial != null) pool.remove(Relic.HEART);
        if (trial == Trial.VAULT) pool.remove(Relic.COIN);
        List<Relic> result = new ArrayList<>(3);
        while (result.size() < 3 && !pool.isEmpty()) {
            int index = relicRandom.nextInt(pool.size());
            result.add(pool.remove(index));
        }
        return List.copyOf(result);
    }

    public boolean choose(Relic relic) {
        if (phase != Phase.CHOICE || relic == null || !offers.contains(relic)) {
            return false;
        }
        relics.add(relic);
        if (relic == Relic.HEART) {
            maxLives += HEART_BONUS;
            lives += HEART_BONUS;
        } else if (relic == Relic.HOURGLASS) {
            // 已经消耗的技能也按相同比例缩短剩余冷却。
            for (int i = 0; i < cooldowns.length; i++) {
                cooldowns[i] = shortened(cooldowns[i]);
            }
        }
        offers = List.of();
        phase = Phase.READY;
        return true;
    }

    private static int shortened(int ticks) {
        return (int) Math.round(ticks * 0.7);
    }

    void emit(Fx fx) {
        if (effects.size() == EFFECT_LIMIT) {
            effects.removeFirst();
        }
        effects.addLast(fx);
    }

    /** 返回一个不可修改的快照，旧事件只交付一次。 */
    public List<Fx> drainEffects() {
        if (effects.isEmpty()) {
            return List.of();
        }
        List<Fx> snapshot = List.copyOf(effects);
        effects.clear();
        return snapshot;
    }
}
