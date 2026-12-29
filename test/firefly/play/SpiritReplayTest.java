package firefly.play;

import firefly.data.Atlas;
import firefly.data.Difficulty;
import firefly.data.EnemyType;
import firefly.data.SpiritType;
import firefly.data.Stage;
import firefly.data.TowerType;
import firefly.engine.Game;
import firefly.engine.Phase;
import firefly.store.Archive;
import firefly.store.Logbook;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static firefly.play.Order.Op.*;

/** 用独立档案验证守护灵指令和上一版本真实的机关录像。 */
public final class SpiritReplayTest {
    // 来自 2.3.0 发行版和自动玩家。水道第一波的水闸刚刚开启，上局为裂谷困难三星。
    private static final String V5_SAVE_GZIP =
            "H4sIAAAAAAAA/72Wz0sUYRjHn9n5saZrmloYWWYpmWlhGER0eXd33JmanbWZUVOhc0Ei0aVDHeoQdAjqlofo" +
            "UFAQRHQNPFT0HwgeozqEHQIPdbRn5t19duZ938VOLbwzux/eZ97P931mZ3faW5gEABM0PNaHtopnA8xpNwgj" +
            "MB3ml0OwioFbcfCjn5wA8jhyYPm1oMo8MBwWlOF/vbQLt/Cox74WKSSv/E88dOB4DxYrRe6cXc9VwNOR1CWM" +
            "5GgWZ10v9u5tooB53kKChu794CiMWBClil9CW3JxFtmkFC+e3ob8Jj9ProA+X/O5Qjz0a8kW8wzLWQ2NliCU" +
            "I5SfnakErGy3gqliURj7Nx3Y9qKdYo/B8GtzDN/FdA3rH8mxUPdphmpE28MZu+Qyz11sGGkJJ3PgOEaCj74p" +
            "+xj7ycfhPsZblY91BqySU6uFKRtkWZv6nYxcXNr6RMs8QJEnuIOnZZn8Z9XSuzZUW9Hel24CEKR90PlcRFnJ" +
            "JDWfKki2r5DkONa+QPJQluz4oJLsnErtT54Y2Zi8K4hS1mZznqDS+ZpUJrDwHZJ1WWX3hkqluygkNnli5Km1" +
            "9RaTdS6KnNwNvpMxEjS7P5JmBZK7Z893lVJPlyzf+ya1YzlitKrFV02jAs1KBTFU0FLBZrmYo8+iHGM8R9+2" +
            "KsfeeTnHvtuN2txVHCeQ/Bb21OAJJW614AUeHbkZBcz1ge76GAnu/R0q0/5nsmn/VsNU+4pjCuDAjUxtvQsD" +
            "PanOADHRRUTajignF+pNJOQauCInGLhLfTrHHyMHz6rSH/pDPTmP4yTA4JKkISJtRwRNJMgOfpNlD6+r1IaW" +
            "Sa0Nr/YF4Ogd1fNt+FKqCRaxjMu/IS2LdHmW3pwl5Bp+LudC1mhCxJsw8kqV9Bj9tOgjmHYJYJSpko6uS3Ii" +
            "0rLIlGe1QPVCIdXxVUpwnT/ox0JVgvEu6tUWjlF8GK+pvjATv+RdOtWjyjqpyfUaDMcPzwJqem7VBr3I8A9f" +
            "6Nge/sGr1iIHrNBhVeaDUayFIRjlYLYKumNfBmPeDWdAD1g1flu6CFZgV2w/ibo4cf/mX25yWlVoCgAA";

    private SpiritReplayTest() {}

    private static void check(boolean ok, String detail) {
        if (!ok) throw new AssertionError(detail);
    }

    private static void reject(Order.Op op, int p, int q) {
        try {
            new Order(0, op, p, q);
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("错误指令未被拒绝 " + op + " " + p + " " + q);
    }

    private static void selection() {
        check(ACTIVATE.ordinal() == 12 && SPIRIT.ordinal() == 13, "旧命令顺序应保持不变");
        reject(SPIRIT, -2, 0);
        reject(SPIRIT, SpiritType.values().length, 0);
        reject(SPIRIT, -1, 1);
        reject(MOVE_SPIRIT, -1, 1);
        reject(MOVE_SPIRIT, Stage.MAX_WIDTH, 0);
        reject(MOVE_SPIRIT, 0, Stage.MAX_HEIGHT);
        reject(INVOKE, 1, 0);
        reject(INVOKE, 0, 1);
        Session s = new Session(Atlas.stage(1), Difficulty.NORMAL, 41);
        Recording empty = s.snapshot();
        check(!s.submit(MOVE_SPIRIT, 220, 100) && !s.submit(INVOKE, 0, 0), "无守护灵时不应执行操作");
        check(s.submit(SPIRIT, SpiritType.FROST.ordinal(), 0), "出战失败");
        check(!s.submit(MOVE_SPIRIT, 1000, 440), "按实际关卡边界校验坐标");
        check(s.submit(MOVE_SPIRIT, 230, 438) && s.submit(BUILD, 0, TowerType.BUD.ordinal()), "同帧布阵");
        Recording layout = s.snapshot();
        check(s.submit(SPIRIT, SpiritType.EMBER.ordinal(), 0) && s.submit(SPIRIT, -1, 0), "切换与撤回");
        check(new Session(s.snapshot()).game().spirit() == null, "读档后仍应撤回");
        check(s.undo() && s.game().spirit().type() == SpiritType.EMBER, "撤销撤回");
        check(s.undo() && s.snapshot().equals(layout) && s.game().spirit().x() == 230, "撤销更换恢复位置");
        check(s.undo() && s.undo() && s.undo() && s.snapshot().equals(empty), "按顺序撤销建塔、移动、出战");
    }

    private static void migrate(Path dir) throws IOException {
        Path main = dir.resolve("watch-v5.dat"), spare = dir.resolve("watch-v5.bak");
        byte[] data;
        try (var gzip = new GZIPInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(V5_SAVE_GZIP)))) {
            data = gzip.readAllBytes();
        }
        Files.write(main, new byte[]{42});
        Files.write(spare, data);
        Archive disk = new Archive(dir);
        Logbook book = disk.load();
        check(disk.warning().contains("2.3") && book.rounds() == 1 && book.victories() == 1, "2.3 备份导入");
        Files.write(main, data);
        check(new Archive(dir).load().current().equals(book.current()), "2.3 主档导入");
        check(book.best(7, Difficulty.HARD).score() == 84600 && book.best(7, Difficulty.HARD).stars() == 3
                && book.known(EnemyType.REGENT) && book.soundVolume() == 36 && book.musicVolume() == 71
                && !book.tips() && book.tutorialDone(), "战绩、图鉴或设置未继承");
        Game g = new Session(book.current()).game();
        check(g.spirit() == null && g.tick() == 187 && g.stage().id() == 6 && g.mechanismCooldown(0) == 580
                && g.mechanismActive(0) == 70 && g.tower(19).rally().y() > 690, "旧版机关或跨界集结断点出错");
        Recording previous = book.last();
        Game end = new Playback(previous).fastForward();
        check(previous.agreesWith(end) && end.spirit() == null && previous.uses(ACTIVATE) == 20
                && previous.uses(TRAIN) == 20 && end.tick() == 12655, "旧版裂谷录像复演出错");
        disk.save(book);
        disk.save(book);
        check(Arrays.equals(Files.readAllBytes(main), data) && Arrays.equals(Files.readAllBytes(spare), data),
                "不应写入旧版文件");
    }

    private static Session roundTrip(Path dir, Session original) throws IOException {
        Archive disk = new Archive(dir);
        Logbook book = disk.load();
        Recording snapshot = original.snapshot();
        book.checkpoint(snapshot);
        disk.save(book);
        Logbook loaded = new Archive(dir).load();
        check(snapshot.equals(loaded.current()) && book.last().equals(loaded.last()), "指令、旧录像应完整保留");
        Session copy = new Session(loaded.current());
        ReplayProbe.compareSpirit(original.game(), copy.game());
        return copy;
    }

    private static void flying(Path dir, SpiritType type) throws IOException {
        Session s = new Session(Atlas.stage(7), Difficulty.HARD, 948);
        check(s.submit(SPIRIT, type.ordinal(), 0) && s.submit(MOVE_SPIRIT, 96, 202), "首波驻守");
        check(s.submit(BUILD, 21, TowerType.BUD.ordinal()), "建塔失败");
        check(!s.submit(INVOKE, 0, 0) && s.submit(START, 0, 0), "不能在备战时施法");
        check(!s.submit(SPIRIT, -1, 0), "战斗中不能撤回");
        for (int i = 0; i < 20; i++) s.game().step();
        check(s.submit(INVOKE, 0, 0), "首波施法 " + type);
        check(!s.submit(INVOKE, 0, 0) && !s.undo(), "冷却中不得重复施放或撤销");
        check(s.submit(MOVE_SPIRIT, 1490, 970), "移动到扩展区域");
        for (int i = 0; i < 12; i++) s.game().step();
        check(s.game().spirit().moving(), "应在飞行中");
        Session restored = roundTrip(dir, s);
        check(restored.snapshot().uses(INVOKE) == 1 && !restored.undo(), "错误命令不能记入录像");
        if (type == SpiritType.GROVE) {
            int duration = s.game().tower(21).blessing();
            check(duration > 0 && duration == restored.game().tower(21).blessing(), "林歌增伤恢复");
        }
        for (Session copy : List.of(s, restored)) {
            check(copy.submit(MOVE_SPIRIT, 370, 804), "飞行途中改道");
            for (int i = 0; i < 150; i++) copy.game().step();
        }
        check(!restored.game().spirit().moving() && restored.game().spirit().x() == 370
                && restored.game().spirit().y() == 804, "续玩后抵达新驻点");
        check(s.snapshot().equals(restored.snapshot()), "继续游玩后状态分歧");
        ReplayProbe.compareSpirit(s.game(), restored.game());
    }

    /** 瞬发燎原收掉末敌时，施法、备战调遣和下一波起始可处于同一帧。 */
    private static void waveEdge(Path dir) throws IOException {
        Session s = new Session(Atlas.stage(1), Difficulty.NORMAL, 947);
        check(s.submit(SPIRIT, SpiritType.EMBER.ordinal(), 0)
                && s.submit(MOVE_SPIRIT, 970, 400) && s.submit(START, 0, 0), "末敌测试开局");
        while (s.game().phase() == Phase.ACTIVE && (s.game().remaining() != 1 || !s.game().canInvokeSpirit())) {
            s.game().step();
        }
        int tick = s.game().tick();
        check(s.submit(INVOKE, 0, 0) && s.game().phase() == Phase.READY, "末敌应当帧结算");
        Recording cleared = s.snapshot();
        check(!s.undo() && s.submit(MOVE_SPIRIT, 135, 432), "只能撤销过波后的调遣");
        Session restored = roundTrip(dir, s);
        check(restored.undo() && !restored.canUndo() && restored.snapshot().equals(cleared), "同帧撤销跨越战斗");
        check(restored.submit(START, 0, 0) && restored.game().tick() == tick, "同帧下一波");
        restored.game().step();
        check(restored.game().spirit().cooldown() == SpiritType.EMBER.cooldown() - 1, "跨波冷却应继续");
        ReplayProbe.compareSpirit(restored.game(), new Playback(restored.snapshot()).fastForward());
    }

    /** 最长指令可同时写满上一局录像和当前断点，读取上限须覆盖两者总和。 */
    private static void fullHistory(Path dir) throws IOException {
        Session s = new Session(Atlas.stage(1), Difficulty.NORMAL, 2026);
        check(s.submit(SPIRIT, SpiritType.FROST.ordinal(), 0), "出战失败");
        // 站在远离道路的角落，前五波按经典录像完成，末波再填满移动指令。
        check(s.submit(MOVE_SPIRIT, 994, 683), "初始驻点");
        for (Order order : PlaythroughTest.run(1, Difficulty.NORMAL).orders()) {
            while (s.game().tick() < order.tick()) {
                check(s.game().phase() == Phase.ACTIVE, "经典录像未能推进");
                s.game().step();
            }
            check(s.submit(order.op(), order.p(), order.q()), "经典指令失败");
            if (s.game().wave() == s.game().stage().waves()) break;
        }
        int used = s.snapshot().orders().size();
        for (int i = 0; i < Recording.MAX_ORDERS - used; i++) {
            check(s.submit(MOVE_SPIRIT, 991 + (i & 1), 684), "提前耗尽指令空间");
        }
        check(!s.submit(MOVE_SPIRIT, 991, 682), "指令容量限制失效");
        Recording checkpoint = s.snapshot();
        while (s.game().phase() == Phase.ACTIVE) s.game().step();
        Logbook book = new Logbook();
        book.finish(s.snapshot());
        book.checkpoint(checkpoint);
        new Archive(dir).save(book);
        Logbook loaded = new Archive(dir).load();
        check(checkpoint.equals(loaded.current()) && s.snapshot().equals(loaded.last()), "完整长指令档案无法读回");
        check(loaded.last().agreesWith(new Playback(loaded.last()).fastForward()), "最长录像无法复演");
    }

    public static void main(String[] args) throws IOException {
        selection();
        Path dir = Files.createTempDirectory("firefly-spirit-");
        try {
            migrate(dir);
            for (SpiritType type : SpiritType.values()) flying(dir, type);
            waveEdge(dir);
            fullHistory(dir);
        } finally {
            for (String name : List.of(Archive.FILE, Archive.BACKUP, "watch-v5.dat", "watch-v5.bak")) {
                Files.deleteIfExists(dir.resolve(name));
            }
            Files.delete(dir);
        }
        System.out.println("SpiritReplayTest passed: V5 migration, undo, casting, retarget, resume, full histories");
    }
}
