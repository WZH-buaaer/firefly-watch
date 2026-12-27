package firefly.ui;

import firefly.sound.ForestMusic;
import java.io.InputStream;
import javax.sound.sampled.*;

public final class MusicTest {
    public static void main(String[] args) throws Exception {
        if (ForestMusic.class.getResource("/audio/lantern.wav") == null) {
            throw new AssertionError("JAR 没有打包音频资源");
        }
        try (InputStream stream = ForestMusic.stream();
             AudioInputStream pcm = AudioSystem.getAudioInputStream(stream)) {
            AudioFormat fmt=pcm.getFormat();
            double seconds=pcm.getFrameLength()/fmt.getFrameRate();
            if (fmt.getChannels()!=1 || fmt.getSampleSizeInBits()!=16 || seconds<59 || seconds>61) {
                throw new AssertionError("音轨格式或长度异常");
            }
            byte[] bytes=pcm.readAllBytes();
            double power=0;
            for(int i=0;i<bytes.length;i+=2) {
                int sample=(bytes[i] & 255) | bytes[i+1]<<8;
                power+=sample*sample;
            }
            int first=(bytes[0]&255) | bytes[1]<<8;
            int last=(bytes[bytes.length-2]&255) | bytes[bytes.length-1]<<8;
            if (power<10000.0*bytes.length || Math.abs(first-last)>1000) {
                throw new AssertionError("音轨静音或接缝异常");
            }
            System.out.printf("MusicTest passed: %.3f s, seam delta %d%n",seconds,Math.abs(first-last));
        }
    }
}
