package firefly.ui;

import firefly.engine.Fx;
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
                case SPARK -> .24;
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

    void draw(Graphics2D g) {
        for(Burst b:active) {
            Fx fx=b.event();
            int x=(int)fx.x(), y=(int)fx.y();
            double life=(time-b.born())/b.lifetime();
            Color hue=switch(fx.kind()) {
                case HIT -> LIGHT;
                case SPARK -> ACCENT[3];
                case KILL, REWARD, NOVA -> GOLD;
                case FREEZE -> ICE;
                case BLAST -> ACCENT[2];
                case HEAL, BUILD -> MINT;
                case LEAK -> ROSE;
            };
            Color fade=alpha(hue,(int)(255*(1-life)));
            switch(fx.kind()) {
                case HIT -> star(g,x,y,17*(1-life),6,fade);
                case SPARK -> lightning(g,fx,fade);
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
                    scatter(g,x,y,life,fade,r+14);
                }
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
