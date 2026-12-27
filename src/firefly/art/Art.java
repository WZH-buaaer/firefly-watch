package firefly.art;

import firefly.data.EnemyType;
import firefly.data.Stage;
import firefly.data.TowerType;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import static firefly.art.Brush.*;

/** 场景渲染入口。只读游戏对象；弹跳等动画由外部传入的显示时间决定。 */
public final class Art {
    private Art() { }

    // 逻辑宽度为 100，四周多留少量空间给描边与光晕。
    private record Frame(Enum<?> type, int variant, int pixels) { }
    private static final ConcurrentHashMap<Frame, BufferedImage> SPRITES = new ConcurrentHashMap<>();

    public static BufferedImage field(Stage stage) {
        return new Landscape(stage).image();
    }

    public static void tree(Graphics2D g, int x, int y, double size) {
        Brush p = new Brush(g);
        p.push(x, y, size / 100);
        Grove.pine(p, Grove.colors(1), .86);
        p.dispose();
    }

    public static void cottage(Graphics2D g, int x, int y, double size) {
        Brush p = new Brush(g);
        p.push(x, y, size / 256);
        Beacon.draw(p);
        p.dispose();
    }

    public static void slot(Graphics2D g, int x, int y, boolean highlight) {
        BufferedImage image = SPRITES.computeIfAbsent(new Frame(null, highlight ? 1 : 0, 120),
                key -> raster(key.pixels(), p -> pad(p, highlight)));
        show(g, image, x, y, 70, false);
    }

    private static void pad(Brush p, boolean highlight) {
        int rim = highlight ? 0xFFE17B : 0xD9B96E;
        int inner = highlight ? 0x39856B : 0x294953;
        p.wash(oval(0, 6, 46, 42), 0x05132B, 130);
        if (highlight) p.glow(0, 0, 62, GOLD, 210);
        p.solid(oval(0, 2, 42, 40), 0x273044, 4);
        p.solid(oval(0, -2, 41, 38), rim, 3);
        p.solid(oval(0, -2, 34, 31), inner, 2.5);
        p.stroke(oval(0, -2, 29, 26), mix(rim, inner, .60), 1.5);
        for (int side : new int[] {-1, 1}) {
            p.spot(37.5 * side, -2, 2, INK);
            p.spot(0, -2 + 34 * side, 2, INK);
        }
        p.stroke(-12, -1, 12, -1, INK, 9);
        p.stroke(0, -13, 0, 11, INK, 9);
        p.stroke(-12, -2, 12, -2, LIGHT, 6.2);
        p.stroke(0, -14, 0, 10, LIGHT, 6.2);
    }

    public static void tower(Graphics2D g, TowerType type, int level, int x, int y,
                             double size, double time, boolean flip) {
        BufferedImage image = SPRITES.computeIfAbsent(new Frame(type, level, pixels(g, size)),
                key -> raster(key.pixels(), p -> Guardians.draw(p, type, level)));
        double sway = Math.sin(time * 3.4 + type.ordinal() * 1.7);
        show(g, image, x, y + sway * size * .015, size, flip);
    }

    public static void enemy(Graphics2D g, EnemyType type, int x, int y, double size,
                             double time, boolean flip) {
        boolean flyer = type == EnemyType.MOTH || type == EnemyType.BAT;
        double cycle = time * (flyer ? 13 : type == EnemyType.BOSS ? 4 : 7);
        int wing = flyer ? (int) Math.round(2 * Math.cos(cycle)) : 0;
        BufferedImage image = SPRITES.computeIfAbsent(new Frame(type, wing, pixels(g, size)),
                key -> raster(key.pixels(), p -> Intruders.draw(p, type, wing)));
        double lift = size * (flyer ? .055 : .04) * Math.sin(cycle);
        show(g, image, x, y + lift, size, flip);
    }

    // 仅缓存四个常用分辨率，避免拖动窗口时创建大量不同大小的位图。
    private static int pixels(Graphics2D g, double size) {
        double width = size * 1.25 * Math.abs(g.getTransform().getScaleX());
        if (width <= 47) return 48;
        if (width <= 78) return 74;
        return width <= 132 ? 120 : 224;
    }

    /** 超采样后缩小，保证小图标的轮廓清晰；随后每帧仅做一次缩放绘制。 */
    private static BufferedImage raster(int pixels, Consumer<Brush> painter) {
        int side = 2 * pixels;
        BufferedImage full = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = full.createGraphics();
        Brush brush = new Brush(g);
        g.dispose();
        brush.push(pixels, pixels, side / 125.0);
        painter.accept(brush);
        brush.dispose();
        BufferedImage result = new BufferedImage(pixels, pixels, BufferedImage.TYPE_INT_ARGB_PRE);
        g = result.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(full, 0, 0, pixels, pixels, null);
        g.dispose();
        return result;
    }

    private static void show(Graphics2D original, BufferedImage image, double x, double y,
                             double size, boolean flip) {
        Graphics2D g = (Graphics2D) original.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.translate(x, y);
        int side = image.getWidth();
        double units = size * 1.25 / side;
        g.scale(flip ? -units : units, units);
        g.drawImage(image, -side / 2, -side / 2, null);
        g.dispose();
    }
}
