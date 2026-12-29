package firefly.engine;

import firefly.data.*;
import java.util.List;

import static firefly.data.EnemyType.*;
import static firefly.data.SpiritType.*;

/** 使用可控直道检验守护灵逐帧动作、群攻结算、控制和范围支援。 */
public final class SpiritTest {
    private static int checks;

    private SpiritTest() {}

    public static void main(String[] args) {
        checks = 0;
        selection();
        flight();
        emberShot();
        fireCombo();
        frostFeathers();
        interruption();
        grove();
        waveEnd();
        growth();
        System.out.println("SpiritTest passed: " + checks + " checks, 3 spirits, 7 stages");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        checks++;
    }

    private static void equal(double actual, double expected, String message) {
        check(Math.abs(actual - expected) < 1e-7, message + "，预期 " + expected + "，实际 " + actual);
    }

    private static Game field(int end, int lives) {
        Route road = new Route(List.of(new Point(100, 480), new Point(end, 480)));
        return new Game(new Stage(1, "演练场", "", List.of(road),
                List.of(new Point(100, 380), new Point(230, 380), new Point(740, 380)),
                6, 2000, lives), Difficulty.NORMAL, 24);
    }

    private static Game deploy(SpiritType type, int x, int y) {
        Game game = field(940, 12);
        check(game.selectSpirit(type) && game.moveSpirit(x, y) && game.startWave(), "出战布阵");
        return game;
    }

    private static Enemy place(Combat combat, EnemyType type, int frames) {
        combat.spawn(new Spawn(0, 0, type, 5));
        Enemy enemy = combat.enemies().get(combat.enemies().size() - 1);
        for (int i = 0; i < frames; i++) enemy.march();
        return enemy;
    }

    private static void selection() {
        for (int map = 1; map <= Atlas.size(); map++) {
            Stage stage = Atlas.stage(map);
            Game game = new Game(stage, Difficulty.HARD, 24);
            check(game.spirit() == null && !game.selectSpirit(null) && !game.moveSpirit(0, 0)
                    && !game.canInvokeSpirit() && !game.invokeSpirit(), "未选择时无守护灵行为");
            check(game.selectSpirit(EMBER) && !game.selectSpirit(EMBER), "拒绝重复选择");
            Point start = new Point(game.spirit().x(), game.spirit().y());
            check(stage.slots().stream().allMatch(p -> start.distance(p) > 68)
                    && stage.mechanisms().stream().allMatch(m -> start.distance(m.center()) > 85),
                    "默认驻点不挡塔座或机关");
            check(!game.moveSpirit(-1, 0) && !game.moveSpirit(0, -1)
                    && !game.moveSpirit(stage.width(), 0) && !game.moveSpirit(0, stage.height()),
                    "拒绝越过本关边界");
            check(game.moveSpirit(stage.width() - 1, stage.height() - 1)
                    && !game.spirit().moving() && game.selectSpirit(GROVE), "备战瞬移并替换");
            check(game.spirit().x() == stage.width() - 1 && game.spirit().y() == stage.height() - 1
                    && game.spirit().type() == GROVE, "换灵保留地图边缘站位");
            check(game.selectSpirit(null) && game.spirit() == null && game.selectSpirit(FROST),
                    "可取消或重选");
            check(game.coins() == stage.coins() && game.towers().isEmpty() && !game.invokeSpirit(),
                    "备战免费且不占塔位，禁止预放技能");
            check(game.startWave() && !game.selectSpirit(null) && !game.selectSpirit(EMBER), "首波开始后锁定");
            check(!game.invokeSpirit() && game.spirit().cooldown() == 0, "无敌人不消耗技能");
        }
    }

    private static void flight() {
        Game shortTrip = deploy(EMBER, 150, 165);
        check(shortTrip.moveSpirit(186, 213), "起飞后按 3∶4 斜向移动");
        for (int i = 0; i < 5; i++) shortTrip.step();
        check(!shortTrip.spirit().moving() && shortTrip.spirit().x() == 186 && shortTrip.spirit().y() == 213,
                "整 60 像素航程在第 5 帧结束，避免浮点误差拖延施法");
        Game game = deploy(EMBER, 100, 480);
        Spirit spirit = game.spirit();
        check(game.moveSpirit(172, 576) && !game.moveSpirit(172, 576), "拒绝重复下达目标点");
        for (int i = 1; i < 10; i++) {
            game.step();
            equal(spirit.x(), 100 + 7.2 * i, "沿直线横向位移");
            equal(spirit.y(), 480 + 9.6 * i, "沿直线纵向位移");
            check(spirit.moving() && spirit.attackCooldown() == 0 && !game.invokeSpirit(),
                    "飞行时近敌也不能普攻或施法");
        }
        game.step();
        check(!spirit.moving() && spirit.attackCooldown() == EMBER.interval()
                && spirit.x() == spirit.targetX() && spirit.y() == spirit.targetY(),
                "抵达后立即开火，落点无漂移");
        check(spirit.flip() && game.canInvokeSpirit() && game.invokeSpirit(), "就位后朝向目标并可施放");
        check(game.moveSpirit(850, 400) && !spirit.flip(), "向右起飞");
        game.step();
        double x = spirit.x();
        check(game.moveSpirit(0, 480) && spirit.flip(), "途中掉头");
        game.step();
        check(spirit.x() < x && spirit.cooldown() == EMBER.cooldown() - 2
                && spirit.attackCooldown() == EMBER.interval() - 2, "改道不重置攻击与技能冷却");
        check(!game.invokeSpirit() && game.cooldown(Skill.NOVA) == 0, "技能不能连发，也不占用法术");
    }

    private static void emberShot() {
        Game game = deploy(EMBER, 100, 480);
        Combat battle = new Combat(game, 0);
        Enemy rear = place(battle, SLIME, 0);
        Enemy secondary = place(battle, SLIME, 5);
        Enemy first = place(battle, SLIME, 10);
        Enemy lead = place(battle, SHELL, 18);
        game.spirit().advance(battle);
        equal(lead.maxHp() - lead.hp(), 10, "优先攻击靠近终点的敌人，忽略固定护甲");
        equal(first.maxHp() - first.hp(), 5, "近邻半伤");
        equal(secondary.maxHp() - secondary.hp(), 5, "第二近邻半伤");
        equal(rear.maxHp(), rear.hp(), "单次最多命中三人");
        List<Fx> events = game.drainEffects();
        check(events.size() == 1 && events.get(0).kind() == Fx.Kind.SPIRIT_SHOT
                && events.get(0).amount() == EMBER.ordinal() && events.get(0).toX() == lead.x()
                && events.get(0).radius() == SpiritType.SPLASH_RADIUS, "溅射特效标明目标与范围");
        lead.takeHit(lead.hp() - 10, true);
        first.takeHit(first.hp() - 5, true);
        for (int i = 0; i < EMBER.interval() - 1; i++) game.spirit().advance(battle);
        check(game.spirit().kills() == 0 && game.spirit().attackCooldown() == 1, "普攻逐帧冷却");
        battle.advance();
        check(game.spirit().kills() == 2 && game.kills() == 2 && battle.enemies().size() == 2,
                "普攻与溅射击杀各结算一次");
    }

    private static void fireCombo() {
        Game game = deploy(EMBER, 100, 480 + EMBER.radius());
        Combat battle = new Combat(game, 0);
        Enemy frozen = place(battle, SLIME, 0);
        Enemy blocked = place(battle, SHELL, 0);
        Enemy both = place(battle, RAM, 0);
        Enemy moth = place(battle, MOTH, 0);
        Enemy ordinary = place(battle, BAT, 0);
        Enemy outside = place(battle, SLIME, 1);
        Enemy boss = place(battle, BOSS, 0);
        boss.takeHit(boss.maxHp() * .30 - 1, true);
        check(game.build(0, TowerType.CAMP), "建造兵营");
        frozen.freeze();
        blocked.blockWith(game.guards().get(0));
        both.freeze();
        both.blockWith(game.guards().get(1));
        check(game.spirit().canInvoke(battle.enemies()), "技能圆周包含目标");
        battle.invoke(game.spirit());
        for (Enemy target : List.of(frozen, blocked, both)) {
            equal(target.maxHp() - target.hp(), 105, "冻结或拦截加成只结算一次");
        }
        equal(ordinary.maxHp() - ordinary.hp(), 70, "空中普通目标正常承伤");
        check(!moth.shielded() && moth.hp() == moth.maxHp(), "护盾抵消一次燎原");
        equal(outside.hp(), outside.maxHp(), "圆周外不受伤害");
        check(game.summoned() == 2 && battle.enemies().stream().filter(e -> e.type() == WISP
                && e.hp() == e.maxHp()).count() == 2, "兽王立即召唤，影灵不受本次爆发");
        check(!game.spirit().canInvoke(battle.enemies()), "冷却中仍有目标也不可施放");
    }

    private static void frostFeathers() {
        Game game = deploy(FROST, 100, 480 + FROST.range());
        Combat battle = new Combat(game, 0);
        Enemy moth = place(battle, MOTH, 0);
        game.spirit().advance(battle);
        check(!moth.shielded() && !moth.slowed() && moth.hp() == moth.maxHp(), "护盾也抵挡减速");
        for (int i = 0; i < FROST.interval(); i++) game.spirit().advance(battle);
        equal(moth.maxHp() - moth.hp(), 8 * .55, "魔法抗性降低普攻伤害");
        check(moth.slowed() && !game.spirit().canInvoke(battle.enemies()), "普攻射程与主动技半径独立");
        for (int i = 0; i < Game.TICKS_PER_SECOND; i++) moth.march();
        equal(moth.x() - 100, MOTH.speed() * .8, "减速持续一秒");
        check(!moth.slowed(), "移速恢复");
    }

    private static void interruption() {
        Game game = deploy(FROST, 100, 480);
        Combat battle = new Combat(game, 0);
        Enemy regent = place(battle, REGENT, 0);
        Enemy ram = place(battle, RAM, 0);
        regent.takeHit(regent.hp() * .31, true);
        check(regent.beginRitual(), "启动首领蓄力");
        for (int i = 0; i < Enemy.CHARGE_DURATION - 1; i++) regent.finishRitual();
        battle.invoke(game.spirit());
        check(!regent.charging() && regent.frozen() && regent.silenced() && !regent.empowered(),
                "最后一帧施法立即打断");
        check(game.drainEffects().stream().filter(e -> e.kind() == Fx.Kind.BREAK).count() == 1,
                "打断只触发一次");
        for (int tick = 1; tick <= 90; tick++) {
            regent.march();
            ram.march();
            check(regent.frozen() == (tick < 12) && regent.silenced() == (tick < 36)
                    && ram.frozen() == (tick < 30) && ram.silenced() == (tick < 90),
                    "首领控制时长降至四成，冻结结束后仍沉默");
        }
    }

    private static void grove() {
        Game game = field(940, 12);
        check(game.selectSpirit(GROVE) && game.moveSpirit(100, 380) && game.startWave(), "森角鹿入场");
        check(!game.canInvokeSpirit() && !game.invokeSpirit() && game.spirit().cooldown() == 0,
                "没有塔或伤兵时不消耗林歌");
        check(game.build(0, TowerType.CAMP) && game.build(1, TowerType.BUD)
                && game.build(2, TowerType.PRISM), "在范围内外建塔");
        Combat battle = new Combat(game, 0);
        Enemy enemy = place(battle, SLIME, 0);
        Guard one = game.guards().get(0), two = game.guards().get(1);
        one.assemble(true);
        two.assemble(true);
        for (int i = 0; i < 100; i++) one.hold(enemy);
        for (int i = 0; i < 15; i++) two.hold(enemy);
        double old = one.hp(), other = two.hp();
        game.spirit().advance(battle);
        equal(one.hp(), old + one.maxHp() * .05, "命中后优先治疗生命比例较低的守卫");
        equal(two.hp(), other, "普攻只治疗一名守卫");
        check(game.canInvokeSpirit() && game.invokeSpirit(), "林歌可选取塔和伤兵");
        equal(one.hp(), old + one.maxHp() * .55, "按生命上限回血");
        equal(two.hp(), two.maxHp(), "治疗不溢出");
        check(game.tower(0).blessing() == 150 && game.tower(1).blessing() == 150
                && game.tower(2).blessing() == 0, "塔与兵营增益范围");
        double before = enemy.hp();
        battle.guardStrike(one, enemy);
        equal(before - enemy.hp(), game.damage(TowerType.CAMP, 1) * 1.3, "守卫增伤");
        check(game.moveSpirit(930, 60), "施放后可以转移");
        battle.advance();
        check(!battle.shots().isEmpty(), "获得增益的塔发射子弹");
        Shot shot = battle.shots().get(0);
        equal(shot.damage(), game.damage(TowerType.BUD, 1) * 1.3, "子弹按发射帧增伤");
        check(game.sell(1) && game.build(1, TowerType.BUD) && game.tower(1).blessing() == 0,
                "新建塔不继承被出售的塔的增益");
        for (int i = 1; i < 149; i++) battle.advance();
        check(game.tower(0).blessing() == 1, "转移不会提前撤去林歌");
        battle.advance();
        check(game.tower(0).blessing() == 0 && game.tower(0).damageMultiplier() == 1, "恰好持续五秒");
    }

    private static void waveEnd() {
        Game game = field(405, 12);
        check(game.selectSpirit(EMBER) && game.moveSpirit(330, 632) && game.startWave(), "在技能圈边缘驻守");
        while (game.remaining() > 1 && game.phase() == Phase.ACTIVE) game.step();
        check(game.kills() == 0 && game.canInvokeSpirit() && game.invokeSpirit(), "技能距离大于普攻距离");
        check(game.phase() == Phase.READY && game.spirit().kills() == 1 && game.kills() == 1,
                "燎原清场后立刻进入下一波备战");
        check(game.coins() == 2028 && game.score() == 170 && !game.invokeSpirit(), "只结算一次奖金");
        game.step();
        check(game.spirit().cooldown() == EMBER.cooldown() && game.startWave(), "备战暂停冷却");
        game.step();
        check(game.spirit().cooldown() == EMBER.cooldown() - 1, "主动技能跨波计时");
    }

    private static void growth() {
        for (SpiritType type : SpiritType.values()) {
            Game game = field(405, 300);
            check(game.selectSpirit(type), "可出战");
            for (int wave = 1; wave <= 6; wave++) {
                check(game.startWave(), "顺利开波");
                while (game.phase() == Phase.ACTIVE) {
                    if (game.remaining() == 1) game.moveSpirit(950, 50);
                    game.step();
                }
                int expected = Math.min(3, 1 + wave / 2);
                check(game.spirit().level() == expected && !game.spirit().moving()
                        && game.spirit().attackCooldown() == 0, "守完偶数波升级，最高三级");
                check(!game.selectSpirit(null) && !game.selectSpirit(EMBER), "再次备战不能换灵");
                if (game.phase() == Phase.CHOICE) {
                    check(!game.moveSpirit(250, 70) && !game.invokeSpirit(), "选遗物时禁止操作");
                    check(game.choose(game.offers().get(0)), "继续挑战");
                }
            }
            check(game.phase() == Phase.WON && !game.moveSpirit(0, 0) && !game.invokeSpirit(), "结算后拒绝操作");
        }
        Game defeat = field(405, 1);
        check(defeat.selectSpirit(EMBER) && defeat.moveSpirit(900, 300) && defeat.startWave(), "失守演练");
        while (defeat.phase() == Phase.ACTIVE) defeat.step();
        check(defeat.phase() == Phase.LOST && !defeat.moveSpirit(0, 0) && !defeat.invokeSpirit(), "失守后拒绝操作");
    }
}
