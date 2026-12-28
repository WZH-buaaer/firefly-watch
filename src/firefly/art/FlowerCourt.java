package firefly.art;

import java.awt.BasicStroke;
import java.awt.GradientPaint;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

import static firefly.art.Brush.*;

/** 蚀日花庭。地图围绕日环展开，中央祭坛的占地与四个内侧塔座分离。 */
final class FlowerCourt {
    private static final int X = 480, Y = 345;
    private static final int JADE = 0x216260;
    private static final int LEAF = 0x34997A;
    private static final int BUD = 0x85D697;
    private static final int STONE = 0x406073;
    private static final int RIM = 0x82AAAD;
    private static final int BRONZE = 0xB77945;
    private static final int WINE = 0x7C2652;
    private static final int ROSE = 0xE34E6A;
    private static final int CORAL = 0xFF8966;

    private FlowerCourt() { }

    static boolean nearAltar(double x, double y, double radius) {
        return Math.hypot(x-X, y-Y) < 96 + radius;
    }

    static void garden(Brush p, Random random) {
        p.g.setPaint(new GradientPaint(0,0,alpha(0x19344A,255),0,690,alpha(0x122040,255)));
        p.g.fillRect(0,0,1000,690);
        p.glow(X,Y,638,0x359487,218);
        // 花圃之间露出残存的菱形地砖，靠近祭坛的纹样更清楚。
        for (int y=0; y<711; y+=24) {
            for (int x=(y/24%2)*32; x<1040; x+=64) {
                double r = random.nextDouble();
                p.wash(poly(x-30,y,x,y-22,x+30,y,x,y+22),
                        r<.35 ? INK : 0x6ED4C0,16+random.nextInt(22));
                if (r>.81) {
                    p.wash(poly(x-7,y,x,y-5,x+7,y,x,y+5),0x9CD5C0,53);
                }
            }
        }
        for (int i=0; i<350; i++) {
            int x=random.nextInt(1000), y=random.nextInt(690);
            int r=13+random.nextInt(45);
            p.wash(oval(x,y,r,r*.68),i%2==0 ? INK : JADE,57);
        }
        for (int i=0; i<850; i++) {
            int x=random.nextInt(1000), y=random.nextInt(690);
            p.push(x,y,.42+random.nextDouble()*.7);
            p.rotate(random.nextDouble()*Math.PI);
            p.wash(curve(-6,0, -2,-4,5,0, 1,6,-6,0), i%4==0 ? CORAL : BUD,90);
            p.pop();
        }
        p.push(X,Y,1);
        // 岩石地面上残缺的刻度盘，放射线指向内圈塔座。
        for (int i=0; i<32; i++) {
            p.push(0,0,1);
            p.rotate(i*Math.PI/16);
            if (i%4==0) {
                p.wash(poly(-12,-97,0,-167,12,-97),GOLD,62);
                p.wash(poly(0,-97,0,-167,12,-97),INK,117);
            } else {
                p.wash(poly(-9,-100,0,-120,9,-100),RIM,86);
            }
            p.wash(poly(-10,-134,-12,-151,12,-151,10,-134),STONE,155);
            p.wash(poly(-10,-134,-10,-138,10,-138,10,-134),BRONZE,114);
            p.pop();
        }
        p.stroke(oval(0,0,129,129),0x477374,2);
        p.stroke(oval(0,0,154,154),0x608376,1.6);
        altar(p);
        p.pop();
    }

    /** 按合并后的真实路线裁剪砖纹。双向共用的甬道只有一层拼缝。 */
    static void paving(Brush p, Shape road, Random random) {
        Brush tiles = new Brush(p.g);
        tiles.g.clip(new BasicStroke(51,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND)
                .createStrokedShape(road));
        for (int y=0; y<690; y+=20) {
            for (int x=(y/20%2)*16-32; x<1000; x+=32) {
                tiles.wash(new RoundRectangle2D.Double(x,y,30,18,6,6),
                        random.nextInt(4)==0 ? BRONZE : 0xFFE49C,50);
                tiles.wash(poly(x+3,y+16,x+28,y+16,x+28,y+18,x+3,y+18),BRONZE,75);
            }
        }
        tiles.dispose();
    }

    private static void altar(Brush p) {
        p.glow(0,8,135,INK,202);
        p.solid(oval(0,10,92,81),0x243C50,3);
        p.solid(oval(0,2,92,81),STONE,3);
        p.stroke(oval(0,1,87,77),RIM,2);
        for (int i=0; i<24; i++) {
            p.push(0,2,1);
            p.g.scale(1,.88);
            p.rotate(i*Math.PI/12);
            p.stroke(0,-92,0,-74,0x263C53,2.6);
            p.pop();
        }
        p.solid(oval(0,0,78,68),0x1A3148,3);
        p.stroke(oval(0,0,75,65),BRONZE,2);
        // 两根斑驳的古柱托起断拱，下端藤蔓缠绕，前方铺设石阶。
        p.stroke(new Arc2D.Double(-66,-77,132,132,17,146,Arc2D.OPEN),INK,16);
        p.stroke(new Arc2D.Double(-66,-77,132,132,17,146,Arc2D.OPEN),STONE,11);
        p.stroke(new Arc2D.Double(-66,-77,132,132,17,146,Arc2D.OPEN),BRONZE,2);
        for (int side : new int[]{-1,1}) {
            p.push(65*side,35,.91);
            if (side<0) p.mirror();
            pillar(p,false);
            p.pop();
        }
        for (int i=0; i<3; i++) {
            int y=50+i*13, r=27+7*i;
            p.solid(poly(-r,y-10,r,y-10,r+6,y+5,-r-6,y+5),0x2B405A,2);
            p.fill(poly(-r+1,y-9,r-1,y-9,r+4,y,-r-4,y),STONE);
            p.stroke(-r-3,y,r+3,y,RIM,2);
            p.stroke(-5,y,5,y,GOLD,2);
        }
        for (int side : new int[]{-1,1}) {
            p.push(side*53,60,.9);
            if (side<0) p.mirror();
            bouquet(p);
            p.pop();
        }
        eclipse(p);
    }

    private static void eclipse(Brush p) {
        p.push(0,-12,1);
        p.glow(0,0,89,0xFF6027,212);
        p.glow(0,0,62,GOLD,201);
        for (int i=0; i<16; i++) {
            p.push(0,0,1);
            p.rotate(i*Math.PI/8);
            int reach = i%4==0 ? -66 : i%2==0 ? -56 : -46;
            p.fill(poly(-7,-33,0,reach,7,-33),0xEF904B);
            p.fill(poly(-6,-33,0,reach,1,-33),GOLD);
            if (i%2==0) {
                p.fill(poly(-4,-36,0,reach+5,4,-36),LIGHT);
                p.spot(0,reach-4,1.8,LIGHT);
            }
            p.pop();
        }
        p.stroke(oval(0,0,43,43),GOLD,1.6);
        p.spot(0,0,36,0xFFAE3E);
        p.spot(0,0,33,LIGHT);
        p.spot(-1.2,-1.6,30,0x17182E);
        p.stroke(new Arc2D.Double(-28,-28,54,53,12,135,Arc2D.OPEN),0x57284B,2.3);
        p.glow(20,24,36,GOLD,162);
        p.star(21,24,13,0xFFFFFF);
        p.star(-29,-15,6.5,LIGHT);
        p.star(-39,24,3.7,LIGHT);
        p.pop();
    }

    static void plant(Brush p, int kind, Random random) {
        if (kind==0) {
            if (random.nextInt(4)==0) pillar(p,true);
            else tallBloom(p,random);
        } else if (kind==1) {
            if (random.nextBoolean()) bouquet(p);
            else succulent(p);
        } else {
            p.push(0,0,.52);
            switch (random.nextInt(4)) {
                case 0 -> poppy(p,0,-13,1.06,true);
                case 1 -> succulent(p);
                default -> leaves(p);
            }
            p.pop();
        }
    }

    private static void pillar(Brush p, boolean broken) {
        p.wash(oval(0,0,25,8),INK,152);
        p.solid(poly(-15,-68,15,-68,15,-10,-15,-10),0x2E4056,3.6);
        p.fill(poly(-13,-67,6,-67,6,-11,-13,-11),STONE);
        p.stroke(-10,-61,-10,-14,RIM,3);
        p.stroke(9,-60,9,-16,INK,2);
        p.stroke(0,-52,0,-29,BRONZE,2.8);
        p.solid(poly(-18,-12,18,-12,22,-1,-22,-1),STONE,3);
        p.stroke(-15,-10,15,-10,RIM,2);
        if (broken) {
            p.solid(poly(-15,-55,-15,-84,-1,-89,3,-80,14,-78,15,-55),STONE,2.6);
            p.fill(poly(-13,-83,-2,-86,3,-79,13,-77,0,-74,-13,-76),RIM);
            p.stroke(-1,-75,5,-64,INK,2.4);
            p.stroke(5,-64,0,-57,INK,2.4);
        } else {
            p.solid(poly(-23,-80,23,-80,17,-65,-17,-65),STONE,3.5);
            p.stroke(-17,-75,17,-75,RIM,3);
            p.stroke(-14,-69,14,-69,BRONZE,2);
            p.solid(poly(0,-85,7,-73,0,-60,-7,-73),GOLD,2.5);
            p.star(0,-73,3.8,LIGHT);
        }
        var vine = curve(-16,-7, 4,-25,16,-23, 28,-30,9,-40);
        p.stroke(vine,INK,6);
        p.stroke(vine,LEAF,3.4);
        p.fill(curve(-3,-16,-6,-29,1,-33, 8,-22,-3,-16),LEAF);
        p.fill(curve(-1,-17,11,-25,13,-12, 7,-9,-1,-17),BUD);
        poppy(p,16,-34,.63,false);
        if (broken) bouquet(p);
    }

    /** 高大的朱红花丛取代旧地图上的松树。 */
    private static void tallBloom(Brush p, Random random) {
        p.wash(oval(0,-2,31,9),INK,146);
        var stem = curve(2,-5, -19,-49,4,-76);
        p.stroke(stem,INK,11);
        p.stroke(stem,LEAF,6);
        for (int i=0; i<3; i++) {
            p.push(i==0 ? 2 : -5,-9-17*i,1.47-i*.11);
            leaves(p);
            p.pop();
        }
        if (random.nextBoolean()) {
            poppy(p,0,-73,1.5,random.nextBoolean());
            poppy(p,16,-39,.94,false);
            bud(p,-12,-44);
        } else {
            p.push(-2,-58,1.42);
            succulent(p);
            p.pop();
            p.push(11,-24,.82);
            bouquet(p);
            p.pop();
        }
    }

    private static void succulent(Brush p) {
        for (int i=-2; i<=2; i++) {
            p.push(0,0,i%2==0 ? .85 : 1);
            p.rotate(i*.59);
            p.solid(curve(0,0,-14,-15,0,-27,10,-15,0,0),0x195562,1.8);
            p.fill(curve(0,-5,-9,-14,0,-25,4,-14,0,-5),0x318887);
            p.stroke(-2,-17,0,-23,BUD,1.4);
            p.pop();
        }
        p.spot(2,-8,2.4,GOLD);
        p.spot(-3,-6,2.5,CORAL);
        p.spot(0,-3,2,ROSE);
    }

    private static void leaves(Brush p) {
        for (int side : new int[]{-1,1}) {
            p.push(0,0,1);
            if (side<0) p.mirror();
            p.rotate(side*.14);
            p.solid(curve(-3,1, -1,-21,22,-18, 22,-4,10,1,
                    2,3,-3,1),JADE,1.8);
            p.fill(curve(-1,-2, 3,-16,20,-16, 8,-9,-1,-2),LEAF);
            p.stroke(8,-9,17,-14,BUD,1.3);
            p.pop();
        }
    }

    private static void bouquet(Brush p) {
        p.wash(oval(0,0,22,5),INK,117);
        leaves(p);
        poppy(p,-5,-15,.95,false);
        poppy(p,10,-7,.68,true);
        bud(p,-15,-5);
    }

    private static void poppy(Brush p, int x, int y, double scale, boolean dark) {
        p.push(x,y,scale);
        int base = dark ? 0x79365F : WINE;
        int petal = dark ? 0xC33B71 : ROSE;
        p.spot(0,0,13.5,INK);
        for (int i=0; i<5; i++) {
            p.push(0,0,1);
            p.rotate(i*Math.PI*.4);
            p.solid(curve(-3,-1, -13,-11,-5,-15, 3,-20,9,-12,
                    13,-4,-3,-1),base,1.8);
            p.fill(curve(-3,-4, -10,-13,-1,-15, 5,-17,8,-10,
                    1,-12,-3,-4),petal);
            p.stroke(-3,-13,1,-14,CORAL,1.9);
            p.pop();
        }
        p.spot(0,0,6,INK);
        p.spot(0,0,4,GOLD);
        p.star(-1,-1,3,LIGHT);
        p.pop();
    }

    private static void bud(Brush p, int x, int y) {
        p.spot(x,y,3,ROSE);
        p.spot(x-1,y-1,1.6,CORAL);
    }
}
