package firefly.art;

import java.awt.*;
import java.awt.geom.*;

import static firefly.art.Brush.*;

/** 守护目标。地图和主菜单使用同一套坐标，在任意缩放下重绘。 */
final class Beacon {
    private static final int WOOD = 0x542D3F;
    private static final int COPPER = 0xEA8052;
    private static final int TILE = 0xB64B56;

    static void draw(Brush p) {
        p.wash(oval(0, 103, 94, 19), 0x030F23, 146);
        p.glow(0, -4, 148, 0xFFC655, 116);
        chimney(p);
        walls(p);
        door(p);
        canopy(p);
        window(p);
        roof(p);
        lantern(p);
        garden(p);
    }

    private static void chimney(Brush p) {
        p.solid(poly(31, -42, 43, -91, 60, -88, 54, -28), 0x573652, 4);
        p.fill(poly(33, -40, 45, -88, 52, -85, 46, -37), 0x9C5F60);
        p.solid(poly(39, -84, 40, -95, 66, -91, 64, -80), TILE, 3.8);
        p.stroke(43, -91, 61, -88, COPPER, 2.8);
        p.stroke(41, -70, 53, -68, WOOD, 2.3);
    }

    private static void walls(Brush p) {
        p.solid(curve(-59, -36, -51, 36, -70, 95, 0, 120, 70, 95,
                52, 40, 59, -36, 0, -32, -59, -36), 0x774053, 5);
        p.fill(curve(-56, -27, -54, 48, -66, 93, -6, 115, 46, 98,
                36, 32, 40, -27, -16, -18, -56, -27), 0xC76B50);
        p.fill(curve(-37, -16, -33, 43, -46, 95, -9, 107, 33, 98,
                23, 48, 28, -16, 0, -12, -37, -16), 0xF1A954);
        for (int side : new int[] { -1, 1 }) {
            p.push(0, 0, 1);
            if (side < 0) p.mirror();
            p.stroke(curve(36, -32, 32, 32, 49, 103), WOOD, 9);
            p.stroke(36, 0, 56, -23, WOOD, 6);
            p.stroke(43, 68, 62, 51, WOOD, 7);
            p.stroke(42, 74, 33, 96, WOOD, 6);
            p.stroke(49, 84, 63, 84, WOOD, 3);
            p.pop();
        }
        p.stroke(curve(-66, 91, 0, 110, 66, 91), WOOD, 8);
        p.solid(curve(-73, 90, -7, 110, 73, 90, 77, 97, 75, 105,
                -5, 129, -75, 105, -77, 98, -73, 90), 0x51425A, 4);
        p.stroke(curve(-69, 95, -6, 115, 68, 95), 0xA77A69, 3.8);
        for (int x : new int[] {-56, -34, 37, 63}) {
            int y = 104 - x * x / 440;
            p.stroke(x, y, x - 2, y + 10, INK, 3);
        }
    }

    private static void door(Brush p) {
        p.solid(curve(-25, 106, -26, 95, -25, 76, -22, 53, 1, 51,
                25, 54, 25, 76, 26, 94, 25, 106, 1, 111, -25, 106), WOOD, 4);
        p.fill(curve(-20, 103, -26, 58, 1, 58, 23, 59, 20, 103,
                1, 108, -20, 103), 0x34545F);
        for (int x = -12; x < 20; x += 8) {
            p.stroke(x, 63, x, 104, 0x203850, 2);
        }
        p.solid(oval(0, 74, 11, 11), GOLD, 3);
        p.stroke(-9, 74, 9, 74, WOOD, 2.8);
        p.stroke(0, 66, 0, 83, WOOD, 2.8);
        p.spot(12, 92, 4, GOLD);
        p.spot(11, 91, 1.7, LIGHT);
        p.solid(poly(-28, 111, 28, 111, 37, 124, -37, 124), 0x87656A, 4);
        p.stroke(-32, 121, 32, 121, 0xDCA577, 3.5);
        p.solid(poly(-24, 104, 24, 104, 30, 114, -30, 114), 0xA97567, 3.8);
        p.stroke(-23, 108, 23, 108, GOLD, 2.5);
    }

    private static void canopy(Brush p) {
        p.solid(curve(-59, 15, -8, 25, 59, 15, 65, 34, 83, 39,
                76, 50, 52, 45, 40, 54, 22, 47, 0, 55, -21, 47,
                -43, 55, -54, 45, -77, 50, -83, 39, -63, 31, -59, 15), TILE, 4.5);
        p.fill(curve(-55, 18, -10, 26, 32, 20, 18, 44, -74, 39,
                -58, 26, -55, 18), COPPER);
        for (int i : new int[] {-54, -23, 23, 53}) {
            p.stroke(i * .75, 25, i, 42, 0x813A50, 3);
        }
        p.stroke(curve(-77, 40, -57, 42, -53, 39, -45, 47, -23, 42,
                -7, 48, 20, 42, 33, 49, 52, 40, 59, 44, 74, 40), GOLD, 2.9);
    }

    private static void window(Brush p) {
        for (int side : new int[] {-1, 1}) {
            p.solid(oval(side * 46, 1, 6, 12), GOLD, 2.7);
            p.stroke(side * 50, 0, side * 42, 0, WOOD, 2);
        }
        p.solid(oval(0, -2, 32, 32), WOOD, 3.8);
        p.solid(oval(0, -2, 27, 27), 0xED8C32, 2.4);
        p.spot(-1, 0, 23.7, GOLD);
        p.spot(-1, 3, 20, 0xFFF490);
        p.stroke(-26, -2, 26, -2, WOOD, 4.8);
        p.stroke(0, -28, 0, 24, WOOD, 4.8);
        p.glow(0, -2, 90, 0xFFB930, 140);
        p.glow(0, -2, 30, 0xFFFFAF, 195);
        p.star(0, -2, 12.5, 0xFFFDD3);
        p.stroke(curve(-26, -15, -31, -5, -27, 8), COPPER, 2.5);
    }

    private static void roof(Brush p) {
        // 偏向左侧的弯屋脊、层叠瓦片和屋檐反光。
        p.solid(curve(-15, -101, 20, -103, 47, -65, 65, -39, 86, -38,
                71, -20, 49, -23, 30, -16, 0, -26, -29, -15, -57, -24,
                -81, -20, -91, -38, -62, -42, -54, -63, -38, -92, -15, -101), 0x71304C, 5);
        p.fill(curve(-16, -98, 9, -92, 25, -68, 39, -40, 72, -36,
                35, -23, -4, -33, -32, -21, -80, -36, -60, -41, -45, -65,
                -35, -83, -16, -98), TILE);
        p.fill(curve(-17, -96, -8, -73, 10, -55, -24, -53, -59, -43,
                -40, -85, -17, -96), COPPER);
        p.stroke(curve(-56, -59, -28, -54, -9, -70, 11, -60, 38, -68), WOOD, 3.5);
        p.stroke(curve(-54, -57, -27, -52, -10, -67), 0xFFA34E, 2.8);
        p.stroke(curve(-81, -36, -57, -27, -25, -35, 4, -30, 38, -34,
                61, -27, 75, -36), GOLD, 3.6);
        p.solid(curve(-30, -92, -19, -109, -13, -111, -5, -108, 7, -95,
                -4, -91, -30, -92), 0xFB9848, 3.3);
        p.glow(-13, -111, 33, 0xFFC44A, 190);
        p.spot(-13, -112, 8, GOLD);
        p.star(-13, -111, 14, 0xFFF1A5);
        p.star(-13, -111, 6, 0xFFFFEC);
        p.push(0, -44, 1);
        p.solid(poly(-21, 10, -1, -14, 23, 10, 16, 17, -17, 17), WOOD, 3.5);
        p.stroke(-22, 11, -1, -14, GOLD, 3.2);
        p.stroke(-1, -14, 22, 11, 0xEB9653, 3.2);
        p.star(0, 4, 7.4, GOLD);
        p.pop();
    }

    private static void lantern(Brush p) {
        p.stroke(-66, 39, -66, 64, WOOD, 3.6);
        p.solid(poly(-77, 65, -66, 55, -55, 65, -58, 80, -66, 85, -74, 80),
                GOLD, 3.5);
        p.stroke(-75, 65, -57, 65, WOOD, 2.8);
        p.stroke(-73, 79, -59, 79, WOOD, 2.8);
        p.glow(-66, 73, 54, 0xFFAF36, 154);
        p.star(-66, 72, 5.4, LIGHT);
    }

    private static void garden(Brush p) {
        for (int side : new int[] {1, -1}) {
            p.push(0, 0, 1);
            if (side < 0) p.mirror();
            p.solid(curve(43, 106, 40, 99, 64, 97, 60, 81, 76, 89,
                    89, 67, 92, 93, 110, 87, 102, 105, 83, 114, 43, 106), 0x1D5250, 3.8);
            p.fill(curve(51, 105, 56, 99, 72, 103, 73, 92, 82, 98,
                    88, 90, 96, 103, 85, 109, 51, 105), 0x36826A);
            p.spot(77, 94, 2.2, GOLD);
            p.spot(87, 89, 3, 0xF39347);
            p.spot(65, 103, 2, GOLD);
            p.pop();
        }
    }
}
