package firefly.play;

import firefly.data.Atlas;
import firefly.data.Branch;
import firefly.data.Difficulty;
import firefly.data.EnemyType;
import firefly.data.Relic;
import firefly.data.Stage;
import firefly.data.Talent;
import firefly.data.TowerType;
import firefly.data.Waves;
import firefly.engine.Enemy;
import firefly.engine.Game;
import firefly.engine.Phase;
import firefly.engine.Skill;
import firefly.engine.Tower;
import firefly.store.Archive;
import firefly.store.Logbook;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static firefly.data.Relic.*;
import static firefly.data.TowerType.*;
import static firefly.play.Order.Op.*;

/**
 * 端到端回归测试。让自动玩家只通过正常的操作接口通关，随后在同一局中途
 * 存档再继续，比较两次的全部指令和结算数据，最后从零开始快进整段录像。
 */
public final class PlaythroughTest {
    private static final long SEED = 2026L;

    // 普通和困难共享策略。每关根据地图阵容挑选能覆盖弯道或多条路线的塔座。
    private static final int[][] SLOTS = {
            {7, 1, 0, 10, 4, 3, 9, 8},
            {4, 5, 11, 12, 7, 8, 6, 0},
            {1, 11, 4, 2, 5, 8, 0, 9},
            {9, 5, 4, 8, 2, 7, 3, 6},
            {0, 8, 4, 6, 5, 7, 1, 2},
            {1, 4, 0, 2, 3, 5, 9, 10},
            {1, 2, 0, 3, 5, 4, 6, 12}
    };
    private static final TowerType[][] PLANTS = {
            {MORTAR, BUD, SPARK, CAMP, BUD, MORTAR, BUD, FROST},
            {MORTAR, BUD, BUD, CAMP, BUD, MORTAR, BUD, SPARK},
            {SPARK, BUD, BUD, CAMP, BUD, SPARK, BUD, FROST},
            {MORTAR, BUD, FROST, CAMP, BUD, MORTAR, BUD, MORTAR},
            {BUD, BUD, SPORE, PRISM, MORTAR, FROST, FROST, BUD},
            {BUD, BUD, MORTAR, BUD, MORTAR, FROST, FROST, BUD},
            {BUD, BUD, MORTAR, FROST, MORTAR, FROST, FROST, BUD}
    };
    // 同一位置第一次出现时建造，此后再出现就升级。金币不足则等下波再试。
    private static final int[] PURCHASES = {
            0, 1, 1, 0, 1, 2, 0, 2, 3, 2, 4, 4, 4, 3, 3, 5, 6, 7, 5, 6, 7, 5, 6, 7
    };
    private static final Relic[] PREFERENCE = {
            GEAR, SUN, LENS, WINTER, LUCK, COIN, HEART, HOURGLASS
    };

    private PlaythroughTest() {
    }

    /** 无需窗口和存档目录，返回可在实际回放器中播放的完整操作记录。 */
    public static Recording run(int map, Difficulty difficulty) {
        return play(map, difficulty, false);
    }

    private static Recording play(int map, Difficulty difficulty, boolean interrupt) {
        Session session = new Session(Atlas.stage(map), difficulty, SEED);
        int index = 0;
        int spawned = 0;
        boolean resumed = false;
        while (session.game().phase() == Phase.READY) {
            while (index < PURCHASES.length && purchase(session, PURCHASES[index])) {
                index++;
            }
            if (map >= 6 && index == PURCHASES.length) train(session);
            check(session.submit(START, 0, 0), "开波失败");
            Game active = session.game();
            boolean ritualWave = Waves.plan(active.stage(), active.wave(), difficulty).stream()
                    .anyMatch(spawn -> spawn.type() == EnemyType.REGENT);
            while (session.game().phase() == Phase.ACTIVE) {
                Game game = session.game();
                check(game.tick() < Recording.MAX_TICKS, "战斗未在预期时间内结束");
                game.step();
                game.drainEffects();
                // 第三波起玩家已有遗物。雷光菇没有弹丸，等第一枚实际飞行的弹丸出现再验证。
                if (interrupt && !resumed && game.wave() >= 3 && !game.shots().isEmpty()) {
                    session = saveAndLoad(session);
                    resumed = true;
                }
                useSkills(session, ritualWave);
            }
            spawned += session.game().waveSize();
            if (session.game().phase() == Phase.CHOICE) {
                chooseRelic(session);
            }
        }
        check(!interrupt || resumed, "没有执行断点测试");
        Recording result = session.snapshot();
        check(result.phase() == Phase.WON, "未能通关 " + map + " " + difficulty + "，波次 " + result.wave());
        check(result.kills()==spawned, "未拦截全部敌人 " + map + " " + difficulty + "，漏过 " + (spawned-result.kills()));
        return result;
    }

    private static boolean purchase(Session session, int position) {
        Game game = session.game();
        int slot = SLOTS[game.stage().id() - 1][position];
        TowerType type = PLANTS[game.stage().id() - 1][position];
        if (game.tower(slot) == null) {
            return session.submit(BUILD, slot, type.ordinal());
        }
        if (game.tower(slot).level()==2) {
            // 只使用新玩家已有的路线，测试不借用账号中已经解锁的进阶权限。
            Branch path = switch (type) {
                case BUD -> game.stage().id() < 5 && position == 1 ? Branch.RANGER : Branch.THORN;
                case MORTAR -> Branch.VOLCANO;
                case SPARK -> Branch.STORM;
                case CAMP -> Branch.SHIELD;
                case FROST -> Branch.GLACIER;
                case SPORE -> Branch.MIASMA;
                case PRISM -> Branch.AURORA;
            };
            return session.submit(SPECIALIZE,slot,path.ordinal());
        }
        return session.submit(UPGRADE, slot, 0);
    }

    /** 大地图后半段按建塔顺序补齐专长。买不起较贵的技能时继续尝试其他塔。 */
    private static void train(Session session) {
        for (int slot : SLOTS[session.game().stage().id() - 1]) {
            Tower tower = session.game().tower(slot);
            for (int skill = 0; skill < 2; skill++) {
                int maximum = Talent.of(tower.branch(), skill).maxRank();
                while (tower.rank(skill) < maximum) {
                    if (!session.submit(TRAIN, slot, skill)) break;
                }
            }
        }
    }

    private static void chooseRelic(Session session) {
        for (Relic relic : PREFERENCE) {
            if (session.game().offers().contains(relic)) {
                check(session.submit(CHOOSE, relic.ordinal(), 0), "无法领取已出现的遗物");
                return;
            }
        }
        throw new AssertionError("出现未知遗物");
    }

    /** 蛾皇波留霜之息打断蓄力，其余波次六只以上就冻结。流星雨至少覆盖四只才释放。 */
    private static void useSkills(Session session, boolean ritualWave) {
        Game game = session.game();
        // 每 1/6 秒检查一次机关，只在范围内有目标时触发。
        if (game.tick() % 5 == 0) {
            for (int i = 0; i < game.stage().mechanisms().size(); i++) {
                if (game.canActivate(i)) check(session.submit(ACTIVATE, i, 0), "机关激活失败");
            }
        }
        for (Tower camp : game.towers()) {
            if (camp.type()!=CAMP || camp.commandCooldown()!=0) continue;
            if (game.guards().stream().anyMatch(g -> g.slot()==camp.slot() && g.fighting())) {
                session.submit(COMMAND,camp.slot(),0);
            }
        }
        boolean freeze=ritualWave ? game.enemies().stream().anyMatch(Enemy::charging) : game.enemies().size()>=6;
        if (freeze && game.cooldown(Skill.FREEZE) == 0) {
            check(session.submit(FREEZE, 0, 0), "全场冻结失败");
        }
        if (game.enemies().size() < 4 || game.cooldown(Skill.NOVA) > 0) {
            return;
        }
        Enemy best = null;
        int most = 0;
        for (Enemy center : game.enemies()) {
            if (center.x() < 0) {
                continue;
            }
            int count = 0;
            for (Enemy other : game.enemies()) {
                double d = Math.hypot(other.x() - center.x(), other.y() - center.y());
                if (d <= Skill.NOVA.radius()) {
                    count++;
                }
            }
            if (count > most) {
                most = count;
                best = center;
            }
        }
        if (best != null && most >= 4) {
            check(session.submit(NOVA, (int) best.x(), (int) best.y()), "流星雨释放失败");
        }
    }

    private static Session saveAndLoad(Session source) {
        // 每次都新建独立目录，测试结束后只移除本次生成的档案。
        try {
            Path directory = Files.createTempDirectory("firefly-test-");
            try {
                Recording saved = source.snapshot();
                Logbook book = new Logbook();
                book.checkpoint(saved);
                new Archive(directory).save(book);
                Recording loaded = new Archive(directory).load().current();
                check(saved.equals(loaded), "存档往返时丢失数据");

                Session copy = new Session(loaded);
                check(saved.equals(copy.snapshot()), "断点状态不一致");
                check(copy.game().shots().size() == source.game().shots().size(), "弹丸数量不同");
                check(copy.game().relics().equals(source.game().relics()), "遗物不同");
                return copy;
            } finally {
                Files.deleteIfExists(directory.resolve(Archive.FILE));
                Files.delete(directory);
            }
        } catch (IOException error) {
            throw new AssertionError("临时档案读写失败", error);
        }
    }

    private static void verify(Stage stage, Difficulty difficulty) {
        int expectedKills = 0;
        for (int wave = 1; wave <= stage.waves(); wave++) {
            expectedKills += Waves.plan(stage, wave, difficulty).size();
        }
        Recording full = run(stage.id(), difficulty);
        check(full.stars() == 3 && full.kills() >= expectedKills, "防线出现漏怪");
        if (!stage.mechanisms().isEmpty()) {
            check(full.uses(ACTIVATE) > 0 && full.uses(TRAIN) > 0, "新关卡未使用机关或学习专长");
        }
        Recording resumed = play(stage.id(), difficulty, true);
        check(full.equals(resumed), "读档续玩与连续游玩的指令或结果不同");
        Playback replay = new Playback(resumed);
        Game state = replay.fastForward();
        check(replay.complete() && full.agreesWith(state), "快进未重现结算状态");
        System.out.printf("PASS map=%d mode=%s lives=%d stars=%d kills=%d ticks=%d score=%d%n",
                full.map(), full.difficulty(), full.lives(), full.stars(), full.kills(),
                full.tick(), full.score());
    }

    private static void check(boolean condition, String reason) {
        if (!condition) {
            throw new AssertionError(reason);
        }
    }

    public static void main(String[] args) {
        for (int map = 1; map <= Atlas.size(); map++) {
            for (Difficulty difficulty : Difficulty.values()) {
                verify(Atlas.stage(map), difficulty);
            }
        }
    }
}
