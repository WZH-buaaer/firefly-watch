package firefly.art;

import firefly.data.SpiritType;
import static firefly.art.Brush.*;

/** 三位守护灵共用星形护符，靠尾焰、冰翼和枝角区分轮廓。 */
final class Spirits {
    static final int POSES = 12;
    private static final int SNOW = 0xF5FFFF;
    private static final int AMBER = 0xFFAF39;
    private static final int CORAL = 0xFF6632;
    private static final int CRIMSON = 0xC5323E;
    private static final int CYAN = 0x70ECFF;
    private static final int BLUE = 0x3674C4;
    private static final int MINT = 0x74F0C1;
    private static final int JADE = 0x148776;

    private Spirits() { }

    static void draw(Brush p, SpiritType type, int frame, boolean moving) {
        double phase = 2 * Math.PI * frame / POSES;
        double beat = Math.sin(phase), sway = Math.cos(phase);
        switch (type) {
            case EMBER -> fox(p, beat, sway, moving);
            case FROST -> owl(p, beat, sway, moving);
            case GROVE -> deer(p, beat, sway, moving);
        }
    }

    private static void gem(Brush p, double x, double y, int color) {
        p.push(x, y, 1);
        p.solid(poly(-9,0, 0,-9, 9,0, 0,11), GOLD, 2.7);
        p.fill(poly(-6,0, 0,-6, 6,0, 0,7), color);
        p.star(0,-1,4.2,LIGHT);
        p.pop();
    }

    private static void eye(Brush p, double x, double y, int color, double scale) {
        p.push(x,y,scale);
        p.fill(oval(0,0,5.5,7.5),INK);
        p.fill(oval(.6,2,4,4.5),color);
        p.fill(oval(.8,-.9,2.6,4.4),INK);
        p.spot(-1.6,-3.1,2.3,SNOW);
        p.spot(2.4,2.9,1.1,LIGHT);
        p.pop();
    }

    private static void fox(Brush p, double beat, double sway, boolean moving) {
        p.glow(-5,0,54,0xFF8D32,148);
        // 尾根随身体前倾，尾尖的火舌晚半拍卷起。
        p.push(-12,26,1);
        p.rotate(.055 * sway - (moving ? .11 : 0));
        p.solid(curve(3,2, -22,20,-36,4, -51,-12,-39,-31,
                -37,-26,-34,-25, -38,-43,-25+beat*4,-53,
                -28,-41,-20,-37, -7,-30,-15,-20,
                -10,-21,-9,-27, -3,-16,-14,-10,
                -19,-1,3,2),CRIMSON,3.7);
        p.fill(curve(-8,6,-32,13,-38,-6,-42,-15,-38,-24,
                -34,-18,-29,-18,-34,-31,-26+beat*3,-44,
                -26,-31,-18,-31,-13,-25,-21,-15,
                -27,-1,-8,6),AMBER);
        p.fill(curve(-19,5, -33,2,-33,-13,-27,-8,-28,-18,
                -30,-23,-25,-32,-22,-26,-22,-23,
                -22,-19,-25,-12,-28,-2,-19,5),LIGHT);
        p.pop();
        p.solid(oval(-4,20,22,16),CRIMSON,3.3);
        p.push(-16,26,1);
        p.rotate(moving?.91+.21*sway:.28+.11*beat);
        p.solid(curve(-7,-2,-13,6,-5,15,2,21,6,15,
                11,8,7,0,0,-9,-7,-2),CORAL,3.2);
        p.fill(curve(-6,13,0,15,6,11,5,21,-6,13),0x612544);
        p.stroke(-6,10,6,8,GOLD,2.3);
        p.pop();
        for (int side:new int[]{1,-1}) {
            p.push(9 + side*10,20,1);
            p.rotate(side*.27 - (moving ? .66 : 0) + side*.15*sway);
            p.solid(curve(-6,0, -8,10,-7,18, -5,26,3,24,
                    9,23,7,14, 7,3,5,0, 0,-4,-6,0),CORAL,3.3);
            p.fill(curve(-5,17, -1,19,6,16, 7,23,0,23, -5,23,-5,17),0x612544);
            p.stroke(-4,14,5,14,GOLD,2.4);
            p.pop();
        }
        p.solid(curve(-13,8, -7,18,-16,24, -9,25,-5,23,
                -2,31,8,35, 16,32,19,26, 25,29,30,24,
                25,17,27,9, 13,6,-13,8),0xFFDE9E,3);
        p.fill(poly(-9,16,8,31,24,17),LIGHT);
        p.solid(curve(-15,13, 5,20,32,10, 34,16,29,19,
                10,27,-11,21, -19,19,-15,13),CRIMSON,2.9);
        gem(p,11,23,0xCA2435);
        p.push(9,-8+beat*1.45,1);
        p.rotate(moving ? -.12 : .03*sway);
        foxHead(p);
        p.pop();
        p.star(-43,-26+3*beat,3.8+beat,LIGHT);
        p.star(45,20+2*sway,3-sway,GOLD);
    }

    private static void foxHead(Brush p) {
        var face=curve(-28,-6, -34,-22,-29,-42, -16,-40,-7,-25,
                -2,-27,4,-26, 3,-30,-1,-33, 10,-33,14,-25,
                22,-37,32,-40, 36,-16,30,-6, 31,1,38,6,
                33,9,28,9, 29,12,36,14, 15,24,3,25,
                -17,25,-35,14, -28,12,-26,10, -34,10,-39,5,
                -30,3,-28,-6);
        p.solid(face,CRIMSON,3.9);
        p.fill(curve(-25,-8, -26,-13,-28,-36, -20,-34,-9,-19,
                -2,-24,7,-22, 11,-24,8,-28, 14,-26,14,-19,
                19,-23,30,-34, 31,-22,27,-10, 37,7,23,14,
                11,26,-10,19, -32,13,-25,-8),CORAL);
        p.fill(curve(-19,-3, -10,-21,5,-19, 23,-19,30,2,
                14,18,-14,12, -19,9,-19,-3),0xFF9047);
        for(int side:new int[]{-1,1}) {
            p.push(side<0?0:3,0,1);
            if(side<0)p.mirror();
            p.fill(curve(13,-17, 17,-26,26,-33, 29,-19,23,-10,
                    21,-13,13,-17),0x672646);
            p.fill(poly(16,-15,22,-21,22,-18,26,-21,23,-11),0xFFB480);
            p.pop();
        }
        p.fill(curve(-31,5, -18,4,-13,9, 0,14,4,6,
                10,11,14,10, 24,4,33,5, 27,8,23,8,
                25,12,30,14, 14,22,3,23, -16,22,-29,14,
                -24,12,-21,8, -26,8,-31,5),LIGHT);
        p.fill(curve(-5,-11, -5,-18,1,-19, 6,-22,4,-25,
                15,-15,7,-10, 5,-7,2,-6, 3,-11,1,-12,
                -2,-10,-5,-11),GOLD);
        p.star(3,-14,5.2,LIGHT);
        eye(p,-9,1,AMBER,1);
        eye(p,18,0,AMBER,.96);
        p.stroke(-16,-6,-12,-4,INK,2.1);
        p.stroke(20,-5,24,-8,INK,2.1);
        p.fill(oval(-18,8,4,1.9),0xFF8872);
        p.fill(oval(25,6,3.2,1.8),0xFF8872);
        p.fill(curve(0,8, 4,6,9,8, 8,13,5,13, 1,13,0,8),INK);
        p.stroke(curve(-3,14, 2,18,5,12, 9,17,12,13),INK,2);
    }

    private static void owl(Brush p, double beat, double sway, boolean moving) {
        p.glow(0,0,58,CYAN,140);
        for(int side:new int[]{-1,1}) {
            p.push(side*11,6,.93);
            if(side<0)p.mirror();
            p.rotate((moving ? .55 : .32)*sway-.12);
            iceWing(p,beat);
            p.pop();
        }
        p.solid(poly(-20,25,-14,42,-8,39,0,48,10,39,16,42,21,24),BLUE,3);
        p.fill(poly(-9,30,0,44,7,30),CYAN);
        p.solid(oval(0,14,23,23),BLUE,3.7);
        p.fill(oval(1,16,20,18),CYAN);
        p.fill(oval(3,20,15,13),SNOW);
        for(int side:new int[]{-1,1}) {
            p.push(side*10,34+2*beat,1);
            if(side<0)p.mirror();
            p.solid(oval(0,0,7,5),GOLD,2.6);
            p.stroke(-1,1,-1,3,0x995233,1.6);
            p.pop();
        }
        p.solid(curve(-22,6, -19,14,-13,16,-7,17,0,24,7,17,14,16,
                19,14,22,6, 1,-3,-22,6),0x324897,2.6);
        gem(p,1,19,0x236BD5);
        p.push(moving?4:1,-11+beat*1.7,1);
        p.rotate(moving?.07:.045*sway);
        owlHead(p);
        p.pop();
        p.star(-39,-29+3*sway,3.7+beat,SNOW);
        p.star(38,29+3*beat,3.1-sway,CYAN);
    }

    private static void iceWing(Brush p, double beat) {
        // 翼根、长飞羽和末端冰晶的转轴不同。
        p.solid(curve(-2,0, 12,-19,38,-24, 42,-17,37,-10,
                46,-6,38,1, 42,8,31,10, 32,21,12,16,
                -2,13,-2,0),0x2B519F,3.3);
        p.push(1,2,1);
        p.rotate(-.07*beat);
        for(int i=0;i<3;i++) {
            p.push(0,0,1-.09*i);
            p.rotate(i*.47);
            p.solid(poly(0,-12, 18,-18,42,-29,39,-12,
                    23,-2,0,1),BLUE,2.7);
            p.fill(poly(11,-11,24,-19,40,-26,33,-14,20,-8),CYAN);
            p.fill(poly(12,-12,39,-26,29,-17),SNOW);
            p.fill(poly(30,-11,38,-20,37,-13),0xA6E9FF);
            p.pop();
        }
        p.pop();
        p.solid(curve(-5,-1,2,-16,27,-17,26,-11,20,-9,
                23,-7,17,-3, 18,1,10,2, 8,6,2,5, -4,4,-5,-1),0xC6FAFF,2.6);
        p.fill(curve(0,-2, 3,-10,21,-15,17,-9,12,-7,12,-4,0,-2),SNOW);
        p.star(17,-11,3,CYAN);
    }

    private static void owlHead(Brush p) {
        p.solid(curve(-26,5, -31,-4,-25,-14, -31,-19,-32,-30,
                -19,-27,-11,-21, -7,-24,0,-24, 7,-24,13,-21,
                18,-26,31,-30,31,-18,26,-13,
                32,-2,27,7, 31,10,34,11, 26,18,17,19,
                11,23,0,23, -11,23,-19,19, -29,18,-34,11,
                -31,10,-26,5),BLUE,3.8);
        p.fill(curve(-24,-1,-25,-10,-17,-16,0,-28,18,-16,
                29,-9,25,0,24,11,17,16,1,21,-16,16,-26,12,-24,-1),CYAN);
        for(int side:new int[]{-1,1}) {
            p.push(0,0,1);
            if(side<0)p.mirror();
            p.fill(curve(0,0, 13,-12,29,-25,29,-18,22,-11,
                    26,0,24,4,23,9,28,12,17,18,10,16,
                    7,21,0,21, -2,11,0,0),SNOW);
            p.fill(curve(2,-1,15,-10,27,-23,24,-13,12,-7,
                    8,-2,2,-1),0x99E2FF);
            p.solid(oval(12,2,10,10),0x4186CF,2.1);
            p.fill(oval(12,3,8,8),CYAN);
            p.push(0,0,1);
            if(side<0)p.mirror();
            eye(p,side*12+1,2,GOLD,1.16);
            p.pop();
            p.stroke(curve(3,-3, 17,-16,26,-15),INK,2.6);
            p.stroke(17,14,21,12,0x79C5EE,2.4);
            p.pop();
        }
        p.solid(poly(-5,8, 0,4,6,8, 1,16),GOLD,2.3);
        p.fill(poly(-2,8,0,6,4,8,0,9),LIGHT);
        p.solid(poly(-10,-20,-14,-28,-6,-24,0,-36,6,-24,15,-28,
                10,-19,0,-11),0x3871BA,2.5);
        p.fill(poly(-6,-21,0,-33,5,-21,0,-14),CYAN);
        p.star(0,-21,4,SNOW);
    }

    private static void deer(Brush p, double beat, double sway, boolean moving) {
        p.glow(0,0,57,MINT,130);
        p.push(-25,22,1);
        p.rotate(sway*.14);
        p.solid(curve(0,2, -19,4,-25,-16, -14,-20,-3,-11,
                -7,-17,-4,-20, 7,-15,7,-8,4,1,0,2),JADE,3.2);
        p.fill(curve(-3,-2, -17,-1,-22,-14,-15,-15,-3,-9,
                2,-4,-3,-2),MINT);
        p.stroke(-4,-4,-15,-10,LIGHT,2.1);
        p.pop();
        // 远侧两腿色调较暗，腾跃时前腿前伸，后腿蹬出。
        for(int side:new int[]{-1,1}) {
            p.push(-10+side*10,20,1);
            p.rotate(-.12+(moving?-.43*side:.22*side*sway));
            hoof(p,0x115063);
            p.pop();
        }
        p.solid(oval(-10,18,24,16),JADE,3.5);
        p.fill(oval(-13,17,18,12),0x35C596);
        p.fill(curve(-29,23,-12,29,6,19, 2,33,-12,32,
                -19,31,-29,23),MINT);
        p.solid(curve(1,2, 21,-1,19,12,17,26,8,32,
                -7,33,-11,27, -6,11,1,2),JADE,3);
        for(int side:new int[]{-1,1}) {
            p.push(-7+side*15,24,1);
            p.rotate((moving?-.9*side:.25*side)+.13*side*beat);
            hoof(p,0x32BB99);
            p.pop();
        }
        p.fill(curve(-29,15,-23,8,-12,13, -9,18,-19,26,
                -25,28,-29,15),0x35C596);
        p.spot(-26,15,2.4,LIGHT);
        p.spot(-20,19,2,LIGHT);
        p.spot(-18,12,1.6,LIGHT);
        p.solid(curve(-9,8,-12,15,-18,19,-15,24,-9,23,
                -7,29,-1,28,3,35,10,35, 23,30,25,15,
                17,9,-9,8),0x177F63,3);
        p.fill(curve(-9,12,7,19,21,14, 19,26,10,31,
                6,26,6,22, 2,27,-3,24, -2,20,-9,12),MINT);
        p.solid(curve(-11,12, 10,16,24,8, 27,11,25,15,
                17,21,-4,20, -9,19,-11,12),GOLD,2.5);
        gem(p,10,22,0x008D73);
        p.push(6,beat*1.25,1);
        p.rotate(moving?-.08:.025*sway);
        deerHead(p,sway);
        p.pop();
        p.star(-45,-6+5*beat,3.3+sway,LIGHT);
        p.star(39,21+3*sway,3.6+beat,MINT);
    }

    private static void hoof(Brush p, int color) {
        p.solid(curve(-6,2, -7,9,-5,19, 1,23,6,19,
                4,7,6,1, 0,-4,-6,2),color,2.9);
        p.stroke(-3,14,4,14,GOLD,2.5);
        p.fill(poly(-4,16,5,16,6,20,-4,20),INK);
    }

    private static void deerHead(Brush p,double sway) {
        for(int side:new int[]{-1,1}) {
            p.push(side<0?-2:0,0,1);
            if(side<0)p.mirror();
            antler(p);
            p.rotate(sway*.045);
            p.solid(curve(16,-14, 26,-25,44,-18, 39,-1,23,-3,
                    15,-4,16,-14),JADE,3.4);
            p.fill(curve(22,-10, 29,-19,40,-17,33,-5,22,-7),MINT);
            p.stroke(22,-8,32,-13,0x256359,2.5);
            p.pop();
        }
        p.solid(curve(-24,-4,-25,-26,-2,-26,21,-28,25,-10,
                34,6,19,12,8,20,-11,15, -29,12,-24,-4),JADE,3.7);
        p.fill(curve(-22,-3, -20,-21,-7,-23, 9,-26,18,-18,
                24,-13,24,-4,18,12,6,14,-17,12,-22,-3),MINT);
        p.fill(curve(-20,-6,-20,-14,-11,-13, -1,-9,3,2, 11,-10,18,-11,
                25,-12,25,-2, 30,6,17,11, 8,18,-9,13,
                -23,10,-20,-6),0xFFF8D9);
        p.fill(curve(-8,-19, -2,-27,6,-23, 7,-19,13,-20,
                10,-15,6,-14,4,-9,2,-7,1,-14,-8,-19),JADE);
        p.star(2,-17,5.8,GOLD);
        p.star(2,-17,3,LIGHT);
        eye(p,-9,-2,JADE,.91);
        eye(p,17,-3,JADE,.86);
        p.stroke(-15,-6,-18,-8,INK,2.1);
        p.stroke(20,-7,23,-9,INK,2.1);
        p.fill(oval(-14,4,3.5,1.6),0xFFA788);
        p.fill(oval(22,2.7,2.6,1.4),0xFFA788);
        p.fill(oval(6,8,10,6.1),SNOW);
        p.fill(oval(6,5.1,4.2,2.9),INK);
        p.stroke(curve(2,9,7,13,10,9),INK,1.9);
    }

    private static void antler(Brush p) {
        var branch = curve(12,-19,13,-28,23,-33,31,-36,28,-47);
        var fork = curve(19,-30,13,-38,14,-43);
        var tip = curve(28,-38,36,-37,40,-43);
        var twigs = new java.awt.Shape[]{branch,fork,tip};
        for (var twig:twigs) p.stroke(twig,INK,8);
        for (var twig:twigs) p.stroke(twig,GOLD,4);
        p.stroke(16,-35,15,-42,LIGHT,2);
        p.stroke(27,-39,27,-45,LIGHT,2);
        p.solid(curve(17,-40, 7,-39,6,-52, 18,-52,17,-40),0x84CD3F,2.1);
        p.fill(poly(8,-50,14,-45,14,-42),LIGHT);
        p.solid(curve(27,-34,37,-38,43,-28,35,-23,27,-34),JADE,2.2);
        p.fill(poly(30,-33,37,-32,41,-28),0xA9EF60);
        p.spot(29,-47,3,LIGHT);
        p.glow(29,-47,11,GOLD,137);
    }
}
