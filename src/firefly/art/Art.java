package firefly.art;

import firefly.data.Branch;
import firefly.data.EnemyType;
import firefly.data.Mechanism;
import firefly.data.SpiritType;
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
    private enum Actor { SENTINEL, SHIELD, HUNTER, LANTERN, SEAL }
    private static final ConcurrentHashMap<Frame, BufferedImage> SPRITES = new ConcurrentHashMap<>();

    public static BufferedImage field(Stage stage) {
        return field(stage, 0);
    }

    public static BufferedImage field(Stage stage, int lantern) {
        return new Landscape(stage).image(Lantern.of(lantern));
    }

    public static void tree(Graphics2D g, int x, int y, double size) {
        Brush p = new Brush(g);
        p.push(x, y, size / 100);
        Grove.pine(p, Grove.colors(1), .86);
        p.dispose();
    }

    public static void cottage(Graphics2D g, int x, int y, double size) {
        cottage(g, x, y, size, 0);
    }

    public static void cottage(Graphics2D g, int x, int y, double size, int lantern) {
        Lantern house = Lantern.of(lantern);
        Brush p = new Brush(g);
        p.push(x, y, size / 256);
        house.draw(p);
        p.dispose();
    }

    public static String lanternName(int id) {
        return Lantern.of(id).title;
    }

    /** 展柜中的灯屋沿用地图的造型。只移动整座微缩景观，光点在外层闪烁。 */
    public static void lantern(Graphics2D g, int id, int cx, int cy, int size, double time) {
        Lantern house = Lantern.of(id);
        BufferedImage image = SPRITES.computeIfAbsent(new Frame(Actor.LANTERN, id, pixels(g, size)),
                key -> raster(key.pixels(), p -> {
                    p.push(0, 0, 85.0 / 256);
                    house.draw(p);
                    p.pop();
                }));
        double phase = time * 2.1 + id;
        show(g, image, cx, cy + size * .021 * Math.sin(phase), size, false);
        Brush p = new Brush(g);
        p.push(cx, cy, size / 100.0);
        p.star(-36, -22, 3 + 1.5 * Math.cos(phase * 1.7), house.light);
        p.star(34, -29, 2.7 + 1.2 * Math.sin(phase * 1.3), LIGHT);
        p.dispose();
    }

    public static void trialSeal(Graphics2D g, int map, int cx, int cy, int size) {
        BufferedImage image = SPRITES.computeIfAbsent(new Frame(Actor.SEAL, map, pixels(g, size)),
                key -> raster(key.pixels(), p -> TrialSeal.draw(p, map)));
        show(g, image, cx, cy, size, false);
    }

    public static void slot(Graphics2D g, int x, int y, boolean highlight) {
        BufferedImage image = SPRITES.computeIfAbsent(new Frame(null, highlight ? 1 : 0, 120),
                key -> raster(key.pixels(), p -> pad(p, highlight)));
        show(g, image, x, y, 70, false);
    }

    /** 机关位置由界面统一换算，地图本身不保留装置图层。待命一帧，运转六帧循环。 */
    public static void mechanism(Graphics2D g, Mechanism.Kind kind, int x, int y,
                                 int size, double time, boolean active) {
        int frame = active ? 1 + Math.floorMod((int) (time * 12), 6) : 0;
        BufferedImage image = SPRITES.computeIfAbsent(new Frame(kind, frame, pixels(g, size)),
                key -> raster(key.pixels(), p -> Machinery.draw(p, kind, frame)));
        show(g, image, x, y, size, false);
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

    /** 守护灵朝右绘制。翼、尾和四肢有各自的节拍，相同姿态共享位图。 */
    public static void spirit(Graphics2D g, SpiritType type, int x, int y, int size,
                              double time, boolean flip, boolean moving) {
        double cycle = time * (moving ? 9 : 4) + type.ordinal() * 2;
        int frame = Math.floorMod((int) Math.round(cycle * Spirits.POSES / (2 * Math.PI)), Spirits.POSES);
        int variant = moving ? Spirits.POSES + frame : frame;
        BufferedImage image = SPRITES.computeIfAbsent(new Frame(type, variant, pixels(g, size)),
                key -> raster(key.pixels(), p -> Spirits.draw(p, type, frame, moving)));
        double lift = size * (moving ? .024 : .033) * Math.sin(cycle);
        show(g, image, x, y + lift, size, flip);
    }

    public static void tower(Graphics2D g, TowerType type, int level, int x, int y,
                             double size, double time, boolean flip) {
        tower(g, type, level, x, y, size, time, flip, null);
    }

    /** 以进阶枚举作为缓存键，保证同一座塔的两个三级造型不会相互覆盖。 */
    public static void tower(Graphics2D g, TowerType type, int level, int x, int y,
                             double size, double time, boolean flip, Branch branch) {
        Enum<?> identity = branch == null ? type : branch;
        BufferedImage image = SPRITES.computeIfAbsent(new Frame(identity, level, pixels(g, size)),
                key -> raster(key.pixels(), p -> Guardians.draw(p, type, level, branch)));
        double sway = type == TowerType.CAMP ? 0 : Math.sin(time * 3.4 + type.ordinal() * 1.7);
        show(g, image, x, y + sway * size * .015, size, flip);
    }

    /** 步兵挥剑、盾兵举盾、猎手拉弓。姿态只有五帧，不会用时间戳生成新缓存。 */
    public static void guard(Graphics2D g, int x, int y, double size,
                             double time, boolean fighting, Branch branch) {
        Actor actor = branch == Branch.SHIELD ? Actor.SHIELD :
                branch == Branch.HUNTER ? Actor.HUNTER : Actor.SENTINEL;
        double beat = Math.sin(time * (fighting ? 11 : 5) + x * .035);
        int frame = fighting ? 3 + (int) Math.round(2 * beat) : 0;
        BufferedImage image = SPRITES.computeIfAbsent(new Frame(actor, frame, pixels(g, size)),
                key -> raster(key.pixels(), p -> WatchPost.guard(p, branch, frame)));
        show(g, image, x, y + size * .035 * beat, size, false);
    }

    public static void enemy(Graphics2D g, EnemyType type, int x, int y, double size,
                             double time, boolean flip) {
        boolean flyer = type.flying();
        boolean moving = flyer || type == EnemyType.DRUM || type == EnemyType.WISP
                || type == EnemyType.RAM || type == EnemyType.WICK;
        // 蛾皇翼幅比月光蛾大，拍翼周期更长。苔甲犀的步速则更快。
        double cycle = time * switch (type) {
            case BOSS -> 4;
            case BAT, MOTH -> 13;
            case RAM -> 11;
            default -> 7;
        };
        int wing = moving ? (int) Math.round(2 * Math.cos(cycle)) : 0;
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
