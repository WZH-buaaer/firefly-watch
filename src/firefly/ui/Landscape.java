package firefly.ui;

import firefly.art.Art;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;
import static firefly.ui.Ink.*;

/** 分层绘制黄昏、群山、湖面、近景和灯屋。静态部分只需光栅化一次。 */
final class Landscape {
    private final BufferedImage lake = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);

    Landscape(int lantern) {
        Graphics2D g = lake.createGraphics();
        quality(g);
        Random random = new Random(719);
        g.setPaint(new LinearGradientPaint(0,0,0,H,new float[]{0,.33f,.59f,1},
                new Color[]{c(0x101940),c(0x32507B),c(0xE78E89),c(0x102D46)}));
        g.fillRect(0,0,W,H);
        for (int i=0;i<250;i++) {
            int x=random.nextInt(W), y=random.nextInt(410);
            if(i%14==0) star(g,x,y,random.nextInt(5)+2,4,alpha(LIGHT,165));
            else disk(g,x,y,random.nextDouble()*1.5,alpha(LIGHT,random.nextInt(120)+80));
        }
        glow(g, 872,194,288,alpha(GOLD,80));
        glow(g, 872,194,148,alpha(LIGHT,110));
        disk(g,872,194,83,c(0xFFE294));
        disk(g,872,191,80,c(0xFFF1BD));
        for(int i=0;i<42;i++) {
            int y=random.nextInt(208)+193;
            int x=(i%2==0 ? 470 : 890)+random.nextInt(380);
            line(g,x,y,x+random.nextInt(180)+40,y,random.nextInt(6)+1,alpha(LIGHT,27));
        }
        ridge(g,random,0x585582,267,136,424,236,413,290,383,178,303);
        ridge(g,random,0x354B75,330,422,305,343,441,362,428,298,400);
        ridge(g,random,0x1E4262,414,326,422,376,446,458,389,416,360);
        g.setPaint(grad(470,360,c(0x567793),c(0x0B223F)));
        g.fillRect(0,470,W,360);
        for(int i=0;i<600;i++) {
            int y=470+random.nextInt(350);
            int x=(int)(873+random.nextGaussian()*(y-400)*.44);
            line(g,x,y,x+random.nextInt(70),y,random.nextFloat()*3,
                    alpha(i%2==0 ? GOLD : c(0xFFCEC5),random.nextInt(58)));
        }
        backgroundPines(g,random);
        // 灯屋坐落在湖边的岩台上，低处草叶和树影遮住平台的硬边。
        for(int i=0;i<50;i++) {
            int x=728+random.nextInt(743);
            int y=611+(int)(.00055*(x-1080)*(x-1080))+random.nextInt(30);
            g.setColor(c(0x0D233B));
            g.fillOval(x-92,y-22,236,178);
        }
        g.setColor(c(0x19483F));
        g.fillOval(715,570,764,161);
        g.setColor(c(0x2A6352));
        g.fillOval(746,569,704,110);
        for(int i=0;i<170;i++) {
            int x=765+random.nextInt(595), y=623+random.nextInt(58);
            line(g,x,y,x+random.nextInt(15),y,4,alpha(MINT,random.nextInt(53)));
        }
        Art.tree(g,1328,622,586);
        Art.tree(g,1214,615,413);
        Art.tree(g,835,622,275);
        Art.tree(g,739,654,163);
        glow(g,1042,538,281,alpha(GOLD,80));
        Art.cottage(g,1040,445,411,lantern);
        Art.tree(g,1352,781,419);
        Art.tree(g,12,788,668);
        Art.tree(g,140,859,416);
        for(int x=-30;x<W+50;x+=32) {
            int y=771+(int)(43*Math.sin(x*.009))+random.nextInt(46);
            disk(g,x,y,60,c(0x0A2136));
            for(int i=0;i<11;i++) {
                double angle=random.nextDouble()*1.5-.75;
                int h=random.nextInt(64)+32;
                Graphics2D b=(Graphics2D)g.create();
                b.translate(x+random.nextInt(40),y);
                b.rotate(angle);
                b.setColor(i%2==0 ? c(0x10344A) : c(0x122D43));
                b.fillOval(-8,-h,16,h);
                b.dispose();
            }
        }
        g.setPaint(new GradientPaint(0,0,alpha(SKY,244),816,0,alpha(SKY,0)));
        g.fillRect(0,0,W,H);
        g.setPaint(grad(690,130,alpha(SKY,0),alpha(SKY,200)));
        g.fillRect(0,690,W,130);
        g.dispose();
    }

    private void ridge(Graphics2D g,Random rng,int rgb,int... heights) {
        Polygon p=new Polygon();
        p.addPoint(0,504);
        for(int i=0;i<heights.length-1;i++) {
            for(int x=0;x<170;x+=5) {
                int h=heights[i]+(heights[i+1]-heights[i])*x/170;
                p.addPoint(i*170+x,h+rng.nextInt(6)+(int)(6*Math.sin(x*.067)));
            }
        }
        p.addPoint(W,heights[heights.length-1]);
        p.addPoint(W,504);
        g.setColor(c(rgb));
        g.fillPolygon(p);
    }

    private void backgroundPines(Graphics2D g,Random r) {
        for(int i=0;i<250;i++) {
            int x=r.nextInt(W);
            int base=500+Math.abs(x-778)/5;
            int h=(int)(r.nextInt(82)+50+Math.abs(x-782)*.29);
            g.setColor(x<690 ? c(0x123550) : c(0x14304A));
            if (x>655 && x<966) continue;
            for(int a=0;a<4;a++) {
                int top=base-h+h*a/6;
                int w=h*(a+2)/26;
                g.fillPolygon(new int[]{x-w,x,x+w},new int[]{top+h/2,top,top+h/2},3);
            }
            g.fillRect(x-10,base-25,20,100);
        }
    }

    void draw(Graphics2D g,double time,boolean dim) {
        g.drawImage(lake,0,0,null);
        fireflies(g,time,95,W,H);
        if(dim) {
            g.setColor(alpha(SKY,186));
            g.fillRect(0,0,W,H);
        }
    }

    static void fireflies(Graphics2D g,double t,int count,int w,int h) {
        for(int i=1;i<=count;i++) {
            double x=(i*751%w)+Math.cos(t*.61+i*45)*19;
            double y=(i*337%h)+Math.sin(t*.91+i*i)*12;
            double pulse=.5+.5*Math.sin(1.7*t+i*131);
            double radius=(1+i%4*.5)*pulse+.4;
            glow(g,x,y,radius*5.8,alpha(GOLD,(int)(105*pulse)));
            disk(g,x,y,radius,alpha(LIGHT,(int)(215*pulse+35)));
        }
    }

    static void wordmark(Graphics2D g) {
        Font font=new Font(TITLE_FONT,Font.BOLD,112);
        Shape glyphs=font.createGlyphVector(g.getFontRenderContext(),"萤火守夜人").getOutline(105,298);
        g.translate(0,7);
        g.setColor(c(0x411F2D));
        g.setStroke(new BasicStroke(9,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.draw(glyphs);
        g.translate(0,-7);
        g.setColor(c(0x291F37));
        g.setStroke(new BasicStroke(8,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.draw(glyphs);
        g.setPaint(grad(209,91,c(0xFFF9D2),c(0xFFC25B)));
        g.fill(glyphs);
        line(g,199,169,258,169,1.4f,alpha(GOLD,185));
        line(g,505,169,564,169,1.4f,alpha(GOLD,185));
        star(g,185,169,7,4,GOLD);
        star(g,578,169,7,4,GOLD);
        mid(g,"F I R E F L Y    W A T C H",382,169,18,GOLD);
        mid(g,"召集森林伙伴，守住最后一盏灯",382,355,24,LIGHT);
    }
}
