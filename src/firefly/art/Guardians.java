package firefly.art;

import firefly.data.TowerType;
import firefly.data.Branch;
import java.awt.Shape;
import java.awt.geom.Path2D;

import static firefly.art.Brush.*;

/** 植物与兵营的视觉入口。升级后花盆镶金，进阶时保留基座，替换武器及轮廓。 */
final class Guardians {
    private static final int LEAF = 0x56B953;
    private static final int LIME = 0xC6EB60;

    static void draw(Brush p, TowerType type, int level, Branch branch) {
        if (type == TowerType.CAMP) {
            WatchPost.camp(p, level, branch);
            return;
        }
        int accent = switch (type) {
            case BUD -> LIME;
            case FROST -> 0x72EDFF;
            case MORTAR -> 0xFF8F35;
            case SPARK -> 0xF7A3FF;
            case SPORE -> branch == Branch.BLIGHT ? 0x78FFF2 : 0xBBFD4E;
            case PRISM -> branch == Branch.AURORA ? 0xFF96EA : 0xFFEA73;
            case CAMP -> GOLD;
        };
        p.wash(oval(0, 31, 43, 15), 0x020C1C, 140);
        if (level == 3) p.glow(0, 0, 61, accent, 126);
        planter(p, level, accent);
        for (int side : new int[] { -1, 1 }) {
            p.push(0, 9, 1);
            if (side == -1) p.mirror();
            if (level >= 3) {
                p.solid(curve(15, 3, 24, -16, 45, -14,
                        46, -9, 40, -5, 49, -3, 40, 3, 31, 14, 15, 3), GOLD, 3.3);
                p.stroke(26, 2, 39, -9, LIGHT, 2.4);
            }
            p.solid(curve(3, 5, 17, -4, 36, 2,
                    31, 19, 17, 16, 4, 15, 3, 5), 0x388353, 3.3);
            p.stroke(12, 8, 29, 5, LEAF, 3.5);
            p.pop();
        }
        if (branch != null) {
            Specialists.draw(p, branch);
            return;
        }
        switch (type) {
            case BUD -> bud(p);
            case FROST -> frost(p);
            case MORTAR -> mortar(p);
            case SPARK -> spark(p);
            case SPORE -> GardenFlowers.spore(p, level, null);
            case PRISM -> GardenFlowers.prism(p, level, null);
        }
    }

    private static void planter(Brush p, int level, int accent) {
        int band = level >= 2 ? GOLD : 0xBA8255;
        p.solid(curve(-31, 17, -27, 28, -24, 36, 0, 48, 24, 36,
                27, 28, 31, 17, 2, 22, -31, 17), 0x7D4243, 4);
        p.stroke(curve(-21, 33, -4, 39, 19, 34), band, 4);
        p.solid(oval(0, 17, 33, 11), band, 3.5);
        p.fill(oval(0, 15, 28, 7), 0x4D3042);
        p.solid(poly(-8, 30, 0, 23, 8, 30, 0, 39), accent, 2.8);
        p.spot(-1, 28, 2.7, LIGHT);
    }

    static void face(Brush p, double x, double y, int eyes, int blush) {
        p.push(x, y, 1);
        for (int side : new int[] { -1, 1 }) {
            p.fill(oval(11 * side, 0, 3.4, 5.3), eyes);
            p.spot(11 * side - 1, -2, 1.3, 0xFFFFFF);
            p.wash(oval(16 * side, 6, 4, 2.5), blush, 205);
        }
        p.stroke(curve(-3, 4, 0, 8, 3, 4), eyes, 2.4);
        p.pop();
    }

    private static void bud(Brush p) {
        p.solid(curve(-17, -19, -35, -20, -39, -39,
                -17, -44, -11, -26, -8, -23, -17, -19), LEAF, 3.8);
        p.stroke(-32, -35, -16, -24, LIME, 3);
        p.solid(curve(-10, -25, -8, -48, 16, -48, 18, -27, -10, -25), LIME, 3.8);
        p.stroke(-6, -28, 7, -40, LEAF, 3);
        p.solid(curve(-9, 2, -25, 6, -32, 18, -15, 23, -7, 15,
                16, 19, 21, 4, 7, -7, -9, 2), 0xEE7042, 3.6);
        p.stroke(-4, 12, 11, 10, GOLD, 3.7);
        p.solid(oval(-1, -8, 29, 24), 0x398F56, 3.8);
        p.fill(oval(1, -11, 25, 19), 0x76C947);
        p.fill(oval(5, -8, 20, 17), 0xD8F177);
        p.stroke(curve(-21, -13, -18, -23, -8, -24), 0xE7FFBF, 4.5);
        face(p, 4, -7, INK, 0xFF9474);
        p.solid(curve(22, -7, 28, -14, 36, -12, 41, -8, 40, 1,
                30, 6, 22, 1, 20, -3, 22, -7), 0x79C74E, 3);
        p.solid(oval(36, -6, 6, 9), LIME, 3.3);
        p.fill(oval(38, -6, 2.7, 5.2), INK);
    }

    private static void frost(Brush p) {
        p.push(0, -10, 1);
        for (int i = 0; i < 8; i++) {
            p.push(0, 0, i % 2 == 0 ? 1 : .88);
            p.rotate(Math.PI / 4 * i);
            p.solid(poly(-12, -16, 0, -39, 12, -16, 4, 0, -3, 0), 0x398FD9, 3.6);
            p.fill(poly(-9, -16, 0, -35, 0, -7), 0xC0FAFF);
            p.fill(poly(0, -35, 9, -16, 0, -21), 0x70E5FD);
            p.pop();
        }
        p.solid(oval(0, 0, 22, 20), 0x378DD9, 3.2);
        p.spot(1, -1, 17, 0x9AF3FF);
        p.fill(oval(3, 2, 15, 13), 0xDFFFFB);
        p.star(-5, -13, 6.2, 0xFFFFFF);
        face(p, 2, 2, 0x12365B, 0x639AFF);
        p.pop();
    }

    private static void mortar(Brush p) {
        barrel(p, 3, -11, 1, -.60, 0xB67C58);
        pumpkin(p);
    }

    static void barrel(Brush p, double x, double y, double scale, double angle, int brass) {
        p.push(x, y, scale);
        p.rotate(angle);
        p.solid(poly(-3, -13, 36, -12, 36, 12, -3, 13), 0x2F3A54, 4);
        p.stroke(12, -8, 30, -8, 0x8189A6, 4);
        p.stroke(22, -11, 22, 11, GOLD, 5);
        p.solid(oval(36, 0, 8, 15), brass, 4);
        p.fill(oval(38, 0, 4, 10), 0x181831);
        p.pop();
    }

    static void pumpkin(Brush p) {
        p.solid(curve(-17, -24, -18, -37, -30, -40,
                -26, -50, -15, -43, -7, -36, -8, -23, -8, -22, -17, -24), LEAF, 3.6);
        p.solid(curve(-6, -30, -29, -36, -34, -14, -39, 7, -20, 13,
                -10, 21, 7, 14, 25, 17, 27, -4,
                33, -28, 10, -26, 2, -34, -6, -30), 0xDE5F35, 4);
        p.fill(oval(-3, -8, 21, 22), 0xFF902F);
        p.fill(oval(-9, -12, 12, 15), 0xFFB83A);
        p.stroke(curve(-28, -8, -29, -20, -18, -24), GOLD, 3.8);
        p.stroke(curve(-18, -29, -8, -34, 4, -27), LEAF, 6);
        p.stroke(-16, -15, -8, -11, INK, 3.8);
        p.stroke(7, -11, 15, -15, INK, 3.8);
        face(p, 0, -5, INK, 0xD34C33);
    }

    private static void spark(Brush p) {
        p.solid(curve(-19, -8, -31, 21, -4, 20, 25, 20, 18, -8,
                2, -15, -19, -8), 0xD398F0, 3.8);
        p.fill(oval(0, 3, 17, 13), 0xFFF1D3);
        face(p, 1, 4, 0x392247, 0xEE7BB1);
        Path2D cap = curve(-36, -8, -35, -38, -3, -41, 25, -43, 36, -11,
                33, -2, 13, -4, 2, -1, -11, -4, -33, 0, -36, -8);
        p.solid(cap, 0x8740BD, 4);
        p.fill(curve(-33, -11, -28, -40, 1, -38, 24, -37, 29, -14,
                3, -24, -33, -11), 0xC571EB);
        p.fill(oval(-21, -18, 6, 5), 0xFFEBE6);
        p.fill(oval(20, -17, 4, 5), 0xFFEBE6);
        Shape bolt = poly(4, -49, -11, -26, -1, -26, -7, -9,
                13, -32, 4, -32, 13, -49);
        p.solid(bolt, GOLD, 3.3);
        p.stroke(2, -41, -3, -31, LIGHT, 3);
    }
}
