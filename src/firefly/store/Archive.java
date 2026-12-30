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
    // 旧版无法区分常规战局和试炼，分开保存，允许两个版本各自继续。
    private static final int VERSION = 7;
    private static final int V6 = 6;
    private static final int V5 = 5;
    private static final int V4 = 4;
    private static final int V3 = 3;
    private static final int V2 = 2;
    private static final int LEGACY = 1;
    // 早期格式没写入关卡数、难度名和勋章名。解码必须使用当时的数量与顺序。
    private static final List<Badge> OLD_BADGES = List.of(Badge.FIRST, Badge.HANDS,
            Badge.TEAM, Badge.BRIGHT, Badge.STILL, Badge.NIGHT);
    private static final List<Difficulty> OLD_MODES = List.of(Difficulty.NORMAL, Difficulty.HARD);
    public static final String FILE = "watch-v" + VERSION + ".dat";
    public static final String BACKUP = "watch-v" + VERSION + ".bak";
    // 断点和录像都可能写满 MOVE_SPIRIT。每条最多 25 字节，另给战绩和图鉴留空间。
    private static final int MAX_BYTES = 2 * Recording.MAX_ORDERS * 25 + 16_384;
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
     * 只在没有当前版本的主档和备份时导入。优先选择最新一代的主档或备份，
     * 避免错误地用更早的档案覆盖进度。旧文件始终只读。
     */
    private Logbook importLegacy() {
        for (int version = V6; version >= LEGACY; version--) {
            String base = version == LEGACY ? "watch" : "watch-v" + version;
            Path primary = file.resolveSibling(base + ".dat");
            Path spare = file.resolveSibling(base + ".bak");
            if (!Files.exists(primary) && !Files.exists(spare)) continue;
            for (Path candidate : List.of(primary, spare)) {
                if (!Files.isRegularFile(candidate)) continue;
                try {
                    Logbook profile = read(candidate, version);
                    warning = switch (version) {
                        case V6 -> "已继承 2.4 战绩、断点、录像和设置，保留原档案";
                        case V5 -> "已继承 2.3 战绩、断点、录像和设置，保留原档案";
                        case V4 -> "已继承 2.2 战绩、断点、录像和设置，保留原档案";
                        case V3 -> "已继承 2.1 战绩、断点、录像和设置，保留原档案";
                        case V2 -> "已继承 2.0 战绩、断点与录像，保留原档案";
                        default -> "已继承旧版战绩和勋章，原进度与录像留在旧档案";
                    };
                    return profile;
                } catch (IOException | RuntimeException ex) {
                    warning = "旧版档案损坏，已保留原文件并新建档案";
                }
            }
            break;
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
            // V4 将表的维度与枚举名写进档案，后续追加关卡、难度或勋章不会错读录像。
            writeNames(out, book.badges().stream().sorted().toList());
            out.writeInt(Atlas.size());
            writeNames(out, List.of(Difficulty.values()));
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
            writeNames(out, book.discoveries());
            // 每张地图对应一场试炼，复用战绩表中写入的地图数，星标按目标保存。
            for (int map = 1; map <= Atlas.size(); map++) {
                out.writeByte(book.stamps(map));
                out.writeInt(book.trialScore(map));
            }
            out.writeByte(book.lantern());
            CRC32 check = new CRC32();
            check.update(bytes.toByteArray());
            out.writeLong(check.getValue());
        }
        return bytes.toByteArray();
    }

    private static void writeNames(DataOutputStream out, Collection<? extends Enum<?>> values)
            throws IOException {
        out.writeInt(values.size());
        for (Enum<?> value : values) out.writeUTF(value.name());
    }

    /** 保留文件中的排列次序，尤其是下方分数表的难度列顺序。 */
    private static <E extends Enum<E>> Set<E> readNames(DataInputStream in, Class<E> type)
            throws IOException {
        int count = in.readInt();
        if (count < 0 || count > type.getEnumConstants().length) {
            throw new IOException("存档条目数量异常");
        }
        Set<E> result = new LinkedHashSet<>();
        for (int i = 0; i < count; i++) {
            if (!result.add(Enum.valueOf(type, in.readUTF()))) {
                throw new IOException("存档条目重复");
            }
        }
        return result;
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
        out.writeBoolean(value.trial());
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
            Set<Badge> awards;
            int maps;
            Collection<Difficulty> modes;
            if (expectedVersion <= V3) {
                awards = EnumSet.noneOf(Badge.class);
                for (Badge badge : OLD_BADGES) {
                    if (in.readBoolean()) awards.add(badge);
                }
                maps = legacy ? 3 : 4;
                modes = OLD_MODES;
            } else {
                awards = readNames(in, Badge.class);
                maps = in.readInt();
                modes = readNames(in, Difficulty.class);
            }
            if (maps < 1 || maps > Atlas.size() || modes.isEmpty()) {
                throw new IOException("战绩表的关卡数或难度数异常");
            }
            for (int map = 1; map <= maps; map++) {
                for (Difficulty mode : modes) {
                    book.setBest(map, mode, new Logbook.Best(in.readInt(), in.readInt()));
                }
            }
            Recording current = readRecording(in, expectedVersion);
            Recording last = readRecording(in, expectedVersion);
            if (!legacy && current != null) {
                book.checkpoint(current);
            }
            book.restore(rounds, wins, kills, legacy ? null : last, awards);
            if (expectedVersion >= V3) {
                book.tutorialDone(in.readBoolean());
                book.tips(in.readBoolean());
                book.soundVolume(in.readUnsignedByte());
                book.musicVolume(in.readUnsignedByte());
                for (EnemyType type : readNames(in, EnemyType.class)) book.discover(type);
            } else {
                book.tutorialDone(rounds > 0 || current != null);
            }
            if (expectedVersion > V6) {
                for (int map = 1; map <= maps; map++) {
                    book.setTrial(map, in.readUnsignedByte(), in.readInt());
                }
                if (!book.lantern(in.readUnsignedByte())) throw new IOException("灯屋外观未解锁");
            }
            if (in.available() != 0) {
                throw new IOException("存档包含额外数据");
            }
            return book;
        }
    }

    private Recording readRecording(DataInputStream in, int version) throws IOException {
        if (!in.readBoolean()) {
            return null;
        }
        int map = in.readInt();
        Difficulty mode = Difficulty.valueOf(in.readUTF());
        long seed = in.readLong();
        int unlockMask = version == LEGACY ? 0 : in.readInt();
        boolean trial = version > V6 && in.readBoolean();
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
                coins, kills, score, orders, unlockMask, trial);
    }
}
