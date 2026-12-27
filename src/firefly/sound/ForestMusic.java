package firefly.sound;

import javax.sound.sampled.*;
import java.io.*;
import java.nio.file.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 整个窗口共享一条循环音轨。开波、变速和重开不重置播放位置。
 * 音频流的解码、启动、音量变化和关闭均在同一工作线程中按序执行。
 */
public final class ForestMusic implements AutoCloseable {
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread t = new Thread(task,"firefly-score");
        t.setDaemon(true);
        return t;
    });
    private Clip clip;
    private volatile boolean unavailable;
    private volatile boolean requested;
    private boolean mutedByWindow;
    private boolean closed;

    public static InputStream stream() throws IOException {
        InputStream resource = ForestMusic.class.getResourceAsStream("/audio/lantern.wav");
        if (resource != null) return new BufferedInputStream(resource);
        // 兼容从项目根目录直接运行源码的 IDE。
        Path file = Path.of("resources","audio","lantern.wav");
        return new BufferedInputStream(Files.newInputStream(file));
    }

    public boolean unavailable() {
        return unavailable;
    }

    public synchronized void setEnabled(boolean value) {
        if (closed || requested == value) return;
        requested = value;
        if (value) unavailable = false;
        submit();
    }

    public synchronized void minimized(boolean value) {
        if (closed || value == mutedByWindow) return;
        mutedByWindow = value;
        submit();
    }

    private void submit() {
        boolean play = requested && !mutedByWindow;
        worker.execute(() -> {
            if (!play) {
                if (clip != null) clip.stop();
                return;
            }
            try {
                if (clip == null) open();
                if (!clip.isRunning()) clip.loop(Clip.LOOP_CONTINUOUSLY);
            } catch (UnsupportedAudioFileException | LineUnavailableException | IOException | RuntimeException ex) {
                unavailable = true;
                release();
            }
        });
    }

    private void open() throws IOException, UnsupportedAudioFileException, LineUnavailableException {
        try (InputStream source = stream();
             AudioInputStream audio = AudioSystem.getAudioInputStream(source)) {
            clip = AudioSystem.getClip();
            clip.open(audio);
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN);
                gain.setValue(Math.min(gain.getMaximum(),Math.max(gain.getMinimum(),-4f)));
            }
        }
    }

    private void release() {
        if (clip != null) {
            clip.stop();
            clip.close();
            clip = null;
        }
    }

    @Override public synchronized void close() {
        if (closed) return;
        closed = true;
        worker.execute(this::release);
        worker.shutdown();
    }
}
