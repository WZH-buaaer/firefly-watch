package firefly.ui;

import firefly.engine.Fx;
import firefly.data.SpiritType;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;
import static firefly.ui.Ink.*;

/** 纯表现层。动画以真实秒数计时，调高模拟倍速后仍看得清闪电和收入。 */
final class Effects {
    private record Burst(Fx event,double born,double lifetime) {}
    private final List<Burst> active=new ArrayList<>();
    private double time;

    void clear() {
        active.clear();
    }

    void add(List<Fx> events) {
        for (Fx fx:events) {
            double lifespan=switch(fx.kind()) {
                case HIT -> .14;
                case SPARK, BEAM -> .24;
                case SPIRIT_SHOT -> .27;
                case SPIRIT_CAST -> .84;
                case BALLISTA -> .34;
                case VOLCANO -> .49;
                case SLUICE -> .88;
                case SPORE -> fx.radius()<=15?.26:.48;
                case BARRIER -> .38;
                case BREAK, ECLIPSE -> 1.25;
                case BUILD, NOVA, BLAST, FREEZE -> .44;
                default -> .83;
            };
            active.add(new Burst(fx,time,lifespan));
        }
    }

    void update(double dt) {
        time+=dt;
        active.removeIf(a -> time-a.born()>=a.lifetime());
    }

    void draw(Graphics2D g,int mapWidth) {
        for(Burst b:active) {
            Fx fx=b.event();
            int x=(int)fx.x(), y=(int)fx.y();
            double life=(time-b.born())/b.lifetime();
            Color hue=switch(fx.kind()) {
                case HIT -> LIGHT;
                case SPIRIT_SHOT, SPIRIT_CAST -> SpiritPanel.hue(SpiritType.values()[fx.amount()]);
                case SPARK -> ACCENT[3];
                case KILL, REWARD, NOVA -> GOLD;
                case FREEZE -> ICE;
                case BLAST -> ACCENT[2];
                case HEAL, BUILD -> MINT;
                case LEAK -> ROSE;
                case BEAM, BALLISTA -> GOLD;
                case SLUICE -> ICE;
                case VOLCANO -> c(0xFF8639);
                case SPORE -> c(0xB9F675);
                case BARRIER, BREAK -> ICE;
                case ECLIPSE, RITUAL -> c(0xFFA1E1);
            };
            Color fade=alpha(hue,(int)(255*(1-life)));
            switch(fx.kind()) {
                case HIT -> star(g,x,y,17*(1-life),6,fade);
                case SPARK -> lightning(g,fx,fade);
                case SPIRIT_SHOT -> spiritShot(g,fx,life,fade);
                case SPIRIT_CAST -> spiritCast(g,fx,life,fade);
                case BALLISTA -> bolt(g,fx,life,fade);
                case VOLCANO, SLUICE -> pulse(g,fx,life,fade);
                case BEAM -> beam(g,fx,life,fade);
                case SPORE -> {
                    double r=fx.radius()*(.3+.7*life);
                    disk(g,x,y,r,alpha(hue,fade.getAlpha()/5));
                    for(int i=0;i<7;i++) {
                        double a=i*2.4+life;
                        double d=r*(i%2==0?1:.65);
                        disk(g,x+Math.cos(a)*d,y+Math.sin(a)*d-10*life,4-life*2,fade);
                    }
                }
                case KILL, LEAK, HEAL, REWARD -> {
                    String str= switch(fx.kind()) {
                        case LEAK -> "-"+fx.amount();
                        case HEAL -> "+";
                        default -> "+"+fx.amount();
                    };
                    int pos=(int)(y-20-46*life);
                    mid(g,str,x+1,pos+2,19,alpha(SKY,fade.getAlpha()));
                    mid(g,str,x,pos,19,fade);
                    if(fx.kind()==Fx.Kind.KILL) scatter(g,x,y,life,fade,32);
                }
                default -> {
                    double r=Math.max(32,fx.radius())*(.25+.75*Math.sqrt(life));
                    g.setStroke(new BasicStroke((float)(5*(1-life)+.5)));
                    g.setColor(fade);
                    g.draw(new Ellipse2D.Double(x-r,y-r,2*r,2*r));
                    disk(g,x,y,r,alpha(hue,fade.getAlpha()/4));
                    if(fx.kind()==Fx.Kind.NOVA) {
                        for(int i=-1;i<=1;i++) {
                            line(g,x+i*64,y,x+i*64+92,y-213,6,fade);
                        }
                    }
                    if(fx.kind()!=Fx.Kind.BARRIER) scatter(g,x,y,life,fade,r+14);
                    if (fx.kind()==Fx.Kind.BREAK || fx.kind()==Fx.Kind.ECLIPSE) {
                        String title=fx.kind()==Fx.Kind.BREAK?"打断成功":"蚀日 · 敌群获盾加速";
                        int center=Math.max(114,Math.min(mapWidth-114,x)), top=(int)(y-77-22*life);
                        box(g,center-106,top-17,212,34,12,alpha(SKY,fade.getAlpha()),fade);
                        mid(g,title,center,top,18,fade);
                    }
                }
            }
        }
    }

    private void spiritShot(Graphics2D g,Fx fx,double life,Color tint) {
        double t=Math.min(1,life*1.8);
        double dx=fx.toX()-fx.x(),dy=fx.toY()-fx.y();
        for(int i=4;i>=0;i--) {
            double p=Math.max(0,t-.08*i);
            double x=fx.x()+p*dx, y=fx.y()+p*dy-72*p*(1-p);
            disk(g,x,y,7-i,alpha(tint,tint.getAlpha()*(5-i)/5));
            if(i==0) star(g,x,y,10,4,alpha(LIGHT,tint.getAlpha()));
        }
        if(t==1) {
            scatter(g,(int)fx.toX(),(int)fx.toY(),life,tint,24);
            if(fx.radius()>0) disk(g,fx.toX(),fx.toY(),fx.radius(),alpha(tint,tint.getAlpha()/3));
        }
    }

    /** 火舌、冰晶和藤叶从施法时的位置向外展开，守护灵飞离后范围仍留在原地。 */
    private void spiritCast(Graphics2D g,Fx fx,double life,Color tint) {
        double r=fx.radius(), wave=r*(1-Math.pow(1-life,4));
        double x=fx.x(),y=fx.y();
        SpiritType type=SpiritType.values()[fx.amount()];
        disk(g,x,y,wave,alpha(tint,tint.getAlpha()/4));
        g.setColor(tint);
        g.setStroke(new BasicStroke((float)(1+5*(1-life))));
        g.draw(new Ellipse2D.Double(x-wave,y-wave,2*wave,2*wave));
        for(int i=0;i<18;i++) {
            double a=i*Math.PI/9+life*.7;
            double d=wave*(i%2==0?.94:.67);
            double px=x+d*Math.cos(a),py=y+d*Math.sin(a);
            int strength=tint.getAlpha();
            switch(type) {
                case EMBER -> {
                    double flame=16+12*Math.sin(i*7+life*12);
                    line(g,px,py,px+6,py-flame,9,tint);
                    line(g,px,py,px+3,py-flame*.58,5,alpha(GOLD,strength));
                    star(g,px+4,py-flame-10*life,6,4,alpha(LIGHT,strength));
                }
                case FROST -> {
                    if(i%3==0) line(g,x,y,px,py,3,alpha(LIGHT,strength/2));
                    snow(g,(int)px,(int)py,i%3==0?16:8,tint);
                }
                case GROVE -> {
                    double u=Math.cos(a+1.2),v=Math.sin(a+1.2);
                    line(g,px-8*u,py-8*v,px+8*u,py+8*v,9,tint);
                    line(g,px,py,px+10*u,py+10*v,2,alpha(LIGHT,strength));
                    star(g,px,py-12,6,4,alpha(GOLD,strength));
                }
            }
        }
    }

    private void bolt(Graphics2D g,Fx fx,double life,Color fade) {
        double t=Math.min(1,life*2.4), tail=Math.max(0,t-.65);
        double dx=fx.toX()-fx.x(), dy=fx.toY()-fx.y();
        double x=fx.x()+t*dx, y=fx.y()+t*dy;
        line(g,fx.x()+dx*tail,fx.y()+dy*tail,x,y,8,alpha(fade,fade.getAlpha()/2));
        line(g,fx.x()+dx*tail,fx.y()+dy*tail,x,y,3,alpha(LIGHT,fade.getAlpha()));
        star(g,x,y,13,4,fade);
        if(t==1) scatter(g,(int)x,(int)y,life,fade,46);
    }

    private void pulse(Graphics2D g,Fx fx,double life,Color fade) {
        double x=fx.x(), y=fx.y(), r=fx.radius();
        boolean water=fx.kind()==Fx.Kind.SLUICE;
        double wave=r*Math.sqrt(life);
        disk(g,x,y,wave,alpha(fade,fade.getAlpha()/6));
        g.setStroke(new BasicStroke(water?5:3));
        g.setColor(fade);
        g.draw(new Ellipse2D.Double(x-wave,y-wave,2*wave,2*wave));
        for(int i=0;i<25;i++) {
            double angle=2.4*i;
            double d=water ? wave*(.76+.08*(i%4)) : r*(.27+.13*(i%6));
            double px=x+Math.cos(angle)*d, py=y+Math.sin(angle)*d;
            if(water) {
                disk(g,px,py,6-4*life,alpha(LIGHT,fade.getAlpha()));
            } else {
                double height=life*(1-life)*(76+28*(i%4));
                line(g,px,py,px-4,py-height,7,alpha(fade,fade.getAlpha()/2));
                star(g,px-4,py-height,9,4,alpha(GOLD,fade.getAlpha()));
            }
        }
    }

    private void beam(Graphics2D g,Fx e,double life,Color glow) {
        int a=glow.getAlpha();
        boolean burst=e.amount()>0;
        line(g,e.x(),e.y(),e.toX(),e.toY(),burst?14:9,alpha(glow,a/3));
        line(g,e.x(),e.y(),e.toX(),e.toY(),burst?6:4,glow);
        line(g,e.x(),e.y(),e.toX(),e.toY(),2,alpha(LIGHT,a));
        star(g,e.toX(),e.toY(),(burst?27:14)*(1-life),4,alpha(LIGHT,a));
        if(burst) {
            Color spore=alpha(c(0xCCFF80),a);
            scatter(g,(int)e.toX(),(int)e.toY(),life,spore,38);
            for(int i=0;i<e.amount();i++) {
                double angle=Math.PI*(i+1)/(e.amount()+1);
                star(g,e.toX()+28*Math.cos(angle),e.toY()-28*Math.sin(angle),8,4,spore);
            }
        }
    }

    private void scatter(Graphics2D g,int x,int y,double life,Color tint,double r) {
        for(int i=0;i<10;i++) {
            double a=i*2.4+life;
            double distance=r*(.25+.86*life);
            star(g,x+Math.cos(a)*distance,y+Math.sin(a)*distance,7*(1-life),4,tint);
        }
    }

    private void lightning(Graphics2D g,Fx e,Color tint) {
        double u=e.x(),v=e.y();
        for(int i=1;i<=7;i++) {
            double x=e.x()+(e.toX()-e.x())*i/7+(i==7?0:8*Math.cos(i*4.3));
            double y=e.y()+(e.toY()-e.y())*i/7+(i==7?0:9*Math.sin(i*3.8));
            line(g,u,v,x,y,7,alpha(tint,tint.getAlpha()/2));
            line(g,u,v,x,y,2.5f,alpha(LIGHT,tint.getAlpha()));
            u=x;
            v=y;
        }
    }
}
