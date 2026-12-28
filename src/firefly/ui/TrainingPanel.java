package firefly.ui;

import firefly.art.Art;
import firefly.data.Talent;
import firefly.data.Relic;
import firefly.engine.Phase;
import firefly.engine.Tower;
import firefly.ui.ForestPanel.Dialog;
import java.awt.*;
import static firefly.ui.Ink.*;

/** 每座三级塔的两项专长可以交叉训练。技能卡直接使用引擎的价格和数值。 */
final class TrainingPanel {
    private TrainingPanel() {}

    static void draw(Graphics2D g,ForestPanel app) {
        Controls ui=app.controls;
        Tower tower=app.game.tower(app.selected);
        Color tint=ACCENT[tower.type().ordinal()];
        ui.shade(g,976,624);
        glow(g,297,187,74,alpha(tint,80));
        Art.tower(g,tower.type(),3,297,180,108,app.time,false,tower.branch());
        label(g,tower.branch().title(),375,161,32,tint);
        left(g,"三级专长    两项都能学习，仅对这座塔生效",375,208,18,LIGHT);
        coin(g,977,172,17);
        right(g,app.game.coins()+" 金币",1117,172,23,GOLD);
        for(int i=0;i<2;i++) card(g,app,tower,i,i==0?tint:ICE);
        mid(g,app.game.phase()==Phase.READY?"给后续布阵留些金币。备战时按 Z 撤销上一步，出售返还累计花费的七成。":
                "训练时战斗暂停，返回战场后继续。出售返还累计花费的七成。",680,603,17,MUTE);
        ui.button(g,523,639,314,51,"返回战场",false,() -> app.dialog=Dialog.NONE);
    }

    /** 图鉴可提前查看未解锁路线的花费。此处只读，不依赖玩家正在进行的战局。 */
    static void catalog(Graphics2D g,ForestPanel app) {
        var branch=app.catalog;
        Controls ui=app.controls;
        Color accent=ACCENT[branch.type().ordinal()];
        ui.shade(g,972,596);
        glow(g,299,199,70,alpha(accent,90));
        Art.tower(g,branch.type(),3,299,195,110,app.time,false,branch);
        label(g,branch.title()+"   /   三级专长",378,175,27,accent);
        left(g,branch.description(),378,218,18,LIGHT);
        for(int i=0;i<2;i++) {
            Talent t=Talent.of(branch,i);
            int x=229+465*i;
            box(g,x,269,437,298,21,grad(269,298,c(0x142E47),SKY),EDGE);
            badge(g,t,x+55,323);
            label(g,t.title(),x+100,302,22,LIGHT);
            left(g,t.description(),x+100,340,16,MUTE);
            line(g,x+25,368,x+411,368,1,EDGE);
            for(int n=0;n<=t.maxRank();n++) {
                int y=394+n*46;
                label(g,n==0?"基础":n+" 级",x+24,y,16,n==0?MUTE:accent);
                left(g,t.effect(n),x+85,y,16,n==0?MUTE:LIGHT);
                if(n>0) {
                    coin(g,x+359,y,9);
                    right(g,""+t.cost(n-1),x+412,y,16,GOLD);
                }
            }
        }
        mid(g,"两项可同时训练。选中三级塔按 U，按 1 或 2 学习对应专长。",680,600,17,MUTE);
        ui.button(g,532,630,296,50,"返回图鉴",false,() -> app.dialog=Dialog.NONE);
    }

    private static void card(Graphics2D g,ForestPanel app,Tower tower,int i,Color tint) {
        int x=229+465*i;
        Talent t=Talent.of(tower.branch(),i);
        int level=tower.rank(i), cost=t.cost(level);
        boolean full=level==t.maxRank();
        boolean money=app.game.coins()>=cost;
        Controls ui=app.controls;
        boolean hot=ui.over(x+26,493,385,54) && !full;
        box(g,x,258,437,311,21,grad(258,311,c(0x142E47),SKY),hot?GOLD:full?MINT:EDGE);
        int ax=x+59;
        disk(g,ax,313,35,DEEP);
        glow(g,ax,313,41,alpha(tint,96));
        badge(g,t,ax,313);
        label(g,t.title(),x+110,295,24,LIGHT);
        int max=t.maxRank();
        for(int k=0;k<max;k++) {
            box(g,x+110+k*38,327,32,9,4,k<level?GOLD:c(0x395368),null);
        }
        left(g,"等级  "+level+" / "+max,x+110+max*38+12,331,15,MUTE);
        right(g,"按 "+(i+1),x+409,296,16,tint);
        left(g,t.description(),x+26,374,18,LIGHT);
        line(g,x+26,399,x+410,399,1.2f,EDGE);
        label(g,"当前",x+26,426,16,MUTE);
        left(g,t.effect(level),x+102,426,17,full?MINT:LIGHT);
        if(!full) {
            label(g,"下一级",x+26,463,16,tint);
            left(g,t.effect(level+1),x+102,463,17,tint);
        } else {
            label(g,"已精通",x+26,463,16,MINT);
            left(g,"这项专长已达最高等级",x+102,463,17,MUTE);
        }
        String action=full?"已满级":money?"训练    "+cost+" 金币":
                cost+" 金币    还差 "+(cost-app.game.coins());
        ui.button(g,x+26,493,385,54,action,money&&!full,full||!money?null:()->app.train(i));
    }

    private static void badge(Graphics2D g,Talent talent,int x,int y) {
        switch(talent) {
            case RECRUIT -> {
                Art.guard(g,x-13,y,33,0,false,firefly.data.Branch.SHIELD);
                Art.guard(g,x+11,y+4,36,0,false,firefly.data.Branch.SHIELD);
            }
            case OAK -> {
                g.setColor(MINT);
                g.fillPolygon(new int[]{x-22,x,x+22,x+19,x,x-19},
                        new int[]{y-16,y-23,y-16,y+7,y+25,y+7},6);
                line(g,x-10,y-2,x+10,y-2,6,DEEP);
                line(g,x,y-12,x,y+8,6,DEEP);
            }
            case DEEP_FREEZE, SPRAY, CHILL_RAY -> snow(g,x,y,22,ICE);
            case BLOOM, MIST, VENOM -> {
                Color leaf=talent==Talent.VENOM?ICE:c(0xBDF675);
                for (int i=0;i<3;i++) {
                    double a=i*(Math.PI*2/3)-Math.PI/2;
                    double cx=x+13*Math.cos(a), cy=y+13*Math.sin(a);
                    disk(g,cx,cy,10,leaf);
                    disk(g,cx-3,cy-3,2.5,LIGHT);
                }
                if (talent==Talent.MIST) line(g,x-21,y+4,x+21,y-8,5,DEEP);
            }
            case FRACTURE, SUNDER -> {
                Color tint=talent==Talent.SUNDER?GOLD:ICE;
                g.setColor(tint);
                g.fillPolygon(new int[]{x-21,x,x+21,x+18,x,x-18},
                        new int[]{y-16,y-23,y-16,y+6,y+24,y+6},6);
                line(g,x+6,y-20,x-5,y-2,5,DEEP);
                line(g,x-5,y-2,x+6,y+1,5,DEEP);
                line(g,x+6,y+1,x-5,y+21,5,DEEP);
            }
            case FOCUS, MIRROR -> {
                boolean prism=talent==Talent.MIRROR;
                for (int i=-1;i<=1;i++) {
                    line(g,x-23,y+(prism?0:i*18),x+20,y+(prism?i*18:0),3,
                            prism?new Color[]{MINT,ICE,c(0xF9B1F0)}[i+1]:GOLD);
                }
                star(g,x+(prism?-10:14),y,15,4,LIGHT);
            }
            case SHATTER -> {
                for(int j=-1;j<=1;j++) {
                    int dx=x+14*j, dy=y+6*Math.abs(j);
                    g.setColor(j==0?LIGHT:ICE);
                    g.fillPolygon(new int[]{dx+5*j,dx+6,dx,dx-6},
                            new int[]{dy-23,dy-4,dy+14,dy-4},4);
                }
            }
            case SURGE -> {
                g.setColor(ICE);
                for(int r=8;r<=24;r+=8) g.drawOval(x-r,y+5-r/2,2*r,r);
                star(g,x,y-10,12,4,LIGHT);
            }
            case HUNT, VOLLEY, SKY -> {
                for(int j=-1;j<=1;j++) {
                    int dx=x+17*j;
                    line(g,x,y+18,dx,y-16,3,MINT);
                    line(g,dx,y-16,dx-5-3*j,y-7,3,MINT);
                    line(g,dx,y-16,dx+5-3*j,y-7,3,MINT);
                }
            }
            case FINISH, BARB, SNARE -> relic(g,Relic.LENS,x,y,52);
            case SCATTER, KINDLE, ARC -> star(g,x,y,24,8,GOLD);
            case EMBER, SHRAPNEL -> relic(g,Relic.SUN,x,y,52);
            case HUSH -> relic(g,Relic.HOURGLASS,x,y,50);
            case FORK, CONDUCT -> {
                line(g,x+8,y-21,x-9,y,6,GOLD);
                line(g,x-9,y,x+8,y,6,GOLD);
                line(g,x+8,y,x-6,y+20,6,GOLD);
                star(g,x-16,y-15,8,4,LIGHT);
            }
        }
    }
}
