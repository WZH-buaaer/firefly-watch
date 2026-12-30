package firefly.ui;

import firefly.art.Art;
import firefly.data.Branch;
import firefly.data.EnemyType;
import firefly.data.Point;
import firefly.data.Route;
import firefly.data.SpiritType;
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
            case WICK -> Enemy.BARRIER_RADIUS;
            default -> 0;
        };
        if(radius==0) return;
        Color tint=enemy.type()==EnemyType.WICK?ICE:enemy.type()==EnemyType.HEX?CURSE:enemy.type()==EnemyType.DRUM?WARM:MINT;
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
        if(enemy.poisonStacks()>0) {
            int left=x+width/2+7;
            for(int i=0;i<enemy.poisonStacks();i++) {
                disk(g,left+8*i,top+2,4.5,DEEP);
                disk(g,left+8*i,top+2,3.1,c(0xABF552));
            }
        }
        if(enemy.rushing() || enemy.empowered()) {
            int sign=enemy.flip()?1:-1;
            Color tint=enemy.rushing()?WARM:c(0xFDB1FF);
            for (int j=-1;j<=1;j++)
                line(g,x+sign*18,y+j*8,x+sign*(39-6*Math.abs(j)),y+j*8,3,alpha(tint,212));
        }
        if(enemy.charging()) {
            double f=1-enemy.chargeTicks()/(double)Enemy.CHARGE_DURATION;
            ring(g,x,y,55,alpha(DEEP,206));
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(4f));
            g.draw(new Arc2D.Double(x-55,y-55,110,110,90,-360*f,Arc2D.OPEN));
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
        if (e.poisonStacks()>0) hint.append("   中毒 ×").append(e.poisonStacks());
        if (e.charging()) hint.append("   蓄力中");
        if (e.rushing()) hint.append("   冲锋");
        if (e.empowered()) hint.append("   蚀日加速");
        if (e.silenced()) hint.append("   沉默");
        if (e.blocked()) hint.append("   遭拦截");
        if (e.inspired()) hint.append("   鼓舞");
        if (e.frozen()) hint.append("   冻结");
        if (e.burning()) hint.append("   灼烧");
        return hint.toString();
    }

    /** 位置在日环上方的留白区。倒计时直接读取战斗帧，暂停、回放与三倍速一致。 */
    static void regent(Graphics2D g, Game game, boolean replay, double time) {
        if (game.stage().id()<5 && !game.stage().trial()) return;
        // 双蛾皇同场时，优先提示蓄力最接近完成的那一只。
        Enemy e=null;
        int count=0;
        for(Enemy candidate:game.enemies()) {
            if(candidate.type()!=EnemyType.REGENT) continue;
            count++;
            if(e==null || (candidate.charging() && (!e.charging() || candidate.chargeTicks()<e.chargeTicks())))
                e=candidate;
        }
        if(e!=null) {
            boolean charge=e.charging();
            boolean ready=game.cooldown(Skill.FREEZE)==0;
            Color edge=charge ? GOLD : c(0xC7A6F4);
            int t=e.chargeTicks();
            box(g,263,12,474,71,16,alpha(SKY,236),alpha(edge,charge?(int)(201+54*Math.cos(time*10)):164));
            Art.enemy(g,e.type(),302,47,62,time,false);
            label(g,e.type().title(),345,32,18,edge);
            String lane=count>1 ? "    "+(char)('A'+e.lane())+" 路  ·  共 "+count+" 只" : "";
            left(g,"阶段 "+e.phaseNumber()+lane,438,32,14,MUTE);
            right(g,(int)Math.ceil(e.hp())+" / "+(int)Math.ceil(e.maxHp()),718,32,15,LIGHT);
            box(g,345,48,372,6,3,DEEP,null);
            box(g,345,48,(int)Math.ceil(372*e.hp()/e.maxHp()),6,3,edge,null);
            for(int percent:new int[]{35,70}) {
                int notch=345+372*percent/100;
                line(g,notch,46,notch,56,4,DEEP);
                line(g,notch,46,notch,56,1.5f,LIGHT);
            }
            String note=e.empowered()?"蚀日生效    敌群获盾，移速提高 35%":
                    e.phaseNumber()==3?"最后阶段    集中火力阻止蛾皇抵达灯屋":
                    "下次蓄力   "+(e.phaseNumber()==1?"70%":"35%")+" 生命    预留冻结或沉默";
            if(charge) {
                int tenths=(t*10+Game.TICKS_PER_SECOND-1)/Game.TICKS_PER_SECOND;
                Spirit owl=game.spirit();
                boolean canSilence=owl!=null && owl.type()==SpiritType.FROST && game.canInvokeSpirit()
                        && Math.hypot(owl.x()-e.x(),owl.y()-e.y())<=owl.type().radius();
                note="蚀日蓄力   "+tenths/10+"."+tenths%10+" 秒    "+
                        (replay?"冻结或沉默可打断":canSilence?"按 G 释放霜寂打断！":
                                game.stage().trial() && game.stage().id()==5?"可用塔或守护灵打断":
                                ready?"按 E 打断！":"霜之息冷却中，可用沉默打断");
            }
            left(g,note,345,68,15,charge?GOLD:e.empowered()?ROSE:LIGHT);
        }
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
                if (p.x()>=26 && p.x()<=game.stage().width()-26 && p.y()>=26 && p.y()<=game.stage().height()-26 && p.distance(camp)<=reach) {
                    disk(g,p.x(),p.y(),3,alpha(MINT,180));
                }
            }
        }
        if(mx<0 || mx>=game.stage().width() || my<0 || my>=game.stage().height()) return;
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
