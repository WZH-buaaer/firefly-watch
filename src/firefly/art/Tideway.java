package firefly.art;

import firefly.data.Stage;
import java.awt.GradientPaint;
import java.awt.geom.Path2D;
import java.util.Random;

import static firefly.art.Brush.*;

/** 潮汐水道。海面、潮间带、港口与栈桥分层绘制，水闸由战场界面单独驱动。 */
final class Tideway {
    private static final int DEEP = 0x104D7C;
    private static final int SEA = 0x1388A3;
    private static final int FOAM = 0x99F5ED;
    private static final int SAND = 0xE2B96B;
    private static final int GRASS = 0x4BA16A;
    private static final int LEAF = 0x9CDF6B;
    private static final int TIMBER = 0x945040;
    private static final int CEDAR = 0xCE7650;
    private static final int LINEN = 0xFFF1B9;
    private static final int RED = 0xE95846;

    private Tideway() { }

    static void ground(Brush p, Stage stage, Random rng) {
        sea(p,stage.width(),stage.height(),rng);
        islands(p,stage,rng);
        // 碧湾上港、潮池下港及南端的磨坊。小艇和帆船不占用塔座。
        mill(p,439,155,.85);
        mill(p,1170,834,1.07);
        mill(p,1260,203,.63);
        pier(p,175,129,-1,.86);
        pier(p,176,851,1,.95);
        pier(p,1103,665,-1,.82);
        lighthouse(p,1295,813);
        sail(p,102,99,.85,RED);
        sail(p,879,107,.75,0xF6973F);
        sail(p,70,883,.87,0xE25F53);
        sail(p,761,894,.86,0xF1953A);
        sail(p,1334,900,.65,0x38BBC5);
        sail(p,88,379,.55,0xFFD66C);
        // 低矮的海枣、星贝和礁石沿海堤分布。
        int[] palms = {237,137,347,175,1017,129,1162,162,1352,258,
                77,705,463,696,1246,305,648,917,952,921,1384,695};
        for (int i=0;i<palms.length;i+=2) {
            p.push(palms[i],palms[i+1],.78+rng.nextDouble()*.32);
            if(i%4==0) p.mirror();
            palm(p);
            p.pop();
        }
    }

    private static void sea(Brush p, int width, int height, Random rng) {
        p.g.setPaint(new GradientPaint(0,0,alpha(DEEP,255),0,height,alpha(0x123663,255)));
        p.g.fillRect(0,0,width,height);
        for (int i=0;i<100;i++) {
            int x=rng.nextInt(width), y=rng.nextInt(height);
            p.glow(x,y,90+rng.nextInt(188),i%3==0 ? 0x11C7C5 : SEA,122);
        }
        for (int i=0;i<3600;i++) {
            int x=rng.nextInt(width), y=rng.nextInt(height);
            p.wash(oval(x,y,2+rng.nextInt(29),.6+rng.nextDouble()*2.3),
                    i%3==0 ? INK : FOAM, 15+rng.nextInt(32));
        }
        for (int i=0;i<360;i++) {
            p.push(rng.nextInt(width),rng.nextInt(height),.42+rng.nextDouble()*.71);
            p.stroke(curve(-16,0,-7,6,0,-2,9,5,17,-1),i%4==0 ? FOAM : 0x62C4D3,2);
            if (i%4==0) p.stroke(2,6,10,6,FOAM,1.8);
            if (i%11==0) p.star(-17,-4,4,LINEN);
            p.pop();
        }
        // 鱼群隐约映在水面下方。
        for (int i=0;i<46;i++) {
            p.push(rng.nextInt(width),rng.nextInt(height),.57+rng.nextDouble()*.55);
            if (rng.nextBoolean()) p.mirror();
            for (int j=0;j<3;j++) {
                p.push(-14*j,(j%2==0 ? -8 : 12)+j*7,.7+rng.nextDouble()*.39);
                p.rotate(-.32);
                p.wash(curve(-9,0,2,-8,13,0,2,8,-9,0),INK,80);
                p.wash(poly(-9,0,-16,-4,-16,4),INK,80);
                p.pop();
            }
            p.pop();
        }
    }

    private static void islands(Brush p, Stage stage, Random rng) {
        // 先合并岛岸轮廓，再按离岸距离描出浅滩和浪花。同一块地上的塔座间不重画岸线。
        Path2D shore = new Path2D.Double();
        int[][] coast = {
                {278,172,116,90},{414,120,114,64},{111,266,63,43},{391,290,98,92},
                {271,414,101,58},{463,393,66,65},{163,622,163,95},{369,624,142,96},
                {614,325,86,127},{863,331,76,153},{737,650,166,96},
                {1060,210,111,131},{1252,269,134,169},{1190,479,152,128},
                {1265,699,158,167},{1072,747,149,98},{1012,883,137,65},
                {616,922,111,59},{1366,426,58,110},{184,861,70,40}
        };
        for (int[] a:coast) island(shore,a[0],a[1],a[2],a[3],rng);
        for (var q:stage.slots()) island(shore,q.x(),q.y(),51,43,rng);
        p.stroke(shore,0x148EA6,61);
        p.stroke(shore,0x2BB9BB,38);
        p.stroke(shore,FOAM,24);
        p.stroke(shore,0x80DECC,19);
        p.stroke(shore,0xA77C54,12);
        p.stroke(shore,SAND,8);
        p.fill(shore,SAND);
        Brush land = new Brush(p.g);
        land.g.clip(shore);
        land.fill(shore,0x388469);
        // 独立轮廓只产生外部描边。内部的草丛使用半透明笔触。
        for (int i=0;i<1900;i++) {
            int x=rng.nextInt(stage.width()), y=rng.nextInt(stage.height());
            land.wash(oval(x,y,14+rng.nextInt(26),7+rng.nextInt(13)),
                    i%3==0 ? 0x135862 : LEAF,29);
            land.wash(poly(x,y,x-4,y-7,x+1,y-3,x+4,y-10,x+6,y-3,x+11,y-5,x+6,y+1),
                    i%2==0 ? LEAF : 0x125E58,130);
        }
        land.dispose();
        for (int i=0;i<150;i++) {
            int x=rng.nextInt(stage.width()), y=rng.nextInt(stage.height());
            if (!shore.contains(x,y)) continue;
            p.push(x,y,.46+rng.nextDouble()*.63);
            if (i%3==0) Grove.groundCover(p,Grove.colors(6),1);
            else Grove.shrub(p,Grove.colors(6));
            p.pop();
        }
    }

    private static void island(Path2D path, double x, double y, int w, int h, Random rng) {
        double[] px=new double[16], py=new double[16];
        for (int j=0;j<16;j++) {
            double f=.91+rng.nextDouble()*.20;
            px[j]=x+w*f*Math.cos(j*Math.PI/8);
            py[j]=y+h*f*Math.sin(j*Math.PI/8);
        }
        path.moveTo((px[0]+px[15])/2,(py[0]+py[15])/2);
        for (int j=0;j<16;j++) {
            int k=(j+1)%16;
            path.quadTo(px[j],py[j],(px[j]+px[k])/2,(py[j]+py[k])/2);
        }
        path.closePath();
    }

    private static void mill(Brush p, int x, int y, double size) {
        p.push(x,y,size);
        p.wash(oval(1,1,97,14),INK,112);
        p.solid(poly(-66,0,-66,-74,14,-74,14,0),0xD59159,3.5);
        p.fill(poly(-64,-60,-7,-60,-7,-13,-64,-13),LINEN);
        for (int post=-63;post<16;post+=25) {
            p.stroke(post,-68,post,-3,TIMBER,5);
        }
        for (int window:new int[]{-50,-24}) {
            p.solid(poly(window-7,-48,window+7,-48,window+7,-28,window-7,-28),0x27546B,3);
            p.stroke(window,-47,window,-30,GOLD,2);
            p.stroke(window-6,-38,window+6,-38,GOLD,2);
        }
        p.solid(poly(-81,-62,-51,-97,2,-97,31,-62,9,-59,-63,-59),0xA33840,3.7);
        p.fill(poly(-76,-67,-50,-94,-6,-94,17,-67),RED);
        for (int i=0;i<3;i++) {
            int r=8*i;
            p.stroke(-70+r,-70-r,19-r,-70-r,0xFF9464,2.5);
        }
        p.solid(poly(-48,-74,-31,-91,-14,-74,-14,-60,-48,-60),TIMBER,2.6);
        p.solid(oval(-31,-73,8,8),GOLD,3);
        p.stroke(-47,-63,-14,-63,LINEN,2.6);
        pennant(p,-6,-92,RED);
        // 木轮的明暗两层错开，使轮桨能看出侧面厚度。
        p.push(39,-35,1);
        p.stroke(oval(4,4,38,38),INK,12);
        for (int i=0;i<12;i++) {
            p.push(0,0,1);
            p.rotate(i*Math.PI/6);
            p.stroke(0,0,0,-42,INK,8);
            p.stroke(0,0,0,-41,CEDAR,4.5);
            p.solid(poly(-9,-47,9,-47,9,-39,-9,-39),TIMBER,2.6);
            p.stroke(-6,-45,6,-45,SAND,2.6);
            p.pop();
        }
        p.stroke(oval(0,0,36,36),INK,8);
        p.stroke(oval(0,0,36,36),0xC98A56,4.7);
        p.solid(oval(0,0,11,11),TIMBER,3);
        p.spot(0,0,6,GOLD);
        p.pop();
        p.stroke(curve(7,5,21,11,34,4,48,15,57,6,66,9,79,4),FOAM,4);
        for (int i=0;i<6;i++) p.spot(11+i*13,-5+(i%3)*4,2+i%3,FOAM);
        p.pop();
    }

    private static void pennant(Brush p, int x, int y, int color) {
        p.stroke(x,y,x,y-31,INK,4);
        p.solid(poly(x,y-32,x+31,y-24,x,y-16),color,2.2);
        p.stroke(x+4,y-29,x+4,y-20,LINEN,2.5);
    }

    private static void lighthouse(Brush p, int x, int y) {
        p.push(x,y,1);
        p.wash(oval(0,0,50,12),INK,130);
        p.solid(poly(-35,0,-24,-103,24,-103,35,0),0xF8E4B2,4);
        p.fill(poly(13,-101,22,-101,31,-2,18,-2),0xD5986F);
        for (int i=0;i<2;i++) {
            int w=33-5*i, h=-10-i*44;
            p.fill(poly(-w,h,w,h,w-3,h-22,-w+3,h-22),RED);
            p.solid(oval(0,h-14,6,11),DEEP,2);
        }
        p.solid(poly(-29,-101,-29,-134,29,-134,29,-101),GOLD,3);
        for (int i=-2;i<=2;i++) p.stroke(12*i,-101,12*i,-134,INK,3.2);
        p.solid(poly(-38,-134,-9,-155,9,-155,38,-134),RED,4);
        p.solid(poly(-36,-108,36,-108,36,-98,-36,-98),TIMBER,3.4);
        p.glow(0,-122,54,GOLD,202);
        p.star(0,-120,10,LIGHT);
        p.pop();
    }

    private static void pier(Brush p,int x,int y,int side,double size) {
        p.push(x,y,size);
        if (side<0) p.mirror();
        for (int j=-5;j<=5;j++) {
            int dx=j*11;
            p.solid(poly(dx-6,-17,dx+6,-17,dx+6,17,dx-6,17),j%2==0 ? CEDAR : TIMBER,1.7);
            p.stroke(dx-3,-12,dx-3,11,SAND,1.4);
        }
        for (int post:new int[]{-55,0,55}) {
            p.solid(oval(post,13,6,7),SAND,2.6);
            p.solid(oval(post,-15,6,7),SAND,2.6);
        }
        p.solid(poly(-45,-24,-21,-24,-21,1,-45,1),TIMBER,3);
        p.stroke(-41,-20,-25,-3,SAND,3);
        p.stroke(-25,-20,-41,-3,SAND,3);
        p.pop();
    }

    private static void sail(Brush p,int x,int y,double size,int tint) {
        p.push(x,y,size);
        p.wash(oval(0,3,47,9),INK,92);
        p.stroke(curve(-41,6,-19,12,-1,7,19,11,41,5),FOAM,3);
        p.solid(curve(-44,-14,-25,-8,44,-14,28,9,1,4,-30,8,-44,-14),TIMBER,3.3);
        p.stroke(-29,-7,29,-7,SAND,2.5);
        p.stroke(1,-13,1,-68,INK,4);
        p.stroke(1,-13,1,-68,TIMBER,1.9);
        p.solid(curve(5,-70,19,-41,41,-22,26,-27,5,-17,9,-38,5,-70),LINEN,2.6);
        p.fill(poly(11,-48,17,-40,30,-26,22,-26),tint);
        p.solid(curve(-4,-67,-7,-45,-31,-20,-21,-25,-4,-16,-9,-37,-4,-67),tint,2.8);
        p.solid(poly(0,-75,24,-70,0,-64),tint,1.8);
        p.pop();
    }

    private static void palm(Brush p) {
        var trunk=curve(0,0,0,-41,18,-68);
        p.stroke(trunk,INK,15);
        p.stroke(trunk,TIMBER,10);
        for (int i=0;i<5;i++) p.stroke(i*i*.62-3,-8-i*11,i*i*.62+4,-7-i*11,SAND,2.5);
        for (int i=-2;i<=2;i++) {
            p.push(17,-62,i==0 ? .9:1);
            p.rotate(i*1.06+.08);
            p.solid(curve(0,0,-17,-31,4,-52,17,-36,11,-27,9,-32,6,-32,
                    17,-18,0,0),0x196558,2.8);
            p.fill(curve(-1,-6,-7,-34,4,-47,10,-36,-1,-6),GRASS);
            p.stroke(0,-20,3,-40,LEAF,2.6);
            p.pop();
        }
        p.solid(oval(15,-61,6,7),CEDAR,2.5);
        p.solid(oval(24,-58,7,6),TIMBER,2.5);
    }

    static void bridges(Brush p) {
        bridge(p,712,185,6);
        bridge(p,832,330,4);
        bridge(p,725,775,6);
    }

    private static void bridge(Brush p,int x,int y,int boards) {
        int length=boards*12;
        p.push(x,y,1);
        for (int i=-boards; i<=boards; i++) {
            int dx=i*12;
            p.solid(poly(dx-6,-36,dx+6,-36,dx+6,36,dx-6,36),
                    i%2==0 ? 0xCD7E52 : 0xDB9456,1.9);
            p.stroke(dx-3,-30,dx-3,30,0xF5BD7A,2.4);
            p.stroke(dx+2,i%3*4,dx+2,i%3*4-14,TIMBER,1.5);
            for (int sign:new int[]{-1,1}) p.spot(dx,25*sign,1.7,TIMBER);
        }
        for (int dy:new int[]{-34,34}) {
            p.stroke(-length,dy,length,dy,INK,11);
            p.stroke(-length,dy,length,dy,TIMBER,7);
            p.stroke(-length,dy-2,length,dy-2,SAND,2);
            for (int dx=-length;dx<=length;dx+=length) {
                p.solid(oval(dx,dy,7,7),CEDAR,3);
                p.spot(dx-1,dy-2,3.2,LINEN);
            }
        }
        p.pop();
    }
}
