package firefly.art;

import firefly.data.Branch;
import static firefly.art.Brush.*;

/** 巡林兵营和三类士兵。营地的主色、标志和士兵的服色保持一致。 */
final class WatchPost {
    private static final int CLOTH = 0x2EA182;
    private static final int MOSS = 0x286454;
    private static final int SCARLET = 0xE55D51;
    private static final int ARMOR = 0x7196C8;
    private static final int STEEL = 0xC1E7F5;
    private static final int WOOD = 0xA96346;
    private static final int GOLDEN_OAK = 0xE49542;

    static void camp(Brush p, int level, Branch branch) {
        p.wash(oval(0, 34, 50, 13), 0x070D22, 149);
        if (branch != null) p.glow(0, -2, 58, branch == Branch.HUNTER ? 0xB2F473 : GOLD, 118);
        p.solid(oval(0, 28, 43, 13), MOSS, 4);
        p.stroke(curve(-34, 31, -3, 44, 33, 31), level == 1 ? CLOTH : GOLD, 3.5);
        if (branch == Branch.SHIELD) {
            stronghold(p);
        } else {
            if (branch == Branch.HUNTER) {
                for (int side : new int[]{1,-1}) {
                    p.push(0, -3, .95);
                    if (side < 0) p.mirror();
                    arrow(p, 4, 13, 46, -37);
                    p.pop();
                }
            }
            tent(p, level, branch == Branch.HUNTER);
        }
        // 路边的双排木桩和军旗是兵营的共同识别点。
        for (int side : new int[]{1,-1}) {
            p.push(0, 0, 1);
            if (side < 0) p.mirror();
            for (int i=0; i<2; i++) {
                int x = 39 - 10*i, y = 24 + 5*i;
                p.solid(poly(x-5, y+4, x-5, y-11, x, y-18, x+5, y-11, x+5, y+4),
                        WOOD, 3.3);
                p.fill(poly(x-3, y-10, x, y-15, x+3, y-10), GOLD);
                p.stroke(x-2, y-6, x-2, y, 0xFFB766, 2);
            }
            p.stroke(24, 25, 44, 19, INK, 6.5);
            p.stroke(24, 25, 44, 19, GOLDEN_OAK, 2.8);
            p.pop();
        }
        flag(p, branch == Branch.SHIELD ? 0x4483C8 : branch == Branch.HUNTER ? 0x66AD40 : SCARLET,
                level >= 2);
    }

    private static void flag(Brush p, int color, boolean decorated) {
        p.stroke(-3, -22, -3, -47, INK, 7);
        p.stroke(-3, -22, -3, -47, GOLDEN_OAK, 3);
        p.solid(curve(-3,-48, 12,-56, 26,-47, 22,-45, 20,-40,
                26,-37, 29,-34, 14,-41, -3,-33, -3,-40, -3,-48), color, 3.2);
        p.stroke(0,-46, 11,-49, LIGHT, 2.3);
        p.solid(oval(-3,-49, 4,4), GOLD, 2.4);
        if (decorated) p.star(10,-43, 4.2,LIGHT);
    }

    private static void tent(Brush p, int level, boolean hunter) {
        int base = hunter ? 0x378252 : CLOTH;
        int top = hunter ? 0x9BD955 : 0x67DCAF;
        p.solid(curve(-35,23, -17,1, -9,-26, -1,-32, 9,-26,
                16,-1, 36,23, 2,37, -35,23), MOSS, 4.3);
        p.fill(curve(-30,20, -12,-5, -7,-24, 3,-28, 4,-21,
                13,0, 26,23, 3,29, -30,20), base);
        p.stroke(curve(-28,11, -14,-7, -8,-22), top, 4.5);
        p.solid(curve(-40,-2, -22,-9, -9,-28, -1,-32, 8,-28,
                24,-9, 40,-2, 36,8, 23,3, 9,11, 1,4,
                -14,12, -22,3, -36,9, -40,-2), base, 3.3);
        p.fill(curve(-33,-2, -20,-8, -8,-24, 5,-23, 23,-5, 7,-10, -12,-1,
                -16,-5, -33,-2), top);
        p.solid(curve(-17,28, -4,7, -3,-10, 2,-4, 18,28, 0,34, -17,28),
                0x392C3C, 3.2);
        p.stroke(-12,25, -2,4, GOLDEN_OAK, 3);
        p.stroke(11,26, 1,4, GOLDEN_OAK, 3);
        p.glow(0,21, 20, GOLD, 195);
        p.star(0,21, 5,LIGHT);
        if (level >= 2 && !hunter) {
            p.solid(poly(-11,-14, 0,-23, 11,-14, 0,-4), GOLD, 3);
            p.spot(0,-14, 4, hunter ? MOSS : SCARLET);
        }
        if (hunter) {
            p.push(0, -13, .86);
            p.rotate(-Math.PI/2);
            bow(p, 0,0, .9,.48);
            p.pop();
        }
    }

    private static void stronghold(Brush p) {
        p.solid(poly(-36,21, -33,-24, -20,-24, -20,-15, -8,-15,
                -8,-29, 9,-29, 9,-15, 20,-15, 20,-24, 33,-24, 36,21,
                21,30, -21,30), 0x374C78, 4.2);
        for (int side : new int[]{-1,1}) {
            p.push(0, 0, 1);
            if (side < 0) p.mirror();
            p.fill(poly(22,-22, 31,-22, 33,13, 21,16), ARMOR);
            p.stroke(26,-18, 26,-11, STEEL, 4);
            p.stroke(25,-4, 26,2, INK, 4.5);
            p.stroke(18,7, 32,4, 0x3C4B7B, 3);
            p.pop();
        }
        p.stroke(-29,-9, 29,-9, GOLD, 4);
        shield(p,0,7,1.05);
    }

    private static void shield(Brush p,double x,double y,double scale) {
        p.push(x,y,scale);
        p.solid(curve(-20,-15, -9,-15, 0,-21, 9,-15, 20,-15,
                21,14, 0,24, -21,14, -20,-15), GOLD, 4);
        p.solid(curve(-14,-10, -6,-10, 0,-14, 8,-10, 14,-10,
                14,8, 0,16, -14,8, -14,-10), WOOD, 2.8);
        p.fill(poly(-12,-9, 0,-12, 0,14, -10,5), GOLDEN_OAK);
        p.star(0,1,8,LIGHT);
        p.pop();
    }

    private static void arrow(Brush p,double x,double y,double endX,double endY) {
        p.push(endX,endY,1);
        p.rotate(Math.atan2(endY-y,endX-x));
        double length = Math.hypot(endY-y,endX-x);
        p.stroke(-length,0,-4,0,INK,8);
        p.stroke(-length,0,-4,0,GOLD,3);
        p.solid(poly(-10,-7,4,0,-10,7,-7,0),STEEL,3);
        p.pop();
    }

    private static void bow(Brush p,double x,double y,double scale,double draw) {
        p.push(x,y,scale);
        double notch = -6 - draw * 14;
        p.stroke(1,-24,notch,0, LIGHT, 2.8);
        p.stroke(1,24,notch,0,LIGHT, 2.8);
        var curve = curve(0,-25, 32,0, 0,25);
        p.stroke(curve,INK,10);
        p.stroke(curve,GOLD,5);
        arrow(p,notch,0,25-10*draw,0);
        p.pop();
    }

    static void guard(Brush p, Branch branch, int frame) {
        boolean hunter = branch == Branch.HUNTER;
        boolean heavy = branch == Branch.SHIELD;
        double swing = frame == 0 ? 0 : (frame - 1) / 4.0;
        int cape = heavy ? 0x365BA8 : hunter ? 0x77C952 : CLOTH;
        p.wash(oval(0,36,39,11), INK, 150);
        p.solid(curve(2,1,-11,36,-42,25,-27,13,-20,-6,0,-1,2,1),cape,4.2);
        for (int side : new int[]{-1,1}) {
            p.solid(oval(side*11,31,10,8), WOOD,4);
        }
        p.solid(oval(0,13,21,16),heavy ? ARMOR : cape,4.7);
        p.stroke(-15,9,14,10, hunter ? GOLD : SCARLET, 7);
        p.solid(oval(-2,-10,29,24),0x10283C,5);
        for (int side : new int[]{-1,1}) {
            p.fill(oval(1+side*10,-6,4.2,6.8),LIGHT);
        }
        if (hunter) {
            p.solid(curve(-32,-8, -32,-32, -40,-38, -9,-57, 22,-29,
                    30,-22, 28,-10, 4,-17, -12,-13, -19,-7, -32,-8),MOSS,4.6);
            p.stroke(curve(-26,-18, -23,-36, 4,-30), 0x86DD61, 6);
            p.star(6,-24,7,GOLD);
            bow(p,30,11,1.02,swing*.88);
        } else {
            p.solid(curve(-31,-12,-32,-40,-3,-40, 23,-42, 29,-15,
                    -4,-21, -31,-12),heavy ? 0x456EB9 : ARMOR, 4.8);
            p.stroke(curve(-23,-23,-15,-35,-4,-33), STEEL,6);
            p.stroke(-27,-14,25,-16, GOLD,5);
            p.solid(curve(-4,-37,-17,-59,-35,-40,-19,-44,-13,-34,-10,-32,-4,-37),SCARLET,3.5);
            p.push(21,13,1);
            p.rotate(.16 + swing * .68);
            p.solid(poly(-5,-12, -7,-38, 0,-49, 7,-38, 5,-12), STEEL,4);
            p.stroke(1,-34,1,-17,LIGHT,3);
            p.stroke(-10,-9,10,-9,GOLD,6);
            p.solid(oval(0,0,7,8),WOOD,3.5);
            p.pop();
            if (heavy) shield(p,-18,20-5*swing,1.07);
            else p.solid(oval(-19,17,10,9),WOOD,3.8);
        }
    }
}
