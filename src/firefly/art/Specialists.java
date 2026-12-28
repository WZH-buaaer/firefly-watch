package firefly.art;

import firefly.data.Branch;
import static firefly.art.Brush.*;

/** 每种进阶保留所属植物的脸部特征，用武器和外轮廓区分同一植物的两条路线。 */
final class Specialists {
    private static final int FERN = 0x275444;
    private static final int YOUNG = 0xC0E957;
    private static final int COLD = 0x86F2FC;
    private static final int FROTH = 0xE4FFFF;
    private static final int FIRE = 0xFF6732;
    private static final int INDIGO = 0x382850;

    static void draw(Brush p, Branch branch) {
        switch (branch) {
            case RANGER -> ranger(p);
            case THORN -> thorn(p);
            case GLACIER -> glacier(p);
            case TIDE -> tide(p);
            case VOLCANO -> volcano(p);
            case CLUSTER -> hive(p);
            case STORM -> storm(p);
            case ECLIPSE -> eclipse(p);
            case MIASMA, BLIGHT -> GardenFlowers.spore(p, 3, branch);
            case SUNLANCE, AURORA -> GardenFlowers.prism(p, 3, branch);
            case SHIELD, HUNTER -> throw new IllegalArgumentException("兵营进阶由 WatchPost 渲染");
        }
    }

    private static void budFace(Brush p, int rim) {
        p.solid(oval(-4,-7,27,23), rim, 4);
        p.fill(oval(-1,-7,22,19),YOUNG);
        p.fill(oval(2,-4,18,13),0xEBFF97);
        Guardians.face(p,0,-6,INK,0xFF8F72);
    }

    private static void ranger(Brush p) {
        p.solid(curve(-25,-9,-48,4,-47,19, -25,12,-10,19,3,20,17,9,
                10,-5,-25,-9),FERN,3.4);
        budFace(p,0x439C56);
        // 兜帽和单支长箭。
        p.solid(curve(-32,6,-41,-15,-33,-28, -30,-37,-41,-44,
                -9,-55,19,-34, 29,-29,34,-16, 3,-22,-10,-16,
                -23,-17,-32,6), FERN,3.8);
        p.fill(curve(-30,-11,-25,-32,-34,-41, 3,-45,20,-24,
                5,-29,-11,-22, -19,-23,-30,-11),0x519D50);
        p.stroke(curve(-21,-19,-3,-26,26,-21), GOLD,3.4);
        p.solid(curve(-18,-26,-12,-52,10,-55, 9,-36,-18,-26),YOUNG,3.1);
        p.stroke(-14,-30, 2,-47, FERN,2.2);
        p.solid(oval(-17,-23,6,6),GOLD,2.7);
        p.solid(curve(20,10, 20,-7,32,-5, 30,7,20,10),0x4FBA53,3);
        p.stroke(-19,12,44,-1,INK,8);
        p.stroke(-19,12,44,-1,GOLD,3.6);
        p.solid(poly(34,-9,51,-3,38,8,38,0), LIGHT,3.2);
        p.stroke(-24,9,-16,12,YOUNG,4.6);
        p.stroke(-22,17,-16,12,YOUNG,4.6);
        var bow = curve(18,-22,44,-5,27,21);
        p.stroke(bow,INK,8.3);
        p.stroke(bow,0xD89453,4.1);
    }

    private static void thorn(Brush p) {
        for (int side : new int[]{-1,1}) {
            p.push(-3,-5,1);
            if (side<0) p.mirror();
            var twine = curve(10,12, 41,24, 36,-4, 28,-31,8,-28);
            p.stroke(twine,INK,12);
            p.stroke(twine,0x60B455,6);
            p.solid(poly(35,-8,46,-16,35,-20),0xED6274,2.8);
            p.solid(poly(36,8,47,5,38,0),0xFFA485,2.8);
            p.solid(poly(19,-16,36,-37,12,-31),0xFF6E80,3);
            p.pop();
        }
        budFace(p,0x569A37);
        p.solid(curve(-27,-25,-32,-45,-11,-38, -5,-60,7,-41,
                23,-51,24,-26, -3,-15,-27,-25),0xB9396A,3.3);
        p.fill(curve(-23,-35,-9,-28, -4,-44, 0,-29, 17,-39,
                22,-22,-8,-23),0xFF7875);
        p.star(-4,-31,6,LIGHT);
        p.solid(poly(-22,12, 0,2, 24,12, 1,21), FERN,2.9);
        for(int i=-1;i<=1;i++) {
            p.push(i*11, i == 0 ? 11 : 9, .76);
            p.rotate(i*.53);
            p.solid(poly(-8,1, 0,-11, 6,1, 0,6),0xFFEA7D,2.6);
            p.pop();
        }
        p.stroke(-24,3, -12,13, FERN,3.8);
        p.stroke(24,3, 12,13, FERN,3.8);
    }

    private static void crystal(Brush p, double x, double y, double scale, double angle) {
        p.push(x,y,scale);
        p.rotate(angle);
        p.solid(poly(-14,-15,0,-44,13,-16,8,5,-9,5),0x4E66CC,3.8);
        p.fill(poly(-11,-15,0,-38,-3,2),FROTH);
        p.fill(poly(0,-38,10,-15,1,-8),0x94E2FF);
        p.stroke(0,-20,0,-10,COLD,3);
        p.pop();
    }

    private static void frostFace(Brush p,int rim) {
        p.solid(oval(0,-4,22,19),rim,3.5);
        p.fill(oval(1,-3,18,15),COLD);
        p.fill(oval(3,0,14,12),FROTH);
        Guardians.face(p, 1,-3,0x202B63,0x78BFFF);
    }

    private static void glacier(Brush p) {
        crystal(p,0,-11,1,0);
        for(int side : new int[]{-1,1}) {
            crystal(p,11*side,-6,.95,.52*side);
            crystal(p,14*side,1,.78,1.15*side);
            crystal(p,10*side,4,.68,1.69*side);
        }
        frostFace(p,0x7FA6F7);
        p.solid(poly(-19,-18, -16,-30,-9,-24,0,-36,
                9,-24,16,-30,19,-18,0,-12),0x2E74C7,3.2);
        p.star(0,-23,7,FROTH);
        p.star(-36,-35,5,FROTH);
        p.star(37,-26,3,FROTH);
    }

    private static void tide(Brush p) {
        p.solid(curve(-35,9, -45,-37,-10,-46, 32,-55,41,-23,
                20,-36,19,-15, 23,17,-2,16, -25,19,-35,9),0x2563A7,4);
        p.fill(curve(-35,-6,-27,-46,1,-45,19,-47,29,-33,
                -6,-43,-14,-7, -25,4,-35,-6),0x2ABECB);
        var foam = curve(-31,-23, -23,-44,-5,-46,3,-55,13,-45,
                27,-44,36,-28,21,-39,20,-23,15,-15,9,-26, 5,-40,-11,-34,
                -22,-33,-31,-23);
        p.solid(foam,FROTH,2.6);
        frostFace(p,0x387CB1);
        p.solid(curve(-36,0, -17,20,4,11, 18,7,26,-6,34,-17,43,-9,
                31,-9,31,5,24,25,-11,21,-25,17,-36,0),0x2AAAC9,3.1);
        p.stroke(curve(-14,13,15,22,29,-6),COLD,3.6);
        p.star(-19,-22,6,LIGHT);
        for(int i=0;i<3;i++){
            int x=27+i*5, y=11-i*12;
            p.solid(oval(x,y,4,4),COLD,2.1);
        }
    }

    private static void volcano(Brush p) {
        p.glow(23,-29,38,FIRE,180);
        p.solid(curve(-35,7, -39,-6,-37,-30,-28,-25,-29,-13,
                -18,-25,-18,-50,1,-41,6,-23,9,-5,15,-16, 16,8,-4,10,
                -23,20,-35,7),0xCA384A,3.8);
        p.fill(curve(-31,-17,-21,3,-16,-36,-3,-27,1,-8, 0,5,-31,-17),GOLD);
        Guardians.barrel(p,0,-8,1.13,-.74,FIRE);
        p.solid(curve(-35,-2,-29,-30,-8,-24, 12,-30,24,-8,
                32,12,9,16, -17,25,-32,10, -37,5,-35,-2),0x522D45,4);
        p.fill(oval(-5,-4,21,17),0xA73D40);
        p.stroke(-23,-12,-10,-7,GOLD,4.6);
        p.stroke(-2,-7,10,-13,GOLD,4.6);
        p.stroke(-25,9,-12,2,FIRE,4);
        p.stroke(-12,2,-7,9,GOLD,4);
        p.stroke(-7,9,2,1,GOLD,4);
        p.stroke(2,1,14,7,FIRE,4);
        p.stroke(-30,-4,-26,-1,FIRE,3.6);
        p.stroke(16,-5,20,0,FIRE,3.6);
        p.star(40,-48,6,LIGHT);
        p.star(46,-29,4,GOLD);
    }

    private static void hive(Brush p) {
        // 三个炮口分别指向不同方向，蜂巢纹理呼应集束炮的称号。
        Guardians.barrel(p,-11,-16,.82,-1.23,GOLD);
        Guardians.barrel(p,5,-13,.89,-.82,GOLD);
        Guardians.barrel(p,15,-6,.83,-.28,GOLD);
        p.push(-5,2,.94);
        Guardians.pumpkin(p);
        p.pop();
        p.solid(poly(-34,-6,-37,-19,-26,-30,-8,-33,10,-31,
                19,-20,18,-15,-15,-19),0x784041,3.1);
        for(int i=0;i<3;i++) {
            p.push(i*14-24, i==1 ? -26 : -23,.95);
            p.solid(poly(0,-8,7,-4,7,4,0,8,-7,4,-7,-4),GOLD,2.4);
            p.spot(0,0,3.1,0xA95C37);
            p.pop();
        }
    }

    private static void mushroom(Brush p,int color) {
        p.solid(curve(-21,-8, -26,20,-1,19, 24,20,19,-7, 0,-13,-21,-8),color,4);
        p.fill(oval(0,4,16,12),0xFFE9CA);
        Guardians.face(p,1,4,INDIGO,0xF5A199);
    }

    private static void storm(Brush p) {
        mushroom(p,0x789FDF);
        p.solid(curve(-39,-13,-46,-27,-28,-31, -23,-48,-10,-40,
                2,-53,17,-36,36,-38,34,-24, 46,-17,33,-5,
                22,0,17,-7, 0,-2,-10,-7, -30,-3,-39,-13), 0x354AA7,3.8);
        p.fill(curve(-36,-14,-40,-24,-25,-27,-22,-40,-9,-34,
                2,-46,16,-31, 28,-35,30,-22, 5,-27,-14,-17,-26,-25,-36,-14),0x7BA8E5);
        for(int i=-1;i<=1;i++) {
            p.push(i*25, i==0?-25:-13,i==0 ? 1 : .6);
            p.solid(poly(4,-21, -12,1,-2,1,-9,21,14,-6,4,-6,12,-21),
                    i==0 ? GOLD : COLD,3.8);
            if(i==0) p.stroke(2,-13,-4,-3,LIGHT,2.7);
            p.pop();
        }
        p.star(31,-39,4,LIGHT);
    }

    private static void eclipse(Brush p) {
        mushroom(p,0xCA72DD);
        p.glow(3,-25,37,0xED9DFF,185);
        p.solid(curve(-28,-11,-22,-43,8,-50, 19,-51,31,-36,
                17,-39,21,-25,23,-7,10,-4,-12,0,-28,-11), INDIGO,3.3);
        p.solid(curve(-42,-15, -17,-21,6,-17, 26,-11,41,-15,
                27,1,4,-6, -30,-3,-42,-15),0x7752BC,3.5);
        p.stroke(curve(-32,-14, 4,-12,29,-11),0xCA73E0,3.8);
        p.solid(oval(-2,-27,17,17),0x231E49,2.5);
        p.fill(curve(-7,-43, -14,-33,-5,-25, 3,-16,13,-27,
                11,-10,-3,-11, -21,-14,-17,-32, -14,-41,-7,-43),GOLD);
        p.star(4,-33,6,FROTH);
        p.star(-32,-29,4,GOLD);
        p.star(32,-31,5,LIGHT);
    }
}
