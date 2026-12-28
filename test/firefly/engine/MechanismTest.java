package firefly.engine;

import firefly.data.*;
import firefly.play.Order;
import firefly.play.Session;

import java.util.ArrayList;
import java.util.List;

import static firefly.data.EnemyType.*;
import static firefly.data.Mechanism.Kind.*;
import static firefly.play.Order.Op.*;

/** 大地图与机关的回归测试。直线演练场控制距离和入场帧，另用两张正式地图检验读档。 */
public final class MechanismTest {
    private static int checks;

    private MechanismTest() {}

    public static void main(String[] args) {
        checks = 0;
        coordinates();
        water();
        waterBoundary();
        disengage();
        lava();
        bolts();
        settlement();
        waveEnd();
        resume(6, 20, 1190, 480);
        resume(7, 13, 1150, 805);
        System.out.println("MechanismTest passed: " + checks + " checks");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
        checks++;
    }

    private static void equal(double a, double b, String message) {
        check(Math.abs(a - b) < 1e-7, message + "，实际 " + a + "，预期 " + b);
    }

    private static void reject(Runnable action) {
        try {
            action.run();
            throw new AssertionError("越界或重复编码应被拒绝");
        } catch (IllegalArgumentException expected) {
            checks++;
        }
    }

    private static Game field(Mechanism.Kind... kinds) {
        Route line = new Route(List.of(new Point(0, 815), new Point(1520, 815)));
        List<Mechanism> devices = new ArrayList<>();
        for (int i = 0; i < kinds.length; i++) {
            devices.add(new Mechanism(kinds[i], new Point(300 + 90 * i, 900)));
        }
        Stage stage = new Stage(1, "试验场", "", List.of(line), List.of(new Point(300, 730)),
                1, 2000, 12, 1600, 1104, devices);
        return new Game(stage, Difficulty.NORMAL, 23);
    }

    private static Enemy place(Combat combat, EnemyType type, int frames) {
        combat.spawn(new Spawn(0, 0, type, 10));
        Enemy enemy = combat.enemies().get(combat.enemies().size() - 1);
        for (int i = 0; i < frames; i++) enemy.march();
        return enemy;
    }

    private static void advance(Combat combat, int frames) {
        for (int i = 0; i < frames; i++) combat.advance();
    }

    private static void coordinates() {
        check(Order.rallyKey(0, 0) == 0 && Order.rallyKey(999, 689) == 689999, "保留旧坐标");
        check(Order.rallyKey(1000, 0) != Order.rallyKey(0, 1), "新坐标不会串行");
        check(Order.rallyKey(0, 690) != Order.rallyKey(1000, 689), "扩展区域不会重叠");
        new Order(0, RALLY, 0, Order.rallyKey(1599, 1103));
        new Order(0, NOVA, 1599, 1103);
        reject(() -> Order.rallyKey(1600, 0));
        reject(() -> Order.rallyKey(0, 1104));
        reject(() -> new Order(0, NOVA, 0, 1104));
        reject(() -> new Order(0, NOVA, 1600, 0));
        reject(() -> new Order(0, RALLY, 0, 690000));
        reject(() -> new Order(0, RALLY, 0, Integer.MAX_VALUE));
        reject(() -> new Order(0, ACTIVATE, -1, 0));
        reject(() -> new Order(0, ACTIVATE, 0, 1));

        // 坐标虽在全局范围内，落到旧图外必须拒绝，哪怕敌人仍在技能半径内。
        Route road = new Route(List.of(new Point(940, 650), new Point(995, 650)));
        Stage small = new Stage(1, "边界", "", List.of(road), List.of(new Point(875, 565)), 1, 200, 12);
        Game game = new Game(small, Difficulty.NORMAL, 4);
        check(game.build(0, TowerType.CAMP) && game.startWave(), "旧图可建营开波");
        game.step();
        check(!game.activate(0) && game.mechanismCooldown(0) == 0, "旧图没有机关");
        check(!new Order(1, NOVA, 1000, 650).execute(game)
                && !new Order(1, NOVA, 940, 690).execute(game), "旧图拒绝越界技能");
        check(!new Order(1, RALLY, 0, Order.rallyKey(1000, 650)).execute(game)
                && !new Order(1, RALLY, 0, Order.rallyKey(940, 690)).execute(game), "旧图拒绝越界集结");
        check(new Order(1, RALLY, 0, 650970).execute(game), "旧图可重演原编码集结");
        check(new Order(1, NOVA, 999, 689).execute(game), "越界尝试未消耗技能");
        Game wide = field();
        check(wide.startWave(), "演练开波");
        while (wide.tick() < 500 && wide.phase() == Phase.ACTIVE) wide.step();
        check(new Order(500, NOVA, 1080, 815).execute(wide) && wide.kills() > 0, "扩展区域可施法");
    }

    private static void water() {
        Game game = field(SLUICE, SLUICE);
        Combat battle = new Combat(game, 1);
        Enemy flying = place(battle, BAT, 80);
        check(!battle.activate(0) && battle.mechanism(0).cooldown() == 0, "仅有飞行单位不可开闸");
        Enemy ram = place(battle, RAM, 122);
        Enemy boss = place(battle, BOSS, 180);
        Enemy late = place(battle, SLIME, 60);
        check(ram.rushing(), "冲锋已开始");
        double position = ram.x();
        double bossX = boss.x();
        check(battle.activate(0) && !battle.activate(0), "开闸立即冷却");
        check(!ram.rushing() && ram.slowed() && !flying.slowed(), "只对地面生效并截停冲锋");
        equal(ram.x(), position - 105, "正常击退");
        equal(boss.x(), bossX - 42, "首领抵抗击退");
        check(!late.slowed() && battle.mechanism(1).cooldown() == 0, "圈外无效且不共享冷却");
        advance(battle, 10);
        equal(ram.x(), position - 105 + RAM.speed() * .45 / 3, "同一轮水流只击退一次");
        check(late.slowed() && late.x() < 100, "水流覆盖后进入的敌人");
        advance(battle, 26);
        check(!boss.slowed() && ram.slowed(), "首领更快恢复");
        advance(battle, 54);
        check(!ram.slowed() && battle.mechanism(0).active() == 0, "三秒结束");
        check(battle.mechanism(0).cooldown() == 510, "冷却从激活时开始");
        Enemy another = place(battle, SLIME, 145);
        check(battle.activate(1) && another.slowed(), "同种机关独立可用");
        advance(battle, 509);
        check(!battle.activate(0), "最后一帧仍在冷却");
        battle.advance();
        place(battle, SLIME, 120);
        check(battle.activate(0), "冷却到零可以再次使用");
    }

    private static void waterBoundary() {
        Route road = new Route(List.of(new Point(100, 500), new Point(240, 500), new Point(240, 80)));
        Stage stage = new Stage(1, "弯道", "", List.of(road), List.of(new Point(100, 140)),
                1, 200, 12, 1000, 690, List.of(new Mechanism(SLUICE, new Point(100, 315)),
                new Mechanism(SLUICE, new Point(320, 430))));
        Combat battle = new Combat(new Game(stage, Difficulty.NORMAL, 0), 0);
        Enemy edge = place(battle, SLIME, 0);
        Enemy beyond = place(battle, SLIME, 1);
        check(battle.activate(0) && edge.slowed() && !beyond.slowed(), "包含边界且不溢出");
        equal(edge.x(), 100, "入口处不会被推到负路程");
        Enemy corner = place(battle, SLIME, 85);
        Point expected = road.at(85 * SLIME.speed() / Game.TICKS_PER_SECOND - 105);
        check(battle.activate(1), "弯道可开闸");
        equal(corner.x(), expected.x(), "击退沿弯道原路返回");
        equal(corner.y(), expected.y(), "击退不切弯");
    }

    private static void disengage() {
        Game game = field(SLUICE);
        check(game.build(0, TowerType.CAMP), "大图下方可部署");
        Combat battle = new Combat(game, 1);
        Enemy target = place(battle, SHELL, 176);
        battle.advance();
        check(target.blocked() && game.guards().stream().anyMatch(Guard::fighting), "近战已拦截");
        check(battle.activate(0) && !target.blocked()
                && game.guards().stream().noneMatch(Guard::fighting), "击退立即解除全部交战关系");
    }

    private static void lava() {
        Game game = field(VOLCANO);
        Combat battle = new Combat(game, 1);
        Enemy shell = place(battle, SHELL, 152);
        Enemy moth = place(battle, MOTH, 90);
        Enemy regent = place(battle, REGENT, 140);
        check(battle.activate(0) && !moth.shielded(), "首段可打破飞行护盾");
        equal(moth.hp(), moth.maxHp(), "护盾只挡首段");
        advance(battle, 14);
        equal(shell.maxHp() - shell.hp(), 32, "第一段无视重甲");
        battle.advance();
        equal(shell.maxHp() - shell.hp(), 64, "半秒第二段");
        advance(battle, 75);
        equal(shell.maxHp() - shell.hp(), 224, "持续站在圈内共七段");
        equal(regent.maxHp() - regent.hp(), 224 * .6, "首领承伤六成");
        equal(moth.maxHp() - moth.hp(), 160, "飞出范围后不再承受最后一段伤害");
        check(game.drainEffects().stream().filter(e -> e.kind() == Fx.Kind.VOLCANO).count() == 7,
                "每段对应一次喷发");
        advance(battle, 15);
        equal(shell.maxHp() - shell.hp(), 224, "持续时间结束不会多算一段");
    }

    private static void bolts() {
        Game game = field(BALLISTA);
        Combat battle = new Combat(game, 1);
        Enemy rear = place(battle, SLIME, 80);
        Enemy moth = place(battle, MOTH, 95);
        Enemy ram = place(battle, RAM, 126);
        Enemy boss = place(battle, BOSS, 206);
        Enemy front = place(battle, BAT, 100);
        check(battle.activate(0) && battle.mechanism(0).active() == 0, "弩炮瞬发");
        equal(rear.hp(), rear.maxHp(), "第五个目标不受伤害");
        equal(boss.maxHp() - boss.hp(), 120, "首领减伤");
        for (Enemy target : List.of(moth, ram, front)) {
            equal(target.maxHp() - target.hp(), 200, "对空对地重击");
        }
        check(!moth.shielded(), "击穿护盾");
        List<Fx> beams = game.drainEffects().stream().filter(e -> e.kind() == Fx.Kind.BALLISTA).toList();
        check(beams.size() == 4 && beams.get(0).toX() == front.x(), "依漏怪先后发射");
    }

    private static void settlement() {
        Game game = field(VOLCANO);
        Combat battle = new Combat(game, 0);
        Enemy weak = place(battle, SLIME, 130);
        weak.takeHit(weak.hp() - 36, true);
        Tower source = new Tower(0, TowerType.SPORE, game.stage().slots().get(0));
        weak.poison(source, 4);
        check(battle.activate(0) && weak.hp() == 4, "首段后毒伤仍有效");
        advance(battle, 15);
        check(source.kills() == 1 && game.kills() == 1 && game.coins() == 2000 + SLIME.reward(),
                "毒伤和喷发同帧时只给先击杀的一方记功");

        Game second = field(BALLISTA);
        Combat bolts = new Combat(second, 0);
        Enemy boss = place(bolts, BOSS, 200);
        boss.takeHit(boss.maxHp() * .30 - 1, true);
        check(bolts.activate(0) && second.summoned() == 2 && second.encountered().contains(WISP),
                "弩炮命中兽王立即触发召唤");
        check(bolts.enemies().size() == 3 && bolts.enemies().stream().allMatch(Enemy::alive),
                "新召唤的影灵不会成为同轮弩炮目标");
    }

    private static void waveEnd() {
        Route line = new Route(List.of(new Point(0, 815), new Point(500, 815)));
        Stage stage = new Stage(1, "终结", "", List.of(line), List.of(new Point(70, 710)), 2, 200, 12,
                1400, 966, List.of(new Mechanism(SLUICE, new Point(400, 900)),
                new Mechanism(VOLCANO, new Point(300, 900)), new Mechanism(BALLISTA, new Point(390, 735))));
        Game game = new Game(stage, Difficulty.NORMAL, 11);
        check(!game.canActivate(0) && !game.activate(0) && game.startWave(), "备战不能启动");
        check(!game.canActivate(0) && !game.canActivate(-1) && !game.canActivate(3), "无有效目标不亮灯");
        check(!game.activate(-1) && !game.activate(3) && !game.activate(0), "空场和错误编号拒绝");
        while (game.remaining() > 1 && game.phase() == Phase.ACTIVE) game.step();
        check(game.canActivate(0) && game.activate(0) && !game.canActivate(0), "亮灯且发动，冷却中熄灭");
        check(game.canActivate(1) && game.activate(1) && game.mechanismActive(1) == 90, "多机关可同帧协作");
        check(game.activate(2) && game.phase() == Phase.READY, "瞬发击杀最后一个敌人立即结算");
        check(!game.activate(2) && game.kills() == 1 && game.coins() == 228 && game.score() == 170,
                "击杀、金币与过波奖励各结算一次");
        check(game.mechanismActive(0) == 0 && game.mechanismActive(1) == 0, "持续效果不跨波");
        game.step();
        check(game.mechanismCooldown(2) == 720 && game.startWave(), "备战期间冷却不走");
        game.step();
        check(game.mechanismCooldown(2) == 719 && game.cooldown(Skill.NOVA) == 0, "冷却跨波而不影响技能");
    }

    private static void resume(int map, int slot, int x, int y) {
        Session live = new Session(Atlas.stage(map), Difficulty.NORMAL, 23);
        check(live.submit(BUILD, slot, TowerType.CAMP.ordinal()), "远端塔座可部署");
        check(live.submit(RALLY, slot, Order.rallyKey(x, y)), "大地图远端集结");
        check(live.submit(START, 0, 0), "开波");
        while (live.game().phase() == Phase.ACTIVE && !live.submit(ACTIVATE, 0, 0)) live.game().step();
        check(live.game().mechanismActive(0) == 90, "实战可开闸或喷发");
        check(!live.submit(ACTIVATE, 0, 0) && live.snapshot().uses(ACTIVATE) == 1, "失败操作不进录像");
        for (int i = 0; i < 21; i++) live.game().step();
        Session resumed = new Session(live.snapshot());
        Game one = live.game();
        Game two = resumed.game();
        check(one.tower(slot).rally().equals(two.tower(slot).rally()), "断点恢复大图集结点");
        check(two.mechanismActive(0) == 69 && one.mechanismCooldown(0) == two.mechanismCooldown(0),
                "断点保留冷却和持续时间");
        for (int i = 0; i < 100; i++) {
            one.step();
            two.step();
        }
        check(live.snapshot().equals(resumed.snapshot()) && one.enemies().size() == two.enemies().size(),
                "断点继续与原局一致");
        for (int i = 0; i < one.enemies().size(); i++) {
            Enemy a = one.enemies().get(i);
            Enemy b = two.enemies().get(i);
            check(a.x() == b.x() && a.y() == b.y() && a.hp() == b.hp(), "逐个还原推移位置与伤害");
        }
    }
}
