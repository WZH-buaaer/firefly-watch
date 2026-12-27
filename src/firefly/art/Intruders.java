package firefly.art;

import firefly.data.EnemyType;
import java.awt.Shape;

import static firefly.art.Brush.*;

/** 入侵者按同一包围盒绘制，飞行怪有五帧拍翼动作。 */
final class Intruders {
    private static final int DARK = 0x201738;
    private static final int VIOLET = 0x7850BE;
    private static final int PINK = 0xF566AA;
    private static final int AQUA = 0x92FFDF;

    static void draw(Brush p, EnemyType type, int wing) {
        p.wash(oval(0, 32, type == EnemyType.BAT ? 22 : 34, 9), 0x301831, 91);
        switch (type) {
            case SLIME -> slime(p);
            case BAT -> bat(p, wing);
            case SHELL -> shell(p);
            case MOTH -> moth(p, wing);
            case SHAMAN -> shaman(p);
            case BOSS -> boss(p);
        }
    }

    private static void eyes(Brush p, double x, double y, int color) {
        p.push(x, y, 1);
        for (int side : new int[]{1, -1}) {
            p.push(side * 11, 0, 1);
            p.rotate(side * .23);
            p.fill(oval(0, 0, 4.4, 7.3), color);
            p.spot(-1.3, -3, 1.7, 0xFFFFFF);
            p.pop();
        }
        p.pop();
    }

    private static void slime(Brush p) {
        p.solid(curve(4, -28, 32, -27, 38, 9, 46, 28, 22, 32,
                -18, 41, -38, 24, -46, 13, -32, 0, -20, -26, 4, -28), VIOLET, 5);
        p.fill(curve(-33, 13, -17, -24, 3, -25, 25, -25, 33, 4,
                19, 21, -4, 20, -22, 26, -33, 13), 0xAC68EB);
        p.fill(oval(1, -10, 18, 12), 0xC58AF6);
        p.stroke(curve(-19, -6, -13, -15, -7, -15), 0xF4C8FE, 5);
        p.spot(-24, 1, 2.8, 0xF4C8FE);
        p.solid(curve(4, -27, 6, -41, 18, -41, 24, -34, 4, -27), 0xE493FF, 3.8);
        eyes(p, 10, 4, DARK);
        p.stroke(curve(7, 18, 10, 14, 14, 18), DARK, 3.4);
        p.fill(oval(-10, 11, 6, 3), PINK);
        p.fill(oval(28, 11, 4, 3), PINK);
    }

    private static void bat(Brush p, int wing) {
        for (int side : new int[]{1, -1}) {
            p.push(15 * side, -6, 1);
            if (side < 0) p.mirror();
            p.rotate(.27 * wing);
            p.solid(curve(1, 0, 14, -28, 40, -22,
                    30, -11, 34, 5, 25, -1, 19, 13,
                    16, 7, 6, 17, -4, 15, 1, 0), 0x603974, 4.6);
            p.fill(curve(7, 0, 21, -15, 32, -17, 27, -8, 28, -1,
                    21, -6, 16, 6), 0xE85592);
            p.pop();
        }
        p.solid(curve(-24, -4, -30, -25, -23, -33, -14, -31, -7, -22,
                1, -24, 10, -21, 15, -31, 24, -30, 28, -18, 23, -3,
                33, 19, 4, 23, -29, 24, -24, -4), 0x3F265A, 5);
        p.fill(oval(2, -7, 17, 13), 0x65337E);
        p.fill(poly(-22, -26, -13, -18, -20, -13), PINK);
        p.fill(poly(20, -24, 14, -17, 21, -12), PINK);
        eyes(p, 3, -3, 0xFFE677);
        p.fill(poly(-5, 7, 0, 16, 3, 7, 5, 15, 11, 7), 0xFFFFE9);
    }

    private static void shell(Brush p) {
        for (int x = -23; x < 35; x += 20) {
            p.solid(oval(x, 28, 9, 7), 0x564457, 4.8);
        }
        p.solid(curve(-44, 17, -40, -26, -11, -32, 27, -39, 36, 13,
                21, 30, -44, 17), 0x45619A, 5);
        p.fill(curve(-40, 8, -31, -28, -9, -29, 8, -27, 12, -16,
                -7, -8, -10, 10), 0x809ECD);
        p.stroke(curve(-32, -10, -23, -25, -10, -23), 0xCADDF4, 5);
        p.stroke(curve(-15, -31, -1, -19, -7, 15), DARK, 5.2);
        p.stroke(curve(2, -31, 18, -13, 14, 10), DARK, 5.2);
        p.solid(curve(-44, 5, -8, 10, 15, 5, 22, 17, 14, 22,
                -24, 28, -44, 18, -50, 9, -44, 5), 0xC1795D, 4.5);
        for (int x : new int[]{-35, -19, -4}) p.spot(x, 14, 3.6, GOLD);
        p.solid(oval(22, 9, 21, 19), 0x322844, 4.4);
        eyes(p, 24, 10, 0xFE9F63);
        p.solid(curve(1, 1, 9, -21, 25, -16, 40, -17, 46, -2,
                25, -1, 22, 5, 13, 0, 1, 1), 0x809ECD, 4);
        p.stroke(14, -9, 24, -12, 0xC8DFF4, 4);
    }

    private static void moth(Brush p, int wing) {
        p.glow(0, 0, 56, AQUA, 169);
        for (int side : new int[]{-1, 1}) {
            p.push(side * 10, -3, 1);
            if (side < 0) p.mirror();
            p.rotate(wing * .17);
            p.solid(curve(3, 4, 39, -6, 32, 26, 30, 32, 14, 25, 5, 21, 3, 4), 0x3EBCB6, 4);
            p.solid(curve(1, -4, 9, -35, 31, -34, 49, -35, 40, -10,
                    39, 5, 6, 9, 3, 0, 1, -4), 0x7EEFD6, 4.2);
            p.fill(curve(5, 0, 26, -30, 37, -29, 40, -9, 5, 0), 0xDAFFEE);
            p.star(25, -13, 8, 0x3984A0);
            p.stroke(10, 11, 24, 18, AQUA, 4.4);
            p.pop();
        }
        p.solid(oval(0, 9, 12, 17), 0xFFD075, 4.2);
        p.solid(oval(0, -5, 19, 18), 0x263F62, 4);
        p.push(2, -3, .76);
        eyes(p, 0, 0, LIGHT);
        p.pop();
        for (int side : new int[]{-1, 1}) {
            p.stroke(6 * side, -18, 12 * side, -30, DARK, 4.5);
            p.spot(12 * side, -32, 4, GOLD);
        }
    }

    private static void shaman(Brush p) {
        p.solid(curve(-28, -2, -32, 19, -42, 28, -28, 27, -23, 36,
                -11, 28, -4, 36, 8, 27, 21, 35, 22, 23, 28, 19,
                19, 8, 20, -6, -8, 5, -28, -2), 0x4C2F77, 4.6);
        p.stroke(-19, 16, -24, 24, VIOLET, 5);
        p.stroke(2, 14, 9, 27, VIOLET, 5);
        Shape hood = curve(-33, -12, -23, -38, -7, -43, 13, -36, 23, -13,
                33, 9, -2, 12, -40, 10, -33, -12);
        p.solid(hood, VIOLET, 4.6);
        p.stroke(-25, -15, -12, -33, 0xC58BEE, 5.2);
        p.solid(oval(-1, -3, 19, 14), DARK, 3.4);
        p.star(-4, -25, 7, GOLD);
        eyes(p, -1, -4, AQUA);
        p.solid(poly(-11, 13, -3, 10, 7, 14, -2, 26), GOLD, 3.2);
        p.stroke(26, 32, 35, -20, INK, 10);
        p.stroke(26, 32, 35, -20, 0xA7745F, 4.6);
        p.solid(oval(36, -20, 13, 13), 0x2DA97C, 4);
        p.glow(36, -20, 25, AQUA, 167);
        p.stroke(29, -20, 43, -20, 0xEDFFF0, 4);
        p.stroke(36, -27, 36, -13, 0xEDFFF0, 4);
    }

    private static void boss(Brush p) {
        p.solid(curve(-38, -2, -33, -21, -3, -24, 34, -28, 40, 3,
                54, 39, 23, 37, -2, 48, -19, 38, -51, 43, -38, -2), 0x46255F, 4.1);
        p.fill(oval(0, 4, 33, 27), 0x7740A3);
        p.fill(oval(3, 4, 26, 19), DARK);
        for (int side : new int[]{-1, 1}) {
            p.push(0, 0, 1);
            if (side < 0) p.mirror();
            p.solid(curve(25, -2, 53, -5, 47, -36, 40, -20, 24, -23,
                    18, -14, 25, -2), 0xD7905D, 3.7);
            p.stroke(31, -12, 42, -21, LIGHT, 3.5);
            p.solid(curve(24, 31, 22, 13, 34, 11, 45, 9, 50, 26,
                    38, 34, 24, 31), VIOLET, 3.8);
            p.stroke(31, 17, 39, 15, 0xCA89FE, 3.5);
            p.pop();
        }
        p.solid(poly(-22, -15, -29, -40, -11, -32, 0, -49, 11, -32,
                29, -40, 22, -15, 0, -19), GOLD, 4);
        p.solid(poly(-7, -28, 0, -37, 7, -28, 0, -19), PINK, 2.8);
        p.stroke(-13, -3, -5, 2, GOLD, 5);
        p.stroke(11, 2, 19, -3, GOLD, 5);
        p.fill(poly(-5, 12, 0, 18, 3, 12, 6, 18, 11, 12), LIGHT);
        p.stroke(curve(-21, 24, 4, 35, 23, 22), 0xD24673, 7);
        p.solid(oval(3, 29, 6.5, 6.5), GOLD, 2.7);
    }
}
