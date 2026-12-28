package firefly.sound;

import java.util.EnumMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.*;

/** 用短促的合成音表示操作结果。声卡初始化在后台线程执行，失败时仍能静音运行。 */
public final class Chimes implements AutoCloseable {
    public enum Cue {
        CLICK(680, 510, 45), BUILD(320, 940, 185), SKILL(1000, 155, 280),
        LEAK(210, 84, 290), CLEAR(630, 1290, 310), START(218, 358, 175);
        final int first, last, ms;
        Cue(int first, int last, int ms) {
            this.first = first;
            this.last = last;
            this.ms = ms;
        }
    }

    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "forest-sfx");
        thread.setDaemon(true);
        return thread;
    });
    private final EnumMap<Cue, Clip> clips = new EnumMap<>(Cue.class);
    private volatile boolean available = true;
    private volatile int volume = 100;

    public void volume(int percent) {
        int next=Math.max(0,Math.min(100,percent));
        if (volume==next || worker.isShutdown()) return;
        volume=next;
        // 声卡不一定支持增益控件。让下一次按新振幅合成，避免音量滑块失效。
        worker.execute(() -> {
            clips.values().forEach(Clip::close);
            clips.clear();
        });
    }

    public void play(Cue cue) {
        if (!available || volume == 0 || worker.isShutdown()) return;
        worker.execute(() -> {
            if (!available) return;
            try {
                Clip clip = clips.get(cue);
                if (clip == null) {
                    AudioFormat format = new AudioFormat(22050, 16, 1, true, false);
                    byte[] samples = synthesize(cue);
                    clip = AudioSystem.getClip();
                    clip.open(format, samples, 0, samples.length);
                    clips.put(cue, clip);
                }
                clip.stop();
                clip.setFramePosition(0);
                clip.start();
            } catch (LineUnavailableException | RuntimeException ex) {
                available = false;
            }
        });
    }

    private byte[] synthesize(Cue cue) {
        int count = 22050 * cue.ms / 1000;
        byte[] data = new byte[count * 2];
        double phase = 0;
        double amplitude = 4100 * volume / 100.0;
        for (int i = 0; i < count; i++) {
            double u = i / (double) count;
            double hz = cue.first + u * (cue.last - cue.first);
            phase += Math.PI * 2 * hz / 22050;
            double gain = Math.min(1, u * 22) * Math.pow(1 - u, 2.5);
            int sample = (int)(amplitude * gain * (Math.sin(phase) + .21 * Math.sin(phase * 2.03)));
            data[2 * i] = (byte)sample;
            data[2 * i + 1] = (byte)(sample >> 8);
        }
        return data;
    }

    @Override public void close() {
        worker.execute(() -> clips.values().forEach(Clip::close));
        worker.shutdown();
    }
}
