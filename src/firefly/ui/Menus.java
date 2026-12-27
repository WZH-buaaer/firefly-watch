package firefly.ui;

import firefly.art.Art;
import firefly.data.*;
import firefly.engine.Phase;
import firefly.play.Order.Op;
import firefly.store.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import firefly.ui.ForestPanel.Screen;
import firefly.ui.ForestPanel.Dialog;
import static firefly.ui.Ink.*;

/** 主菜单、图鉴、战绩和模态对话框。地图预览直接取自实战的地形缓存。 */
final class Menus {
    private final ForestPanel app;
    private final Controls ui;

    Menus(ForestPanel app) {
        this.app = app;
        ui = app.controls;
    }

    void draw(Graphics2D g) {
        app.scene.draw(g,app.time,app.screen != Screen.HOME);
        switch (app.screen) {
            case HOME -> home(g);
            case MAPS -> maps(g);
            case LOG -> log(g);
            case GUIDE -> guide(g);
            default -> throw new IllegalStateException();
        }
    }

    private void home(Graphics2D g) {
        Landscape.wordmark(g);
        ui.button(g,1064,32,126,44,app.musicLabel(),false,app::toggleMusic);
        ui.speaker(g,1202,32,app.book.sound(),app::toggleSound);
        ui.button(g,1264,32,56,44,"?",false,() -> app.dialog = Dialog.HELP);
        boolean saved = app.book.current() != null;
        int top = saved ? 410 : 447;
        ui.button(g,191,top,384,72,saved?"继续守夜":"开始守夜",true,
                saved ? app::resume : () -> app.go(Screen.MAPS));
        star(g,232,top+36,12,4,INK);
        star(g,534,top+36,12,4,INK);
        if(saved) {
            var r = app.book.current();
            mid(g,Atlas.stage(r.map()).name()+"    "+r.difficulty().title()+"    已进入 "+r.wave()+" 波",
                    383,top+102,17,MUTE);
            ui.button(g,191,top+132,384,56,"开始新游戏",false,() -> app.go(Screen.MAPS));
            top+=126;
        }
        ui.button(g,191,top+84,184,56,"森林图鉴",false,app::guide);
        ui.button(g,391,top+84,184,56,"守夜记录",false,() -> app.go(Screen.LOG));
        Art.tower(g,TowerType.BUD,2,860,635,151,app.time,true);
        Art.tower(g,TowerType.SPARK,1,1178,658,125,app.time,false);
        Art.enemy(g,EnemyType.BAT,1156,146,85,app.time+.26,true);
        Art.enemy(g,EnemyType.BAT,1233,197,56,app.time,false);
        Art.enemy(g,EnemyType.SLIME,681,710,84,app.time,false);
        Art.enemy(g,EnemyType.SLIME,608,732,56,app.time,false);
        left(g,"按下  Enter  选择地图",42,779,16,MUTE);
        right(g,"林间塔防     1.1",1318,779,16,MUTE);
    }

    private void heading(Graphics2D g,String title,Runnable back) {
        ui.button(g,60,47,132,48,"返回",false,back);
        mid(g,title,W/2,69,39,LIGHT);
        star(g,552,69,10,4,GOLD);
        star(g,808,69,10,4,GOLD);
        ui.speaker(g,1250,46,app.book.sound(),app::toggleSound);
    }

    private void maps(Graphics2D g) {
        heading(g,"选择林地",() -> app.go(Screen.HOME));
        for(Difficulty mode : Difficulty.values()) {
            ui.button(g,546+mode.ordinal()*142,134,126,46,mode.title(),mode==app.difficulty,
                    () -> app.difficulty = mode);
        }
        for(int i=0;i<3;i++) {
            int x=60+i*420, y=221;
            Stage s=Atlas.stage(i+1);
            boolean hot=ui.over(x,y,400,492);
            Logbook.Best best=app.book.best(s.id(),app.difficulty);
            box(g,x,y,400,492,23,grad(y,492,PANEL,DEEP),hot?GOLD:EDGE);
            Graphics2D a=(Graphics2D)g.create();
            a.clip(new RoundRectangle2D.Double(x+12,y+12,376,260,26,26));
            a.drawImage(app.mapImage(s.id()),x+12,y+12,376,260,null);
            a.dispose();
            box(g,x+25,y+25,49,36,11,alpha(SKY,217),EDGE);
            mid(g,"0"+s.id(),x+50,y+43,18,LIGHT);
            label(g,s.name(),x+23,y+309,29,LIGHT);
            stars(g,x+321,y+310,17,best.stars());
            left(g,s.description(),x+23,y+355,16,MUTE);
            label(g,s.waves()+" 波",x+23,y+397,18,MINT);
            coin(g,x+113,y+397,11);
            label(g,""+s.coins(),x+131,y+397,18,GOLD);
            right(g,"最高分  "+best.score(),x+375,y+397,17,MUTE);
            ui.button(g,x+20,y+426,360,46,"进入林地",hot,() -> app.requestMap(s.id()));
            ui.add(x,y,400,492,() -> app.requestMap(s.id()));
        }
        mid(g,app.difficulty==Difficulty.NORMAL?"初次守夜建议选择荧草小径，先在两个弯道内侧布置豆荚射手。":
                "困难模式下，敌人生命提高 25%，移速提高 12%，得分为普通模式的 1.5 倍。",680,764,18,LIGHT);
    }

    private void log(Graphics2D g) {
        heading(g,"守夜记录",() -> app.go(Screen.HOME));
        Logbook b=app.book;
        box(g,60,139,1240,103,22,DEEP,EDGE);
        String[] captions = {"完成对局","守护成功","累计击退","已获勋章"};
        String[] values = {""+b.rounds(),""+b.victories(),""+b.kills(),b.badges().size()+" / 6"};
        for(int i=0;i<4;i++) {
            int x=212+i*310;
            mid(g,values[i],x,175,28,GOLD);
            mid(g,captions[i],x,213,17,MUTE);
        }
        label(g,"守林勋章",63,295,25,LIGHT);
        for(Badge badge:Badge.values()) {
            int i=badge.ordinal(), x=60+i%3*420, y=330+i/3*124;
            boolean lit=b.badges().contains(badge);
            box(g,x,y,400,108,18,PANEL,lit?GOLD:EDGE);
            disk(g,x+58,y+54,33,DEEP);
            star(g,x+58,y+54,23,5,lit?GOLD:EDGE);
            label(g,badge.title(),x+111,y+37,22,lit?GOLD:LIGHT);
            left(g,badge.hint(),x+111,y+73,17,MUTE);
        }
        label(g,"最近一局",63,627,25,LIGHT);
        box(g,60,663,1240,100,20,PANEL,EDGE);
        var last=b.last();
        if(last==null) {
            mid(g,"首次完成一局后，这里会保留该局录像。",680,713,20,MUTE);
        } else {
            label(g,Atlas.stage(last.map()).name()+"    "+last.difficulty().title(),94,713,23,LIGHT);
            boolean win=last.phase()==Phase.WON;
            mid(g,win?"胜利":"失守",364,713,22,win?MINT:ROSE);
            stars(g,493,713,17,last.stars());
            label(g,"得分  "+last.score(),608,713,20,GOLD);
            label(g,"用时  "+clock(last.tick()),817,713,20,MUTE);
            ui.button(g,1032,685,238,52,"观看回放",true,app::replay);
        }
    }

    private void guide(Graphics2D g) {
        heading(g,"森林图鉴",app::leaveGuide);
        label(g,"植物伙伴",62,142,24,MINT);
        for(TowerType t : TowerType.values()) {
            int x=60+315*t.ordinal();
            box(g,x,175,295,212,16,PANEL,EDGE);
            Art.tower(g,t,2,x+63,238,91,app.time,false);
            label(g,t.title(),x+128,218,23,ACCENT[t.ordinal()]);
            coin(g,x+141,258,12);
            label(g,""+t.cost(),x+162,258,21,GOLD);
            mid(g,t.description(),x+147,313,17,LIGHT);
            mid(g,"初始伤害 "+number(t.damage(1))+"      射程 "+number(t.range(1)),x+147,354,16,MUTE);
        }
        label(g,"林间访客",62,431,24,GOLD);
        for(EnemyType t : EnemyType.values()) {
            int i=t.ordinal(), x=60+i%3*420, y=467+i/3*147;
            box(g,x,y,400,131,16,PANEL,EDGE);
            Art.enemy(g,t,x+56,y+66,83,app.time,true);
            label(g,t.title(),x+109,y+32,21,LIGHT);
            left(g,t.description(),x+109,y+68,16,MUTE);
            left(g,"基础生命 "+number(t.hp())+"     突破扣除 "+t.leak()+" 点",x+109,y+101,15,GOLD);
        }
    }

    void dialog(Graphics2D g) {
        switch(app.dialog) {
            case HELP -> help(g);
            case PAUSE -> pause(g);
            case SCOUT -> scout(g);
            case REPLACE -> confirm(g,"开始新的守夜？","新游戏将覆盖未完成的战局，历史战绩会保留。",
                    "开始新游戏",app::confirmMap);
            case RESTART -> confirm(g,"重新挑战？","本关将从第一波开始，之前的布置会清空。",
                    "重新挑战",() -> app.start(app.game.stage().id()));
            case SELL -> confirm(g,"出售这座塔？","出售后返还 "+app.game.tower(app.selected).refund()+" 枚金币。",
                    "确认出售",() -> {
                        app.dialog = Dialog.NONE;
                        app.order(Op.SELL,app.selected,0);
                        app.clearSelection();
                    });
            case NONE -> { }
        }
    }

    private void confirm(Graphics2D g,String title,String body,String ok,Runnable action) {
        ui.shade(g,600,288);
        mid(g,title,680,332,30,LIGHT);
        mid(g,body,680,402,19,MUTE);
        ui.button(g,433,460,232,50,"取消",false,() -> app.dialog=
                app.dialog==Dialog.RESTART ? Dialog.PAUSE : Dialog.NONE);
        ui.button(g,695,460,232,50,ok,true,action);
    }

    private void scout(Graphics2D g) {
        ui.shade(g,1030,550);
        mid(g,"第 "+(app.game.wave()+1)+" 波侦察",680,194,31,LIGHT);
        int x=218;
        g.drawImage(app.mapImage(app.game.stage().id()),x,254,450,311,null);
        for(var tower:app.game.towers()) {
            var p=app.game.stage().slots().get(tower.slot());
            Art.tower(g,tower.type(),tower.level(),x+(int)(p.x()*.45),
                    254+(int)(p.y()*.45),38,app.time,tower.flip());
        }
        var plan=app.scout.proposal().orElse(null);
        if(plan!=null) {
            var p=app.game.stage().slots().get(plan.slot());
            int cx=x+(int)(p.x()*.45),cy=254+(int)(p.y()*.45);
            int r=(int)(app.game.range(plan.type(),1)*.45);
            disk(g,cx,cy,r,alpha(GOLD,52));
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(2));
            g.drawOval(cx-r,cy-r,2*r,2*r);
            disk(g,cx,cy,21,GOLD);
            Art.tower(g,plan.type(),1,cx,cy,43,app.time,false);
        }
        int i=0;
        for(var entry:app.scout.population().entrySet()) {
            int u=725+(i%3)*143, v=278+i/3*56;
            Art.enemy(g,entry.getKey(),u,v,46,app.time,true);
            label(g,"× "+entry.getValue(),u+36,v,20,LIGHT);
            i++;
        }
        for(int j=0;j<app.scout.lanes().size();j++) {
            var lane=app.scout.lanes().get(j);
            String route=app.scout.lanes().size()==1?"主路":j==0?"上路":"下路";
            left(g,route+"    共 "+lane.count()+" 只，含 "+lane.armorCount()+" 只重甲、"+
                    lane.fastCount()+" 只高速敌人",706,386+j*34,17,MUTE);
        }
        if(plan!=null) {
            label(g,"推荐在金圈处建造"+plan.type().title(),705,476,21,GOLD);
            left(g,"射程覆盖约 "+Math.round(plan.reach())+" 像素路程，花费 "+plan.type().cost()+" 金币。",705,516,17,LIGHT);
            left(g,"按各路敌人和已有火力估算，共线路段分路计入。",705,550,16,MUTE);
            ui.button(g,704,596,353,49,"按建议建造",true,() -> {
                app.dialog=Dialog.NONE;
                app.clearSelection();
                app.order(Op.BUILD,plan.slot(),plan.type().ordinal());
            });
        } else {
            label(g,"当前没有合适的新塔可建",705,476,21,GOLD);
            left(g,"可以升级已有的塔，或留到下一波再布阵。",705,516,17,MUTE);
        }
        ui.button(g,303,596,298,49,"返回布阵",false,() -> app.dialog=Dialog.NONE);
    }

    private void pause(Graphics2D g) {
        boolean replay=app.playback!=null;
        ui.shade(g,494,482);
        ui.button(g,507,610,165,33,app.musicLabel(),false,app::toggleMusic);
        ui.button(g,687,610,165,33,app.book.sound()?"音效 开":"音效 关",false,app::toggleSound);
        mid(g,replay?"回放已暂停":"守夜暂停",680,229,33,LIGHT);
        mid(g,app.game.stage().name()+"     "+app.game.difficulty().title()+"     "+clock(app.game.tick()),
                680,282,18,MUTE);
        ui.button(g,504,327,352,54,replay?"继续回放":"继续游戏",true,() -> app.dialog=Dialog.NONE);
        ui.button(g,504,399,352,54,"森林图鉴",false,app::guide);
        ui.button(g,504,471,352,54,replay?"从头播放":"重新挑战",false,
                replay ? app::replay : () -> app.dialog=Dialog.RESTART);
        ui.button(g,504,543,352,54,replay?"退出回放":"保存并返回主菜单",false,app::returnHome);
    }

    private void help(Graphics2D g) {
        ui.shade(g,858,670);
        mid(g,"守夜指南",680,137,34,LIGHT);
        String[][] lines = {
                {"守护灯屋","怪物沿小路从左向右前进，守过全部波次且灯屋生命大于零即获胜。"},
                {"建造","点地图上的加号，再选右侧植物。也可以先按 1 至 4，再点空位。"},
                {"迎敌","按 Tab 侦察下一波，空格迎敌，F 切换倍速。战斗中仍可布塔。"},
                {"升级","点选已建的塔可升级、调整攻击目标或出售。按 U 快速升级。"},
                {"施法","按 Q 再点地图召唤流星雨，按 E 冻结全场。右键取消瞄准。"},
                {"遗物","每守住两波，可从三件遗物中任选一件。最后一波直接结算。"},
                {"存档","按 P 暂停后可保存并返回。只保留一份进度和最近一局录像。"},
                {"星级","通关得一星。剩余生命至少 6 点得两星，达到 12 点得三星。"}
        };
        for(int i=0;i<lines.length;i++) {
            int y=212+55*i;
            label(g,lines[i][0],304,y,19,GOLD);
            left(g,lines[i][1],412,y,17,LIGHT);
        }
        ui.button(g,513,651,334,52,"知道了",true,() -> app.dialog=Dialog.NONE);
    }
}
