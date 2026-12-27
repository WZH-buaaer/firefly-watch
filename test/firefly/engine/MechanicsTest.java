package firefly.engine;

import firefly.data.Atlas;
import firefly.data.Difficulty;
import firefly.data.EnemyType;
import firefly.data.Point;
import firefly.data.Relic;
import firefly.data.Route;
import firefly.data.Spawn;
import firefly.data.Stage;
import firefly.data.TowerType;

import java.util.EnumSet;
import java.util.List;

/** 在小型直线路线上逐帧核对战斗规则。无需窗口和第三方测试框架。 */
public final class MechanicsTest {
    private static final Route ROAD = new Route(List.of(new Point(0, 200), new Point(950, 200)));
    private static final Point SLOT = new Point(100, 100);
    private static int assertions;

    private MechanicsTest() {}

    public static void main(String[] args) {
        testDamage();
        testHealing();
        testStatus();
        testAiming();
        testProjectiles();
        testAreaAttacks();
        testEconomy();
        testSkills();
        testRelics();
        testDefeat();
        System.out.println("MechanicsTest passed: " + assertions + " checks");
        TacticsTest.main(args);
    }

    private static void check(boolean result, String detail) {
        if (!result) {
            throw new AssertionError(detail);
        }
        assertions++;
    }

    private static void close(double a, double b, String detail) {
        check(Math.abs(a - b) < 1e-7, detail + " (" + a + " != " + b + ")");
    }

    private static Enemy enemy(EnemyType type) {
        return new Enemy(new Spawn(0, 0, type, 1.0), ROAD, Difficulty.NORMAL);
    }

    private static Game game(int coins, int lives) {
        Stage stage = new Stage(1, "测试小径", "", List.of(ROAD),
                List.of(SLOT), 1, coins, lives);
        return new Game(stage, Difficulty.NORMAL, 42);
    }

    private static void testDamage() {
        Enemy moth = enemy(EnemyType.MOTH);
        check(moth.shielded(), "月光蛾初始持盾");
        check(!moth.takeHit(165, true), "流星雨也会被护盾挡下");
        close(moth.hp(), moth.maxHp(), "只消耗护盾");
        check(!moth.shielded(), "护盾消失");
        check(moth.takeHit(165, true) && !moth.alive(), "第二次受击正常结算");
        close(moth.hp(), 0, "血量不为负");

        Enemy shell = enemy(EnemyType.SHELL);
        shell.takeHit(5, false);
        close(shell.hp(), shell.maxHp() - 1, "护甲至少保留两成伤害");
        shell.takeHit(25, false);
        close(shell.hp(), shell.maxHp() - 18, "护甲抵扣八点伤害");
        shell.takeHit(10, true);
        close(shell.hp(), shell.maxHp() - 28, "技能不受护甲影响");
    }

    private static void testHealing() {
        Enemy ally = enemy(EnemyType.SLIME);
        check(!ally.heal(), "满血时不治疗");
        ally.takeHit(10, true);
        check(ally.heal(), "残血时能治疗");
        close(ally.hp(), ally.maxHp() * 1.12 - 10, "每次恢复最大血量的百分之十二");
        ally.heal();
        close(ally.hp(), ally.maxHp(), "治疗不能超过上限");
        Enemy boss = enemy(EnemyType.BOSS);
        boss.takeHit(10, true);
        check(!boss.heal(), "首领不接受治疗");
        Enemy shaman = enemy(EnemyType.SHAMAN);
        shaman.takeHit(10, true);
        check(!shaman.heal(), "医师不相互治疗");
        int healed = 0;
        for (int i = 0; i < 74; i++) {
            if (shaman.readyToHeal()) {
                healed++;
            }
        }
        check(healed == 0, "未满七十五帧不可治疗");
        shaman.freeze();
        for (int i = 0; i < 90; i++) {
            if (shaman.readyToHeal()) {
                healed++;
            }
            shaman.march();
        }
        check(healed == 0, "冻结时暂停治疗");
        check(shaman.readyToHeal(), "恢复行动时继续原有倒计时");
    }

    private static void testStatus() {
        Enemy slime = enemy(EnemyType.SLIME);
        double step = slime.type().speed() / Game.TICKS_PER_SECOND;
        slime.frost(3, 0.6);
        slime.chill();
        for (int i = 0; i < 30; i++) {
            slime.march();
        }
        close(slime.x(), step * 30 * 0.4, "多种减速取最强");
        slime.frost(1, 0.38);
        for (int i = 0; i < 30; i++) {
            slime.march();
        }
        close(slime.x(), step * 60 * 0.4, "弱减速不能覆盖强减速");
        check(slime.slowed(), "强减速到期后保留弱减速");
        for (int i = 0; i < 30; i++) {
            slime.march();
        }
        close(slime.x(), step * (60 * 0.4 + 30 * 0.62), "弱减速独立计时");
        check(!slime.slowed(), "减速到期恢复");

        Enemy boss = enemy(EnemyType.BOSS);
        boss.freeze();
        for (int i = 0; i < 36; i++) {
            boss.march();
        }
        close(boss.x(), 0, "首领冻结三十六帧");
        check(!boss.frozen(), "首领冻结时间缩短至四成");
        boss.march();
        close(boss.x(), boss.type().speed() / Game.TICKS_PER_SECOND, "首领解冻后恢复");
    }

    private static void testAiming() {
        Enemy front = enemy(EnemyType.SLIME);
        Enemy back = enemy(EnemyType.SHELL);
        front.march();
        check(Target.FIRST.priority(front, 30) < Target.FIRST.priority(back, 20), "最前策略");
        check(Target.LAST.priority(front, 30) > Target.LAST.priority(back, 20), "最后策略");
        check(Target.NEAR.priority(front, 30) > Target.NEAR.priority(back, 20), "最近策略");
        check(Target.STRONG.priority(front, 30) > Target.STRONG.priority(back, 20), "最强策略");
        back.takeHit(back.hp() - 1, true);
        check(Target.STRONG.priority(front, 30) < Target.STRONG.priority(back, 20), "比较当前血量");
    }

    private static void testProjectiles() {
        Enemy slime = enemy(EnemyType.SLIME);
        Tower tower = new Tower(0, TowerType.FROST, SLOT);
        Shot frost = new Shot(tower, slime, tower.type().damage(1));
        tower.upgrade();
        check(frost.level() == 1 && tower.level() == 2, "升级不改变飞行中弹药的等级");
        close(frost.damage(), tower.type().damage(1), "保留发射时伤害");
        Shot mortar = new Shot(new Tower(0, TowerType.MORTAR, SLOT), slime, 30);
        slime.march();
        slime.takeHit(slime.hp(), true);
        check(frost.hasLostTarget() && !mortar.hasLostTarget(), "炮弹在目标死亡后继续飞行");
        int steps = 0;
        while (!mortar.arrived() && ++steps < 50) {
            // 给定足够时间抵达目标最后的位置。
        }
        close(mortar.x(), slime.x(), "爆炸横坐标");
        close(mortar.y(), slime.y(), "爆炸纵坐标");
    }

    /** 并排放置四个敌人，检查连锁目标上限、衰减和爆炸同时命中。 */
    private static void testAreaAttacks() {
        Game game = game(500, 12);
        game.build(0, TowerType.SPARK);
        Combat combat = new Combat(game, 42);
        for (int i = 0; i < 4; i++) {
            combat.spawn(new Spawn(0, 0, EnemyType.SLIME, 1));
        }
        combat.advance();
        double expected = TowerType.SPARK.damage(1);
        for (int i = 0; i < 4; i++) {
            Enemy enemy = combat.enemies().get(i);
            close(enemy.maxHp() - enemy.hp(), i < 3 ? expected : 0, "雷击衰减与目标上限");
            expected *= 0.78;
        }
        game.sell(0);
        game.build(0, TowerType.MORTAR);
        combat.advance();
        check(combat.shots().size() == 1, "炮弹已发射");
        game.sell(0);
        for (int i = 0; i < 20 && !combat.shots().isEmpty(); i++) {
            combat.advance();
        }
        check(combat.shots().isEmpty(), "拆塔后炮弹仍会抵达目标");
        check(game.kills() == 1, "首个目标同时受雷击和爆炸，死亡只算一次");
        check(combat.enemies().size() == 3, "结算后统一移除死亡对象");
        Enemy last = combat.enemies().get(2);
        close(last.maxHp() - last.hp(), TowerType.MORTAR.damage(1), "未受雷击的末位目标也受溅射");
    }

    private static void testEconomy() {
        Game game = game(500, 12);
        check(!game.build(1, TowerType.BUD), "无效塔座");
        check(game.build(0, TowerType.BUD), "建塔成功");
        check(!game.build(0, TowerType.FROST), "同一位置不能覆盖");
        check(game.upgrade(0) && !game.upgrade(0) && game.specialize(0, firefly.data.Branch.RANGER),
                "二级后需显式进阶");
        check(!game.upgrade(0), "满级拒绝升级");
        int spent = 500 - game.coins();
        check(game.tower(0).refund() == spent * 7 / 10, "按总投入计算退款");
        check(game.sell(0) && !game.sell(0), "只能退款一次");
        check(game.coins() == 500 - spent + spent * 7 / 10, "退款到账");
        check(game.drainEffects().size() == 4 && game.drainEffects().isEmpty(), "事件只交付一次");
    }

    private static void testSkills() {
        Game game = new Game(Atlas.stage(1), Difficulty.NORMAL, 7);
        check(game.startWave(), "开始第一波");
        check(!game.cast(Skill.FREEZE, 0, 0), "没有敌人不能使用冻结");
        game.step();
        check(!game.cast(Skill.NOVA, 999, 689), "流星雨不能空放");
        check(game.cooldown(Skill.NOVA) == 0, "未命中不消耗冷却");
        check(game.cast(Skill.FREEZE, 0, 0), "冻结成功");
        check(!game.cast(Skill.FREEZE, 0, 0), "冷却期间不能连续冻结");
        Enemy first = game.enemies().get(0);
        double x = first.x();
        game.step();
        close(first.x(), x, "冻结后停止位移");
        check(game.cooldown(Skill.FREEZE) == Skill.FREEZE.cooldown() - 1, "冷却按帧递减");
        check(game.cast(Skill.NOVA, 0, (int) first.y()), "近入口施法");
        check(game.kills() == 1 && game.phase() == Phase.ACTIVE, "尚有未刷出的敌人不能结算");
    }

    /** 让敌人通过高生命值测试关卡，在第二波之后单独验证每种遗物。 */
    private static void testRelics() {
        Stage stage = new Stage(1, "遗物试炼", "", List.of(ROAD),
                List.of(SLOT), 3, 500, 100);
        EnumSet<Relic> checked = EnumSet.noneOf(Relic.class);
        for (int seed = 0; seed < 200 && checked.size() < Relic.values().length; seed++) {
            Game game = new Game(stage, Difficulty.NORMAL, seed);
            for (int wave = 1; wave <= 2; wave++) {
                game.startWave();
                while (game.phase() == Phase.ACTIVE && game.tick() < 4000) {
                    game.step();
                }
            }
            if (game.phase() != Phase.CHOICE || EnumSet.copyOf(game.offers()).size() != 3) {
                throw new AssertionError("应进入三个不同选项的遗物选择状态");
            }
            for (Relic relic : game.offers()) {
                if (!checked.add(relic)) {
                    continue;
                }
                int oldLives = game.lives();
                check(!game.startWave() && !game.build(0, TowerType.BUD), "未选遗物禁止开波或建塔");
                check(game.choose(relic) && !game.choose(relic), "每次仅能选择一个遗物");
                check(game.offers().isEmpty() && game.relics().contains(relic), "选择生效后清空选项");
                switch (relic) {
                    case SUN -> close(game.damage(TowerType.BUD, 1), 12, "日曜石增伤");
                    case LENS -> close(game.range(TowerType.BUD, 1), 168 * 1.18, "月露镜增程");
                    case GEAR -> check(game.interval(TowerType.BUD, 1) == 13, "黄铜齿轮减少攻击间隔");
                    case HEART -> check(game.maxLives() == 104 && game.lives() == oldLives + 4, "长青之心即时治疗");
                    case HOURGLASS -> check(game.duration(Skill.NOVA) == 441, "流沙瓶缩短冷却");
                    case COIN -> {
                        int before = game.coins();
                        game.onKill(enemy(EnemyType.SLIME));
                        check(game.coins() == before + EnemyType.SLIME.reward() + 2, "钱袋额外收入");
                    }
                    case WINTER, LUCK -> checkAttackRelic(game, relic);
                }
                break;
            }
        }
        check(checked.size() == Relic.values().length, "覆盖全部遗物种类");
    }

    private static void checkAttackRelic(Game game, Relic relic) {
        game.build(0, TowerType.SPARK);
        // 固定种子使第一次暴击判定落在 0 到 14 之间。
        Combat combat = new Combat(game, 2);
        combat.spawn(new Spawn(0, 0, EnemyType.SLIME, 1));
        combat.advance();
        Enemy target = combat.enemies().get(0);
        if (relic == Relic.WINTER) {
            check(target.slowed(), "冬青枝让雷击附带减速");
        } else {
            close(target.maxHp() - target.hp(), TowerType.SPARK.damage(1) * 2, "四叶草令本次攻击暴击");
        }
    }

    private static void testDefeat() {
        int count = firefly.data.Waves.plan(Atlas.stage(1), 1, Difficulty.NORMAL).size();
        Game game = game(0, count);
        game.startWave();
        while (game.phase() == Phase.ACTIVE && game.tick() < 2000) {
            game.step();
        }
        check(game.remaining() == 0 && game.lives() == 0, "最后一只恰好扣光生命");
        check(game.phase() == Phase.LOST, "先判失败再判过关");
        check(game.score() == 0 && game.coins() == 0, "失败不发过关奖励");
        int tick = game.tick();
        game.step();
        check(game.tick() == tick && !game.startWave(), "终局停止推进");
    }
}
