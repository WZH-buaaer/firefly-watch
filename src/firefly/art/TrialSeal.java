package firefly.art;

import static firefly.art.Brush.*;

/** 同一枚珐琅章分别用作试炼列表小图和关卡大图。 */
final class TrialSeal {
    private static final int[] GLAZE = {0x239F72, 0xDE592A, 0x348ED8, 0x9851C1,
            0xCF497A, 0x078FAB, 0xB62C42};

    private TrialSeal() {}

    static void draw(Brush p, int map) {
        if (map < 1 || map > GLAZE.length) throw new IllegalArgumentException("未知试炼纹章");
        int color = GLAZE[map - 1];
        p.solid(oval(0, 1, 46, 46), 0x92444B, 4);
        p.spot(0, -1, 45, GOLD);
        p.fill(curve(-43, -6, -36, -43, 0, -45, 18, -46, 30, -33, -3, 0, -43, 11), LIGHT);
        p.solid(oval(0, 0, 39, 39), mix(color, INK, .53), 3);
        p.glow(-5, -9, 40, color, 235);
        p.stroke(oval(0, 0, 35, 35), mix(color, LIGHT, .24), 1.5);
        for (int i = 0; i < 4; i++) {
            p.push(0, 0, 1);
            p.rotate(i * Math.PI / 2);
            p.solid(poly(-5, -41, 0, -48, 5, -41, 0, -35), GOLD, 2);
            p.spot(0, -42, 2, LIGHT);
            p.pop();
        }
        switch (map) {
            case 1 -> forest(p);
            case 2 -> maple(p);
            case 3 -> ice(p);
            case 4 -> lotus(p);
            case 5 -> eclipse(p);
            case 6 -> wave(p);
            case 7 -> fire(p);
        }
    }

    private static void forest(Brush p) {
        p.stroke(0, 16, 0, 26, INK, 10);
        p.stroke(0, 16, 0, 26, GOLD, 5);
        for (int i = 0; i < 3; i++) {
            p.push(0, 14 - 13 * i, 1 - .16 * i);
            p.solid(curve(0, -24, 9, -5, 24, 1, 0, 15, -24, 1, -10, -5, 0, -24), 0x42C77B, 3.5);
            p.fill(curve(0, -20, -5, -5, -20, 1, -9, 4, 0, 3), 0xBCF877);
            p.pop();
        }
        p.star(0, -22, 7, LIGHT);
        p.star(-19, -10, 4, GOLD);
        p.star(19, -7, 3, LIGHT);
    }

    private static void maple(Brush p) {
        p.rotate(.35);
        p.solid(poly(0, -29, 7, -15, 14, -19, 10, -4, 21, -12, 21, -6, 29, -6,
                20, 6, 24, 9, 7, 13, 13, 20, 0, 17, -13, 20, -7, 13, -24, 9,
                -20, 6, -29, -6, -21, -6, -21, -12, -10, -4, -14, -19, -7, -15), 0xFF803F, 3);
        p.fill(poly(0, -25, 1, 13, -18, 8, -14, 5, -24, -4, -17, -3, -18, -7,
                -7, 1, -11, -15, -6, -11), 0xFFE278);
        p.stroke(0, 26, 0, -10, 0xA02B33, 5);
        p.stroke(0, 26, 0, -10, GOLD, 2.5);
        p.stroke(-12, 0, -1, 10, 0xDD522D, 2.8);
        p.stroke(13, 0, 1, 10, GOLD, 2.8);
        p.star(-5, -9, 5, LIGHT);
    }

    private static void ice(Brush p) {
        for (int i = 0; i < 6; i++) {
            p.push(0, 0, 1);
            p.rotate(i * Math.PI / 3);
            p.solid(poly(0, -32, 4, -26, 3, -21, 10, -25, 8, -18, 3, -14, 3, 0,
                    -3, 0, -3, -14, -8, -18, -10, -25, -3, -21, -4, -26), 0xB9FAFF, 2);
            p.pop();
        }
        p.solid(poly(0, -15, 13, -7, 13, 7, 0, 15, -13, 7, -13, -7), 0x41C7FF, 3);
        p.star(0, 0, 9, 0xFFFFFF);
    }

    private static void lotus(Brush p) {
        for (int i = -2; i <= 2; i++) {
            p.push(0, 14, 1 - Math.abs(i) * .13);
            p.rotate(i * .56);
            p.solid(curve(0, 0, -20, -15, 0, -44, 20, -15, 0, 0),
                    i == 0 ? 0xFFAAE8 : 0xC079F4, 3.2);
            p.fill(curve(0, -4, -14, -17, 0, -39, -5, -14, 0, -4), 0xFFDBF9);
            p.pop();
        }
        p.solid(oval(0, 13, 22, 6), 0x37C3B9, 3);
        p.glow(0, 6, 25, GOLD, 187);
        p.star(0, 6, 10, LIGHT);
        p.stroke(-10, 23, 10, 23, 0xD7F5FF, 3);
    }

    private static void eclipse(Brush p) {
        for (int i = 0; i < 8; i++) {
            p.push(0, 0, 1);
            p.rotate(i * Math.PI / 4);
            p.solid(poly(0, -32, 8, -15, -8, -15), 0xFFA13D, 2.8);
            p.pop();
        }
        p.solid(oval(0, 0, 20, 20), 0xFFE67F, 3);
        p.spot(3, -3, 15, 0x361F59);
        p.glow(-11, 12, 20, 0xFF9812, 201);
        p.star(-11, 12, 9, LIGHT);
        p.star(8, -7, 4, 0xFFCFF2);
    }

    private static void wave(Brush p) {
        p.solid(curve(-30, 11, -18, 9, -10, -10, 4, -39, 23, -13,
                14, -20, 9, -10, 5, 0, 23, 4, 33, 7, 26, 13,
                0, 38, -30, 11), 0x3BBBF1, 3.3);
        p.fill(curve(-26, 11, -17, 13, -7, -7, 3, -29, 18, -18,
                9, -18, 6, -9, -4, 10, -26, 11), 0x98FCFF);
        p.fill(curve(-18, 12, -6, 15, 3, 2, 8, 13, 23, 10,
                12, 22, 1, 15, -7, 18, -18, 12), 0xEBFFFF);
        p.spot(-20, -7, 3, LIGHT);
        p.star(-13, -18, 5, LIGHT);
        p.spot(23, -4, 2.5, LIGHT);
    }

    private static void fire(Brush p) {
        p.solid(curve(-7, -31, -2, -19, -13, -9, -15, -6, -21, -15,
                -31, 13, -10, 23, 8, 32, 21, 14, 28, 3, 16, -16,
                15, -8, 10, -9, 6, -26, -7, -31), 0xFF5D36, 3.3);
        p.fill(curve(-4, -17, 2, -4, -12, 5, -16, 16, -2, 22,
                13, 25, 15, 1, 10, 7, 6, 4, 5, -8, -4, -17), GOLD);
        p.fill(curve(-1, 1, -2, 9, -6, 12, -8, 20, 1, 21, 13, 18, -1, 1), LIGHT);
        p.star(20, -18, 5, GOLD);
    }
}
