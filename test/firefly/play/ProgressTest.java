package firefly.play;

import firefly.data.*;
import firefly.engine.Phase;
import firefly.store.*;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.zip.CRC32;

import static firefly.play.Order.Op.*;

/** 验证跨局权限、地图限制与旧档导入。全部样本只写入本次测试的临时目录。 */
public final class ProgressTest {
    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }

    private static void restrictions() {
        List<Set<TowerType>> banned = List.of(
                Set.of(), Set.of(TowerType.FROST, TowerType.SPORE),
                Set.of(TowerType.MORTAR, TowerType.PRISM), Set.of(TowerType.SPARK),
                Set.of(), Set.of(), Set.of());
        check(Atlas.size()==banned.size() && TowerType.values().length==7, "关卡或塔种数量有误");
        for (int map=1; map<=Atlas.size(); map++) {
            Session session = new Session(Atlas.stage(map), Difficulty.NORMAL, 83, 15);
            Loadout loadout = session.game().loadout();
            check(loadout.allows(TowerType.CAMP), "所有关卡都应允许巡林兵营");
            for (TowerType type : TowerType.values()) {
                boolean blocked = banned.get(map-1).contains(type);
                check(loadout.allows(type) != blocked, "关卡出战塔型有误 " + map + " " + type);
                if (!blocked) continue;
                Recording previous = session.snapshot();
                check(!session.submit(BUILD,0,type.ordinal()), "不能绕过出战限制建塔");
                check(previous.equals(session.snapshot()), "无效操作改变了战局");
            }
        }
        Loadout initial = new Loadout(1,0);
        long starters = Arrays.stream(Branch.values()).filter(initial::allows).count();
        check(Branch.values().length==14 && starters==10, "新玩家应获得十条基础路线");
        for (Branch choice : Branch.values()) {
            check(initial.allows(choice)==Loadout.requirement(choice).isEmpty(),"路线解锁提示不一致");
        }
    }

    private static void achievementConditions() {
        // 单独测试勋章判定器。模拟输入仅描述一个结算页面，无须运行完整回放。
        List<Order> commands = List.of(
                new Order(0, BUILD, 0, TowerType.BUD.ordinal()),
                new Order(0, BUILD, 1, TowerType.CAMP.ordinal()),
                new Order(0, START, 0, 0),
                new Order(46, NOVA, 20, 438),
                new Order(52, FREEZE, 0, 0),
                new Order(713, NOVA, 202, 431),
                new Order(999, FREEZE, 0, 0),
                new Order(1443, NOVA, 312, 168),
                new Order(1450, BUILD, 2, TowerType.FROST.ordinal()),
                new Order(1500, BUILD, 3, TowerType.MORTAR.ordinal()));
        Logbook book = new Logbook();
        Recording win = new Recording(1,Difficulty.NORMAL,4,4560,Phase.WON,6,12,100,93,9430,commands);
        check(!Badge.TEAM.earned(new Recording(1,Difficulty.NORMAL,4,4500,Phase.WON,6,12,
                100,93,9430,commands.subList(0,9))),"只建三类塔不应解锁团队勋章");
        check(book.finish(win).size()==4,"应点亮四个带解锁奖励的勋章");
        check(book.unlockMask()==15,"四个权限位应独立保存");
        check(book.finish(win).isEmpty(),"同一勋章不应重复颁发");
    }

    private static void unlockedSession(Path dir) throws IOException {
        // 让演示角色从第四关第一波获得升级资金。不改变任何引擎内部状态。
        Session session = new Session(Atlas.stage(4), Difficulty.NORMAL, 98, 1);
        check(session.submit(BUILD,9,TowerType.FROST.ordinal()), "建造冰晶花失败");
        check(session.submit(UPGRADE,9,0), "升级失败");
        check(session.submit(START,0,0), "开波失败");
        while (session.game().phase()==Phase.ACTIVE) {
            session.game().step();
            check(session.game().tick()<3000, "第一波未结束");
        }
        check(session.submit(SPECIALIZE,9,Branch.TIDE.ordinal()), "已解锁的潮汐花应能进阶");
        Recording snapshot = session.snapshot();
        Logbook book = new Logbook();
        book.sound(false);
        book.music(true);
        book.checkpoint(snapshot);
        new Archive(dir).save(book);
        Logbook saved = new Archive(dir).load();
        check(!saved.sound() && saved.music(),"音乐与音效的设置应互相独立");
        check(saved.current().unlockMask()==1 && saved.unlockMask()==0,"录像的权限不依赖当前档案");
        check(new Session(saved.current()).game().tower(9).branch()==Branch.TIDE,"读档后进阶丢失");
    }

    private static byte[] legacyFile() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(0x464C5931);
            out.writeInt(1);
            out.writeBoolean(false);
            out.writeInt(5);
            out.writeInt(3);
            out.writeInt(450);
            for (int i=0; i<6; i++) {
                out.writeBoolean(i==0 || i==3);
            }
            for (int i=0; i<6; i++) {
                out.writeInt(i==0 ? 9270 : 0);
                out.writeInt(i==0 ? 3 : 0);
            }
            // 一局尚未开波的旧版断点，只在旧文件中保留。
            out.writeBoolean(true);
            out.writeInt(1);
            out.writeUTF("NORMAL");
            out.writeLong(317L);
            out.writeInt(0);
            out.writeUTF("READY");
            out.writeInt(0);
            out.writeInt(12);
            out.writeInt(120);
            out.writeInt(0);
            out.writeInt(0);
            out.writeInt(1);
            out.writeInt(0);
            out.writeUTF("BUILD");
            out.writeInt(0);
            out.writeInt(0);
            out.writeBoolean(false);
            CRC32 checksum = new CRC32();
            checksum.update(bytes.toByteArray());
            out.writeLong(checksum.getValue());
        }
        return bytes.toByteArray();
    }

    private static void migration(Path dir) throws IOException {
        Path original = dir.resolve("watch.dat");
        byte[] bytes = legacyFile();
        Files.write(original,bytes);
        Archive reader = new Archive(dir);
        Logbook book = reader.load();
        check(book.rounds()==5 && book.victories()==3 && book.kills()==450,"旧版累计数据丢失");
        check(book.best(1,Difficulty.NORMAL).score()==9270,"旧版最高分未保留");
        for (int id=4; id<=Atlas.size(); id++) {
            check(book.best(id,Difficulty.HARD).stars()==0,"新地图应从零星开始");
        }
        check(book.unlockMask()==9,"旧勋章应直接提供进阶权限");
        check(!book.sound() && !book.music(),"迁移后保留旧版静音偏好");
        check(book.current()==null && book.last()==null,"旧版指令不应进入新版回放");
        check(!reader.warning().isEmpty(),"首次迁移未告知用户");
        book.music(true);
        reader.save(book);
        Logbook reread = new Archive(dir).load();
        check(reread.music() && !reread.sound() && reread.unlockMask()==9,"未采用新版档案");
        check(Arrays.equals(bytes, Files.readAllBytes(original)),"导入时不应修改旧文件");
    }

    public static void main(String[] args) throws Exception {
        restrictions();
        achievementConditions();
        Path dir = Files.createTempDirectory("firefly-campaign-");
        try {
            migration(dir);
            unlockedSession(dir);
        } finally {
            for (String file : List.of("watch.dat",Archive.FILE,Archive.BACKUP)) {
                Files.deleteIfExists(dir.resolve(file));
            }
            Files.delete(dir);
        }
        System.out.println("ProgressTest passed: roster, badges, unlocks, audio preferences, legacy import");
    }
}
