package firefly.play;

import firefly.data.Atlas;
import firefly.data.Branch;
import firefly.data.Loadout;
import firefly.data.Point;
import firefly.data.Difficulty;
import firefly.data.TowerType;
import firefly.engine.Enemy;
import firefly.engine.Game;
import firefly.engine.Guard;
import firefly.engine.Phase;
import firefly.engine.Shot;
import firefly.engine.Skill;
import firefly.engine.Target;
import firefly.engine.Tower;

import java.util.BitSet;
import java.util.EnumSet;
import java.util.Random;

import static firefly.play.Order.Op.*;

/**
 * 可重复的回放压力测试。每张地图、每种难度各模拟 20 局。
 * 模拟玩家与战斗逻辑使用独立的随机序列，失败时可根据地图、难度和种子复现。
 */
public final class ReplayProbe {
    private final EnumSet<Phase> phases = EnumSet.noneOf(Phase.class);
    private final EnumSet<Order.Op> actions = EnumSet.noneOf(Order.Op.class);
    private final BitSet activated = new BitSet();
    private int activations;
    private int largeRallies;
    private int largeNovas;
    private int campaigns;
    private int snapshots;
    private int orders;
    private int ticks;

    public static void main(String[] args) {
        ReplayProbe probe = new ReplayProbe();
        for (int map = 1; map <= Atlas.size(); map++) {
            for (Difficulty difficulty : Difficulty.values()) {
                probe.activated.clear();
                int rallies = probe.largeRallies;
                int novas = probe.largeNovas;
                for (int seed = 0; seed < 20; seed++) {
                    probe.play(map, difficulty, seed);
                }
                String scene = Atlas.stage(map).name() + " " + difficulty;
                check(probe.activated.cardinality() == Atlas.stage(map).mechanisms().size(),
                        scene + " 未逐一启用地图机关");
                if (Atlas.stage(map).width() > 1000 || Atlas.stage(map).height() > 690) {
                    check(probe.largeRallies > rallies && probe.largeNovas > novas,
                            scene + " 未覆盖扩展区域的集结或流星雨");
                }
            }
        }
        check(probe.phases.equals(EnumSet.allOf(Phase.class)), "未覆盖全部游戏状态");
        check(probe.actions.equals(EnumSet.allOf(Order.Op.class)), "未覆盖全部操作");
        System.out.printf("ReplayProbe passed: %d games, %d snapshots, %d orders, %d ticks, "
                        + "%d activations, %d extended rallies, %d extended novas%n",
                probe.campaigns, probe.snapshots, probe.orders, probe.ticks,
                probe.activations, probe.largeRallies, probe.largeNovas);
    }

    private void play(int map, Difficulty difficulty, int seed) {
        // 0 至 15 恰好覆盖四条永久路线的全部权限组合。
        Session session = new Session(Atlas.stage(map), difficulty, seed, seed % 16);
        Game game = session.game();
        Random player = new Random(100L + seed);
        try {
            compare(session);
            while (game.phase() == Phase.READY) {
                // 连续提交同帧操作，包括余额不足、满级等可能被拒绝的尝试。
                for (int i = 0; i < 8; i++) {
                    manageTower(player, session);
                }
                check(session.submit(START, 0, 0), "无法开波");
                while (game.phase() == Phase.ACTIVE) {
                    check(game.tick() < 20000, "超过模拟帧数上限");
                    game.step();
                    actDuringWave(player, session);
                    if (game.tick() % (15 * Game.TICKS_PER_SECOND) == 0) {
                        compare(session);
                    }
                }
                if (game.phase() == Phase.CHOICE) {
                    compare(session);
                    int index = player.nextInt(game.offers().size());
                    int relic = game.offers().get(index).ordinal();
                    check(session.submit(CHOOSE, relic, 0), "无法选择遗物");
                }
            }
            compare(session);
            Recording result = session.snapshot();
            check(result.finished(), "游戏尚未结束");
            for (Order order : result.orders()) {
                actions.add(order.op());
            }
            orders += result.orders().size();
            ticks += game.tick();
            campaigns++;
        } catch (AssertionError | RuntimeException ex) {
            throw new AssertionError("地图 " + map + "，难度 " + difficulty + "，种子 " + seed
                    + "，逻辑帧 " + game.tick() + "，" + ex.getMessage(), ex);
        }
    }

    private static void manageTower(Random player, Session session) {
        Game game = session.game();
        int slot = player.nextInt(game.stage().slots().size());
        if (game.tower(slot) == null) {
            var roster = Loadout.towers(game.stage().id());
            session.submit(BUILD, slot, roster.get(player.nextInt(roster.size())).ordinal());
        } else if (player.nextInt(15) == 0) {
            session.submit(SELL, slot, 0);
        } else if (player.nextBoolean()) {
            session.submit(TARGET, slot, player.nextInt(Target.values().length));
        } else if (game.tower(slot).level()==2) {
            for (Branch path : Branch.values()) {
                if (path.type()!=game.tower(slot).type() || !game.loadout().allows(path)) continue;
                if (player.nextBoolean() && session.submit(SPECIALIZE,slot,path.ordinal())) break;
            }
        } else if (game.tower(slot).level()==3) {
            session.submit(TRAIN,slot,player.nextInt(2));
        } else {
            session.submit(UPGRADE, slot, 0);
        }
    }

    private void actDuringWave(Random player, Session session) {
        Game game = session.game();
        int width = game.stage().width(), height = game.stage().height();
        int count = game.stage().mechanisms().size();
        if (count > 0 && game.phase() == Phase.ACTIVE && player.nextInt(25) == 0) {
            int index = player.nextInt(count);
            boolean ready = game.canActivate(index);
            boolean accepted = session.submit(ACTIVATE, index, 0);
            check(ready == accepted, "机关可用提示与发动结果不一致");
            if (accepted) {
                activations++;
                // 每张地图、每个难度、每个机关至少比较一次发动当帧，避免错过三秒的持续效果。
                if (!activated.get(index)) {
                    activated.set(index);
                    compare(session);
                }
            }
        }
        if (player.nextInt(35) == 0) {
            manageTower(player, session);
        }
        if (game.phase() == Phase.ACTIVE && player.nextInt(75) == 0) {
            for (Tower tower : game.towers()) {
                if (tower.type()!=TowerType.CAMP) continue;
                session.submit(COMMAND,tower.slot(),0);
                // 在随机可达的路段附近尝试修改集结点。
                Point center = game.stage().slots().get(tower.slot());
                int x = Math.min(width - 1,Math.max(0,(int)center.x()+player.nextInt(301)-150));
                int y = Math.min(height - 1,Math.max(0,(int)center.y()+player.nextInt(301)-150));
                if (session.submit(RALLY,tower.slot(),Order.rallyKey(x,y)) && (x >= 1000 || y >= 690)) {
                    largeRallies++;
                }
            }
        }
        if (!game.enemies().isEmpty() && player.nextInt(12) == 0) {
            Enemy enemy = game.enemies().get(player.nextInt(game.enemies().size()));
            // 入口在地图左边缘之外，落点需限制在可点击区域内。
            int x = Math.min(width - 1, Math.max(0, (int) enemy.x()));
            int y = Math.min(height - 1, Math.max(0, (int) enemy.y()));
            if (session.submit(NOVA, x, y) && (x >= 1000 || y >= 690)) largeNovas++;
        }
        if (game.enemies().size() >= 3 && player.nextInt(9) == 0) {
            session.submit(FREEZE, 0, 0);
        }
    }

    /** 每次都从零开始复演。除了存档摘要，还逐项比较场上对象及其顺序。 */
    private void compare(Session session) {
        Game live = session.game();
        Recording record = session.snapshot();
        Game restored = new Playback(record).fastForward();
        check(record.agreesWith(restored), "存档摘要不一致");
        check(live.offers().equals(restored.offers()), "遗物选项不一致");
        check(live.relics().equals(restored.relics()), "持有遗物不一致");
        check(live.remaining() == restored.remaining(), "波次剩余敌人数不一致");
        int remaining=0;
        for(int lane=0;lane<live.stage().routes().size();lane++) {
            remaining+=live.remainingOn(lane);
            check(live.remainingOn(lane)==restored.remainingOn(lane),"分路数量与回放不一致");
        }
        check(remaining==live.remaining(),"分路合计与波次剩余不一致");
        check(live.encountered().equals(restored.encountered()), "已遭遇敌人不一致");
        check(live.maxLives() == restored.maxLives(), "生命上限不一致");
        for (Skill skill : Skill.values()) {
            check(live.cooldown(skill) == restored.cooldown(skill), skill + " 冷却时间不一致");
        }
        for (int i = 0; i < live.stage().mechanisms().size(); i++) {
            check(live.canActivate(i) == restored.canActivate(i)
                    && live.mechanismCooldown(i) == restored.mechanismCooldown(i)
                    && live.mechanismActive(i) == restored.mechanismActive(i),
                    "机关就绪、冷却或持续帧数不一致，索引 " + i);
        }
        compareTowers(live, restored);
        compareGuards(live, restored);
        compareEnemies(live, restored);
        compareShots(live, restored);
        phases.add(live.phase());
        snapshots++;
    }

    private static void compareTowers(Game live, Game restored) {
        check(live.towers().size() == restored.towers().size(), "塔数不一致");
        for (int i = 0; i < live.towers().size(); i++) {
            Tower a = live.towers().get(i);
            Tower b = restored.towers().get(i);
            check(a.slot() == b.slot() && a.type() == b.type() && a.level() == b.level()
                    && a.refund() == b.refund(), "防御塔配置不一致，索引 " + i);
            check(a.flip() == b.flip() && a.target() == b.target() && a.kills() == b.kills()
                    && a.cooldown() == b.cooldown(), "防御塔战斗状态不一致，索引 " + i);
            check(a.rank(0)==b.rank(0) && a.rank(1)==b.rank(1),"专长等级不一致");
            check(a.branch()==b.branch() && a.cursed()==b.cursed()
                    && a.commandTime()==b.commandTime() && a.commandCooldown()==b.commandCooldown()
                    && java.util.Objects.equals(a.rally(),b.rally()), "进阶或集结信息不一致");
        }
    }

    private static void compareGuards(Game live, Game restored) {
        check(live.guards().size()==restored.guards().size(),"守卫人数不一致");
        for (int i=0;i<live.guards().size();i++) {
            Guard a=live.guards().get(i);
            Guard b=restored.guards().get(i);
            check(a.slot()==b.slot() && a.x()==b.x() && a.y()==b.y()
                    && a.fighting()==b.fighting() && a.respawn()==b.respawn()
                    && a.hp()==b.hp() && a.maxHp()==b.maxHp(),"守卫状态不一致");
        }
    }

    private static void compareEnemies(Game live, Game restored) {
        check(live.enemies().size() == restored.enemies().size(), "敌人数不一致");
        for (int i = 0; i < live.enemies().size(); i++) {
            Enemy a = live.enemies().get(i);
            Enemy b = restored.enemies().get(i);
            // 相同的输入应产生完全相同的浮点结果，这里有意不使用误差容限。
            check(a.x() == b.x() && a.y() == b.y() && a.type() == b.type()
                    && a.lane() == b.lane() && a.flip() == b.flip(), "敌人位置或类型不一致，索引 " + i);
            check(a.hp() == b.hp() && a.maxHp() == b.maxHp() && a.shielded() == b.shielded()
                    && a.slowed() == b.slowed() && a.frozen() == b.frozen(), "敌人状态不一致，索引 " + i);
            check(a.poisonStacks()==b.poisonStacks() && a.chargeTicks()==b.chargeTicks()
                    && a.phaseNumber()==b.phaseNumber() && a.empowered()==b.empowered()
                    && a.rushing()==b.rushing(), "中毒、冲锋或首领阶段不一致");
            check(a.blocked()==b.blocked() && a.inspired()==b.inspired()
                    && a.burning()==b.burning() && a.silenced()==b.silenced(),"怪物光环或状态不一致");
        }
    }

    private static void compareShots(Game live, Game restored) {
        check(live.shots().size() == restored.shots().size(), "飞行弹药数量不一致");
        for (int i = 0; i < live.shots().size(); i++) {
            Shot a = live.shots().get(i);
            Shot b = restored.shots().get(i);
            check(a.x() == b.x() && a.y() == b.y() && a.type() == b.type(), "弹药不一致，索引 " + i);
        }
    }

    private static void check(boolean condition, String detail) {
        if (!condition) {
            throw new AssertionError(detail);
        }
    }
}
