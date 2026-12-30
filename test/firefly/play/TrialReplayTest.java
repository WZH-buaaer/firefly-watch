package firefly.play;

import firefly.data.Difficulty;
import firefly.data.EnemyType;
import firefly.data.SpiritType;
import firefly.data.TowerType;
import firefly.data.Trial;
import firefly.engine.Game;
import firefly.engine.Phase;
import firefly.store.Archive;
import firefly.store.Badge;
import firefly.store.Logbook;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.GZIPInputStream;

import static firefly.play.Order.Op.*;

/** 星标分别保存，重试能补齐目标，但不能用临时开放的进阶解锁常规勋章。 */
public final class TrialReplayTest {
    // 用 2.4.0 发行版生成。困难小径由霜羽鸮协防，裂谷断点中赤焰狐正飞往右下角。
    private static final String V6_GZIP =
            "H4sIAAAAAAAA/7VSvU7DMBC+kMQhtIIFiQnByMDCCBKDm6SNaZoUp02hEj8rEuoTMPIQSDwBQmyInbViAcTAK/" +
            "AOSFzt1nViGLH02c5n333fndNMjncAgFgWzjOcIBxwm4znPXBjmoY5kAZnrRg/U7EAeIgFIGnGOzQBJ6Y8BDV2" +
            "L3Gy4Z+HJWxo0vYjTjXEJhAa9FgRTW/Vcbmf7i8QrrhO8i7jrFfKWetkRXSmDs4RY3Hg5j3K9burQFhaZO2oxJ" +
            "Xj3Tc0NZZ91Xx6X3JdKcAeZOnEytRkG0T7Rf82KiatP0xaL4grabLRZ0kIs9cpUfNwo5RPIE0eRUO9lG9w0qyg" +
            "uDvA2CfEO3j9bovTMJpnQ7KazR6ZjbFfgQRxluVaKHLVUGddie5LUefZtEZapgA50s15iqwqkFulcCoVFn1TwV" +
            "8zFfxrrQRPcUt5NwoYTdhQKw151XZRqqQqXvyx8lJIL7VD00t9q6Ix0XYEX01YH6mE2zLh8i+tWn4wRKy9jjDv" +
            "DFgw+QPh4+bO/gHJ3PiNGwQAAA==";

    private TrialReplayTest() {}

    private static void check(boolean ok, String detail) {
        if (!ok) throw new AssertionError(detail);
    }

    private static void migrate(Path dir) throws IOException {
        byte[] data;
        try (var in = new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(V6_GZIP)))) {
            data = in.readAllBytes();
        }
        Path main = dir.resolve("watch-v6.dat"), spare = dir.resolve("watch-v6.bak");
        Files.write(main, new byte[]{17});
        Files.write(spare, data);
        Archive disk = new Archive(dir);
        Logbook book = disk.load();
        check(disk.warning().contains("2.4") && book.totalStars() == 0 && book.lantern() == 0, "2.4 备份导入");
        Files.write(main, data);
        check(new Archive(dir).load().last().equals(book.last()), "2.4 主档导入");
        check(book.rounds() == 1 && book.victories() == 1 && book.unlockMask() == 11
                && book.best(1, Difficulty.HARD).score() == 14700 && book.known(EnemyType.WICK)
                && book.soundVolume() == 58 && book.musicVolume() == 77, "常规记录、图鉴或设置丢失");
        Game current = new Session(book.current()).game();
        check(!current.stage().trial() && current.tick() == 32 && current.spirit().moving()
                && current.spirit().type() == SpiritType.EMBER && current.spirit().targetX() == 1490
                && current.spirit().targetY() == 970 && current.spirit().cooldown() > 0, "旧版飞行断点");
        Recording last = book.last();
        Game end = new Playback(last).fastForward();
        check(!last.trial() && last.agreesWith(end) && last.uses(INVOKE) == 4 && end.tick() == 3926
                && end.spirit().type() == SpiritType.FROST && last.stars() == 3
                && TrialGoal.stamps(last) == 0, "旧版通关录像");
        disk.save(book);
        disk.save(book);
        Logbook loaded = new Archive(dir).load();
        check(loaded.current().equals(book.current()) && loaded.last().equals(last), "常规战局写回");
        check(Arrays.equals(Files.readAllBytes(main), data) && Arrays.equals(Files.readAllBytes(spare), data),
                "不能回写旧版档案");
    }

    private static Session start(int map) {
        Trial trial = Trial.of(map);
        return new Session(trial.stage(), Difficulty.NORMAL, trial.seed());
    }

    private static void counters() {
        Session budget = start(4);
        check(budget.submit(BUILD, 0, TowerType.BUD.ordinal()) && budget.trialGoal().value() == budget.game().coins(),
                "余款应随交易变化");
        check(budget.undo() && budget.trialGoal().value() == Trial.of(4).stage().coins(), "撤销恢复余款");
        Session limited = start(1);
        for (int i = 0; i < 4; i++) {
            check(limited.submit(BUILD, 0, TowerType.BUD.ordinal()) && !limited.submit(BUILD, 0, TowerType.BUD.ordinal())
                    && limited.submit(SELL, 0, 0), "同一塔位反复交易");
        }
        check(limited.trialGoal().value() == 4 && limited.trialGoal().met(), "出售不返还次数，失败不扣次数");
        check(limited.submit(BUILD, 0, TowerType.BUD.ordinal()) && !limited.trialGoal().met(), "第五次建造");
        Session resumed = new Session(limited.snapshot());
        check(resumed.trialGoal().equals(limited.trialGoal()) && resumed.undo()
                && resumed.trialGoal().met() && resumed.trialGoal().value() == 4, "恢复后撤销试炼指令");

        Session silent = start(5);
        check(silent.submit(START, 0, 0), "试炼开波");
        for (int i = 0; i < 35; i++) silent.game().step();
        check(silent.submit(FREEZE, 0, 0) && !silent.trialGoal().met(), "霜之息计入法术使用");
        Playback playback = new Playback(silent.snapshot());
        check(playback.trialGoal().met(), "回放刚开始时不得预先计入未来操作");
        playback.fastForward();
        check(playback.trialGoal().equals(silent.trialGoal()), "回放应同步更新当前目标");
    }

    /** 用边界样本独立核对目标判定，不依赖某一套通关策略。 */
    private static Recording sample(int map, int count, int lost, int score) {
        Trial t = Trial.of(map);
        Order.Op action = List.of(BUILD, INVOKE, COMMAND, SELL, NOVA, ACTIVATE, TRAIN).get(map - 1);
        List<Order> orders = map == 4 ? List.of() : Collections.nCopies(count, new Order(0, action, 0, 0));
        return new Recording(map, Difficulty.NORMAL, t.seed(), 1, Phase.WON, t.stage().waves(),
                t.stage().lives() - lost, map == 4 ? count : 10, 10, score, orders, 15, true);
    }

    private static void goals() {
        int[] limit = {4, 2, 3, 300, 0, 5, 4};
        Logbook book = new Logbook();
        check(book.lantern(0) && !book.lantern(-1) && !book.lantern(4), "默认灯屋与无效外观");
        for (int map = 1; map <= limit.length; map++) {
            int need = limit[map - 1];
            Recording partial = sample(map, need, 1, 320);
            Recording perfect = sample(map, need + (map == 1 || map == 5 ? 1 : -1), 0, 220);
            check(TrialGoal.stamps(partial) == 5 && TrialGoal.stamps(perfect) == 3
                    && partial.stars() == 2 && perfect.stars() == 2, "独立星标 " + map);
            check(book.finish(partial).isEmpty() && book.stamps(map) == 5, "首次完成特殊目标");
            book.finish(perfect);
            book.finish(duplicateWin(map, need));
            check(book.stamps(map) == 7 && book.totalStars() == map * 3 && book.trialScore(map) == 320,
                    "星标合并、去重并保留高分 " + map);
            check(book.best(map, Difficulty.NORMAL).score() == 0, "不能覆盖常规分数");
            for (int id = 1; id <= 3; id++) {
                boolean unlocked = book.totalStars() >= id * 7;
                int old = book.lantern();
                check(book.lantern(id) == unlocked && book.lantern() == (unlocked ? id : old), "外观门槛 " + id);
            }
        }
        check(book.totalStars() == 21 && book.lantern() == 3 && book.badges().isEmpty()
                && book.unlockMask() == 0 && book.rounds() == 0 && book.kills() == 0 && book.victories() == 0,
                "试炼污染常规记录");
    }

    private static Recording duplicateWin(int map, int need) {
        Recording win = sample(map, need, 0, 150);
        check(win.stars() == 3, "单局三目标");
        for (Badge badge : Badge.values()) check(!badge.earned(win), "试炼颁发常规勋章");
        return win;
    }

    private static void roundTrip(Path dir) throws IOException {
        Archive disk = new Archive(dir);
        Logbook book = disk.load();
        Recording campaign = book.last();
        for (Trial trial : Trial.values()) {
            Session s = start(trial.map());
            check(s.submit(SPIRIT, SpiritType.FROST.ordinal(), 0) && s.submit(START, 0, 0), "试炼部署");
            for (int i = 0; i < 60; i++) s.game().step();
            Recording current = s.snapshot();
            book.checkpoint(current);
            disk.save(book);
            book = disk.load();
            check(current.trial() && current.equals(book.current()) && current.stage().equals(trial.stage())
                    && campaign.equals(book.last()), "试炼与常规录像并存 " + trial);
            Session copy = new Session(book.current());
            check(copy.snapshot().equals(current) && copy.trialGoal().progress().equals(TrialGoal.progress(current)),
                    "读档后恢复目标 " + trial);
        }

        // 真实失败录像与试炼断点同时存盘，暂时不部署任何塔。
        Session loss = start(1);
        check(loss.submit(START, 0, 0), "空阵开波");
        while (loss.game().phase() == Phase.ACTIVE) loss.game().step();
        Recording last = loss.snapshot();
        check(last.phase() == Phase.LOST && last.stars() == 0 && TrialGoal.stamps(last) == 0, "失败不计星");
        for (int map = 1; map <= 3; map++) book.finish(sample(map, 1, 0, 300));
        check(book.totalStars() == 7 && book.lantern(1), "恰好七星");
        book.finish(last);
        check(book.current() == null && book.rounds() == 1 && book.best(1, Difficulty.HARD).score() == 14700
                && book.unlockMask() == 11 && book.stamps(1) == 7, "常规战绩和以往星标保持不变");
        book.checkpoint(start(5).snapshot());
        disk.save(book);
        disk.save(book);
        // 校验码可读但外观越权时，也应回退到上一个有效版本。
        Path path = dir.resolve(Archive.FILE);
        byte[] data = Files.readAllBytes(path);
        int body = data.length - Long.BYTES;
        data[body - 1] = 3;
        CRC32 crc = new CRC32();
        crc.update(data, 0, body);
        ByteBuffer.wrap(data).putLong(body, crc.getValue());
        Files.write(path, data);
        Logbook reloaded = disk.load();
        check(disk.warning().contains("备份") && reloaded.lantern() == 1 && reloaded.totalStars() == 7
                && reloaded.trialScore(3) == 300 && reloaded.current().equals(book.current())
                && reloaded.last().equals(last) && last.agreesWith(new Playback(reloaded.last()).fastForward()),
                "备份中的试炼成绩、外观和录像");
    }

    public static void main(String[] args) throws IOException {
        Path dir = Files.createTempDirectory("firefly-trial-");
        try {
            migrate(dir);
            counters();
            goals();
            roundTrip(dir);
        } finally {
            for (String name : List.of(Archive.FILE, Archive.BACKUP, "watch-v6.dat", "watch-v6.bak")) {
                Files.deleteIfExists(dir.resolve(name));
            }
            Files.delete(dir);
        }
        System.out.println("TrialReplayTest passed: V6 migration, objectives, undo, lanterns, resume, replay, backup");
    }
}
