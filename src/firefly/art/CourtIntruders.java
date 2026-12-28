package firefly.art;

import static firefly.art.Brush.*;

/** 花庭三种新敌人的姿态。frame 来自共享的五帧缓存，取值为 -2 至 2。 */
final class CourtIntruders {
    private static final int MOSS = 0x569746;
    private static final int IVORY = 0xFFDB8E;
    private static final int SHELL = 0x395560;
    private static final int CYAN = 0x72F4FA;
    private static final int DUSK = 0x231B3D;
    private static final int WINE = 0x502464;
    private static final int IRIS = 0xA646CC;
    private static final int ROSE = 0xFF6896;

    private CourtIntruders() { }

    /** 前后蹄交错，垂头冲锋。鼻角始终指向行进方向。 */
    static void ram(Brush p, int frame) {
        for (int side : new int[]{-1,1}) {
            p.solid(oval(side*(20-3*frame),25,9,9),0x29424D,4);
        }
        p.solid(oval(-7,4,36,24),SHELL,4.4);
        for (int side : new int[]{-1,1}) {
            p.push(side*22-5,16,1);
            p.rotate(side*frame*-.19);
            p.solid(curve(-10,-2, -9,4,-12,15, -8,23,8,19, 14,13,8,0,
                    0,-11,-10,-2),SHELL,3.8);
            p.stroke(-6,13,5,13,0xA3BBC1,4);
            p.pop();
        }
        // 甲板外覆一层苔藓，把色调和圆甲的甲壳虫拉开。
        p.solid(curve(-46,9, -48,-19,-26,-28, 5,-40,22,-8,
                -2,21,-46,9),0x567D80,4.5);
        p.stroke(curve(-28,-24,-14,-11,-21,10),INK,4.4);
        p.stroke(curve(-36,-16,-31,-9,-33,1),0x90BFB5,4);
        p.solid(curve(-48,-5, -45,-27,-32,-29, -27,-42,-12,-35,
                3,-44,11,-24, -1,-12,-8,-16, -9,-8,-21,-12,
                -23,-2,-35,-7, -39,-1,-48,-5),MOSS,4);
        p.fill(curve(-43,-13, -40,-27,-29,-26, -25,-39,-13,-31,
                -1,-38,5,-26, -7,-24,-15,-20, -27,-22,-43,-13),0xA0CC4E);
        p.spot(-26,-26,3.3,LIGHT);
        p.push(18,2+frame,1);
        p.solid(curve(-15,-12, -36,-14,-30,-31, -16,-32,-9,-21,
                -3,-15,-15,-12),0x658487,4);
        p.solid(curve(-22,-1, -18,-29,7,-24, 27,-21,29,10,
                32,26,6,24, -21,26,-22,-1),SHELL,4.5);
        p.fill(curve(-14,1, -10,-16,7,-12, 22,-8,22,13,
                0,22,-14,1),0x74969D);
        p.solid(poly(-22,-8,-14,-23,-4,-29,11,-22,20,-9,3,-5,-8,-10),
                MOSS,3.6);
        p.stroke(-14,-18,-4,-23,0xD5E978,3.8);
        p.fill(oval(-3,0,9,8),INK);
        p.spot(-2,1,5,0xFF792C);
        p.spot(0,-1,2.4,LIGHT);
        p.stroke(-12,-8,6,-4,INK,4);
        p.solid(curve(6,-4,22,-6,35,-29,42,-5,26,9,12,9,6,-4),IVORY,4);
        p.stroke(20,-4,31,-17,LIGHT,4);
        p.solid(oval(18,14,17,11),0x7E9494,3.8);
        p.fill(oval(24,12,3.8,4.6),INK);
        p.stroke(-8,13,-2,16,INK,3.7);
        p.pop();
    }

    /** 烛焰向左右摆动，盾徽随灯浮起。 */
    static void wick(Brush p, int frame) {
        double sway = frame*4;
        p.glow(0,-8,58,CYAN,126);
        p.solid(curve(-23,-10, -38,-20,-28,-36, -25,-26,-16,-29,
                -12,-44,3+sway,-48, -2+sway,-35,12,-30,
                23,-26,21,-14, 21,-1,6,3, -13,7,-23,-10),0x138FB1,4);
        p.fill(curve(-19,-9, -23,-22,-15,-19, -11,-14,-6,-27,
                -3+sway,-34, 1+sway,-35, 0,-27,10,-21,
                20,-5,0,-1, -14,-1,-19,-9), CYAN);
        p.fill(oval(-4,-14,7,10),0xE3FFFF);
        p.solid(poly(-26,-8,16,-8,21,18,9,31,-20,31,-31,16),0x1F5B74,4.6);
        p.fill(oval(-6,8,21,16),DUSK);
        for (int side : new int[]{-1,1}) {
            p.fill(oval(-5+side*10,8,3.7,6.6),IVORY);
            p.spot(-6+side*10,5,1.7,LIGHT);
        }
        p.solid(curve(-34,-10, -7,-18,24,-10, 28,-5,22,-2,
                -6,4,-35,-3, -39,-7,-34,-10), GOLD,3.8);
        p.stroke(-24,-8,-10,-9,LIGHT,3.4);
        p.solid(poly(-22,23,13,23,17,32,-5,38,-27,31),0xDB8041,4);
        p.star(-6,29,5,LIGHT);
        // 盾徽以冷色菱形区别于菌灵医师的十字法杖。
        p.push(26,12-2*frame,1);
        p.solid(curve(0,-21, 9,-13,19,-13, 21,11,0,22,
                -21,11,-19,-13, -8,-14,0,-21),CYAN,4);
        p.fill(curve(0,-15, 6,-10,14,-9, 14,7,0,16,
                -14,7,-14,-9, -7,-11,0,-15),0x2778B7);
        p.fill(poly(0,-14,12,-8,9,3,0,14),0x39BAD3);
        p.star(0,0,8,LIGHT);
        p.pop();
    }

    /** 前后翅分别绕翅根转动。翼尖有眼斑，胸前的大眼以花庭日冕为原型。 */
    static void regent(Brush p, int frame) {
        p.glow(0,0,61,0xEC64FC,140);
        for (int side : new int[]{-1,1}) {
            p.push(5*side,-2,1);
            if (side < 0) p.mirror();
            p.g.scale(.94-.045*frame,1);
            p.rotate(frame*.09);
            hindWing(p);
            p.rotate(frame*.06);
            foreWing(p);
            p.pop();
        }
        p.solid(poly(-12,12,-10,30,0,42,10,30,12,12),WINE,3.5);
        p.stroke(-6,29,0,34,ROSE,3);
        p.stroke(6,29,0,34,ROSE,3);
        for (int side : new int[]{-1,1}) {
            p.push(0,0,1);
            if (side < 0) p.mirror();
            var antenna = curve(4,-16, 7,-36,18,-38);
            p.stroke(antenna,INK,7);
            p.stroke(antenna,GOLD,3.2);
            p.solid(oval(18,-38,4,5),ROSE,2.3);
            p.pop();
        }
        p.solid(poly(-13,-12, -18,-28, -7,-23, 0,-42,
                7,-23,18,-28,13,-12),GOLD,3);
        p.fill(poly(0,-34,4,-24,0,-18,-4,-24),DUSK);
        // 瞳孔、星芒和不对称月牙即使缩到战场尺寸也能识别。
        p.solid(oval(0,0,20,20),GOLD,3.4);
        p.spot(0,0,16,DUSK);
        p.fill(curve(-15,0, 0,-18,15,0, 0,18,-15,0),ROSE);
        p.fill(oval(0,0,6,10),IVORY);
        p.fill(oval(0,0,2.8,8),INK);
        p.star(4,-4,4.4,0xFFFFFF);
        p.star(-13,-13,4.9,LIGHT);
        p.solid(poly(-6,19,0,13,6,19,0,27),ROSE,2.6);
    }

    private static void hindWing(Brush p) {
        p.solid(curve(1,1, 41,-11,45,20, 39,23,34,21,
                38,30,43,30, 31,43,20,32, 21,43,30,49,
                6,48,1,1),DUSK,3.5);
        p.fill(curve(4,6, 33,1,39,17, 27,14,27,21,
                26,32,33,32, 13,36,4,6),IRIS);
        p.fill(curve(9,6, 29,14,19,25, 15,35,20,42,
                13,38,9,6),ROSE);
        p.stroke(curve(13,22, 16,37,23,43),GOLD,2.6);
        p.star(25,22,4,LIGHT);
    }

    private static void foreWing(Brush p) {
        p.solid(curve(0,-7, 18,-37,46,-40, 44,-30,51,-23,
                54,-12,47,-5, 52,-1,47,9, 29,17,0,9,
                -5,4,0,-7),DUSK,3.8);
        p.fill(curve(3,-5, 23,-33,42,-35, 39,-24,45,-20,
                48,-4,28,4, 14,3,3,-5),WINE);
        p.fill(curve(4,-3, 19,-22,38,-29, 26,-13,36,-3,
                22,5,4,-3),IRIS);
        p.stroke(curve(12,-17,27,-31,44,-36),GOLD,2.6);
        p.stroke(curve(14,7,31,11,46,4),GOLD,2.8);
        p.spot(42,-7,2.8,ROSE);
        p.spot(32,-12,9.4,GOLD);
        p.spot(30.4,-13,7.4,DUSK);
        p.star(29,-13,4.4,ROSE);
    }
}
