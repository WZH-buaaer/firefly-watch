package firefly.art;

import firefly.data.Mechanism;
import static firefly.art.Brush.*;

/** 地图机关共用六边形插座，轮廓与可建塔的圆台分开。所有姿态都以插座中心为原点。 */
final class Machinery {
    private static final int BRONZE = 0xB3663F;
    private static final int STEEL = 0x647DA0;
    private static final int WATER = 0x26A7F7;
    private static final int FOAM = 0xA5FCFF;
    private static final int HEAT = 0xFF5D28;

    private Machinery() { }

    static void draw(Brush p, Mechanism.Kind kind, int frame) {
        int light = switch (kind) {
            case SLUICE -> FOAM;
            case VOLCANO -> 0xFFAA34;
            case BALLISTA -> LIGHT;
        };
        boolean on = frame > 0;
        p.wash(oval(0,13,47,37),INK,135);
        if (on) p.glow(0,0,62,light,254);
        var base = poly(-43,-19,0,-43,43,-19,43,23,0,46,-43,23);
        p.solid(base,0x26334D,7.8);
        p.stroke(base,on ? light : GOLD,4);
        p.fill(poly(-34,19,0,38,34,19,0,5),0x475978);
        if (on) p.glow(0,-2,45,light,190);
        for (int x : new int[]{-38,38}) p.spot(x,19,2.5,LIGHT);
        switch (kind) {
            case SLUICE -> sluice(p,frame);
            case VOLCANO -> volcano(p,frame);
            case BALLISTA -> ballista(p,frame);
        }
    }

    private static void sluice(Brush p, int frame) {
        boolean open = frame>0;
        p.solid(poly(-24,-28,24,-28,23,16,-23,16),0x13365B,3);
        for (int y=-19; y<6; y+=11) {
            if (!open || y<0) {
                p.push(0,open ? -5 : 0,1);
                p.solid(poly(-24,y-6,24,y-6,24,y+6,-24,y+6),0xAD6140,3);
                p.stroke(-17,y-2,13,y-2,0xF7995B,2.8);
                p.pop();
            }
        }
        for (int side : new int[]{-1,1}) {
            p.push(0,0,1);
            if (side<0) p.mirror();
            p.solid(poly(18,-27,35,-27,38,15,17,15),STEEL,3.6);
            p.stroke(23,-21,23,7,0xABDCFD,3.7);
            p.solid(poly(15,-35,37,-35,37,-25,15,-25),GOLD,3.2);
            p.stroke(20,-31,31,-31,LIGHT,2.8);
            p.pop();
        }
        p.solid(oval(0,-23,14,14),GOLD,3.2);
        p.spot(0,-23,10,INK);
        p.push(0,-23,1);
        p.rotate(frame*Math.PI/12);
        p.stroke(0,-8,0,8,FOAM,4.5);
        p.stroke(-8,0,8,0,FOAM,4.5);
        p.pop();
        p.solid(curve(-16,open ? -6 : 9, 0,open ? -11 : 4,16,open ? -6 : 9,
                17,16,30,20, 41,34,18,30, 11,40,-3,34,
                -19,40,-21,29, -45,34,-29,18, -18,17,-16,open ? -6 : 9),WATER,3.4);
        for (int i=-1;i<=1;i++) {
            int y=open ? (frame*5+i*7+28)%30-2 : 13;
            p.stroke(i*10,y,i*15,y+7,FOAM,4);
        }
        p.stroke(curve(-30,24,-19,17,-9,25, 0,15,9,25, 19,18,29,24),0xE6FFFF,4);
        if (open) {
            for (int i=-1;i<=1;i+=2) {
                p.spot(41*i,7-frame,4.5,FOAM);
                p.star(33*i,26+frame,5,LIGHT);
            }
        }
    }

    private static void volcano(Brush p, int frame) {
        double phase = frame*Math.PI/3;
        p.solid(poly(-38,19,-25,-15,-10,-22,21,-15,34,9,37,22,4,34,-26,27),
                0x57374F,4);
        p.fill(poly(-35,18,-22,-10,-7,-8,-16,17,-29,23),0x99647A);
        p.fill(poly(6,-9,22,0,30,20,19,25,3,14),0x392441);
        p.solid(oval(-1,-13,24,11),HEAT,3.5);
        for (int i=-1;i<=1;i++) {
            var stream = curve(i*13,-8,i*16,0,i*20,5,i*15,11,i*22,22);
            p.stroke(stream,HEAT,8);
            p.stroke(stream,GOLD,3);
        }
        p.glow(0,-10,42,HEAT,189);
        if (frame>0) {
            p.push(0,-12,1);
            p.g.scale(1.2,1.19+.14*Math.sin(phase));
        } else p.push(0,-12,.78);
        p.solid(curve(-12,5, -23,-6,-13,-20, -12,-12,-6,-9,
                -2,-18,-6,-32, 9,-27,10,-12, 15,-17,14,-22,
                26,-4,11,5, 2,10,-12,5),HEAT,3.4);
        p.fill(curve(-9,3,-4,-2,0,-17,16,-4,8,4,0,10,-9,3),LIGHT);
        p.pop();
        if (frame>0) {
            for (int i=0;i<3;i++) {
                int t=(frame+i*2)%6;
                p.spot((i%2==0 ? 1 : -1)*(17+4*t),-18-t*5,5-.45*t,GOLD);
            }
        }
    }

    private static void ballista(Brush p, int frame) {
        p.solid(oval(0,5,31,26),STEEL,4);
        p.solid(oval(0,3,25,21),BRONZE,4);
        p.push(0,0,1);
        p.rotate(-.65);
        int draw = frame>0 ? 4 : 28;
        p.solid(poly(-36,-10,25,-9,25,9,-36,10),0xC7763F,4);
        p.stroke(-30,0,25,0,INK,6);
        for (int side : new int[]{-1,1}) {
            p.push(0,0,1);
            if (side<0) p.g.scale(1,-1);
            p.stroke(-draw,0,-9,-39,INK,5);
            p.stroke(-draw,0,-9,-39,LIGHT,2.4);
            var limb = curve(17,0,19,-22,-11,-41, -8,-31,0,-19,5,-9,5,0);
            p.solid(limb,GOLD,3.8);
            p.stroke(12,-6,7,-20,LIGHT,3.4);
            p.solid(oval(-10,-39,4.6,4.6),0x7AEEDD,2.8);
            p.pop();
        }
        p.stroke(-29,0,35,0,INK,11);
        p.stroke(-29,0,35,0,GOLD,5);
        p.solid(poly(20,-14,50,0,20,14,25,0),0xB4EAF5,3.8);
        p.fill(poly(26,-9,43,0,28,0),0xFFFFFF);
        p.solid(poly(-19,0,-32,-10,-43,-10,-33,0,-43,10,-32,10),0x57CEB7,3.4);
        if (frame>0) {
            p.glow(35,0,24,GOLD,213);
            p.star(39,0,9+frame,LIGHT);
        }
        p.pop();
    }
}
