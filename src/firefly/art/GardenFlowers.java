package firefly.art;

import firefly.data.Branch;

import static firefly.art.Brush.*;

/** 花庭植物。菌伞下方总有一双荧光眼，棱光花则用托起晶石的杯状花冠。 */
final class GardenFlowers {
    private static final int LIME = 0xC8FF45;
    private static final int FERN = 0x398B44;
    private static final int ICE = 0x83F6FF;
    private static final int JADE = 0x15826C;
    private static final int PEACH = 0xFFA43C;
    private static final int CORAL = 0xDA5332;
    private static final int PINK = 0xF682DB;

    private GardenFlowers() { }

    static void spore(Brush p, int level, Branch branch) {
        boolean cold = branch == Branch.BLIGHT;
        boolean cloud = branch == Branch.MIASMA;
        int rim = cold ? JADE : FERN;
        int light = cold ? ICE : LIME;
        if (level > 1) {
            for (int side : new int[]{-1, 1}) {
                p.push(0, 0, 1);
                if (side < 0) p.mirror();
                if (cold) {
                    p.solid(poly(11,-9, 26,-44, 35,-52, 34,-25, 24,-3), JADE, 3.4);
                    p.fill(poly(19,-12, 32,-46, 29,-25), ICE);
                    p.star(32,-40,5,LIGHT);
                } else {
                    // 幼菇从主柄两侧钻出，瘴云分支的侧伞也会成熟。
                    int x = cloud ? 34 : 35, y = cloud ? -20 : -7;
                    var stem = curve(9,10, x-5,15, x,y);
                    p.stroke(stem, INK, 13);
                    p.stroke(stem, rim, 6);
                    p.push(x,y, cloud ? .54 : .43);
                    p.rotate(.58);
                    cap(p, rim, light, false);
                    p.pop();
                }
                p.pop();
            }
        }
        p.solid(curve(-16,-13, -12,0,-21,11, -4,25,20,11,
                13,-2,18,-13, -2,-18,-16,-13), rim, 3.6);
        p.fill(oval(0,1,16,12),0x202039);
        for (int side : new int[]{-1,1}) {
            p.push(0,0,1);
            if (side < 0) p.mirror();
            p.fill(oval(8,2,3,5), light);
            if (cold) p.stroke(4,-1,12,-5,ICE,2.7);
            p.pop();
        }
        p.stroke(curve(-2,7,0,9,2,7), LIGHT,1.8);
        p.push(0, cloud ? -12 : -9, cloud ? .91 : 1);
        cap(p,rim,light,cold);
        p.pop();
        if (cloud) {
            puff(p,-14,-48,5);
            puff(p,16,-51,4);
            puff(p,30,-44,6);
            puff(p,-35,-42,3);
        }
    }

    /** 笠形菌伞上保留深色毒斑；噬心蕈改为冰齿和一枚心形孢子。 */
    private static void cap(Brush p, int rim, int light, boolean cold) {
        p.solid(oval(0,0,35,9),0x203F42,3.4);
        for (int i=-2; i<=2; i++) {
            p.stroke(i*9,-4,i*12,3,rim,2.8);
        }
        p.solid(curve(-36,0, -24,-6,-16,-22, -10,-38,0,-36,
                12,-37,19,-17, 23,-8,37,-2, 37,8,19,4,
                9,0,2,3, -3,5,-17,3, -32,9,-36,0),rim,3.6);
        p.fill(curve(-30,0, -20,-6,-13,-22, -2,-46,13,-23,
                20,-8,32,-1, 12,-5,2,-2, -10,-4,-30,0),light);
        p.stroke(curve(-14,-17,-8,-30,-3,-30),0xFAFFE0,3.6);
        for (int side : new int[]{-1,1}) {
            p.spot(16*side,-8,3.4,rim);
            if (cold) {
                p.solid(poly(15*side,4, 29*side,6, 19*side,23),ICE,2.5);
                p.stroke(20*side,8,20*side,14,LIGHT,2.3);
            }
        }
        if (cold) {
            p.solid(curve(0,-19, -10,-29,-11,-17, -12,-12,0,-4,
                    12,-11,11,-17, 10,-29,0,-19),0xF15590,3);
            p.spot(-5,-17,2,0xFFDFE2);
        } else {
            p.fill(oval(3,-14,6.3,7.5),0x246149);
            p.spot(-7,-7,3.3,rim);
            p.spot(6,-25,2.2,rim);
            p.spot(2,-16,2,light);
        }
    }

    private static void puff(Brush p, int x, int y, int r) {
        p.glow(x,y,2.1*r,LIME,146);
        p.solid(oval(x,y,r,r),0x79D54D,2.4);
        p.spot(x-1,y-1,.54*r,LIGHT);
    }

    static void prism(Brush p, int level, Branch branch) {
        boolean lotus = branch == Branch.AURORA;
        boolean lance = branch == Branch.SUNLANCE;
        int petal = lotus ? PINK : PEACH;
        int shade = lotus ? 0x7D47C0 : CORAL;

        // 第二级的背光环与花瓣从侧面包住竖立的六棱晶石。
        if (level >= 2) {
            var ring = oval(0,-17,30,30);
            p.stroke(ring,INK,8);
            p.stroke(ring,lotus ? ICE : GOLD,4.2);
            p.glow(0,-18,43,lotus ? PINK : GOLD,164);
            for (int side : new int[]{-1,1}) {
                p.star(side*24,-35,6,LIGHT);
            }
        }
        for (int side : new int[]{-1,1}) {
            p.push(0,0,1);
            if (side < 0) p.mirror();
            p.push(3,6,level == 1 ? .88 : 1);
            p.rotate(.94);
            petal(p,shade,petal);
            p.rotate(.69);
            petal(p,shade,petal);
            p.pop();
            if (lotus) {
                p.push(16,-16,.55);
                p.rotate(.49);
                crystal(p,0x5361BC,0x80FFE8,PINK);
                p.pop();
            }
            p.pop();
        }
        p.push(0,-12,1);
        if (lance) {
            p.rotate(.74);
            p.g.scale(.78,1.45);
            crystal(p,0xDB572D,GOLD,LIGHT);
        } else if (lotus) {
            crystal(p,0x7455CB,ICE,0xFFDBF3);
        } else {
            crystal(p,0xD96E23,GOLD,0xFFF787);
        }
        p.pop();
        p.solid(curve(-21,4, -13,-13,0,-10, 16,-12,21,4,
                19,19,0,20, -20,20,-21,4),shade,3.6);
        p.fill(oval(0,6,17,11),lotus ? 0xFFD5FC : 0xFFF0A1);
        p.push(0,4,.77);
        Guardians.face(p,0,0,INK,0xFC8162);
        p.pop();
        if (lance) {
            p.star(36,-49,8,LIGHT);
            p.star(44,-35,4,GOLD);
        } else {
            p.star(-9,-28,level>=2 ? 6.5 : 5,0xFFFFFF);
        }
    }

    private static void petal(Brush p, int shade, int color) {
        p.solid(curve(-5,0, -16,-19,0,-41, 16,-21,5,0, 0,5,-5,0),shade,3.2);
        p.fill(curve(-6,-12, -10,-21,0,-37, 9,-21,-6,-12),color);
        p.stroke(-4,-22,0,-31,LIGHT,2.4);
    }

    private static void crystal(Brush p, int shade, int side, int front) {
        p.solid(poly(0,-36,16,-14,12,10,0,21,-12,10,-16,-14), shade, 3.8);
        p.fill(poly(0,-32,0,15,-10,6,-14,-13),side);
        p.fill(poly(0,-32,13,-14,0,-8,-13,-14),front);
        p.fill(poly(0,-30,0,-9,-12,-14),LIGHT);
        p.fill(poly(1,-6,13,-12,9,5,1,15),side);
        p.fill(poly(0,-6,6,-10,0,10,-6,-10),0xFFFFFF);
    }
}
