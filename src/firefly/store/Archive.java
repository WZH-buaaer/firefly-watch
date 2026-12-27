package firefly.store;

import firefly.data.Difficulty;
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
    private static final int VERSION = 1;
    private static final int MAX_BYTES = 1_000_000;
    private final Path file;
    private final Path backup;
    private boolean mainVerified;
    private String warning = "";

    public Archive(Path directory) {
        file = directory.resolve("watch.dat");
        backup = directory.resolve("watch.bak");
    }

    public String warning() {
        return warning;
    }

    public Logbook load() {
        if (!Files.exists(file) && !Files.exists(backup)) {
            return new Logbook();
        }
        try {
            Logbook result = read(file);
            mainVerified = true;
            return result;
        } catch (IOException | RuntimeException ex) {
            mainVerified = false;
            try {
                Logbook fallback = read(backup);
                warning = "主存档无法读取，已载入上一次备份";
                return fallback;
            } catch (IOException | RuntimeException ignored) {
                warning = "存档和备份均不可用，已开启新档案";
                return new Logbook();
            }
        }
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
            out.writeInt(book.rounds());
            out.writeInt(book.victories());
            out.writeInt(book.kills());
            for (Badge badge : Badge.values()) {
                out.writeBoolean(book.badges().contains(badge));
            }
            for (int map = 1; map <= 3; map++) {
                for (Difficulty mode : Difficulty.values()) {
                    Logbook.Best best = book.best(map, mode);
                    out.writeInt(best.score());
                    out.writeInt(best.stars());
                }
            }
            writeRecording(out, book.current());
            writeRecording(out, book.last());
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

    private Logbook read(Path path) throws IOException {
        long length = Files.size(path);
        if (length < 16 || length > MAX_BYTES) {
            throw new IOException("存档长度异常");
        }
        byte[] data = Files.readAllBytes(path);
        CRC32 check = new CRC32();
        check.update(data, 0, data.length - Long.BYTES);
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            if (in.readInt() != MAGIC || in.readInt() != VERSION) {
                throw new IOException("无法识别该版本的存档");
            }
            Logbook book = new Logbook();
            book.sound(in.readBoolean());
            int rounds = in.readInt();
            int wins = in.readInt();
            int kills = in.readInt();
            Set<Badge> awards = EnumSet.noneOf(Badge.class);
            for (Badge badge : Badge.values()) {
                if (in.readBoolean()) {
                    awards.add(badge);
                }
            }
            for (int map = 1; map <= 3; map++) {
                for (Difficulty mode : Difficulty.values()) {
                    book.setBest(map, mode, new Logbook.Best(in.readInt(), in.readInt()));
                }
            }
            Recording current = readRecording(in);
            if (current != null) {
                book.checkpoint(current);
            }
            book.restore(rounds, wins, kills, readRecording(in), awards);
            if (in.readLong() != check.getValue() || in.available() != 0) {
                throw new IOException("存档校验失败");
            }
            return book;
        }
    }

    private Recording readRecording(DataInputStream in) throws IOException {
        if (!in.readBoolean()) {
            return null;
        }
        int map = in.readInt();
        Difficulty mode = Difficulty.valueOf(in.readUTF());
        long seed = in.readLong();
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
                coins, kills, score, orders);
    }
}
