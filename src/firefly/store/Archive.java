package firefly.store;

import firefly.data.Difficulty;
import firefly.data.Atlas;
import firefly.data.EnemyType;
import firefly.engine.Phase;
import firefly.play.Order;
import firefly.play.Recording;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.CRC32;
import static java.nio.file.StandardCopyOption.*;

/**
 * 单个档案中包含断点、上局录像和累计战绩。先在内存中编码并校验，再替换旧文件，
 * 使“清除断点”和“登记战绩”一起落盘。CRC32 只用于发现意外损坏。
 */
public final class Archive {
    private static final int MAGIC = 0x464C5931; // FLY1
    private static final int VERSION = 3;
    private static final int V2 = 2;
    private static final int LEGACY = 1;
    private static final int OLD_MAPS = 3;
    private static final int OLD_BADGES = 6;
    public static final String FILE = "watch-v3.dat";
    public static final String BACKUP = "watch-v3.bak";
    private static final int MAX_BYTES = 1_000_000;
    private final Path file;
    private final Path backup;
    private boolean mainVerified;
    private String warning = "";

    public Archive(Path directory) {
        file = directory.resolve(FILE);
        backup = directory.resolve(BACKUP);
    }

    public String warning() {
        return warning;
    }

    public Logbook load() {
        mainVerified = false;
        warning = "";
        if (!Files.exists(file) && !Files.exists(backup)) {
            return importLegacy();
        }
        try {
            Logbook result = read(file, VERSION);
            mainVerified = true;
            return result;
        } catch (IOException | RuntimeException ex) {
            mainVerified = false;
            try {
                Logbook fallback = read(backup, VERSION);
                warning = "主存档无法读取，已载入上一次备份";
                return fallback;
            } catch (IOException | RuntimeException ignored) {
                warning = "存档和备份均不可用，已开启新档案";
                return new Logbook();
            }
        }
    }

    /**
     * 只在没有 V3 主档和备份时导入。V2 没有专长指令，零专长的战斗规则不变，
     * 因此保留断点和录像。V1 仍只迁移战绩、勋章和声音设置。原文件均保留。
     */
    private Logbook importLegacy() {
        boolean v2 = Files.exists(file.resolveSibling("watch-v2.dat"))
                || Files.exists(file.resolveSibling("watch-v2.bak"));
        List<String> candidates = v2 ? List.of("watch-v2.dat", "watch-v2.bak")
                : List.of("watch.dat", "watch.bak");
        for (String name : candidates) {
            Path candidate = file.resolveSibling(name);
            if (!Files.isRegularFile(candidate)) continue;
            try {
                Logbook profile = read(candidate, v2 ? V2 : LEGACY);
                warning = v2 ? "已继承 2.0 战绩、断点与录像，保留原档案"
                        : "已继承旧版战绩和勋章，原进度与录像留在旧档案";
                return profile;
            } catch (IOException | RuntimeException ex) {
                warning = "旧版档案损坏，已保留原文件并新建档案";
            }
        }
        return new Logbook();
    }

    public void save(Logbook book) throws IOException {
        byte[] data = encode(book);
        Files.createDirectories(file.getParent());
        if (mainVerified && Files.isRegularFile(file)) {
            replace(backup, Files.readAllBytes(file));
        }
        replace(file, data);
        mainVerified = true;
    }

    private void replace(Path destination, byte[] data) throws IOException {
        Path temp = Files.createTempFile(destination.getParent(), "watch-", ".tmp");
        try {
            Files.write(temp, data);
            try {
                Files.move(temp, destination, REPLACE_EXISTING, ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, destination, REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private byte[] encode(Logbook book) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            out.writeBoolean(book.sound());
            out.writeBoolean(book.music());
            out.writeInt(book.rounds());
            out.writeInt(book.victories());
            out.writeInt(book.kills());
            for (Badge badge : Badge.values()) {
                out.writeBoolean(book.badges().contains(badge));
            }
            for (int map = 1; map <= Atlas.size(); map++) {
                for (Difficulty mode : Difficulty.values()) {
                    Logbook.Best best = book.best(map, mode);
                    out.writeInt(best.score());
                    out.writeInt(best.stars());
                }
            }
            writeRecording(out, book.current());
            writeRecording(out, book.last());
            out.writeBoolean(book.tutorialDone());
            out.writeBoolean(book.tips());
            out.writeByte(book.soundVolume());
            out.writeByte(book.musicVolume());
            // 用枚举名记录已经遇到的怪物，新增怪物不会改变已有收集记录。
            Set<EnemyType> known = book.discoveries();
            out.writeInt(known.size());
            for (EnemyType type : known) out.writeUTF(type.name());
            CRC32 check = new CRC32();
            check.update(bytes.toByteArray());
            out.writeLong(check.getValue());
        }
        return bytes.toByteArray();
    }

    private void writeRecording(DataOutputStream out, Recording value) throws IOException {
        out.writeBoolean(value != null);
        if (value == null) {
            return;
        }
        out.writeInt(value.map());
        out.writeUTF(value.difficulty().name());
        out.writeLong(value.seed());
        out.writeInt(value.unlockMask());
        out.writeInt(value.tick());
        out.writeUTF(value.phase().name());
        out.writeInt(value.wave());
        out.writeInt(value.lives());
        out.writeInt(value.coins());
        out.writeInt(value.kills());
        out.writeInt(value.score());
        out.writeInt(value.orders().size());
        for (Order order : value.orders()) {
            out.writeInt(order.tick());
            out.writeUTF(order.op().name());
            out.writeInt(order.p());
            out.writeInt(order.q());
        }
    }

    private Logbook read(Path path, int expectedVersion) throws IOException {
        long length = Files.size(path);
        if (length < 16 || length > MAX_BYTES) {
            throw new IOException("存档长度异常");
        }
        byte[] data = Files.readAllBytes(path);
        CRC32 check = new CRC32();
        int payload = data.length - Long.BYTES;
        check.update(data, 0, payload);
        if (java.nio.ByteBuffer.wrap(data, payload, Long.BYTES).getLong() != check.getValue()) {
            throw new IOException("存档校验失败");
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data, 0, payload))) {
            if (in.readInt() != MAGIC || in.readInt() != expectedVersion) {
                throw new IOException("无法识别该版本的存档");
            }
            boolean legacy = expectedVersion == LEGACY;
            Logbook book = new Logbook();
            book.sound(in.readBoolean());
            book.music(legacy ? book.sound() : in.readBoolean());
            int rounds = in.readInt();
            int wins = in.readInt();
            int kills = in.readInt();
            Set<Badge> awards = EnumSet.noneOf(Badge.class);
            int badgeCount = legacy ? OLD_BADGES : Badge.values().length;
            for (int i = 0; i < badgeCount; i++) {
                if (in.readBoolean()) awards.add(Badge.values()[i]);
            }
            int maps = legacy ? OLD_MAPS : Atlas.size();
            for (int map = 1; map <= maps; map++) {
                for (Difficulty mode : Difficulty.values()) {
                    book.setBest(map, mode, new Logbook.Best(in.readInt(), in.readInt()));
                }
            }
            Recording current = readRecording(in, legacy);
            Recording last = readRecording(in, legacy);
            if (!legacy && current != null) {
                book.checkpoint(current);
            }
            book.restore(rounds, wins, kills, legacy ? null : last, awards);
            if (expectedVersion == VERSION) {
                book.tutorialDone(in.readBoolean());
                book.tips(in.readBoolean());
                book.soundVolume(in.readUnsignedByte());
                book.musicVolume(in.readUnsignedByte());
                int count = in.readInt();
                if (count < 0 || count > EnemyType.values().length) {
                    throw new IOException("怪物图鉴数量异常");
                }
                for (int i = 0; i < count; i++) {
                    if (!book.discover(EnemyType.valueOf(in.readUTF()))) {
                        throw new IOException("怪物图鉴记录重复");
                    }
                }
            } else {
                book.tutorialDone(rounds > 0 || current != null);
            }
            if (in.available() != 0) {
                throw new IOException("存档包含额外数据");
            }
            return book;
        }
    }

    private Recording readRecording(DataInputStream in, boolean legacy) throws IOException {
        if (!in.readBoolean()) {
            return null;
        }
        int map = in.readInt();
        Difficulty mode = Difficulty.valueOf(in.readUTF());
        long seed = in.readLong();
        int unlockMask = legacy ? 0 : in.readInt();
        int tick = in.readInt();
        Phase phase = Phase.valueOf(in.readUTF());
        int wave = in.readInt();
        int lives = in.readInt();
        int coins = in.readInt();
        int kills = in.readInt();
        int score = in.readInt();
        int count = in.readInt();
        if (count < 0 || count > Recording.MAX_ORDERS) {
            throw new IOException("操作数量异常");
        }
        List<Order> orders = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            orders.add(new Order(in.readInt(), Order.Op.valueOf(in.readUTF()),
                    in.readInt(), in.readInt()));
        }
        return new Recording(map, mode, seed, tick, phase, wave, lives,
                coins, kills, score, orders, unlockMask);
    }
}
