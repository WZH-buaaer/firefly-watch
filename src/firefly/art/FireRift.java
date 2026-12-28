package firefly.art;

import firefly.data.Stage;
import firefly.data.Point;
import java.awt.GradientPaint;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Random;

import static firefly.art.Brush.*;

/** 熔火裂谷。中央桥从两岸咬合，桥板下仍能看见熔流的反光。 */
final class FireRift {
    private static final int BASALT = 0x392B44;
    private static final int SHALE = 0x614357;
    private static final int RIM = 0xB15D57;
    private static final int COAL = 0x20162E;
    private static final int LAVA = 0xF24C28;
    private static final int HOT = 0xFF9E38;
    private static final int IRON = 0x59617A;

    private FireRift() { }

    static void ground(Brush p, Stage stage, Random rng) {
        int w=stage.width(), h=stage.height();
        p.g.setPaint(new GradientPaint(0,0,alpha(BASALT,255),0,h,alpha(COAL,255)));
        p.g.fillRect(0,0,w,h);
        floor(p,w,h,rng);
        // 主熔流在桥下收束。坐标三元组分别为中心横坐标、纵坐标和该截面的半宽。
        lava(p,rng, 504,-40,120, 530,112,74, 575,176,56, 545,274,45,
                615,411,39, 670,467,19, 665,555,72, 662,639,13,
                758,758,29, 780,937,49, 615,1081,93, 515,1150,90);
        lava(p,rng, 1396,192,59, 1441,241,34, 1539,302,43, 1477,444,31,
                1501,543,21, 1527,741,46, 1479,913,59, 1650,1028,104);
        lava(p,rng, -80,286,52, 49,372,26, 47,505,56, 106,669,23,
                45,812,25, 61,951,29, 186,1140,72);
        lava(p,rng, 508,102,44, 248,121,25, 67,40,28, -50,73,49);
        lava(p,rng, 577,394,26, 377,478,17, 286,381,23, 44,481,24);
        lava(p,rng, 785,948,37, 976,1002,25, 1111,985,32, 1307,1139,49);
        lava(p,rng, 1153,-45,62, 1083,220,27, 1029,404,11, 1113,547,20,
                1067,639,37, 1076,770,21, 1414,1001,39, 1543,983,33);

        // 沿断层散落的冷却岩柱、矿脉和晶簇。大块矿石避开塔座、机关和路面。
        for(int i=0;i<510;i++) {
            int x=rng.nextInt(w), y=rng.nextInt(h);
            boolean edge=x<58 || y<93 || x>w-63 || y>h-66;
            double scale=edge ? 1.1+rng.nextDouble()*.68 : .4+rng.nextDouble()*.54;
            if (!free(stage,x,y-23*scale,31*scale)) continue;
            p.push(x,y,scale);
            if (rng.nextBoolean()) p.mirror();
            if (i%6==0) crystals(p,i%12==0);
            else outcrop(p,rng);
            p.pop();
        }
        // 熔炉设在矿区的尽头，避免类似机关的朝上火苗剪影。
        furnace(p,224,629,.67);
        furnace(p,1120,177,.89);
        furnace(p,1364,1038,1.32);
        volcano(p,1369,224,1.18);
        volcano(p,398,1065,1.02);
        volcano(p,321,150,.76);
        crystalsAt(p,735,130,1.39);
        crystalsAt(p,604,929,1.51);
        crystalsAt(p,1157,503,1.16);
        crystalsAt(p,1505,905,1.28);
        crystalsAt(p,237,749,.94);
        for (int i=0;i<390;i++) {
            int x=rng.nextInt(w),y=rng.nextInt(h);
            p.glow(x,y,6+rng.nextInt(20),LAVA,132);
            if (i%8==0) p.star(x,y,3.7,LIGHT);
            else p.fill(oval(x,y,1.4,2.2),i%2==0 ? HOT : LAVA);
        }
        // 熔流边缘伸出的岩台给塔座留下稳定的落脚处。
        for (Point t:stage.slots()) {
            if (t.x()<565 || t.x()>745) continue;
            p.push(t.x(),t.y(),1);
            p.solid(poly(-39,8,-30,-19,0,-32,28,-25,39,11,21,32,-10,37,-36,23),COAL,2.4);
            p.fill(poly(-37,8,-28,-18,0,-30,27,-24,37,11,21,26,-11,31,-33,21),SHALE);
            p.stroke(-34,10,-27,-14,RIM,2.8);
            p.pop();
        }
    }

    private static boolean free(Stage stage,int x,double y,double size) {
        for (var t:stage.slots()) if (near(t,x,y,size+43)) return false;
        for (var m:stage.mechanisms()) if (near(m.center(),x,y,size+45)) return false;
        for (var r:stage.routes()) {
            if (near(r.at(r.length()),x,y,size+66)) return false;
            for (var q:r.points()) if (near(q,x,y,size+42)) return false;
        }
        return true;
    }

    private static boolean near(Point q,double x,double y,double r) {
        double dx=q.x()-x, dy=q.y()-y;
        return dx*dx+dy*dy<r*r;
    }

    private static void floor(Brush p,int w,int h,Random rng) {
        // 相邻石板共用顶点，用不等距的折线描出矿层。
        int columns=w/70+3;
        int[] a=new int[columns], b=new int[columns];
        for (int y=-20;y<h+60;y+=47) {
            int[] c=new int[columns],d=new int[columns];
            for (int i=0;i<columns;i++) {
                c[i]=i*70+rng.nextInt(43)-55;
                d[i]=y+rng.nextInt(30)-15;
                if (i==0 || y<0) continue;
                var plate=poly(a[i-1],b[i-1],a[i],b[i],c[i],d[i],c[i-1],d[i-1]);
                p.fill(plate,mix(COAL,SHALE,.17+rng.nextDouble()*.48));
                p.stroke(plate,BASALT,2.6);
                if(rng.nextInt(8)==0) p.stroke(a[i-1],b[i-1],a[i],b[i],RIM,1.9);
            }
            a=c;
            b=d;
        }
        for(int i=0;i<2900;i++) {
            int x=rng.nextInt(w), y=rng.nextInt(h);
            p.wash(poly(x-5,y,x,y-4,x+8,y,x+1,y+2),i%4==0 ? RIM : COAL,66);
        }
    }

    /** 在中心线两侧按法线展开锯齿状岩壁，三层亮度共用同一宽度函数。 */
    private static void lava(Brush p,Random rng,int... points) {
        Path2D core=new Path2D.Float();
        ArrayList<Section> slices=new ArrayList<>();
        for (int j=0;j<points.length-3;j+=3) {
            double dx=points[j+3]-points[j], dy=points[j+4]-points[j+1];
            double length=Math.hypot(dx,dy);
            int count=(int)Math.ceil(length/13);
            for(int i=0;i<count;i++) {
                double f=i/(double)count;
                double x=points[j]+f*dx, y=points[j+1]+f*dy;
                double width=points[j+2]*(1-f)+points[j+5]*f;
                double wobble=(rng.nextDouble()-.5)*width*.49;
                slices.add(new Section(x-wobble*dy/length,y+wobble*dx/length,
                        -dy/length,dx/length,width*(.79+rng.nextDouble()*.31)));
                if (slices.size()==1) core.moveTo(x,y);
                else core.lineTo(x,y);
                if (i%3==0) p.glow(x,y,width+71,LAVA,121);
            }
        }
        int[] tones={0x241326,0x853441,0xD33624,LAVA,HOT};
        double[] offsets={1.32,1.21,1.07,.88,.36};
        for(int k=0;k<tones.length;k++) {
            var side=new Path2D.Double();
            for (int i=0;i<2*slices.size();i++) {
                int index=i<slices.size() ? i : 2*slices.size()-i-1;
                Section s=slices.get(index);
                double gap=s.r*offsets[k]*(i<slices.size() ? -1 : 1);
                double x=s.x+s.nx*gap, y=s.y+s.ny*gap;
                if (i==0) side.moveTo(x,y);
                else side.lineTo(x,y);
            }
            side.closePath();
            p.fill(side,tones[k]);
        }
        p.stroke(core,0xFFBB42,4);
        for (Section s:slices) {
            double t=(rng.nextDouble()-.5)*s.r*1.64;
            p.push(s.x+t*s.nx,s.y+t*s.ny,Math.min(1.25,.36+s.r*.016));
            p.rotate(Math.atan2(s.ny,s.nx));
            if (rng.nextBoolean()) p.fill(oval(0,0,2.1,8),GOLD);
            else {
                p.fill(oval(0,0,5,9),0xBD3829);
                p.fill(oval(0,-2,4.6,7),0xE94425);
                p.stroke(-2,-7,-3,-3,GOLD,1.8);
            }
            p.pop();
        }
    }

    private record Section(double x,double y,double nx,double ny,double r) { }

    private static void outcrop(Brush p, Random rng) {
        p.wash(oval(0,0,30,8),INK,139);
        for (int i=-1;i<=1;i++) {
            int h=(i==0 ? 34:11)+rng.nextInt(18);
            p.push(i*16,-3,1);
            p.solid(poly(-12,1,-9,-h,4,-h-6,12,-h,13,0,2,5),BASALT,2.5);
            p.fill(poly(-7,-h,4,-h-4,9,-h,0,-h+6),i%2==0 ? RIM:SHALE);
            p.fill(poly(1,-h+7,9,-h+3,11,-1,0,2),COAL);
            p.stroke(-7,-h+3,-9,-4,SHALE,2.7);
            if (i==-1) p.stroke(-9,-h,-5,-h-2,HOT,2);
            p.pop();
        }
    }

    private static void crystalsAt(Brush p, int x,int y,double size) {
        p.push(x,y,size);
        crystals(p,false);
        p.pop();
    }

    private static void crystals(Brush p,boolean amber) {
        int base=amber ? 0xBC3E35 : 0x602BA0;
        int side=amber ? 0xF3832D : 0x9452E4;
        int facet=amber ? 0xFFCD62 : 0xDA82FE;
        p.glow(0,-26,58,side,178);
        p.wash(oval(0,0,31,8),INK,177);
        for (int i=-1;i<=1;i++) {
            p.push(i*8,1,i==0 ? 1 : .69);
            p.rotate(i*.49-.1);
            p.solid(poly(-10,-6,-11,-39,0,-60,12,-42,9,-4,0,0),base,3);
            p.fill(poly(-8,-36,0,-30,0,-3,-8,-8),side);
            p.fill(poly(-9,-39,0,-55,9,-41,0,-32),facet);
            p.fill(poly(0,-56,0,-32,9,-41),side);
            p.stroke(-6,-31,-5,-16,facet,2.5);
            p.star(-3,-44,3.7,LIGHT);
            p.pop();
        }
        p.solid(poly(-24,1,-12,-9,-1,-4,7,-12,24,2,4,6),SHALE,2);
        p.stroke(1,-4,7,-10,RIM,2);
    }

    private static void furnace(Brush p,int x,int y,double size) {
        p.push(x,y,size);
        p.wash(oval(0,0,66,15),INK,167);
        for (int i=0;i<2;i++) {
            p.push(27+i*20,-54-i*19,1);
            p.solid(poly(-9,23,-9,-42,9,-42,9,32),IRON,3.6);
            p.solid(poly(-13,-31,-13,-44,12,-44,12,-31),SHALE,3);
            p.stroke(-6,-27,-6,-13,0xAC8B89,2.5);
            for (int j=0;j<3;j++) p.wash(oval(-3-j*7,-50-j*10,9+j*3,6+j*2),0x79627A,117);
            p.pop();
        }
        p.solid(poly(-53,1,-47,-55,-27,-82,5,-86,36,-54,44,0),
                0x8F5149,4);
        p.fill(poly(-48,-9,-42,-54,-22,-79,0,-82,19,-48,21,-8),0xB56648);
        for (int i=-1;i<=1;i++) p.stroke(-39,-37+i*15,32,-37+i*15,SHALE,2);
        for (int h:new int[]{-66,-10}) {
            int span=h==-66 ? 40 : 53;
            p.solid(poly(-span-4,h-5,span-4,h-5,span-4,h+5,-span-4,h+5),IRON,3);
            for(int dx=-span+5;dx<span;dx+=14) p.spot(dx-4,h,2.2,GOLD);
        }
        p.solid(curve(-33,-7,-39,-53,-7,-54,23,-52,19,-7,-5,-7,-33,-7),COAL,3.6);
        p.fill(curve(-27,-11,-30,-47,-7,-47,15,-47,13,-11,0,-11,-27,-11),LAVA);
        p.fill(curve(-25,-11,-18,-20,-13,-34,-9,-19,-3,-23,4,-39,10,-11,-4,-11,-25,-11),GOLD);
        for (int i=-2;i<=2;i++) p.stroke(-7+i*9,-9,-7+i*9,-45+Math.abs(i)*4,COAL,4.3);
        p.glow(-7,-24,54,HOT,169);
        p.solid(poly(-40,-6,24,-6,35,3,-51,3),BASALT,3);
        p.stroke(-38,-3,25,-3,RIM,2);
        p.pop();
    }

    private static void volcano(Brush p,int x,int y,double size) {
        p.push(x,y,size);
        p.glow(0,-87,119,LAVA,217);
        p.wash(oval(0,2,123,22),COAL,165);
        p.solid(poly(-123,0,-71,-48,-38,-98,-21,-92,5,-100,34,-98,71,-46,
                119,-9,71,7,8,13,-43,7),BASALT,4.5);
        for (int i=-2;i<=2;i++) {
            p.push(i*15,-88,1);
            p.rotate(-i*.27);
            p.fill(poly(-2,0,-15,35,-26,65,-8,50,-11,89,12,60,10,23),SHALE);
            p.fill(poly(-3,5,1,23,6,52,-7,73,12,64,9,35),COAL);
            var trickle=curve(0,-8,-6,11,0,26,10,36,2,44,-10,51,3,63);
            p.stroke(trickle,0xA22E2C,9);
            p.stroke(trickle,LAVA,6);
            p.stroke(trickle,HOT,2.4);
            p.pop();
        }
        p.solid(oval(-1,-96,38,13),RIM,3);
        p.fill(oval(-1,-94,32,9),LAVA);
        p.fill(oval(-1,-94,22,5),GOLD);
        p.glow(0,-99,44,HOT,222);
        for (int i=0;i<11;i++) {
            double sx=32*Math.cos(i*35.8), sy=-100-4*i;
            p.glow(sx,sy,16,LAVA,91);
            p.spot(sx,sy,1.5+i%3,GOLD);
        }
        p.pop();
    }

    static void bridge(Brush p) {
        p.push(665,555,1);
        p.solid(poly(-78,-34,78,-34,78,34,-78,34),COAL,5);
        for (int i=-4;i<=4;i++) {
            int x=i*17;
            p.solid(poly(x-8,-37,x+8,-37,x+8,37,x-8,37),IRON,2.5);
            p.stroke(x-6,-26,x-6,26,0x8996AA,2.1);
            p.stroke(x+6,-26,x+6,26,0x394155,2);
            for (int a:new int[]{-1,1}) p.spot(x,a*24,2.1,0x26324B);
        }
        for (int side:new int[]{-1,1}) {
            int y=36*side;
            p.stroke(-84,y,84,y,INK,13);
            p.stroke(-81,y,81,y,0xAF664A,7);
            p.stroke(-81,y-1,81,y-1,HOT,2);
            for (int x=-76;x<=76;x+=38) {
                p.solid(poly(x-7,y-7,x+7,y-7,x+7,y+7,x-7,y+7),SHALE,3);
                p.fill(poly(x,y-5,x+5,y,x,y+5,x-5,y),GOLD);
            }
        }
        p.pop();
    }
}
