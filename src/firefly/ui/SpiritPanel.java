package firefly.ui;

import firefly.art.Art;
import firefly.data.SpiritType;
import firefly.engine.Game;
import firefly.engine.Phase;
import firefly.engine.Spirit;
import firefly.play.Order.Op;
import firefly.sound.Chimes.Cue;
import firefly.ui.ForestPanel.Dialog;
import firefly.ui.ForestPanel.Screen;
import java.awt.*;
import static firefly.ui.Ink.*;
import static java.awt.event.KeyEvent.*;

/** 选关前的偏好只用于新局。当局守护灵完全由指令决定，读档和回放不会套用菜单选择。 */
final class SpiritPanel {
    private final ForestPanel app;
    private final Controls ui;
    SpiritType roster;
    boolean directing;

    SpiritPanel(ForestPanel app) {
        this.app=app;
        ui=app.controls;
    }

    static Color hue(SpiritType type) {
        return switch (type) {
            case EMBER -> c(0xFFAA64);
            case FROST -> ICE;
            case GROVE -> MINT;
        };
    }

    private boolean inBattle() { return app.screen==Screen.PLAY; }

    private boolean recruiting() {
        return !inBattle() || (app.playback==null && app.game.wave()==0 && app.game.phase()==Phase.READY);
    }

    private SpiritType selected() {
        if(!inBattle()) return roster;
        Spirit spirit=app.game.spirit();
        return spirit==null ? null : spirit.type();
    }

    void open() {
        if(app.dialog!=Dialog.NONE || (inBattle() && (app.ended() || app.game.phase()==Phase.CHOICE))) return;
        app.camera.release();
        app.dialog=Dialog.SPIRITS;
        ui.reset();
        app.cue(Cue.CLICK);
    }

    void key(int key) {
        if (key==VK_H) close();
        if (key>=VK_1 && key<=VK_3) choose(SpiritType.values()[key-VK_1]);
        if (key==VK_0) choose(null);
    }

    private void close() {
        app.dialog=Dialog.NONE;
        ui.reset();
        app.cue(Cue.CLICK);
    }

    private void choose(SpiritType type) {
        if (!recruiting()) return;
        if(!inBattle()) {
            roster=type;
            if (app.screen==Screen.TRIALS) close();
            else app.go(Screen.MAPS);
            return;
        }
        if (selected()==type) {
            close();
            return;
        }
        if (!app.order(Op.SPIRIT,type==null?-1:type.ordinal(),0)) return;
        app.clearSelection();
        app.dialog=Dialog.NONE;
        ui.reset();
        if(app.checkpoint()) app.notice(type==null ? "已改为独自守夜，首波前仍可按 H 选择伙伴" :
                type.title()+"已出战    按 V 再点地图调整站位，战斗中按 G 释放"+type.skill());
    }

    boolean canDirect() {
        return inBattle() && app.dialog==Dialog.NONE && app.playback==null && app.game.spirit()!=null
                && (app.game.phase()==Phase.READY || app.game.phase()==Phase.ACTIVE);
    }

    void direct() {
        if (!canDirect()) {
            if (recruiting()) open();
            return;
        }
        boolean next=!directing;
        app.clearSelection();
        directing=next;
        app.cue(Cue.CLICK);
    }

    void move(int x,int y) {
        if (!canDirect()) return;
        if (app.order(Op.MOVE_SPIRIT,x,y)) {
            directing=false;
        } else app.notice("请为守护灵选择另一处落点");
    }

    /** 侦察图中只调整备战位置，保留当前波次的侦察与建塔建议。 */
    void plan(int x,int y) {
        if (app.dialog!=Dialog.SCOUT || app.game.spirit()==null || app.game.phase()!=Phase.READY) return;
        if (!app.order(Op.MOVE_SPIRIT,x,y)) return;
        app.clearSelection();
        if (app.camera.zoomed()) {
            app.camera.center(x/(double)app.game.stage().width(),y/(double)app.game.stage().height());
        }
    }

    void cast() {
        if (!canDirect()) {
            if (recruiting()) open();
            return;
        }
        Game game=app.game;
        Spirit spirit=game.spirit();
        if(game.phase()!=Phase.ACTIVE) app.notice("迎敌后可释放"+spirit.type().skill());
        else if(spirit.moving()) app.notice("守护灵正在飞行，抵达后即可施法");
        else if(spirit.cooldown()>0) app.notice("技能还需 "+seconds(spirit.cooldown())+" 秒冷却");
        else if(!app.order(Op.INVOKE,0,0)) {
            app.notice(spirit.type()==SpiritType.GROVE?"请靠近防御塔或受伤的守卫，技能尚未消耗":
                    "守护灵身边没有敌人，按 V 调遣，技能尚未消耗");
        } else if (game.phase()==Phase.ACTIVE) {
            app.notice(spirit.type().skill()+"    "+spirit.type().skillDescription(spirit.level()));
        }
    }

    void locate() {
        Spirit spirit=app.game.spirit();
        if(spirit==null || !app.camera.large()) return;
        if(!app.camera.zoomed()) app.camera.step(2);
        app.camera.center(spirit.x()/app.game.stage().width(),spirit.y()/app.game.stage().height());
    }

    /** 单位驻守在塔座或机关时让出中心点，画面边缘也要保证整只伙伴可见。 */
    record Icon(int x,int y,int size) {}

    Icon icon(Spirit spirit) {
        int x=(int)Math.round(spirit.x()), y=(int)Math.round(spirit.y());
        boolean overlap=app.slotAt(x,y)>=0 || app.expedition.deviceAt(x,y)>=0;
        int size=overlap?46:65;
        int margin=(size+1)/2+4;
        if(overlap) y+=y<80?49:-49;
        return new Icon(Math.max(margin,Math.min(app.game.stage().width()-margin,x)),
                Math.max(margin,Math.min(app.game.stage().height()-margin,y)),size);
    }

    boolean hit(int x,int y) {
        Spirit spirit=app.game.spirit();
        if(spirit==null) return false;
        Icon icon=icon(spirit);
        return Math.hypot(icon.x()-x,icon.y()-y)<=icon.size()*.52;
    }

    private static int seconds(int ticks) {
        return (ticks+Game.TICKS_PER_SECOND-1)/Game.TICKS_PER_SECOND;
    }

    /** 主界面上的三位伙伴与出战详情共用美术。已保存的战局仍从左侧继续。 */
    void home(Graphics2D g) {
        boolean hot=ui.over(685,428,596,321);
        SpiritType[] trio={SpiritType.FROST,SpiritType.EMBER,SpiritType.GROVE};
        int[] size={161,217,185}, x={807,982,1175}, y={495,575,536};
        for(int i=0;i<trio.length;i++) {
            int cy=y[i]+(int)(Math.sin(app.time*2.5+i*1.8)*6)-(hot?6:0);
            glow(g,x[i],cy,size[i]*.75,alpha(hue(trio[i]),hot?133:81));
            Art.spirit(g,trio[i],x[i],cy,size[i],app.time,i==2,false);
        }
        box(g,842,696,288,48,18,grad(696,48,hot?PANEL:DEEP,SKY),hot?GOLD:alpha(GOLD,165));
        star(g,869,720,9,4,GOLD);
        label(g,"守护灵同行",894,720,20,LIGHT);
        right(g,"选择伙伴  H",1106,720,15,GOLD);
        ui.add(685,428,596,321,this::open);
    }

    /** 与难度选择并列，点头像可直接切换，也可以打开完整说明。 */
    String rosterBar(Graphics2D g,String hint) {
        int left=534, y=119;
        box(g,left,y,613,57,17,alpha(DEEP,235),EDGE);
        boolean hot=ui.over(left,y,158,57);
        label(g,"守护灵",554,147,18,hot?GOLD:LIGHT);
        left(g,"详情 H",622,147,15,hot?GOLD:MUTE);
        ui.add(left,y,158,57,this::open);
        for(int i=0;i<4;i++) {
            SpiritType type=i==0?null:SpiritType.values()[i-1];
            int x=690+111*i;
            boolean lit=roster==type, over=ui.over(x,125,106,45);
            Color color=type==null?GOLD:hue(type);
            box(g,x,125,106,45,13,lit?alpha(color,42):over?PANEL:SKY,lit||over?color:null);
            if(type!=null) Art.spirit(g,type,x+24,147,41,app.time,false,false);
            mid(g,type==null?"不携带":type.title(),x+(type==null?53:72),147,16,lit||over?color:MUTE);
            if(over) hint=type==null ? "独自守夜，首波前仍可按 H 选择守护灵。" :
                    type.title()+"     "+type.description()+"     "+type.skill()+"    "+type.skillDescription();
            ui.add(x,125,106,45,() -> { roster=type; app.cue(Cue.CLICK); });
        }
        return hint;
    }

    /** 首波以后可随时查阅当前等级的能力，选择在首波开始时锁定。 */
    void dialog(Graphics2D g) {
        boolean canPick=recruiting();
        ui.shade(g,1184,720);
        mid(g,canPick?"选择守护灵":"守护灵图鉴",680,98,33,LIGHT);
        star(g,553,98,10,4,GOLD);
        star(g,807,98,10,4,GOLD);
        String note=canPick?"每局可免费携带一位伙伴，守住第 2、4 波后自动升级。首波开始后阵容锁定。":
                app.playback!=null?"正在观看录像。守护灵的调遣和施法将按原记录自动执行。":
                selected()==null?"本局独自守夜，下次可在选关页或首波前选择一位守护灵。":
                "本局阵容已锁定。按 V 再点地图调遣，按 G 在守护灵身边施法。飞行中无法攻击或施法。";
        mid(g,note,680,142,17,MUTE);
        ui.button(g,1198,76,48,39,"×",false,this::close);
        for(SpiritType type:SpiritType.values()) card(g,type,canPick);
        if(canPick) {
            ui.button(g,364,691,296,48,"不携带   0",false,() -> choose(null));
            ui.button(g,698,691,298,48,"返回   Esc",false,this::close);
        } else ui.button(g,510,691,340,48,"返回战场   H",true,this::close);
    }

    private void card(Graphics2D g,SpiritType type,boolean canPick) {
        int i=type.ordinal(), x=116+i*381, w=366;
        boolean active=selected()==type, hot=canPick && ui.over(x,176,w,489);
        int y=hot?176:180;
        int level=inBattle() && active ? app.game.spirit().level():1;
        Color hue=hue(type);
        Color top=switch(type) {
            case EMBER -> c(0x57313B);
            case FROST -> c(0x134563);
            case GROVE -> c(0x17493E);
        };
        box(g,x,y+5,w,485,22,alpha(SKY,173),null);
        box(g,x,y,w,485,22,grad(y,304,top,SKY),active||hot?hue:alpha(hue,112));
        int cx=x+w/2;
        halo(g,cx,y+106,hue,app.time+i);
        Art.spirit(g,type,cx,y+103,164,app.time,i==2,false);
        String role=switch(type) {
            case EMBER -> "群攻";
            case FROST -> "控场";
            case GROVE -> "支援";
        };
        box(g,x+16,y+16,60,27,10,alpha(SKY,195),null);
        mid(g,role,x+46,y+29,15,hue);
        if (active) {
            box(g,x+w-91,y+16,75,27,10,hue,null);
            mid(g,canPick?"已选择":"出战中",x+w-53,y+29,14,SKY);
        }
        mid(g,type.title(),cx,y+211,27,LIGHT);
        mid(g,"普攻  "+type.damage(level)+"     射程  "+type.range()+"     技能范围  "+type.radius(),cx,y+248,16,hue);
        mid(g,type.description(),cx,y+279,16,MUTE);
        line(g,x+25,y+302,x+w-25,y+302,1.2f,EDGE);
        label(g,type.skill(),x+25,y+328,20,hue);
        right(g,"冷却 "+seconds(type.cooldown())+" 秒",x+w-25,y+328,15,MUTE);
        mid(g,type.skillDescription(level),cx,y+362,15,LIGHT);
        String advice=switch(type) {
            case EMBER -> "先用兵营拦住敌群，再引燃火焰。";
            case FROST -> "等蛾皇开始蓄力，再释放霜寂。";
            case GROVE -> "让光环覆盖兵营和附近的输出塔。";
        };
        mid(g,advice,cx,y+397,16,hue);
        if (canPick) {
            ui.button(g,x+22,y+424,w-44,44,(active?"确认":"选择")+type.title()+"    "+(i+1),hot||active,() -> choose(type));
            ui.add(x,176,w,489,() -> choose(type));
        } else {
            box(g,x+22,y+424,w-44,44,12,DEEP,active?hue:null);
            mid(g,active?"等级 "+level+"    击退 "+app.game.spirit().kills()+"    "+(level==3?"已满级":"守住第 "+(2*level)+" 波升级"):
                    "下次守夜可选",cx,y+446,16,active?hue:MUTE);
        }
    }

    private static void halo(Graphics2D g,int x,int y,Color tint,double time) {
        glow(g,x,y,126,alpha(tint,108));
        disk(g,x,y,80,alpha(SKY,87));
        g.setColor(alpha(tint,71));
        g.setStroke(new BasicStroke(1.5f));
        g.drawOval(x-90,y-90,180,180);
        for(int n=0;n<12;n++) {
            double a=n*Math.PI/6+time*.13;
            double r=n%2==0?90:95+4*Math.sin(time+n);
            double dx=Math.cos(a)*r,dy=Math.sin(a)*r;
            star(g,x+dx,y+dy,4+2*Math.cos(time*2+n),4,alpha(tint,187));
        }
    }
}
