package firefly.ui;

import firefly.art.Art;
import firefly.data.Branch;
import firefly.data.EnemyType;
import firefly.data.Point;
import firefly.data.Route;
import firefly.engine.*;
import java.awt.*;
import java.awt.geom.*;
import static firefly.ui.Ink.*;

/** 只在选中单位或指向敌人时显示详细的影响范围，避免多层大圆遮挡战局。 */
final class TacticalOverlay {
    private static final Color CURSE=c(0xEB9AFF);
    private static final Color WARM=c(0xFFAF51);
    private static final Color RED=c(0xFF646B);

    static void aura(Graphics2D g,Enemy enemy,int mouseX,int mouseY) {
        if(enemy.silenced() || enemy.frozen()) return;
        int radius=switch(enemy.type()) {
            case DRUM -> 120;
            case HEX -> 155;
            case SHAMAN -> 95;
            default -> 0;
        };
        if(radius==0) return;
        Color tint=enemy.type()==EnemyType.HEX?CURSE:enemy.type()==EnemyType.DRUM?WARM:MINT;
        int x=(int)enemy.x(), y=(int)enemy.y();
        if(Math.hypot(x-mouseX,y-mouseY)<32) {
            disk(g,x,y,radius,alpha(tint,38));
            ring(g,x,y,radius,alpha(tint,199));
        }
        glow(g,x,y,44,alpha(tint,105));
        g.setColor(tint);
        g.setStroke(new BasicStroke(2.5f));
        g.drawOval(x-24,y+9,48,14);
    }

    static void statuses(Graphics2D g,Enemy enemy,int x,int y,int width,int top) {
        if (enemy.blocked()) {
            line(g,x-13,y+19,x+13,y+19,4.2f,DEEP);
            line(g,x-13,y+19,x+13,y+19,2,MINT);
            for(int offset:new int[]{-9,0,9}) line(g,x+offset,y+14,x+offset,y+23,2.5f,MINT);
        }
        int at=x-width/2-8;
        if (enemy.inspired()) {
            chevron(g,at,top+3,WARM);
            at-=13;
        }
        if (enemy.burning()) {
            star(g,at,top+1,10,5,RED);
            star(g,at,top+1,5,4,GOLD);
            at-=13;
        }
        if (enemy.silenced()) {
            disk(g,at,top+2,8,DEEP);
            ring(g,at,top+2,6,ICE);
            line(g,at-4,top-2,at+4,top+6,2,ICE);
        }
    }

    static String effects(Enemy e) {
        StringBuilder hint=new StringBuilder(e.type().resistance());
        if (e.silenced()) hint.append("   沉默");
        if (e.blocked()) hint.append("   遭拦截");
        if (e.inspired()) hint.append("   鼓舞");
        if (e.frozen()) hint.append("   冻结");
        if (e.burning()) hint.append("   灼烧");
        return hint.toString();
    }

    static void curse(Graphics2D g,int x,int y) {
        glow(g,x,y,48,alpha(CURSE,145));
        box(g,x-23,y-53,46,20,7,c(0x3A194F),CURSE);
        mid(g,"诅咒",x,y-43,13,LIGHT);
    }

    static void flag(Graphics2D g,Point point,Color tint) {
        int x=(int)point.x(), y=(int)point.y();
        disk(g,x,y,6,DEEP);
        disk(g,x,y,4,tint);
        line(g,x,y,x,y-33,4,SKY);
        line(g,x,y,x,y-33,1.5f,LIGHT);
        Polygon banner=new Polygon(
                new int[]{x,x+23,x+17,x+23,x},
                new int[]{y-33,y-31,y-24,y-17,y-19},5);
        g.setStroke(new BasicStroke(3));
        g.setColor(SKY);
        g.draw(banner);
        g.setColor(tint);
        g.fill(banner);
        star(g,x+8,y-25,5,4,DEEP);
    }

    static void station(Graphics2D g,Game game,Tower tower,boolean aiming,int mx,int my) {
        Point post=tower.rally();
        int radius=Game.guardRange(tower.branch());
        disk(g,post.x(),post.y(),radius,alpha(MINT,29));
        ring(g,post.x(),post.y(),radius,alpha(MINT,154));
        if(!aiming) return;
        Point camp=game.stage().slots().get(tower.slot());
        double reach=game.range(tower.type(),tower.level());
        for(Route route:game.stage().routes()) {
            for (Point p:route.points()) {
                if (p.x()>=26 && p.x()<=974 && p.y()>=26 && p.y()<=664 && p.distance(camp)<=reach) {
                    disk(g,p.x(),p.y(),3,alpha(MINT,180));
                }
            }
        }
        if(mx<0 || mx>=1000 || my<0 || my>=690) return;
        Point site=game.rallyPoint(tower.slot(),mx,my);
        if (site==null) {
            line(g,mx-8,my-8,mx+8,my+8,4,ROSE);
            line(g,mx+8,my-8,mx-8,my+8,4,ROSE);
        } else {
            line(g,camp.x(),camp.y(),site.x(),site.y(),2.5f,LIGHT);
            ring(g,site.x(),site.y(),radius,GOLD);
            flag(g,site,GOLD);
        }
    }

    static void soldiers(Graphics2D g,Game game,int selected,double time) {
        for (Tower t:game.towers()) {
            if(t.rally()!=null && t.slot()==selected) flag(g,t.rally(),MINT);
        }
        for (Guard soldier:game.guards()) {
            if (!soldier.alive()) continue;
            Tower camp=game.tower(soldier.slot());
            int x=(int)soldier.x(), y=(int)soldier.y();
            if (camp.commandTime()>0) {
                glow(g,x,y,32,alpha(GOLD,185));
                chevron(g,x,y-29,GOLD);
            }
            Art.guard(g,x,y,35,time,soldier.fighting(),camp.branch());
            box(g,x-14,y-23,28,6,3,SKY,null);
            int health=(int)Math.ceil(soldier.hp()*24/soldier.maxHp());
            box(g,x-12,y-22,health,4,2,MINT,null);
            if (soldier.fighting() && camp.branch()!=Branch.HUNTER) {
                star(g,x+14,y-7,6+2*Math.cos(time*19),4,LIGHT);
            }
        }
    }

    private static void ring(Graphics2D g,double x,double y,double radius,Color color) {
        g.setColor(color);
        g.setStroke(new BasicStroke(1.8f));
        g.draw(new Ellipse2D.Double(x-radius,y-radius,2*radius,2*radius));
    }

    private static void chevron(Graphics2D g,int x,int y,Color fill) {
        disk(g,x,y,8,SKY);
        line(g,x-4,y+1,x,y-3,2.6f,fill);
        line(g,x+4,y+1,x,y-3,2.6f,fill);
        line(g,x,y-2,x,y+4,2.6f,fill);
    }
}
