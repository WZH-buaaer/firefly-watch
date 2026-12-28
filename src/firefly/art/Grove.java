package firefly.art;

import java.awt.Shape;
import java.awt.geom.Path2D;

import static firefly.art.Brush.*;

/** 关卡的地面、草木、灯火与路面色板。 */
final class Grove {
    record Palette(int floor, int grass, int shade, int pine, int leaf, int rim, int bloom,
                   int soil, int sand) { }

    static Palette colors(int id) {
        return switch (id) {
            case 2 -> new Palette(0x51394A, 0x916249, 0x321F3A, 0x672D47,
                    0xBC5044, 0xFFB955, 0xFFD779, 0x935952, 0xF1B674);
            case 3 -> new Palette(0x2B365D, 0x597DB3, 0x151D43, 0x273D77,
                    0x4781A1, 0xC0F9FE, 0xE5B1FF, 0x646599, 0xB0BDDF);
            case 4 -> new Palette(0x201D42, 0x455483, 0x1A1538, 0x31316D,
                    0x795299, 0xF8ABED, 0x9EFCF6, 0x84608C, 0xD2A3C9);
            case 5 -> new Palette(0x16334A, 0x286266, 0x172137, 0x154856,
                    0x258779, 0x78DBB6, 0xFFD269, 0xB16D4F, 0xE8B274);
            case 6 -> new Palette(0x106287, 0x218C95, 0x123251, 0x185475,
                    0x268E78, 0x8FE0B3, 0xA1FAFA, 0xA47D69, 0xECC491);
            case 7 -> new Palette(0x211A34, 0x46324A, 0x130F27, 0x392B45,
                    0x5F5071, 0xB25A55, 0xFF9054, 0x975947, 0x846B79);
            default -> new Palette(0x153943, 0x338269, 0x0D2136, 0x134452,
                    0x22705E, 0x87C478, 0xF8DA6B, 0x855A50, 0xD69B69);
        };
    }

    /** 树根在原点，向上生长 100 个单位。 */
    static void pine(Brush p, Palette c, double light) {
        int middle = mix(c.pine, c.leaf, light);
        int edge = mix(c.leaf, c.rim, light * .69);
        p.wash(oval(0, -2, 35, 10), 0x08172D, 115);
        p.solid(poly(-8, -36, 7, -36, 8, -8, 13, -1, -14, -1, -8, -9), 0x543644, 2.8);
        p.stroke(-4, -5, -3, -21, 0x996256, 2.4);
        p.stroke(7, -5, 2, -11, 0x2B2035, 2);
        for (int layer = 0; layer < 3; layer++) {
            double scale = 1.0 - layer * .197;
            p.push(0, -22 - layer * 21, scale);
            p.g.scale(1, (1 + layer * .145));
            Shape branches = curve(0, -45, 14, -18, 36, -5,
                    34, 0, 21, 0, 20, 6, 6, 3, -2, 11, -11, 3,
                    -22, 8, -25, -1, -34, 1, -36, -6, -12, -20, 0, -45);
            p.solid(branches, c.shade, 3.1);
            p.fill(curve(-1, -43, 13, -18, 31, -7, 26, -4, 19, -6,
                    15, -1, 5, -6, 1, 0, -7, -4, -15, 0, -22, -8,
                    -26, -5, -32, -7, -13, -19, -1, -43), middle);
            p.fill(curve(-1, -41, 4, -24, 17, -13, 11, -11, 1, -15,
                    -4, -8, -11, -13, -19, -9, -26, -9, -12, -20, -1, -41), edge);
            p.stroke(-22, -10, -15, -16, mix(edge, c.rim, .74), 2.5);
            p.stroke(12, -11, 17, -8, middle, 2.3);
            p.stroke(-10, -6, -5, -10, middle, 2.6);
            p.pop();
        }
    }

    static void shrub(Brush p, Palette c) {
        p.wash(oval(0, 0, 24, 7), 0x091429, 136);
        p.solid(curve(-24, -5, -25, -15, -16, -15, -13, -27, 2, -22,
                16, -27, 16, -13, 31, -11, 21, 0, 7, 7, -8, 2,
                -22, 4, -24, -5), c.pine, 2.4);
        p.fill(curve(-21, -8, -20, -15, -13, -12, -11, -25, 2, -19,
                13, -23, 14, -11, 24, -10, 19, -4, 9, -9, 2, -4,
                -5, -12, -9, -6, -16, -10, -21, -8), c.leaf);
        p.stroke(curve(-13, -14, -9, -23, 1, -18), c.rim, 2.5);
        p.spot(6, -16, 1.8, c.rim);
        p.spot(12, -7, 2, c.bloom);
        p.spot(8, -9, 1.5, c.bloom);
    }

    static void groundCover(Brush p, Palette c, int variant) {
        switch (variant) {
            case 0 -> {
                p.wash(oval(0, 0, 13, 3), INK, 103);
                mushroom(p, 4, 0, 1);
                mushroom(p, -6, 2, .6);
            }
            case 1 -> {
                p.solid(poly(-13, -4, -9, -12, 1, -16, 8, -13, 14, -2,
                        7, 2, -9, 1), 0x39465B, 2.3);
                p.fill(poly(-11, -5, -8, -11, 1, -14, 6, -11, 1, -3), 0x728997);
                p.stroke(-6, -10, -1, -12, 0xA4BBB6, 2);
                p.fill(poly(7, -10, 3, -2, 12, -3), 0x23334B);
            }
            case 2 -> {
                for (int i = -2; i <= 2; i++) {
                    p.push(i, 0, (i % 2 == 0) ? .78 : 1);
                    p.rotate(i * .54);
                    Path2D leaf = curve(0, 0, -7, -8, 0, -18, 7, -9, 0, 0);
                    p.fill(leaf, c.leaf);
                    p.stroke(0, -3, 0, -13, c.rim, 1.7);
                    p.pop();
                }
            }
            default -> {
                p.stroke(-4, 0, -6, -9, c.leaf, 2.5);
                p.stroke(0, 0, 1, -13, c.leaf, 2.5);
                p.stroke(3, 0, 7, -6, c.leaf, 2.5);
                p.spot(-6, -9, 2.1, c.bloom);
                p.spot(1, -13, 2.6, c.bloom);
                p.spot(7, -6, 1.9, c.bloom);
            }
        }
    }

    private static void mushroom(Brush p, int x, int y, double size) {
        p.push(x, y, size);
        p.solid(oval(0, -5, 3.5, 6.5), 0xFFCA85, 2);
        p.solid(curve(-9, -10, -8, -18, 0, -18, 7, -18, 9, -10,
                5, -6, -9, -10), 0xE0764F, 2.1);
        p.spot(-3, -14, 2, LIGHT);
        p.spot(4, -12, 1.4, LIGHT);
        p.pop();
    }
}
