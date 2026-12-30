package firefly.ui;

import firefly.art.Art;
import firefly.data.*;
import firefly.engine.Phase;
import firefly.play.TrialGoal;
import firefly.sound.Chimes.Cue;
import firefly.ui.ForestPanel.Dialog;
import firefly.ui.ForestPanel.Screen;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

import static firefly.ui.Ink.*;
import static java.awt.event.KeyEvent.*;

/** 试炼大厅、目标卡和结算共用三颗星的固定位置。每颗星可以在不同场次获得。 */
final class StarTrials {
    private static final Color[] PALETTE={MINT,c(0xFFAD67),ICE,c(0xEBA9FF),
            c(0xFFACC2),c(0x6BE6F2),c(0xFF956C)};
    private final ForestPanel app;
    private final Controls ui;
    private Trial selected=Trial.HONEY;
    private int priorStars,priorStamps;
    private TowerType hovered;

    StarTrials(ForestPanel app) {
        this.app=app;
        this.ui=app.controls;
    }

    void select(int map) { selected=Trial.of(map); }

    private void pick(int map) {
        select(map);
        app.cue(Cue.CLICK);
    }

    void key(int key) {
        if(key>=VK_1 && key<=VK_7) pick(key-VK_0);
        if(key==VK_UP || key==VK_DOWN) pick(Math.floorMod(selected.map()-1+(key==VK_UP?-1:1),7)+1);
        if(key==VK_ENTER) launch();
        if(key==VK_H) app.spirits.open();
    }

    private void launch() { app.request(selected.map(),true); }

    private static Color tint(Trial trial) { return PALETTE[trial.map()-1]; }

    void link(Graphics2D g,int x,int y,int w,int h) {
        boolean hot=ui.over(x,y,w,h);
        box(g,x,y,w,h,15,grad(y,h,hot?c(0x545080):c(0x38345F),c(0x1E2347)),hot?LIGHT:GOLD);
        Art.trialSeal(g,selected.map(),x+29,y+h/2,41);
        label(g,"星灯试炼",x+55,y+h/2,20,GOLD);
        mid(g,app.book.totalStars()>0?""+app.book.totalStars():"T",x+w-24,y+h/2,17,LIGHT);
        ui.add(x,y,w,h,() -> app.go(Screen.TRIALS));
    }

    private void row(Graphics2D g,Trial trial) {
        int id=trial.map(), y=108+(id-1)*75;
        boolean current=selected==trial, hot=ui.over(44,y,330,67);
        Color hue=tint(trial);
        box(g,44,y,330,67,17,current?alpha(hue,50):hot?PANEL:alpha(DEEP,231),
                current?hue:hot?GOLD:EDGE);
        if(current) {
            box(g,44,y+18,5,31,2,hue,null);
            glow(g,85,y+33,48,alpha(hue,72));
        }
        Art.trialSeal(g,id,84,y+33,55);
        label(g,trial.title(),126,y+23,20,current?hue:LIGHT);
        left(g,"0"+id+"   "+Atlas.stage(id).name(),126,y+48,14,MUTE);
        int bits=app.book.stamps(id);
        for(int i=0;i<3;i++) star(g,267+i*31,y+34,13,5,(bits&(1<<i))==0?EDGE:GOLD);
        ui.add(44,y,330,67,() -> pick(id));
    }

    void draw(Graphics2D g) {
        hovered=null;
        ui.button(g,44,35,142,46,"主菜单",false,() -> app.go(Screen.HOME));
        mid(g,"星灯试炼",680,52,37,LIGHT);
        star(g,563,52,11,4,GOLD);
        star(g,797,52,11,4,GOLD);
        mid(g,"每场五波   ·   收集星星，点亮新的灯屋",680,86,15,MUTE);
        star(g,1087,57,16,5,GOLD);
        label(g,"已收集   "+app.book.totalStars()+" / 21",1115,57,19,GOLD);
        ui.speaker(g,1268,35,app.book.sound(),app::toggleSound);
        for(Trial trial:Trial.values()) row(g,trial);
        Color hue=tint(selected);
        box(g,394,108,922,517,22,grad(108,517,c(0x213F54),c(0x102437)),alpha(hue,151));
        map(g);
        info(g);
        line(g,420,527,1290,527,1.4f,EDGE);
        partner(g);
        ui.button(g,1014,546,273,57,"开始试炼   Enter",true,this::launch);
        rewards(g);
    }

    private void map(Graphics2D g) {
        Stage stage=selected.stage();
        Graphics2D a=(Graphics2D)g.create();
        a.clip(new RoundRectangle2D.Double(418,132,404,279,29,29));
        a.drawImage(app.mapImage(stage.id()),418,132,404,279,null);
        for(var device:stage.mechanisms()) {
            int x=418+(int)(404*device.center().x()/stage.width());
            int y=132+(int)(279*device.center().y()/stage.height());
            Art.mechanism(a,device.kind(),x,y,33,app.time,false);
        }
        a.dispose();
        box(g,418,132,404,279,15,null,alpha(tint(selected),147));
        box(g,429,143,120,32,10,alpha(SKY,223),null);
        mid(g,Atlas.stage(stage.id()).name(),489,159,17,LIGHT);
        box(g,418,423,404,39,11,alpha(SKY,154),null);
        heart(g,443,442,10);
        label(g,""+stage.lives(),461,442,17,LIGHT);
        coin(g,531,442,11);
        label(g,""+stage.coins(),552,442,17,GOLD);
        right(g,stage.routes().size()+" 路进攻    "+stage.waves()+" 波",801,442,16,MUTE);
        label(g,"可用塔",423,492,16,MUTE);
        int index=0;
        for(TowerType type:selected.roster()) {
            int x=513+index++*47;
            if(ui.over(x-23,465,47,55)) hovered=type;
            Art.tower(g,type,1,x,491,hovered==type?55:44,app.time,false);
        }
    }

    private void info(Graphics2D g) {
        int id=selected.map();
        Color hue=tint(selected);
        label(g,selected.title(),851,159,32,hue);
        right(g,"最高分   "+app.book.trialScore(id),1284,161,17,MUTE);
        if(selected.relic()!=null) relic(g,selected.relic(),867,211,28);
        else star(g,867,211,13,4,hue);
        label(g,selected.rule(),891,211,17,LIGHT);
        left(g,selected.tip(),850,247,16,MUTE);
        line(g,851,272,1287,272,1.5f,EDGE);
        label(g,"集星目标",851,301,20,LIGHT);
        right(g,"可分次达成",1284,301,15,MUTE);
        int bits=app.book.stamps(id);
        for(int i=0;i<3;i++) {
            boolean lit=(bits&(1<<i))!=0;
            int y=348+48*i;
            box(g,850,y-21,438,42,11,lit?alpha(GOLD,29):alpha(SKY,131),null);
            star(g,875,y,13,5,lit?GOLD:EDGE);
            label(g,goal(id,i),901,y,17,lit?GOLD:LIGHT);
            right(g,lit?"已获得":"待挑战",1270,y,15,lit?GOLD:MUTE);
        }
        String note=hovered==null?"本场开放所列塔的全部进阶，通关后按目标结算。":
                hovered.title()+"    "+hovered.cost()+" 金币    "+hovered.description();
        left(g,note,851,493,15,hovered==null?MUTE:ACCENT[hovered.ordinal()]);
    }

    private static String goal(int map,int index) {
        return switch (index) {
            case 0 -> "守住全部五波";
            case 1 -> "灯屋无伤通关";
            default -> TrialGoal.objective(map);
        };
    }

    private void partner(Graphics2D g) {
        boolean hot=ui.over(419,542,179,64);
        label(g,"守护灵   H",424,561,18,hot?GOLD:LIGHT);
        boolean need=selected==Trial.SKY && app.spirits.roster==null;
        left(g,need?"第三颗星需要伙伴":"首波前可以更换",424,589,15,need?GOLD:MUTE);
        ui.add(419,542,179,64,app.spirits::open);
        for(int i=0;i<=3;i++) {
            SpiritType type=i==0?null:SpiritType.values()[i-1];
            int x=592+100*i;
            boolean active=type==app.spirits.roster;
            Color hue=type==null?GOLD:SpiritPanel.hue(type);
            box(g,x,545,94,57,13,active?alpha(hue,34):SKY,
                    active?hue:ui.over(x,545,94,57)?GOLD:EDGE);
            if(type!=null) Art.spirit(g,type,x+23,573,41,app.time,false,false);
            mid(g,type==null?"不携带":type.title(),x+(type==null?47:66),574,15,active?hue:MUTE);
            ui.add(x,545,94,57,() -> { app.spirits.roster=type; app.cue(Cue.CLICK); });
        }
    }

    private void rewards(Graphics2D g) {
        int total=app.book.totalStars();
        label(g,"灯屋收藏",49,685,24,GOLD);
        left(g,"点击更换外观",49,721,16,LIGHT);
        left(g,"所有战场通用",49,749,15,MUTE);
        for(int id=0;id<4;id++) {
            int x=218+278*id;
            boolean hot=ui.over(x,648,264,123);
            int threshold=TrialGoal.threshold(id);
            boolean active=app.book.lantern()==id, open=total>=threshold;
            Color accent=active?GOLD:open?MINT:MUTE;
            box(g,x,648,264,123,19,grad(648,123,active?c(0x493E37):hot?c(0x304B60):PANEL,DEEP),
                    hot?LIGHT:active?GOLD:EDGE);
            Art.lantern(g,id,x+61,709,hot?112:105,app.time);
            label(g,Art.lanternName(id),x+126,683,20,active?GOLD:LIGHT);
            String status=active?"正在使用":open?"点击换上":hot?"还差 "+(threshold-total)+" 星":threshold+" 星解锁";
            left(g,status,x+127,723,16,accent);
            box(g,x+127,744,109,5,3,EDGE,null);
            if(total>0 || open) box(g,x+127,744,open?109:109*total/threshold,5,3,accent,null);
            int pick=id;
            ui.add(x,648,264,123,() -> app.equip(pick));
        }
        mid(g,"↑  ↓  或  1 至 7  选择试炼      ·      H  查看伙伴      ·      Esc  返回主菜单",680,797,15,MUTE);
    }

    // 战中读取已执行的指令计数，录像中也不会提前显示最终结果。
    private Trial mission() { return Trial.of(app.game.stage().id()); }

    void inspect() {
        if(app.ended() || app.game.phase()==Phase.CHOICE) return;
        app.camera.release();
        app.dialog=Dialog.GOALS;
        ui.reset();
        app.cue(Cue.CLICK);
    }

    String hint() {
        if(mission()==Trial.SKY && app.game.spirit()==null) {
            return app.game.wave()==0?"收集第三颗星需要伙伴，开波前按 H 选择守护灵。":"本局独自守夜，仍能收集通关和无伤星。";
        }
        return "T  查看目标     "+mission().tip();
    }

    void header(Graphics2D g) {
        boolean hot=ui.over(13,10,182,70);
        box(g,13,10,182,70,16,alpha(SKY,160),hot?GOLD:EDGE);
        Art.trialSeal(g,mission().map(),48,45,57);
        label(g,mission().title(),84,31,22,LIGHT);
        left(g,app.playback==null?"试炼目标   T":"回放目标   T",85,61,15,GOLD);
        ui.add(13,10,182,70,this::inspect);
    }

    private String progress() {
        if(mission()==Trial.SKY && app.game.spirit()==null)
            return app.game.wave()==0?"按 H 选灵":"未带伙伴";
        return app.trialGoal().progress();
    }

    private void status(Graphics2D g,int y) {
        int id=mission().map();
        Color color=app.trialGoal().met()?MINT:
                (mission()==Trial.HONEY || mission()==Trial.ECLIPSE)?ROSE:GOLD;
        label(g,TrialGoal.objective(id),1061,y,15,LIGHT);
        right(g,progress(),1314,y,15,color);
    }

    void track(Graphics2D g) {
        box(g,1053,511,270,35,10,alpha(SKY,136),ui.over(1053,511,270,35)?GOLD:EDGE);
        status(g,529);
        ui.add(1053,511,270,35,this::inspect);
    }

    void ready(Graphics2D g) {
        label(g,"试炼目标  T",1054,527,18,GOLD);
        ui.button(g,1197,510,126,32,"撤销  Z",false,app.canUndo()?app::undo:null);
        box(g,1053,552,270,77,12,alpha(SKY,156),ui.over(1053,552,270,77)?GOLD:EDGE);
        status(g,574);
        left(g,app.game.lives()==app.game.maxLives()?"灯屋无伤":"灯屋已受损",1062,605,15,MUTE);
        right(g,"目标详情  ›",1312,605,15,GOLD);
        ui.add(1053,552,270,77,this::inspect);
        ui.add(1053,507,134,41,this::inspect);
    }

    private String specialTip() {
        return switch(mission()) {
            case HONEY -> "卖塔不退回建造次数。备战时按 Z 可以撤销建造。";
            case SKY -> "首波前按 H 选伙伴。战斗中飞抵目标附近后按 G 施法。";
            case HOOF -> "建造兵营，按 C 下令冲锋。每座兵营单独冷却。";
            case VAULT -> "击退敌人不获金币，结算余额包含末波的清波奖励。";
            case ECLIPSE -> "Q 瞄准后可取消。施法成功才计次，守护灵技能不限。";
            case FLOOD -> "目标进入范围后点亮机关，按 J、K、L 或点击启动。";
            case BEACONS -> "按 U 为三级塔训练专长，同一个专长可以连续加点。";
        };
    }

    void goals(Graphics2D g) {
        Trial trial=mission();
        ui.shade(g,714,554);
        Art.trialSeal(g,trial.map(),398,204,78);
        label(g,trial.title(),458,185,30,tint(trial));
        left(g,trial.rule(),458,228,18,LIGHT);
        right(g,"试炼暂停",982,184,15,MUTE);
        line(g,374,261,986,261,1.5f,EDGE);
        label(g,"通关后按本局表现集星",380,291,18,LIGHT);
        right(g,"可分次完成",980,291,16,MUTE);
        int bits=app.book.stamps(trial.map());
        for(int i=0;i<3;i++) {
            int y=343+i*54;
            boolean lit=(bits&(1<<i))!=0;
            box(g,373,y-23,614,46,11,alpha(SKY,132),null);
            star(g,402,y,15,5,lit?GOLD:EDGE);
            label(g,goal(trial.map(),i),434,y,18,LIGHT);
            String state=switch(i) {
                case 0 -> (app.game.wave()-(app.game.phase()==Phase.ACTIVE?1:0))+" / 5 波";
                case 1 -> app.game.lives()+" / "+app.game.maxLives()+" 生命";
                default -> progress();
            };
            right(g,state,860,y,17,i==2 && app.trialGoal().met()?MINT:GOLD);
            right(g,lit?"已收集":"未收集",968,y,16,lit?GOLD:MUTE);
        }
        mid(g,specialTip(),680,516,17,LIGHT);
        mid(g,trial.tip(),680,552,17,MUTE);
        ui.button(g,535,590,290,52,app.playback==null?"继续试炼   T":"继续回放   T",true,
                () -> app.dialog=Dialog.NONE);
    }

    void beforeFinish() {
        priorStars=app.book.totalStars();
        priorStamps=app.book.stamps(mission().map());
    }

    private String rewardLine(boolean replay,int bits) {
        int total=app.book.totalStars();
        String count="累计 "+total+" / 21 星";
        if(replay) return "回放结束    "+count;
        if(app.game.phase()==Phase.LOST) return "通关后才会获得星星，已收集的星星会保留。";
        for(int i=1;i<=3;i++) {
            int threshold=TrialGoal.threshold(i);
            if(total>=threshold && priorStars<threshold) return "解锁"+Art.lanternName(i)+"！    返回试炼大厅即可换上    "+count;
        }
        int earned=Integer.bitCount(bits & ~priorStamps);
        return (earned==0?"本次没有新增星星":"新收集 "+earned+" 颗星")+"    "+count;
    }

    void finish(Graphics2D g) {
        boolean win=app.game.phase()==Phase.WON;
        boolean replay=app.playback!=null;
        int bits=TrialGoal.stamps(app.book.last());
        ui.shade(g,754,552);
        Art.trialSeal(g,mission().map(),396,205,87);
        label(g,mission().title()+"   "+(win?"试炼成功":"灯屋失守"),468,186,30,win?GOLD:ROSE);
        left(g,"得分 "+app.game.score()+"     击退 "+app.game.kills()+"     第 "+app.game.wave()+
                " 波     "+clock(app.game.tick()),468,230,18,MUTE);
        if(app.game.spirit()!=null) Art.spirit(g,app.game.spirit().type(),975,204,79,app.time,false,false);
        for(int i=0;i<3;i++) {
            int x=342+i*230;
            boolean lit=(bits&(1<<i))!=0;
            box(g,x,281,214,166,17,alpha(SKY,163),lit?GOLD:EDGE);
            if(lit) glow(g,x+107,329,65,alpha(GOLD,95));
            star(g,x+107,328,31,5,lit?GOLD:EDGE);
            mid(g,goal(mission().map(),i),x+107,382,17,lit?GOLD:LIGHT);
            String state=i==0?(win?"已守住":"未通关"):i==1?"剩余 "+app.game.lives()+" 生命":app.trialGoal().progress();
            mid(g,state,x+107,416,16,MUTE);
        }
        mid(g,rewardLine(replay,bits),680,494,20,win?GOLD:MUTE);
        String advice=win && (bits&TrialGoal.SPECIAL)==0 ? specialTip() : mission().tip();
        if(bits==7 && app.game.spirit()!=null) {
            var spirit=app.game.spirit();
            advice=spirit.type().title()+"    "+spirit.level()+" 级    本场击退 "+spirit.kills()+" 只敌人";
        }
        mid(g,advice,680,541,17,LIGHT);
        ui.button(g,342,590,205,52,replay?"主菜单":"再试一次",false,replay?app::returnHome:app::restart);
        ui.button(g,563,590,205,52,"观看回放",false,app::replay);
        ui.button(g,784,590,232,52,"试炼大厅",true,() -> app.go(Screen.TRIALS));
    }
}
