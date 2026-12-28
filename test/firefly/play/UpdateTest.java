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
import firefly.store.Logbook;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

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

    private static void migration(Path dir) throws IOException {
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
            migration(dir);
            undoAndReplay(dir);
        } finally {
            for (String file : List.of("watch-v2.dat", "watch-v2.bak", Archive.FILE, Archive.BACKUP)) {
                Files.deleteIfExists(dir.resolve(file));
            }
            Files.delete(dir);
        }
        System.out.println("UpdateTest passed: V2 migration, settings, discoveries, undo, talent replay");
    }
}
