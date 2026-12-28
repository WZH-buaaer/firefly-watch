package firefly.engine;

import firefly.data.*;
import java.util.List;

import static firefly.data.Branch.*;
import static firefly.data.EnemyType.*;
import static firefly.data.TowerType.*;
import static firefly.engine.Fx.Kind.BEAM;
import static firefly.engine.Fx.Kind.BREAK;
import static firefly.engine.Fx.Kind.RITUAL;

/** 蚀日花庭规则回归。用独立直道控制间距，所有攻击、计时和技能均经过正式战斗引擎。 */
public final class EclipseTest {
    private static final Route ROAD = new Route(List.of(new Point(0, 200), new Point(950, 200)));
    private static final Point PAD = new Point(100, 100);
    private static int checks;

    private EclipseTest() {}

    public static void main(String[] args) {
        checks = 0;
        rosters();
        poisonClock();
        poisonAndShields();
        sporeSpecialties();
        beams();
        ramCharge();
        wickWard();
        interruptedRitual();
        completedRitual();
        System.out.println("EclipseTest passed: " + checks + " checks");
    }

    private static void check(boolean value, String text) {
        if (!value) throw new AssertionError(text);
        checks++;
    }

    private static void equal(double actual, double expected, String text) {
        check(Math.abs(actual - expected) < 1e-7, text + " 实际 " + actual + "，预期 " + expected);
    }

    private static Game field() {
        Stage stage = new Stage(5, "花庭演练", "", List.of(ROAD), List.of(PAD), 1, 3000, 12);
        return new Game(stage, Difficulty.NORMAL, 7);
    }

    private static Game specialist(Branch path, int first, int second) {
        Game game = field();
        check(game.build(0, path.type()) && game.upgrade(0) && game.specialize(0, path),
                "新玩家能正常进阶 " + path.title());
        for (int i = 0; i < first; i++) check(game.train(0, 0), "第一个专长可升级");
        for (int i = 0; i < second; i++) check(game.train(0, 1), "第二个专长可升级");
        return game;
    }

    private static Enemy place(Combat combat, EnemyType type, int steps) {
        combat.spawn(new Spawn(0, 0, type, 10));
        Enemy e = combat.enemies().get(combat.enemies().size() - 1);
        for (int i = 0; i < steps; i++) e.march();
        return e;
    }

    private static void run(Combat combat, int frames) {
        for (int i = 0; i < frames; i++) combat.advance();
    }

    private static void rosters() {
        check(SPORE.magic() && PRISM.magic() && SPORE.cost() + PRISM.cost() <= Atlas.stage(5).coins(),
                "第五关开局可组合两种魔法塔");
        check(!REGENT.blockable() && REGENT.flying() && REGENT.boss(), "蛾皇是飞行首领");
        check(BOSS.boss() && !BOSS.flying() && !BOSS.blockable(), "旧首领仍是不可拦截的地面单位");
        for (EnemyType type : List.of(RAM, WICK, REGENT)) {
            for (int map = 1; map <= Atlas.size(); map++) {
                Stage stage = Atlas.stage(map);
                boolean found = false;
                for (int wave = 1; wave <= stage.waves(); wave++) {
                    found |= Waves.plan(stage, wave, Difficulty.NORMAL).stream().anyMatch(s -> s.type() == type);
                }
                check(found == (map >= 5), "花庭敌人从第五关起登场");
            }
        }
    }

    private static void poisonClock() {
        Combat combat = new Combat(field(), 10);
        Enemy ram = place(combat, RAM, 0);
        Tower owner = new Tower(0, SPORE, PAD);
        ram.poison(owner, 4);
        run(combat, 14);
        equal(ram.hp(), ram.maxHp(), "第15帧才结算毒伤");
        ram.poison(owner, 6);
        ram.poison(owner, 9);
        ram.poison(owner, 15);
        check(ram.poisonStacks() == 3, "额外毒层替换最早一层");
        combat.advance();
        equal(ram.maxHp() - ram.hp(), 30, "叠毒不推迟下一跳，各层威力独立且不扣护甲");
        run(combat, 88);
        check(ram.poisonStacks() == 3, "刷新后的毒素保留三秒");
        combat.advance();
        check(ram.poisonStacks() == 0, "三秒后清空");
        equal(ram.maxHp() - ram.hp(), 180, "三秒共六跳");

        Enemy e = place(combat, SLIME, 0);
        e.takeHit(e.hp() - 2, true);
        e.poison(owner, 9);
        Tower burner = new Tower(1, MORTAR, PAD);
        e.ignite(burner, 0);
        run(combat, 16);
        check(!e.alive() && burner.kills() == 1 && owner.kills() == 0, "同帧灼烧与中毒不重复记击杀");
    }

    private static void poisonAndShields() {
        Game game = field();
        check(game.build(0, SPORE), "建造毒孢菇");
        Combat combat = new Combat(game, 3);
        Enemy moth = place(combat, MOTH, 0);
        run(combat, 11);
        check(!moth.shielded() && moth.poisonStacks() == 0 && moth.hp() == moth.maxHp(), "护盾拦截毒弹及附毒");
        run(combat, 25);
        check(moth.poisonStacks() == 1, "第二次命中施加毒素");
        double current = moth.hp();
        game.sell(0);
        run(combat, 15);
        equal(current - moth.hp(), 4 * .55, "拆塔后毒伤保留并应用魔抗");
        Game light = field();
        light.build(0, PRISM);
        Combat beam = new Combat(light, 2);
        Enemy protectedTarget = place(beam, SHELL, 0);
        protectedTarget.poison(new Tower(1, SPORE, PAD), 4);
        protectedTarget.grantShield();
        beam.advance();
        check(!protectedTarget.shielded() && protectedTarget.poisonStacks() == 1,
                "被抵消的光束不会消耗原有毒层");
        equal(protectedTarget.hp(), protectedTarget.maxHp(), "单次盾完全挡下普通引爆");
    }

    private static void sporeSpecialties() {
        Game game = specialist(MIASMA, 2, 2);
        Combat combat = new Combat(game, 9);
        Enemy main = place(combat, SLIME, 48);
        Enemy near = place(combat, SLIME, 0);
        Enemy protectedNeighbor = place(combat, SLIME, 23);
        protectedNeighbor.grantShield();
        run(combat, 8);
        check(main.poisonStacks() == 1 && near.poisonStacks() == 1, "扩大孢云覆盖104像素外的目标");
        check(!protectedNeighbor.shielded() && protectedNeighbor.poisonStacks() == 0, "受盾保护的邻近敌人不沾毒");
        run(combat, 15);
        equal(near.maxHp() - near.hp(), 9, "满级腐雾传给近邻的每层毒伤为九点");

        Game coldGame = specialist(BLIGHT, 2, 2);
        Combat cold = new Combat(coldGame, 4);
        Enemy victim = place(cold, SLIME, 0);
        check(cold.cast(Skill.FREEZE, 0, 0), "主动冻结生效");
        run(cold, 10);
        check(victim.poisonStacks() == 2, "噬心蕈对冻结目标叠双层毒");
        equal(victim.maxHp() - victim.hp(), 24 * 1.7, "霜裂增伤");
        run(cold, 15);
        equal(victim.maxHp() - victim.hp(), 24 * 1.7 + 30, "寒毒每层十五点");
        Game snapshot = specialist(BLIGHT, 0, 0);
        Combat during = new Combat(snapshot, 4);
        Enemy slow = place(during, SLIME, 0);
        slow.chill();
        during.advance();
        snapshot.train(0, 0);
        snapshot.train(0, 1);
        snapshot.sell(0);
        run(during, 24);
        equal(slow.maxHp() - slow.hp(), 24 + 18, "在途孢子沿用发射时专长，减速也能触发双层");
    }

    private static void beams() {
        Tower source = new Tower(1, SPORE, PAD);
        Game game = field();
        game.build(0, PRISM);
        Combat combat = new Combat(game, 9);
        Enemy front = place(combat, SLIME, 50);
        Enemy rear = place(combat, SLIME, 0);
        for (int i = 0; i < 3; i++) rear.poison(source, 4);
        combat.advance();
        check(combat.shots().isEmpty() && front.hp() == front.maxHp(), "光束瞬发，优先带毒目标");
        equal(rear.maxHp() - rear.hp(), 22 + 3 * 15, "引爆对每层分别加伤");
        check(rear.poisonStacks() == 0 && game.drainEffects().stream().anyMatch(f -> f.kind() == BEAM && f.amount() == 3),
                "光束事件标明引爆层数");
        run(combat, 15);
        equal(rear.maxHp() - rear.hp(), 67, "已引爆毒层不会追加持续伤害");

        Combat sun = new Combat(specialist(SUNLANCE, 2, 2), 1);
        Enemy moth = place(sun, MOTH, 0);
        moth.poison(source, 4);
        sun.advance();
        equal(moth.maxHp() - moth.hp(), (69 + 76 + 100) * .55, "满级聚芒与碎盾共同命中，魔抗仍生效");
        check(!moth.shielded() && moth.poisonStacks() == 0, "光矛一次完成破盾与引爆");

        Combat prism = new Combat(specialist(AURORA, 2, 2), 3);
        for (int i = 0; i < 5; i++) place(prism, SLIME, 0);
        prism.advance();
        for (int i = 0; i < 5; i++) {
            Enemy e = prism.enemies().get(i);
            equal(e.maxHp() - e.hp(), i == 0 ? 69 : i < 4 ? 69 * .55 : 0, "满级万花镜折射至三个不同目标");
            equal(e.x(), SLIME.speed() / 30 * (i < 4 ? .6 : 1), "满级寒光令目标减速四成");
        }
        run(prism, 25);
        Enemy first = prism.enemies().get(0);
        for (int i = 0; i < 4; i++) first.march();
        check(!first.slowed(), "一秒后极光减速到期");
    }

    private static void ramCharge() {
        Enemy ram = place(new Combat(field(), 5), RAM, 119);
        check(!ram.rushing(), "苔甲犀在第四秒才开始冲锋");
        double before = ram.x();
        ram.march();
        equal(ram.x() - before, 2.2 * RAM.speed() / 30, "冲锋移动速度为2.2倍");
        ram.freeze();
        check(!ram.rushing(), "冰冻取消冲锋");
        Enemy blocked = place(new Combat(field(), 5), RAM, 120);
        double held = blocked.x();
        blocked.blockWith(specialist(SHIELD, 0, 0).guards().get(0));
        blocked.march();
        check(!blocked.rushing() && blocked.x() == held, "兵营能截停冲锋");
    }

    private static void wickWard() {
        Combat combat = new Combat(field(), 7);
        Enemy caster = place(combat, WICK, 0);
        Enemy boss = place(combat, REGENT, 0);
        for (int i = 0; i < 4; i++) place(combat, SLIME, 0);
        Enemy far = place(combat, SLIME, 112);
        run(combat, 89);
        caster.silence();
        run(combat, 60);
        check(combat.enemies().stream().noneMatch(Enemy::shielded), "沉默时施盾计时暂停");
        combat.advance();
        check(combat.enemies().stream().filter(Enemy::shielded).count() == 3, "同次最多三盾");
        check(!caster.shielded() && !boss.shielded() && !far.shielded(), "不会给自己、首领或范围外单位加盾");
    }

    private static void interruptedRitual() {
        Game game = field();
        Combat combat = new Combat(game, 3);
        Enemy queen = place(combat, REGENT, 0);
        queen.takeHit(queen.maxHp() * .7, true);
        combat.advance();
        check(queen.charging() && queen.chargeTicks() == 90 && queen.phaseNumber() == 2,
                "同帧越过两道血线只起一次蓄力");
        check(game.drainEffects().stream().anyMatch(f -> f.kind() == RITUAL), "开始蓄力有预警");
        run(combat, 89);
        check(queen.chargeTicks() == 1 && queen.x() == 0, "蓄力最后一帧仍静止且可打断");
        combat.cast(Skill.FREEZE, 0, 0);
        check(!queen.charging() && !queen.empowered(), "霜之息当场中断蓄力");
        run(combat, 36);
        check(!queen.frozen() && !queen.charging(), "控制期间第二次蓄力推迟");
        combat.advance();
        check(queen.charging() && queen.phaseNumber() == 3, "解除冻结后才进入第二次蓄力");
        queen.silence();
        run(combat, 100);
        check(!queen.empowered() && !queen.charging() && !queen.shielded(), "沉默中断后不再重复施放");
        check(game.drainEffects().stream().filter(f -> f.kind() == BREAK).count() == 2, "两次中断分别通知");
    }

    private static void completedRitual() {
        Game game = field();
        Combat combat = new Combat(game, 3);
        Enemy queen = place(combat, REGENT, 0);
        Enemy ally = place(combat, SLIME, 0);
        queen.takeHit(queen.maxHp() * .31, true);
        run(combat, 90);
        check(!ally.shielded() && !ally.empowered(), "蓄力结束前强化尚未生效");
        double x = ally.x();
        combat.advance();
        check(queen.empowered() && queen.shielded() && ally.empowered() && ally.shielded(),
                "蓄力成功给全体施加单次盾和强化");
        equal(ally.x() - x, SLIME.speed() * 1.35 / 30, "蛾皇提供35%移速加成");
        check(game.drainEffects().stream().anyMatch(f -> f.kind() == Fx.Kind.ECLIPSE), "强化成功有事件反馈");
        check(!ally.takeHit(100, true) && ally.takeHit(100, true), "护盾仅吸收一次命中");
        run(combat, 149);
        check(!queen.empowered() && !ally.empowered(), "五秒后加速解除");
        Combat killed = new Combat(field(), 3);
        Enemy regent = place(killed, REGENT, 0);
        Enemy friend = place(killed, SLIME, 0);
        regent.takeHit(regent.maxHp() * .4, true);
        killed.advance();
        regent.takeHit(regent.hp(), true);
        run(killed, 100);
        check(!friend.shielded() && !friend.empowered(), "蓄力中击杀首领可阻止施法");
    }
}
