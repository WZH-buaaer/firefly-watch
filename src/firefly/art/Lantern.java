package firefly.art;

import java.awt.Shape;
import static firefly.art.Brush.*;

/** 灯屋外观共用灯屋中心和门阶位置，不改变敌人的终点。 */
enum Lantern {
    HEARTH("流萤灯屋", 0xFFB843),
    SPROUT("青芽树屋", 0x76FFBA),
    MOON("霜月灯塔", 0x73EEFF),
    CROWN("星翼王庭", 0xFFADDC);

    final String title;
    final int light;

    private static final Lantern[] HOUSES = values();
    private static final int[] SIDES = {-1, 1};
    private static final int BRASS = 0xA05543;
    private static final int HONEY = 0xFFDF80;

    Lantern(String title, int light) {
        this.title = title;
        this.light = light;
    }

    static Lantern of(int id) {
        if (id < 0 || id >= HOUSES.length) throw new IllegalArgumentException("未知灯屋外观");
        return HOUSES[id];
    }

    void draw(Brush p) {
        if (this == HEARTH) {
            Beacon.draw(p);
            return;
        }
        p.wash(oval(0, 106, 99, 17), 0x060D26, 172);
        p.glow(0, -7, 124, light, 102);
        switch (this) {
            case SPROUT -> tree(p);
            case MOON -> lighthouse(p);
            case CROWN -> palace(p);
            default -> throw new AssertionError(this);
        }
    }

    /** 树根、门、悬挂的果灯与重叠叶片。 */
    private void tree(Brush p) {
        p.solid(curve(-57, -43, -35, 74, -87, 99, 0, 143, 87, 99,
                38, 64, 57, -43, 0, -79, -57, -43), 0x804153, 6);
        p.fill(curve(-45, -24, -29, 69, -67, 99, -19, 114, 45, 105,
                23, 26, 37, -28), 0xD57A46);
        p.fill(curve(-34, -14, -22, 77, -41, 98, -9, 110, 22, 103,
                16, 72, 20, -18), 0xF3B957);
        for (int side : SIDES) {
            reflect(p, side);
            p.stroke(curve(28, -1, 36, 39, 59, 74), 0x69344C, 6);
            p.stroke(curve(37, 42, 48, 57, 56, 56), 0x69344C, 4);
            p.stroke(curve(49, 41, 73, 6, 71, -20), INK, 21);
            p.stroke(curve(49, 41, 73, 6, 71, -20), 0x99504D, 12);
            p.stroke(77, -21, 77, 24, INK, 5);
            p.stroke(77, -21, 77, 24, GOLD, 2);
            p.solid(oval(77, 31, 11, 16), 0xFF912F, 4);
            p.spot(77, 32, 8, HONEY);
            p.glow(77, 32, 32, GOLD, 174);
            p.star(77, 32, 6, LIGHT);
            leaf(p, 40, 110, .82, .62);
            leaf(p, 61, 109, .73, 1.2);
            p.solid(oval(64, 92, 6, 6), 0xFF9161, 2.5);
            p.spot(75, 96, 4, GOLD);
            p.pop();
        }
        door(p, 0x275358, 0x77F2BF);
        // 由叶柄到叶尖绘制，叶尖向下的几片构成屋檐。
        p.stroke(curve(0, -58, -13, -86, 10, -108), INK, 14);
        p.stroke(curve(0, -58, -13, -86, 10, -108), 0x96E65A, 7);
        leaf(p, -4, -91, .74, -.99);
        leaf(p, 1, -96, .77, .96);
        p.solid(curve(0, -84, 59, -88, 98, -20, 60, 4, 0, -3,
                -60, 4, -98, -20, -59, -88, 0, -84), 0x164650, 5);
        for (int side : SIDES) {
            reflect(p, side);
            leaf(p, 16, -66, 1.56, 2.05);
            leaf(p, 10, -57, 1.15, 2.53);
            leaf(p, -1, -78, 1.25, 2.03);
            p.pop();
        }
        leaf(p, 0, -81, 1.2, Math.PI);
        p.solid(oval(0, 8, 36, 36), 0x683A43, 5);
        p.solid(oval(0, 8, 29, 29), GOLD, 3.5);
        p.solid(oval(0, 8, 24, 24), 0x45D8A3, 3.2);
        p.spot(0, 8, 18, 0xCCFFAD);
        p.stroke(-23, 8, 23, 8, 0x164650, 4);
        p.stroke(0, -15, 0, 31, 0x164650, 4);
        shine(p, 0, 8);
    }

    private static void leaf(Brush p, int x, int y, double size, double turn) {
        p.push(x, y, size);
        p.rotate(turn);
        p.solid(curve(0, 0, -26, -21, 0, -56, 30, -24, 0, 0), 0x138469, 4);
        p.fill(curve(-1, -6, -21, -24, 0, -51, -3, -29, -1, -6), 0x60CF63);
        p.stroke(curve(-6, -23, -7, -31, -2, -40), 0xC7F577, 3.3);
        p.stroke(0, 0, 3, -25, 0x194C51, 2);
        p.pop();
    }

    /** 上层玻璃灯室，下层为冰石砌成的塔身。 */
    private void lighthouse(Brush p) {
        p.solid(poly(-43, 8, 43, 8, 64, 108, -64, 108), 0x425598, 6);
        p.fill(poly(-39, 10, 16, 10, 36, 105, -57, 105), 0x86C5EC);
        p.fill(poly(-26, 8, 2, 8, 10, 104, -43, 104), 0xD2FFFF);
        for (int i = 0; i < 4; i++) {
            int y = 40 + 17 * i, w = 46 + i * 3;
            p.stroke(-w, y, w, y, 0x426AA2, 3);
            p.stroke(w - 11 - (i % 2) * 23, y, w - 9 - (i % 2) * 23, y + 16, 0x426AA2, 3);
        }
        p.solid(poly(-62, 93, 62, 93, 71, 110, -71, 110), 0x43619A, 5);
        p.stroke(-62, 99, 62, 99, 0xBCFAFF, 4);
        door(p, 0x423573, 0x89F7FF);
        for (int side : SIDES) {
            reflect(p, side);
            ice(p, 53, 111, 1.1, .25);
            ice(p, 70, 113, .8, .83);
            p.pop();
        }
        p.solid(poly(-49, -58, 49, -58, 49, 18, -49, 18), 0x2E66B8, 6);
        p.fill(poly(-36, 18, -33, -55, 33, -55, 36, 18), 0x5ADBFF);
        p.glow(0, -16, 79, 0xC0FAFF, 212);
        for (int x : new int[]{-34, 34}) {
            p.stroke(x, -51, x, 12, 0x20416D, 7);
            p.stroke(x, -47, x, 9, LIGHT, 2.6);
        }
        p.solid(poly(-69, 5, -31, 12, 31, 12, 69, 5, 59, 25, 0, 34, -59, 25), 0x374079, 5);
        p.stroke(curve(-59, 14, 0, 30, 59, 14), 0xC0F9FF, 5);
        p.solid(curve(-69, -47, -39, -56, -35, -76, -24, -96, 0, -97,
                24, -96, 35, -76, 39, -56, 69, -47, 0, -33, -69, -47), 0x3854AA, 5);
        p.fill(curve(-52, -49, -41, -55, -32, -75, -18, -95, 0, -92,
                -20, -80, -12, -46), 0x6CA9FA);
        p.stroke(curve(-44, -57, -31, -84, -14, -86), 0xB4FBFF, 5);
        p.stroke(curve(-59, -47, 0, -38, 59, -47), 0xCAFFFF, 4);
        for (int side : SIDES) {
            reflect(p, side);
            p.solid(poly(45, -44, 61, -46, 57, -20), 0xAFFDFF, 3);
            p.pop();
        }
        p.solid(poly(-12, -97, 0, -123, 12, -97, 0, -86), light, 4);
        p.star(0, -102, 9, LIGHT);
        p.push(0, -18, 1);
        p.rotate(-.48);
        p.solid(curve(5, -23, -18, 4, 22, 7, 14, 28, -6, 23,
                -26, 19, -23, -5, -19, -24, 5, -23), HONEY, 3.5);
        p.pop();
        p.star(10, -29, 9, LIGHT);
        p.glow(0, -17, 57, LIGHT, 110);
    }

    private static void ice(Brush p, int x, int y, double scale, double tilt) {
        p.push(x, y, scale);
        p.rotate(tilt);
        p.solid(poly(-10, 0, -15, -37, 0, -56, 15, -37, 10, 0), 0x4571C5, 4);
        p.fill(poly(-8, -3, -12, -36, 0, -51, 4, -35, 2, -4), 0x62F0FF);
        p.fill(poly(-12, -36, 0, -51, 4, -35), LIGHT);
        p.pop();
    }

    /** 星庭的侧塔和翼片在主楼后方，正面金星窗保持明亮。 */
    private void palace(Brush p) {
        for (int side : SIDES) {
            reflect(p, side);
            p.solid(poly(40, -21, 83, -21, 89, 99, 40, 108), 0x7C326B, 5);
            p.fill(poly(46, -11, 70, -11, 73, 97, 48, 101), 0xDD6192);
            p.solid(curve(39, -19, 60, -44, 64, -75, 73, -40, 91, -22,
                    63, -11, 39, -19), 0x854EC3, 5);
            p.stroke(52, -25, 64, -54, 0xFD9BCC, 5);
            p.stroke(44, -20, 86, -22, HONEY, 4);
            p.spot(65, -74, 6, GOLD);
            p.star(65, -74, 8, LIGHT);
            p.solid(oval(67, 8, 7, 14), HONEY, 4);
            p.glow(67, 8, 23, GOLD, 160);
            p.solid(poly(42, 80, 91, 75, 89, 100, 41, 110), 0x503166, 5);
            p.stroke(54, 84, 86, 81, GOLD, 4);
            p.pop();
        }
        p.solid(poly(-46, -26, 46, -26, 54, 111, -54, 111), 0x342862, 6);
        p.fill(poly(-43, 0, 36, 0, 41, 106, -49, 106), 0x8A3B8C);
        p.fill(poly(-30, 0, 14, 0, 23, 108, -34, 108), 0xE46696);
        p.solid(curve(0, -101, 16, -80, 30, -72, 53, -57, 55, -29,
                0, -7, -55, -29, -53, -57, -30, -72, -16, -80, 0, -101), 0x673CA6, 6);
        p.fill(curve(-48, -33, -48, -55, 0, -94, 14, -64, 14, -24), 0xBA54BD);
        p.stroke(curve(-40, -44, -36, -57, -18, -69), 0xFFA6DC, 6);
        for (int side : SIDES) {
            reflect(p, side);
            p.stroke(curve(1, -90, 29, -59, 31, -31), HONEY, 4);
            p.stroke(42, 24, 46, 102, GOLD, 6);
            p.stroke(36, 24, 40, 102, BRASS, 3);
            for (int i = 0; i < 3; i++) {
                p.push(25, 16 + i * 11, 1 - i * .13);
                p.rotate(.23 * (2 - i));
                p.solid(curve(0, 0, 36, 7, 62, -19, 53, 17, 0, 18), 0xFFB75E, 4);
                p.fill(curve(6, 4, 34, 7, 57, -12, 38, 9, 6, 10), 0xFFF3AF);
                p.pop();
            }
            p.pop();
        }
        p.solid(curve(-61, -36, 0, -20, 61, -36, 48, -3, 0, -7, -48, -3, -61, -36),
                BRASS, 5);
        p.stroke(curve(-57, -32, 0, -18, 57, -32), HONEY, 5);
        p.solid(poly(-20, -85, -26, -111, -9, -102, 0, -123, 10, -102, 26, -111, 20, -85),
                GOLD, 4);
        p.stroke(-18, -88, 18, -88, BRASS, 3);
        p.solid(poly(0, -110, 7, -100, 0, -92, -7, -100), 0xFF4861, 3);
        p.solid(oval(0, 4, 39, 39), GOLD, 5);
        p.solid(oval(0, 4, 32, 32), 0x873A91, 4);
        p.solid(poly(0, -24, 9, -6, 29, -5, 13, 9, 17, 28, 0, 18,
                -17, 28, -13, 9, -29, -5, -9, -6), HONEY, 3);
        shine(p, 0, 3);
        door(p, 0x432754, GOLD);
    }

    private static void door(Brush p, int color, int light) {
        Shape arch = curve(-25, 108, -26, 65, -18, 58, 0, 40, 18, 58,
                26, 65, 25, 108, 0, 113, -25, 108);
        p.solid(arch, color, 9);
        p.stroke(arch, HONEY, 3.5);
        p.stroke(0, 56, 0, 107, INK, 3);
        p.solid(oval(0, 73, 11, 11), light, 3.5);
        p.stroke(0, 64, 0, 82, INK, 2.5);
        p.stroke(-9, 73, 9, 73, INK, 2.5);
        p.glow(0, 73, 25, light, 95);
        p.spot(10, 94, 3.8, HONEY);
        for (int i = 0; i < 2; i++) {
            int w = 27 + i * 5, y = 105 + i * 9;
            p.solid(poly(-w, y, w, y, w + 6, y + 9, -w - 6, y + 9), 0x804864, 4.5);
            p.stroke(-w, y + 3, w, y + 3, GOLD, 3);
        }
    }

    private void shine(Brush p, int x, int y) {
        p.glow(x, y, 65, light, 116);
        p.glow(x, y, 23, LIGHT, 169);
        p.star(x, y, 12, 0xFFFEEA);
    }

    private static void reflect(Brush p, int side) {
        p.push(0, 0, 1);
        if (side < 0) p.mirror();
    }
}
