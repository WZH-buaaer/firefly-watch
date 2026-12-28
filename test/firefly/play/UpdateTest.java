package firefly.play;

import firefly.data.Atlas;
import firefly.data.Branch;
import firefly.data.Difficulty;
import firefly.data.EnemyType;
import firefly.data.Point;
import firefly.data.TowerType;
import firefly.engine.Game;
import firefly.engine.Phase;
import firefly.engine.Target;
import firefly.store.Archive;
import firefly.store.Badge;
import firefly.store.Logbook;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPInputStream;

import static firefly.play.Order.Op.*;

/** 独立验证版本迁移、设置、专长录像与备战撤销。测试不访问当前玩家的存档目录。 */
public final class UpdateTest {
    // 由已发布的 2.0.1 JAR 生成。上局为荧草小径失守，本局是紫雾沼泽第二波第 1000 帧。
    // 直接保留历史字节，可以发现升级后误用新格式读取旧文件的问题。
    private static final String OLD_SAVE =
            "RkxZMQAAAAIBAAAAAAEAAAAAAAAAAAAAAAAAAAAAAGQAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA" +
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAABAAAABAAGTk9STUFMAAAAAAAAB+oAAAAPAAAD6AAGQUNU" +
            "SVZFAAAAAgAAAAwAAABVAAAADAAAA6wAAAAFAAAAAAAFQlVJTEQAAAAJAAAAAAAAAAAAB1VQR1JBREUAAAAJ" +
            "AAAAAAAAAAAABVNUQVJUAAAAAAAAAAAAAAO6AApTUEVDSUFMSVpFAAAACQAAAAEAAAO6AAVTVEFSVAAAAAAA" +
            "AAAAAQAAAAEABk5PUk1BTAAAAAAAAABkAAAAAAAABpIABExPU1QAAAACAAAAAAAAANMAAAAAAAAAZAAAAAIA" +
            "AAAAAAVTVEFSVAAAAAAAAAAAAAAD6AAFU1RBUlQAAAAAAAAAAAAAAACCEnOS";

    // 由 2.1.0 发布版 JAR 实战生成，压缩后嵌入。前四关双难度全三星，
    // 断点是第四关满编卫队，上一局录像为第四关困难胜利，包含七次专长训练。
    private static final String V3_SAVE_GZIP =
            "H4sIAAAAAAAACoWUTWjUQBTH/5NMst2ybe0Xq7UsLlgVb+1NUEp2N90Es5uSpF9+YKFXpQcFFbyIx170JIL2" +
            "5LF3oSCevHhdhN700qKeVah4kJnJTpKZLS6EIb998/7/ee9lloKNeQAmCIAh8dgzhBDCyAWP/4crd8XaeCLW" +
            "rX2x3jbEuvNMrK/+ivXoD1tZSgq7G0YdJwD/lX4AGAMmDmA7zcRfdQHYAEYBXAdwC5ibBTDJw63Gih+0AJTF" +
            "dpZhZbkdOS23AK04caJEvsLcx3C87DZ9J/Bv9EMJ52qoPQK76YVhzMKoZGpY+ZKGRu7ldpYkU8PG97JjsPyU" +
            "o9wxUtHxPcUz40Oc24kTtd0kZUTkjJwg2ODI8r8JlESO3y1kLCByYlTBsmgb9ZyolWsagLlFmGsh21oRj/Ea" +
            "IO203b7eMaOIrEFNzKBaODyEvRS5Li9G/7cL2g1XHQBv+RuMQ737H/SN1JQbtwBjArB6ufaR1EJvwHxZPaUx" +
            "qWWrpw/TY6nyHiC/gFJJ91JOihNBBFJyDYf6zuFtmb8tTlFZ0IewsjBg+inn+thVFjTlyqFU+SmKPPJS9zJ6" +
            "nJ2CXRyUI32EjWKomAmOFNmxm1L2qZA99UWXnbjfjzLYZbQLTNZzJUjTT9bzR81g0R7jRA0eksGqwamLup2p" +
            "73075JqwM72pqKS36vRmVgTWKKOITJGPIUW2ekdKPABIBFS3dSOnH+WqkDGZn12yBke5s6YDU4TmIGhnGRV7" +
            "Zz5LezuiAjPvdHtn15WqMGk6gDN1wrm8qNLvkCFFezaRI/MRIEdArZ0rQ2q61lY0GKecqxp5RDOkyNae6wes" +
            "fZJWzolPs361mJ78F6UXywlIMVF/IQUXRd3rB7qt8yXZnTcAfhNUm1zcigO/48JsOOzq8dwgAO2EiQc79pyO" +
            "0wVthHEM2opWOjA9dx10zY+XWc7546+X/wGmM6/XOAgAAA==";

    // 用 2.2.0 发行版和测试布阵生成，含第五关困难录像及第六波的实战断点。
    private static final String V4_SAVE_GZIP =
            "H4sIAAAAAAACCu2Wv2sUQRTH3+zPeOaUmPgjx+H5Ayys1E5Ezrm7udvF/XHu7iUm4A8IdiKIWAjpLESsUkbQ" +
            "yn/ANqCFnSltLQMpLBRBUVTQt/v2xrlZU9tkYO7tfe7N+743+3Zv+sHSWQCwgOFnjeZUA60Ndt9P0gxsj0e9" +
            "FKxM8BCcTuIPPIRRYXI3AAOcKE5CHoDl8aQHcMpDagKcv022s0p2ZYPsNYPsk4dk13+R3f5B9tGQ7Ob33LJC" +
            "pgydD/cD2Zn34PBu5i8I/OLgnC6SAbgOwO+hPVa42Z2RH5RLyyHRlETuaDhIeE/sBJXFacaTTAGr4PQTIZZV" +
            "tzWwoniB49UDAPYZy3gKtXQouj4P/OWxCiu4HtD8Vg1ozcqAd7FI3HZnC5yuF8epoED5QCZLs+ju5EiL716Q" +
            "se5grL1I7lcV97wcexnP8etvbI1ZrQQgZeTKRlnEEeq6tVdVlelNVYWdBqjPKXW55IVM1uXQRDSZjEXNm7tq" +
            "uvvsqu7+S3IPfqLuDeym9l8N6uocKYXZZde1NWGbxPP1E8I79u3Jj2AuxlH5wGHTWs/Iu+j3i7tNu9u0/61p" +
            "AQ7UpcgVDHgUydtqKnOflIINyRRlR0Jd4WBPKrRxMb6lD81UFQ5vyE1ewdkCOHJLKyKXqBdcboJLd1dFrIrK" +
            "hBEpCbsS6gnPL1XTa5yRRXzF+OjdfKxsSTmQKQrsX9CQcLI4l36rcCa5nmbzTTXN5juZ5k2c6wAtb6J5XyDZ" +
            "0iQMkmlVn8Ljr8eLGT6BDP/nT6zpogzmzxXvNTsN/FCA2eF4YEg9EeABIYwzD5zU4yGPwOrEKZ4seskoBNMT" +
            "V8Fa9NMhmAmeNPCyexmcRAxEVCTwRWw3/gAubxuArggAAA==";

    private UpdateTest() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void reject(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("非法参数被接受");
    }

    private static void migrationV2(Path dir) throws IOException {
        Path original = dir.resolve("watch-v2.dat");
        Path oldBackup = dir.resolve("watch-v2.bak");
        byte[] old = Base64.getDecoder().decode(OLD_SAVE);
        Files.write(original, old);
        Archive disk = new Archive(dir);
        Logbook book = disk.load();
        check(!disk.warning().isEmpty() && book.rounds() == 1, "未导入 2.0 历史");
        check(book.sound() && !book.music() && book.tutorialDone(), "旧用户的偏好不正确");
        check(book.current().tick() == 1000 && book.current().unlockMask() == 15, "断点或开局权限丢失");
        Game current = new Session(book.current()).game();
        check(current.phase() == Phase.ACTIVE && current.tower(9).branch() == Branch.THORN,
                "无法恢复旧版进阶和正在进行的一波");
        check(new Playback(book.last()).fastForward().phase() == Phase.LOST, "未恢复旧版录像");
        check(!book.known(EnemyType.SLIME), "回放不应写入发现记录");
        Files.write(oldBackup, old);
        Files.write(original, new byte[]{42});
        check(new Archive(dir).load().current().equals(book.current()), "不能从 2.0 备份导入");
        Files.write(original, old);

        book.soundVolume(0);
        book.musicVolume(47);
        book.tips(false);
        check(book.discover(EnemyType.WISP) && !book.discover(EnemyType.WISP), "首次发现没有去重");
        disk.save(book);
        Logbook read = new Archive(dir).load();
        check(read.musicVolume() == 47 && read.soundVolume() == 0 && !read.music() && read.sound(),
                "音量与独立开关未能分别保存");
        check(read.tutorialDone() && !read.tips() && read.known(EnemyType.WISP)
                && !read.known(EnemyType.BOSS), "提示开关影响图鉴收录");
        check(read.current().equals(book.current()) && read.last().equals(book.last()), "首次迁移后录像不一致");
        check(Arrays.equals(Files.readAllBytes(original), old)
                && Arrays.equals(Files.readAllBytes(oldBackup), old), "修改了旧版文件");
    }

    private static void migrationV3(Path dir) throws IOException {
        byte[] old;
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(
                Base64.getDecoder().decode(V3_SAVE_GZIP)))) {
            old = in.readAllBytes();
        }
        Path main = dir.resolve("watch-v3.dat");
        Path spare = dir.resolve("watch-v3.bak");
        Files.write(dir.resolve("watch-v2.dat"), Base64.getDecoder().decode(OLD_SAVE));
        Files.write(main, new byte[]{42});
        Files.write(spare, old);
        Archive disk = new Archive(dir);
        Logbook book = disk.load();
        check(disk.warning().contains("2.1") && book.rounds() == 8 && book.victories() == 8
                && book.kills() == 1562, "应优先采用 2.1 备份而非 2.0 主档");
        Files.write(main, old);
        check(new Archive(dir).load().current().equals(book.current()), "未能读取 2.1 主档");
        disk.save(book);
        check(Arrays.equals(Files.readAllBytes(main), old) && Arrays.equals(Files.readAllBytes(spare), old),
                "迁移不应修改 2.1 文件");
        Logbook read = new Archive(dir).load();
        check(read.badges().equals(Set.of(Badge.FIRST, Badge.HANDS, Badge.TEAM, Badge.BRIGHT, Badge.NIGHT))
                && read.unlockMask() == 15, "旧勋章或进阶权限丢失");
        int[][] scores = {{9800,14700}, {17020,25530}, {23810,35715}, {39420,59130}, {0,0}};
        for (int map = 1; map <= scores.length; map++) {
            for (Difficulty mode : Difficulty.values()) {
                Logbook.Best best = read.best(map, mode);
                check(best.score() == scores[map-1][mode.ordinal()] && best.stars() == (map < 5 ? 3 : 0),
                        "关卡战绩读写错位 " + map + " " + mode);
            }
        }
        check(read.tutorialDone() && !read.tips() && read.music() && !read.sound()
                && read.musicVolume() == 67 && read.soundVolume() == 23, "2.1 设置未保留");
        Set<EnemyType> added = Set.of(EnemyType.RAM, EnemyType.WICK, EnemyType.REGENT);
        for (EnemyType type : EnemyType.values()) {
            check(read.known(type) != added.contains(type), "迁移后图鉴不正确 " + type);
        }
        Recording current = read.current();
        Game game = new Session(current).game();
        check(current.equals(book.current()) && current.map() == 4 && current.tick() == 4824
                && current.wave() == 6 && current.uses(TRAIN) == 3 && current.unlockMask() == 15
                && game.guards().size() == 5 && game.tower(4).rank(0) == 2 && game.tower(4).rank(1) == 1,
                "2.1 断点的专长或守卫数量不一致");
        Recording last = read.last();
        check(last.equals(book.last()) && last.map() == 4 && last.difficulty() == Difficulty.HARD
                && last.uses(TRAIN) == 7 && last.phase() == Phase.WON && last.score() == 59130
                && last.agreesWith(new Playback(last).fastForward()), "2.1 专长录像无法复演");
    }

    private static void migrationV4(Path dir) throws IOException {
        Path main = dir.resolve("watch-v4.dat"), spare = dir.resolve("watch-v4.bak");
        byte[] old;
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(
                Base64.getDecoder().decode(V4_SAVE_GZIP)))) {
            old = in.readAllBytes();
        }
        Files.write(main, new byte[]{42});
        Files.write(spare, old);
        Archive disk = new Archive(dir);
        Logbook book = disk.load();
        check(disk.warning().contains("2.2") && book.rounds() == 10 && book.victories() == 10,
                "应优先继承 2.2 备份");
        Files.write(main, old);
        check(new Archive(dir).load().current().equals(book.current()), "未能读取 2.2 主档");
        check(book.current().map() == 5 && book.current().phase() == Phase.ACTIVE
                && book.current().equals(new Session(book.current()).snapshot()), "第五关战斗断点丢失");
        check(book.last().map() == 5 && book.last().difficulty() == Difficulty.HARD
                && book.last().agreesWith(new Playback(book.last()).fastForward()), "第五关旧录像复演失败");
        check(book.unlockMask() == 15 && book.known(EnemyType.REGENT) && book.musicVolume() == 50
                && book.soundVolume() == 25 && !book.tips() && book.tutorialDone(), "2.2 收藏或设置丢失");
        for (int map = 1; map <= Atlas.size(); map++) {
            for (Difficulty mode : Difficulty.values()) {
                check(book.best(map, mode).stars() == (map <= 5 ? 3 : 0), "地图战绩错位");
            }
        }
        book.checkpoint(new Session(Atlas.stage(7), Difficulty.NORMAL, 23, book.unlockMask()).snapshot());
        disk.save(book);
        disk.save(book);
        Logbook restored = new Archive(dir).load();
        check(restored.current().map() == 7 && restored.last().equals(book.last()), "未保留新旧关卡混合记录");
        check(Arrays.equals(Files.readAllBytes(main), old) && Arrays.equals(Files.readAllBytes(spare), old),
                "不得回写 2.2 主档与备份");
    }

    private static void fifthStage(Path dir) throws IOException {
        Archive disk = new Archive(dir);
        Logbook book = disk.load();
        Session next = new Session(Atlas.stage(5), Difficulty.NORMAL, 2026, book.unlockMask());
        check(next.submit(BUILD, 0, TowerType.SPORE.ordinal())
                && next.submit(BUILD, 1, TowerType.PRISM.ordinal()), "第五关新塔建造失败");
        playWave(next);
        Recording saved = next.snapshot();
        check(!saved.finished(), "第五关第一波后应能继续");
        book.checkpoint(saved);
        for (EnemyType type : EnemyType.values()) book.discover(type);
        disk.save(book);
        Logbook read = new Archive(dir).load();
        for (EnemyType type : EnemyType.values()) check(read.known(type), "新怪物图鉴未保存");
        Session resumed = new Session(read.current());
        check(saved.equals(resumed.snapshot()) && resumed.game().tower(0).type() == TowerType.SPORE
                && resumed.game().tower(1).type() == TowerType.PRISM, "第五关新塔断点不一致");
        while (resumed.game().phase() == Phase.READY) playWave(resumed);
        Recording result = resumed.snapshot();
        read.finish(result);
        disk.save(read);
        Logbook finished = new Archive(dir).load();
        check(result.score() > 0 && finished.best(5, Difficulty.NORMAL).score() == result.score()
                && finished.best(4, Difficulty.HARD).score() == 59130, "第五关战绩写入错误");
        check(finished.current() == null && result.equals(finished.last())
                && result.agreesWith(new Playback(finished.last()).fastForward()), "第五关新塔录像丢失");
    }

    private static void defaultsAndBounds() {
        Logbook fresh = new Logbook();
        check(fresh.tips() && !fresh.tutorialDone(), "新用户缺少引导");
        check(fresh.soundVolume() == 100 && fresh.musicVolume() == 100, "音量初值错误");
        reject(() -> fresh.musicVolume(-1));
        reject(() -> fresh.soundVolume(101));
        reject(() -> new Order(0, TRAIN, 1, 2));
        reject(() -> new Order(0, TRAIN, -1, 0));
        check(COMMAND.ordinal() == 10 && TRAIN.ordinal() == 11, "旧指令序号变化");
    }

    private static void playWave(Session session) {
        check(session.submit(START, 0, 0) && !session.undo(), "开波后仍可撤销");
        Game game = session.game();
        while (game.phase() == Phase.ACTIVE) {
            game.step();
            game.drainEffects();
            check(game.tick() < 15000, "超出预期帧数");
        }
        check(!session.undo(), "撤销跨越了上一波");
        if (game.phase() == Phase.CHOICE) {
            check(session.submit(CHOOSE, game.offers().get(0).ordinal(), 0), "无法选取遗物");
            check(!session.undo(), "不应允许重抽遗物");
        }
    }

    private static void undoAndReplay(Path dir) throws IOException {
        Session session = new Session(Atlas.stage(4), Difficulty.NORMAL, 2026, 15);
        Recording empty = session.snapshot();
        check(!session.canUndo() && !session.undo(), "空历史不能撤销");
        check(session.submit(BUILD, 9, TowerType.FROST.ordinal()), "未建造冰晶花");
        check(!session.submit(TRAIN, 9, 0), "一级塔不应能学习专长");
        check(session.undo() && session.snapshot().equals(empty), "撤销未删除购买指令或未全额退款");

        check(session.submit(BUILD, 9, TowerType.BUD.ordinal()), "未建造射手");
        check(session.submit(UPGRADE, 9, 0), "未完成升级");
        playWave(session);
        check(session.submit(SPECIALIZE, 9, Branch.THORN.ordinal()), "未进阶荆棘弩手");
        for (int wave = 2; wave <= 5; wave++) playWave(session);
        Recording before = session.snapshot();

        // 通过击杀和过波获得金币，逐步建成满编兵营，再出售和撤销。
        check(session.submit(BUILD, 4, TowerType.CAMP.ordinal()), "未建造兵营");
        check(session.submit(UPGRADE, 4, 0), "未升级兵营");
        check(session.submit(SPECIALIZE, 4, Branch.SHIELD.ordinal()), "未选择橡盾卫队");
        check(session.submit(TARGET, 4, Target.STRONG.ordinal()), "未切换优先级");
        check(session.submit(RALLY, 4, Order.rallyKey(600, 346)), "未集结");
        Point flag = session.game().tower(4).rally();
        check(session.submit(TRAIN, 4, 0) && session.submit(TRAIN, 4, 1)
                && session.submit(TRAIN, 4, 0), "未完成两项专长");
        Recording trained = session.snapshot();
        check(!session.submit(TRAIN, 4, 0) && session.snapshot().equals(trained), "失败的购买被记录");
        check(session.submit(SELL, 4, 0) && session.game().guards().isEmpty(), "出售未解散守卫");
        check(session.undo() && session.snapshot().equals(trained), "出售撤销未精确还原");
        check(session.game().guards().size() == 5 && session.game().tower(4).rally().equals(flag),
                "撤销出售时丢失编制或集结点");

        Archive disk = new Archive(dir);
        Logbook book = disk.load();
        book.checkpoint(trained);
        disk.save(book);
        Session copy = new Session(new Archive(dir).load().current());
        check(copy.game().tower(4).rank(0) == 2 && copy.game().tower(4).rank(1) == 1
                && copy.game().guards().size() == 5, "三级专长读档丢失");
        check(copy.undo() && copy.game().guards().size() == 4, "扩编无法单独撤销");
        for (int i = 0; i < 7; i++) check(copy.undo(), "连续撤销中断");
        check(!copy.canUndo() && copy.snapshot().equals(before), "撤销跨越波次或留下多余操作");
        check(copy.snapshot().uses(BUILD) == 1, "被撤销的建造仍计入勋章");

        check(session.submit(START, 0, 0), "训练后未开波");
        for (int i = 0; i < 300; i++) session.game().step();
        Recording active = session.snapshot();
        Game restored = new Playback(active).fastForward();
        check(active.agreesWith(restored) && restored.guards().size() == 5, "战斗中的专长回放出错");
        for (int i = 0; i < 5; i++) {
            check(session.game().guards().get(i).hp() == restored.guards().get(i).hp(), "回放守卫血量不一致");
        }
    }

    public static void main(String[] args) throws IOException {
        defaultsAndBounds();
        Path dir = Files.createTempDirectory("firefly-update-");
        try {
            migrationV2(dir);
            undoAndReplay(dir);
            Files.deleteIfExists(dir.resolve(Archive.FILE));
            Files.deleteIfExists(dir.resolve(Archive.BACKUP));
            migrationV3(dir);
            fifthStage(dir);
            Files.deleteIfExists(dir.resolve(Archive.FILE));
            Files.deleteIfExists(dir.resolve(Archive.BACKUP));
            migrationV4(dir);
        } finally {
            for (String file : List.of("watch-v2.dat", "watch-v2.bak", "watch-v3.dat", "watch-v3.bak",
                    "watch-v4.dat", "watch-v4.bak", Archive.FILE, Archive.BACKUP)) {
                Files.deleteIfExists(dir.resolve(file));
            }
            Files.delete(dir);
        }
        System.out.println("UpdateTest passed: V2/V3/V4 migration, settings, discoveries, undo, talent replay, map 5");
    }
}
