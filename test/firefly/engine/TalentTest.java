package firefly.engine;

import firefly.data.*;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import static firefly.data.Branch.*;
import static firefly.data.EnemyType.*;
import static firefly.data.TowerType.*;

/**
 * 对照正常战斗路径检查专长。测试场地只改变金币、塔座和敌群编排，
 * 加点、编队、开火、命中与减伤仍由正式引擎处理。
 */
public final class TalentTest {
    private static final Route ROAD = new Route(List.of(new Point(0, 200), new Point(950, 200)));
    private static final Point PAD = new Point(100, 100);
    private static int checks;

    private TalentTest() {}

    private static void check(boolean ok, String text) {
        if (!ok) throw new AssertionError(text);
        checks++;
    }

    private static void equal(double actual, double expected, String text) {
        check(Math.abs(actual - expected) < 1e-7, text + "，实际 " + actual + "，预期 " + expected);
    }

    private static Game field(int coins, Point... pads) {
        Stage stage = new Stage(1, "专长演练场", "", List.of(ROAD), List.of(pads), 1, coins, 1);
        return new Game(stage, Difficulty.NORMAL, 16, new Loadout(1, 15));
    }

    private static void branch(Game game, int slot, Branch path) {
        if (!game.build(slot, path.type()) || !game.upgrade(slot) || !game.specialize(slot, path))
            throw new AssertionError("未建好 " + path.title());
    }

    private static Game field(Branch path, int first, int second) {
        Game game = field(4000, PAD);
        branch(game, 0, path);
        for (int slot = 0; slot < 2; slot++) {
            int wanted = slot == 0 ? first : second;
            for (int i = 0; i < wanted; i++) {
                if (!game.train(0, slot)) throw new AssertionError("专长购买失败");
            }
        }
        return game;
    }

    private static Enemy place(Combat combat, EnemyType type, int walked) {
        combat.spawn(new Spawn(0, 0, type, 20));
        Enemy enemy = combat.enemies().get(combat.enemies().size() - 1);
        for (int i = 0; i < walked; i++) enemy.march();
        return enemy;
    }

    private static void advance(Combat combat, int frames) {
        for (int i = 0; i < frames; i++) combat.advance();
    }

    public static void main(String[] args) {
        checks = 0;
        catalogAndPrices();
        transactions();
        arrows();
        frost();
        mortars();
        lightning();
        reinforcements();
        oakAndHunters();
        encounterLog();
        System.out.println("TalentTest passed: " + checks + " checks, all " + Talent.values().length + " talents");
    }

    private static void catalogAndPrices() {
        Set<Talent> seen = EnumSet.noneOf(Talent.class);
        for (Branch path : Branch.values()) {
            Game game = field(path, 0, 0);
            Tower t = game.tower(0);
            for (int i = 0; i < 2; i++) {
                Talent talent = Talent.of(path, i);
                check(seen.add(talent), "专长须有独立槽位");
                check(!talent.description().isBlank() && !talent.effect(0).isBlank(), "未学习也需有说明");
                int lastCost = 0;
                for (int r = 0; r < talent.maxRank(); r++) {
                    int before = game.coins();
                    int price = talent.cost(r);
                    check(price > lastCost && game.train(0, i), "价格递增且能继续加点");
                    check(game.coins() == before - price && t.rank(i) == r + 1, "准确扣款与升阶");
                    check(!talent.effect(r).equals(talent.effect(r + 1)), "下一级效果应可辨识");
                    lastCost = price;
                }
                int remaining = game.coins();
                check(talent.cost(t.rank(i)) == 0 && !game.train(0, i)
                        && game.coins() == remaining, "满级后不扣款");
            }
            check(t.refund() == (4000 - game.coins()) * 7 / 10, "卖塔包含全部专长花费");
            int expected = game.coins() + t.refund();
            check(game.sell(0) && game.coins() == expected && game.guards().isEmpty(), "出售清理状态");
            branch(game, 0, path);
            check(game.tower(0).rank(0) == 0 && game.tower(0).rank(1) == 0, "重建时不继承旧塔专长");
        }
        check(seen.size() == Branch.values().length * 2 && seen.size() == Talent.values().length,
                "应覆盖每项专长");
    }

    private static void transactions() {
        Game game = field(539, PAD);
        check(!game.train(0, 0) && !game.train(1, 0), "空塔座禁止训练");
        check(game.build(0, CAMP) && !game.train(0, 1), "一级不能训练");
        check(game.upgrade(0) && !game.train(0, 0), "二级不能训练");
        check(game.specialize(0, SHIELD) && game.coins() == 149, "价格边界准备");
        game.drainEffects();
        check(!game.train(0, -1) && !game.train(0, 2) && !game.train(-1, 0), "拒绝无效参数");
        check(!game.train(0, 0) && !game.train(0, 1), "金币不足");
        check(game.coins() == 149 && game.guards().size() == 3 && game.drainEffects().isEmpty(),
                "失败操作不影响余额、人数或事件");
        Game exact = field(540, PAD);
        branch(exact, 0, SHIELD);
        check(exact.train(0, 0) && exact.coins() == 0 && exact.guards().size() == 4, "刚好够钱可增员");
        Game lost = field(1200, new Point(100, 500));
        branch(lost, 0, RANGER);
        lost.startWave();
        for (int i = 0; i < 500 && lost.phase() == Phase.ACTIVE; i++) lost.step();
        check(lost.phase() == Phase.LOST && !lost.train(0, 0), "禁在结算后加点");
    }

    private static void arrows() {
        Combat ranger = new Combat(field(RANGER, 3, 2), 0);
        Enemy shell = place(ranger, SHELL, 0);
        shell.takeHit(shell.maxHp() * .7, true);
        double start = shell.hp();
        advance(ranger, 8);
        equal(start - shell.hp(), 34 * (1 + .6 + .5), "护甲和残血加成相加");
        Combat spread = new Combat(field(THORN, 2, 2), 0);
        for (int i = 0; i < 6; i++) place(spread, SLIME, 0);
        spread.advance();
        check(spread.shots().size() == 5, "满级副箭共瞄准五个不同目标");
        advance(spread, 7);
        for (int i = 0; i < 6; i++) {
            Enemy e = spread.enemies().get(i);
            equal(e.maxHp() - e.hp(), i == 0 ? 34 : i < 5 ? 34 * .7 : 0, "箭矢命中与威力");
        }

        Game game = field(RANGER, 0, 0);
        Combat inFlight = new Combat(game, 0);
        Enemy old = place(inFlight, SHELL, 0);
        inFlight.advance();
        game.train(0, 0);
        advance(inFlight, 7);
        equal(old.maxHp() - old.hp(), 34, "购买猎甲箭不改变在途箭矢");
        advance(inFlight, 12);
        equal(old.maxHp() - old.hp(), 34 * 2.2, "新专长从下一发起生效");
    }

    private static void frost() {
        Game game = field(GLACIER, 3, 2);
        Combat glacier = new Combat(game, 0);
        Enemy e = place(glacier, SLIME, 0);
        for (int i = 0; i < 75 && !e.frozen(); i++) glacier.advance();
        check(e.frozen(), "第四发冻结");
        equal(e.maxHp() - e.hp(), 37 * (1 + 3 * 1.4), "首次不享受本次刚附加的减速");
        game.sell(0);
        advance(glacier, 64);
        check(e.frozen(), "满级长冬冻结共66帧");
        glacier.advance();
        check(!e.frozen(), "冻结按时解除");
        Combat tide = new Combat(field(TIDE, 2, 2), 0);
        place(tide, SLIME, 45);
        Enemy near = place(tide, SLIME, 0);
        advance(tide, 9);
        equal(near.maxHp() - near.hp(), 37 * .8, "潮汐花扩大至110并强化至八成");
        check(near.slowed(), "扩大的溅射范围内仍然能减速");
    }

    private static void mortars() {
        Game game = field(VOLCANO, 2, 2);
        Combat lava = new Combat(game, 0);
        Enemy e = place(lava, SLIME, 0);
        advance(lava, 55);
        equal(e.maxHp() - e.hp(), 94 * 2.4 + 3 * 13, "强化灼烧与复燃追伤");
        game.sell(0);
        advance(lava, 100);
        check(!e.burning(), "已刷新灼烧仍能正常到期");

        Game snapshot = field(VOLCANO, 0, 0);
        Combat barrage = new Combat(snapshot, 0);
        Enemy original = place(barrage, SLIME, 0);
        barrage.advance();
        snapshot.train(0, 0);
        snapshot.sell(0);
        advance(barrage, 105);
        equal(original.maxHp() - original.hp(), 94 + 6 * 7, "在途炮弹的灼烧不受加点及拆塔影响");
        Combat cluster = new Combat(field(CLUSTER, 2, 2), 0);
        Enemy center = place(cluster, SLIME, 75);
        Enemy outer = place(cluster, SLIME, 0);
        advance(cluster, 12);
        equal(center.maxHp() - center.hp(), 94, "蜂巢炮中心仍全伤");
        equal(outer.maxHp() - outer.hp(), 94 * .9, "外圈半径186且九成伤害");
    }

    private static void lightning() {
        Combat storm = new Combat(field(STORM, 2, 2), 0);
        place(storm, SLIME, 76);
        for (int i = 0; i < 7; i++) place(storm, SLIME, 0);
        storm.advance();
        for (int i = 0; i < 8; i++) {
            Enemy e = storm.enemies().get(i);
            equal(e.maxHp() - e.hp(), i < 7 ? 38 : 0, "满级风暴跳跃距离176，最多七个目标");
        }
        Combat shadow = new Combat(field(ECLIPSE, 2, 2), 0);
        Enemy front = place(shadow, HEX, 0);
        Enemy rear = place(shadow, SLIME, 0);
        shadow.advance();
        equal(rear.maxHp() - rear.hp(), 38 * .9, "月引每跳保留九成伤害");
        front.silence();
        for (int i = 0; i < 88; i++) front.march();
        check(front.silenced(), "短沉默不会覆盖更长的静夜");
        front.march();
        check(!front.silenced(), "三秒后恢复施法");
    }

    private static void reinforcements() {
        Game g = field(SHIELD, 2, 1);
        Tower camp = g.tower(0);
        check(g.guards().size() == 5 && camp.guardCount() == 5 && g.coins() == 3060, "两次扩编与橡木守护共550金币");
        check(g.guards().stream().map(s -> new Point(s.x(), s.y())).distinct().count() == 5, "五人阵位不重叠");
        Game live = field(SHIELD, 0, 0);
        live.startWave();
        for (int frame = 0; frame < 120 && live.guards().stream().noneMatch(Guard::fighting); frame++)
            live.step();
        Guard veteran = live.guards().stream().filter(Guard::fighting).findFirst().orElseThrow();
        double hp = veteran.hp();
        check(live.train(0, 0) && live.train(0, 1), "战斗中可连续购买两种专长");
        equal(veteran.hp(), hp, "扩编不重置旧兵生命");
        check(veteran.fighting(), "增员不会解除旧兵拦截");
        Guard recruit = live.guards().get(3);
        check(recruit.x() == PAD.x() && recruit.y() == PAD.y(), "战中新兵从兵营出发");
        live.step();
        check(recruit.y() > PAD.y() && recruit.y() < 180, "战中换防有步行时间");
    }

    private static void oakAndHunters() {
        Game oak = field(SHIELD, 0, 1);
        Guard soldier = oak.guards().get(0);
        Enemy shell = place(new Combat(oak, 0), SHELL, 62);
        for (int i = 0; i < 60; i++) soldier.hold(shell);
        equal(soldier.hp(), 186 - 48 * .9, "橡木守护减免一成物理反击");
        for (int i = 0; i < 59; i++) soldier.regenerate();
        equal(soldier.hp(), 186 - 48 * .9, "两秒前不会提前回复");
        check(soldier.regenerate(), "第60帧触发橡木守护");
        equal(soldier.hp(), 186 - 48 * .9 + 186 * .2, "回复为生命上限的两成");
        for (int i = 0; i < 60; i++) soldier.regenerate();
        equal(soldier.hp(), soldier.maxHp(), "不能超过生命上限");
        for (int i = 0; i < 300 && soldier.alive(); i++) soldier.hold(shell);
        for (int i = 0; i < 60; i++) soldier.regenerate();
        check(!soldier.alive(), "橡木守护无法提前复活阵亡士兵");
        Combat patrol = new Combat(field(HUNTER, 3, 2), 0);
        Enemy bat = place(patrol, BAT, 26);
        double x = bat.x();
        patrol.advance();
        equal(bat.maxHp() - bat.hp(), 2 * 26 * 1.9, "猎空满级两名猎手对空增伤九成");
        equal(bat.x() - x, BAT.speed() * .6 / 30, "绊索箭减速四成，两个猎手不叠乘");
        check(!bat.blocked(), "绊索箭不拦截飞行单位");
    }

    private static void encounterLog() {
        Game game = field(2000, PAD, new Point(100, 300));
        Set<EnemyType> seen = game.encountered();
        branch(game, 0, STORM);
        branch(game, 1, STORM);
        game.startWave();
        check(seen.isEmpty(), "新波预告不能提前解锁图鉴");
        game.step();
        check(seen.contains(SLIME) && game.enemies().isEmpty(), "同帧被击杀的敌人也能解锁");
        game.onSummon(2);
        check(seen.equals(Set.of(SLIME, WISP)), "额外召唤单位也会记入图鉴");
        try {
            seen.clear();
            throw new AssertionError("图鉴集合不应可写");
        } catch (UnsupportedOperationException expected) {
            check(seen == game.encountered(), "重复查询返回同一只读视图");
        }
    }
}
