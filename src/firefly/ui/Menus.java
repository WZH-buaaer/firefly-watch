package firefly.ui;

import firefly.art.Art;
import firefly.data.*;
import firefly.engine.Phase;
import firefly.play.Order.Op;
import firefly.store.*;
import java.awt.*;
import firefly.engine.Tower;
import firefly.ui.ForestPanel.Screen;
import firefly.ui.ForestPanel.Dialog;
import static firefly.ui.Ink.*;

/** 主菜单、图鉴、战绩和模态对话框。地图预览直接取自实战的地形缓存。 */
final class Menus {
    private final ForestPanel app;
    private final Controls ui;
    private final AtlasPages atlas;

    Menus(ForestPanel app) {
        this.app = app;
        ui = app.controls;
        atlas = new AtlasPages(app);
    }

    boolean inTrial() { return atlas.inTrial(); }
    void openGuide() { atlas.openGuide(); }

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
        ui.button(g,947,32,104,44,"设置",false,app.settings::open);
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
        int trialY=top+158;
        boolean hot=ui.over(191,trialY,384,47);
        box(g,191,trialY,384,47,15,hot?PANEL:alpha(DEEP,228),hot?GOLD:c(0x977C56));
        Art.enemy(g,EnemyType.REGENT,229,trialY+23,51,app.time,false);
        label(g,"蚀日演练",265,trialY+23,19,GOLD);
        right(g,"试用新塔与首领战  ›",555,trialY+23,16,LIGHT);
        ui.add(191,trialY,384,47,() -> {
            app.guide();
            atlas.selectTrial();
        });
        Art.tower(g,TowerType.SPORE,2,854,637,154,app.time,true);
        Art.tower(g,TowerType.PRISM,2,1178,656,139,app.time,false);
        Art.enemy(g,EnemyType.REGENT,1152,179,148,app.time+.26,true);
        Art.enemy(g,EnemyType.WICK,1253,225,66,app.time,false);
        Art.enemy(g,EnemyType.SLIME,681,710,84,app.time,false);
        Art.enemy(g,EnemyType.SLIME,608,732,56,app.time,false);
        left(g,"按下  Enter  选择地图",42,779,16,MUTE);
        right(g,"潮汐与熔火     2.3.0",1318,779,16,MUTE);
    }

    private void heading(Graphics2D g,String title,Runnable back) {
        ui.button(g,60,47,132,48,"返回",false,back);
        mid(g,title,W/2,69,39,LIGHT);
        star(g,552,69,10,4,GOLD);
        star(g,808,69,10,4,GOLD);
        ui.speaker(g,1250,46,app.book.sound(),app::toggleSound);
    }

    private void maps(Graphics2D g) {
        heading(g,"选择战场",() -> app.go(Screen.HOME));
        atlas.maps(g);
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
            if (!badge.unlock().isEmpty()) {
                right(g,badge.unlock(),x+381,y+36,15,lit?MINT:MUTE);
            }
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
        atlas.guide(g);
    }

    void dialog(Graphics2D g) {
        switch(app.dialog) {
            case HELP -> help(g);
            case PAUSE -> pause(g);
            case SCOUT -> FieldGuide.scout(g,app);
            case DETAIL -> FieldGuide.detail(g,app);
            case SETTINGS -> app.settings.draw(g);
            case TRAIN -> TrainingPanel.draw(g,app);
            case CATALOG -> TrainingPanel.catalog(g,app);
            case SPECIALIZE -> specialize(g);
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

    private void specialize(Graphics2D g) {
        ui.shade(g,948,562);
        Tower t=app.game.tower(app.selected);
        mid(g,"选择进阶路线",680,185,32,LIGHT);
        int price=t.type().upgrade(2);
        mid(g,t.type().title()+"    三级    花费 "+price+" 金币    当前 "+app.game.coins()+" 金币",680,233,19,MUTE);
        int i=0;
        for (Branch branch:Branch.values()) {
            if(branch.type()!=t.type()) continue;
            int x=246+448*i++;
            boolean open=app.game.loadout().allows(branch);
            boolean enough=app.game.coins()>=price;
            boolean hot=ui.over(x,266,420,325);
            Color accent=open?ACCENT[t.type().ordinal()]:MUTE;
            box(g,x,266,420,325,20,open && hot?PANEL:DEEP,open && hot?GOLD:EDGE);
            mid(g,""+i,x+32,300,18,accent);
            glow(g,x+210,355,96,alpha(accent,47));
            Art.tower(g,t.type(),3,x+210,346,126,app.time,false,branch);
            mid(g,branch.title(),x+210,436,24,accent);
            mid(g,branch.description(),x+210,477,17,LIGHT);
            mid(g,"专长   "+Talent.of(branch,0).title()+"  /  "+Talent.of(branch,1).title(),
                    x+210,504,15,MUTE);
            String action=!open?"解锁条件    "+Loadout.requirement(branch):
                    !enough?"还差 "+(price-app.game.coins())+" 金币":"选择"+branch.title();
            ui.button(g,x+29,521,362,47,action,true,open && enough ? () -> app.promote(branch) : null);
            ui.add(x,266,420,325,() -> app.promote(branch));
        }
        ui.button(g,539,615,282,44,"返回战场",false,() -> app.dialog=Dialog.NONE);
    }

    private void confirm(Graphics2D g,String title,String body,String ok,Runnable action) {
        ui.shade(g,600,288);
        mid(g,title,680,332,30,LIGHT);
        mid(g,body,680,402,19,MUTE);
        ui.button(g,433,460,232,50,"取消",false,() -> app.dialog=
                app.dialog==Dialog.RESTART ? Dialog.PAUSE : Dialog.NONE);
        ui.button(g,695,460,232,50,ok,true,action);
    }

    private void pause(Graphics2D g) {
        boolean replay=app.playback!=null;
        ui.shade(g,494,548);
        ui.button(g,504,615,352,47,"声音与引导设置",false,app.settings::open);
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
                {"建造","先点空位再选塔，或按 1 至 7 后选空位。备战时按 Z 撤销上一步。"},
                {"迎敌","按 Tab 侦察下一波，空格迎敌，F 切换倍速。点击怪物查看详情。"},
                {"升级","按 U 升级，二级选进阶，三级再按 U 训练两项专长。"},
                {"施法","按 Q 再点地图召唤流星雨，按 E 冻结全场。右键取消瞄准。"},
                {"兵营","选中兵营后按 R 再点道路调兵，按 C 冲锋并治疗存活的守卫。"},
                {"联动","按 6 选毒孢菇，按 7 选棱光花。让两塔射程重叠，光束可引爆毒层。"},
                {"首领","看到蛾皇蓄力，按 E 或用沉默打断。若施法成功，敌群会获盾并加速。"},
                {"大地图","滚轮缩放，按住右键拖动或点击小地图移动视野，按 0 回到全图。"},
                {"机关","指向机关查看范围。敌人进入后，点击亮起的机关或按 J、K、L。"},
                {"存档","按 P 暂停后可保存并返回。只保留一份进度和最近一局录像。"},
                {"星级","通关得一星。生命剩余至少 6 点得两星，达到 12 点得三星。"}
        };
        for(int i=0;i<lines.length;i++) {
            int y=187+39*i;
            label(g,lines[i][0],304,y,19,GOLD);
            left(g,lines[i][1],412,y,17,LIGHT);
        }
        ui.button(g,513,651,334,52,"知道了",true,() -> app.dialog=Dialog.NONE);
    }
}
