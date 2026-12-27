package firefly.art;

import java.awt.GradientPaint;
import java.awt.geom.Arc2D;
import java.util.Random;
import static firefly.art.Brush.*;

/**
 * 紫雾沼泽的静态地形。路面和塔座仍由关卡的实际几何数据定位。
 * 月影处预留空水面，只叠加倒影、波光和薄雾。
 */
final class MoonMarsh {
    private static final int MOON_X = 100, MOON_Y = 346;
    private static final int WATER = 0x25345F;
    private static final int FROST = 0xC1F7FF;
    private static final int LILAC = 0xE4A4FC;
    private static final int BLOOM = 0xFFBDDF;

    static boolean nearReflection(double x,double y,double radius) {
        return Math.hypot(x-MOON_X, y-MOON_Y) < 52 + radius;
    }

    static void water(Brush p, Random random) {
        p.g.setPaint(new GradientPaint(0,0,alpha(0x44336B,255),
                0,690,alpha(0x1B2041,255)));
        p.g.fillRect(0,0,1000,690);
        for (int i=0;i<54;i++) {
            int x = random.nextInt(1000);
            int y = random.nextInt(690);
            p.glow(x,y,80 + random.nextInt(105), i%2==0 ? WATER : 0x5E6B9D, 101);
        }
        // 远处树梢在水中的投影压暗边缘，上层叠加水平波纹。
        for (int edge : new int[]{0, 690}) {
            for (int i=-30;i<1030;i+=17) {
                int y = edge == 0 ? 75+random.nextInt(58) : 615-random.nextInt(58);
                p.wash(poly(i-32,edge, i+29,edge, i,y),0x141E46,81);
            }
        }
        for (int i=0;i<1700;i++) {
            int x=random.nextInt(1000);
            int y=random.nextInt(690);
            int r=random.nextInt(19)+2;
            p.wash(oval(x,y,r,.55+random.nextDouble()*1.6),
                    i%4==0 ? 0x0A1A31 : i%3==0 ? LILAC : 0x86D7ED,random.nextInt(33)+8);
        }
        for(int i=0;i<45;i++) {
            p.push(random.nextInt(1000),random.nextInt(690),random.nextDouble()*.66+.52);
            p.stroke(new Arc2D.Double(-28,-8,56,16,30,137,Arc2D.OPEN),0x596498,1.3);
            p.stroke(new Arc2D.Double(-16,-4,32,8,191,135,Arc2D.OPEN),0x596498,1.5);
            p.pop();
        }
        reflection(p,random);
    }

    private static void reflection(Brush p, Random random) {
        p.push(MOON_X,MOON_Y,1);
        p.glow(0,0,125,0x8CC7FF,112);
        p.glow(0,0,72,FROST,136);
        // 将月亮分成水平小段，分别施加微小位移，得到水波折射的边缘。
        for(int i=-36;i<36;i+=3) {
            double width=Math.sqrt(36*36-i*i);
            int shift=random.nextInt(7)-3;
            p.wash(poly(-width+shift,i, width+shift,i, width+shift,i+3, -width+shift,i+3),
                    i>12 ? 0xA6B7E7 : 0xFFFFE0, 150+random.nextInt(76));
        }
        for(int y=-49; y<55; y+=4) {
            int x=random.nextInt(84)-42;
            p.wash(oval(x,y,4+random.nextInt(15),1.1),random.nextBoolean()?WATER:FROST,126);
        }
        p.star(-37,-21,5,LIGHT);
        p.star(23,14,7,FROST);
        p.star(38,-8,3,LIGHT);
        p.pop();
    }

    static void plant(Brush p,int kind,Random random) {
        switch (kind) {
            case 0 -> willow(p,random);
            case 1 -> lotus(p,random.nextBoolean());
            case 2 -> {
                if (random.nextBoolean()) {
                    reeds(p);
                } else {
                    lily(p,0,0,.58);
                    lily(p,10,-7,.37);
                }
            }
        }
    }

    private static void willow(Brush p, Random random) {
        int light = random.nextInt(3);
        int leaf = light==0 ? 0x945AB1 : light==1 ? 0x7760B1 : 0x654396;
        int mid = mix(leaf,0x27254E,.47);
        int rim = mix(leaf,0xFBBEF9,.49);
        p.wash(oval(0,0,37,10),INK,133);
        p.fill(oval(0,0,28,6),0x362F68);
        p.solid(curve(-18,-3, -2,-10,-7,-39, -5,-49,-15,-63,
                9,-73,18,-51, 0,-40,7,-18, 8,-8,19,-1,
                -3,4,-18,-3),0x553A66,3.2);
        p.stroke(curve(-8,-5,4,-22,-3,-37),0x9978A2,3);
        for (int side : new int[]{-1,1}) {
            p.push(0,0,1);
            if (side<0) p.mirror();
            p.stroke(curve(3,-22,21,-30,22,-45),INK,10);
            p.stroke(curve(3,-22,21,-30,22,-45),0x5B3C70,5);
            p.pop();
        }
        // 先画低垂的花序，再覆盖树冠，枝条自然藏在树冠下方。
        for (int i=-4;i<=4;i++) {
            int x=i*7;
            int y=-27-random.nextInt(22);
            if (Math.abs(i)>=3) y+=12;
            p.stroke(x,-58,x,y,mid,5.3);
            p.stroke(x-1,-52,x-1,y-6,leaf,2);
            p.fill(oval(x,y,2.3,4),rim);
            if (i%3==0) {
                p.spot(x,y+6,2.4,BLOOM);
                p.glow(x,y+5,13,BLOOM,127);
            }
        }
        for (int i=-1; i<=1; i++) {
            p.push(15*i, i==0 ? -74 : -60, i==0 ? .96 : .83);
            p.solid(curve(-24,15,-28,-16,-5,-23, 16,-31,25,11,25,23,12,18,
                    4,30,-5,19,-20,27,-24,15),mid,3);
            p.fill(curve(-22,6,-16,-14,-3,-21, 18,-24,21,7, 18,13,9,7,
                    4,15,-3,8,-14,14,-22,6),leaf);
            p.stroke(curve(-16,-4,-9,-17,2,-16),rim,3.6);
            p.spot(8,-14,1.8,BLOOM);
            p.pop();
        }
    }

    private static void reeds(Brush p) {
        p.wash(oval(0,1,14,3),INK,145);
        for(int j=-1;j<=1;j++) {
            p.push(j*3,0,j==0?1:.79);
            p.rotate(.30*j);
            p.stroke(0,1,0,-17,0x62BAAC,2.2);
            p.stroke(0,-14,0,-21,0x8C4170,5);
            p.stroke(-1,-16,-1,-20,0xF7B6BE,2.8);
            p.pop();
        }
        p.fill(poly(0,0,11,-10,5,1,-2,2,-12,-7),0x3B817B);
    }

    private static void lily(Brush p,int x,int y,double scale) {
        p.push(x,y,scale);
        p.wash(oval(0,1,19,10),INK,107);
        p.solid(curve(-16,-2,-11,-13,9,-9,17,-8,17,-3,1,-3,-3,-1,
                8,2,14,4, 4,9,-7,5,-18,4,-16,-2), 0x236567,1.9);
        p.stroke(curve(-12,-4,-7,-9,4,-8),0x64B999,2.5);
        p.stroke(-6,0,-9,2,0x71CBA3,1.3);
        p.pop();
    }

    private static void lotus(Brush p,boolean bloom) {
        lily(p,11,-8,.70);
        lily(p,-5,0,1);
        if (!bloom) return;
        p.glow(-3,-9,27,BLOOM,137);
        for(int i=-2;i<=2;i++) {
            p.push(-3,-2,(i==0)?1:.85);
            p.rotate(i*.57);
            p.solid(curve(0,0,-8,-8,0,-17,8,-8,0,0),i==0?BLOOM:0xD677B3,1.6);
            p.stroke(0,-12,1,-5,0xFAD7FB,1.8);
            p.pop();
        }
        p.star(-3,-8,5,LIGHT);
    }

    static void mist(Brush p,Random random) {
        for(int i=0;i<38;i++) {
            p.push(random.nextInt(1000),random.nextInt(690),1);
            p.g.scale(1,.14 + random.nextDouble()*.16);
            p.glow(0,0,85+random.nextInt(110),0xF5D7FF,20+random.nextInt(17));
            p.pop();
        }
    }
}
