package firefly.ui;

import firefly.art.Art;
import firefly.data.SpiritType;
import firefly.engine.*;
import java.awt.*;
import java.awt.geom.*;
import static firefly.ui.Ink.*;
import static firefly.ui.SpiritPanel.hue;

/** 顶栏与地图上的守护灵共用同一个战斗状态。范围、位移预览和指令均以地图坐标为准。 */
final class SpiritOverlay {
    private final ForestPanel app;
    private final Controls ui;
    private static final int PORTRAIT=802, MOVE=896, CAST=988, TOP=13, HEIGHT=65;

    SpiritOverlay(ForestPanel app) {
        this.app=app;
        ui=app.controls;
    }

    private boolean portrait() { return ui.over(PORTRAIT,TOP,88,HEIGHT); }
    private boolean movement() { return ui.over(MOVE,TOP,86,HEIGHT); }
    private boolean ability() { return ui.over(CAST,TOP,89,HEIGHT); }

    String header(Graphics2D g,String hint,boolean live) {
        Game game=app.game;
        Spirit spirit=game.spirit();
        if(spirit==null) {
            boolean hot=ui.over(PORTRAIT,TOP,275,HEIGHT);
            box(g,PORTRAIT,TOP,275,HEIGHT,17,grad(TOP,HEIGHT,PANEL,DEEP),hot?GOLD:EDGE);
            if(game.wave()==0 && live) {
                for(SpiritType type:SpiritType.values()) {
                    Art.spirit(g,type,827+type.ordinal()*37,44,45,app.time,type==SpiritType.GROVE,false);
                }
                mid(g,"选守护灵   H",1000,33,18,GOLD);
                mid(g,"首波前免费出战",1000,58,15,MUTE);
                if(hot) hint="按 H 选择伙伴，首波前可改选或撤回。也可直接迎敌，独自守夜。";
            } else {
                Art.cottage(g,841,44,55,app.book.lantern());
                mid(g,"独自守夜",966,33,18,LIGHT);
                mid(g,"守护灵图鉴    H",966,58,15,MUTE);
            }
            ui.add(PORTRAIT,TOP,275,HEIGHT,app.spirits::open);
            return hint;
        }
        SpiritType type=spirit.type();
        Color tint=hue(type);
        boolean ready=game.canInvokeSpirit();
        int wait=(spirit.cooldown()+Game.TICKS_PER_SECOND-1)/Game.TICKS_PER_SECOND;
        box(g,PORTRAIT,TOP,88,HEIGHT,15,grad(TOP,HEIGHT,PANEL,DEEP),portrait()?GOLD:alpha(tint,154));
        Art.spirit(g,type,846,35,46,app.time,spirit.flip(),spirit.moving());
        mid(g,type.title()+" "+spirit.level()+"级",846,65,14,tint);
        ui.add(PORTRAIT,TOP,88,HEIGHT,app.spirits::open);
        String travel=app.spirits.directing?"选落点":spirit.moving()?"飞行中":game.phase()==Phase.READY?"立即到达":"跨路支援";
        action(g,MOVE,86,"调遣  V",travel,tint,movement(),app.spirits.directing);
        String state=wait>0?wait+" 秒":spirit.moving()?"飞行中":game.phase()==Phase.READY?"迎敌后":ready?"可释放":"等目标";
        action(g,CAST,89,type.skill()+"  G",state,tint,ability(),ready);
        if(wait>0) {
            int w=73-73*spirit.cooldown()/type.cooldown();
            box(g,CAST+8,71,73,3,1,SKY,null);
            if(w>0) box(g,CAST+8,71,w,3,1,tint,null);
        }
        if(live) {
            ui.add(MOVE,TOP,86,HEIGHT,app.spirits::direct);
            ui.add(CAST,TOP,89,HEIGHT,app.spirits::cast);
        }
        if(portrait()) hint=type.title()+"   "+spirit.level()+" 级    击退 "+spirit.kills()+"    "+type.description()+
                (game.wave()==0?"    H 换伙伴":"    H 查看详情");
        if(movement()) hint="按 V 再选落点，或按住 Shift 点击地图。飞行中不能攻击和施法。"+(app.camera.large()?"按 X 定位伙伴。":"");
        if(ability()) hint=type.skill()+"    "+type.skillDescription(spirit.level())+"    冷却 "+type.cooldown()/Game.TICKS_PER_SECOND+" 秒";
        return hint;
    }

    private void action(Graphics2D g,int x,int w,String title,String detail,Color hue,boolean hot,boolean lit) {
        box(g,x,TOP,w,HEIGHT,14,lit?grad(TOP,HEIGHT,LIGHT,hue):hot?PANEL:DEEP,hot?GOLD:lit?LIGHT:EDGE);
        mid(g,title,x+w/2,33,17,lit?SKY:LIGHT);
        mid(g,detail,x+w/2,58,14,lit?SKY:hue);
    }

    String hint(String fallback) {
        Spirit spirit=app.game.spirit();
        if(spirit==null || app.playback!=null) return fallback;
        if(app.spirits.directing) {
            String tip="调遣"+spirit.type().title()+"    点击落点，右键取消。";
            int x=app.camera.worldX(ui),y=app.camera.worldY(ui);
            if(app.game.phase()==Phase.ACTIVE && app.camera.contains(ui)) {
                double seconds=Math.hypot(spirit.x()-x,spirit.y()-y)/Spirit.SPEED;
                return tip+"    预计飞行 "+number(Math.ceil(seconds*10)/10)+" 秒，途中暂停攻击与施法。";
            }
            return tip+"    实线是普攻射程，虚线是技能范围。";
        }
        if(app.selected<0 && app.blueprint==null && !app.aiming && !app.rallying &&
                (app.game.wave()==0 || app.spirits.hit(app.camera.worldX(ui),app.camera.worldY(ui)))) {
            return spirit.type().title()+"    H "+(app.game.wave()==0?"更换伙伴":"查看详情")+"    V 调遣    G "+spirit.type().skill()+
                    (app.camera.large()?"    X 定位    滚轮缩放，右键拖动":"    Shift + 点击快速移动    空格迎敌");
        }
        return fallback;
    }

    /** 方向线与作用圈铺在单位下方。飞行时显示预定落点，悬停技能时标出作用对象。 */
    void ranges(Graphics2D g,int x,int y) {
        Game game=app.game;
        Spirit spirit=game.spirit();
        if (spirit==null) return;
        SpiritType type=spirit.type();
        Color color=hue(type);
        boolean planning=app.spirits.directing && app.camera.contains(ui);
        double cx=planning?x:spirit.targetX(),cy=planning?y:spirit.targetY();
        boolean point=app.spirits.hit(x,y) && !app.aiming && !app.rallying && app.blueprint==null && app.slotAt(x,y)<0;
        if(planning || spirit.moving()) {
            line(g,spirit.x(),spirit.y(),cx,cy,4,alpha(SKY,182));
            dashed(g,spirit.x(),spirit.y(),cx,cy,color);
            disk(g,cx,cy,12,SKY);
            star(g,cx,cy,11,4,color);
        }
        if(point || movement() || portrait() || planning) {
            int r=type.range();
            disk(g,cx,cy,r,alpha(color,35));
            g.setStroke(new BasicStroke(2.5f));
            g.setColor(color);
            g.draw(new Ellipse2D.Double(cx-r,cy-r,2*r,2*r));
        }
        if(ability() || planning || portrait()) {
            int r=type.radius();
            disk(g,cx,cy,r,alpha(GOLD,27));
            dashStroke(g);
            g.setColor(GOLD);
            g.draw(new Ellipse2D.Double(cx-r,cy-r,2*r,2*r));
            if(type==SpiritType.GROVE) {
                for(Tower t:game.towers()) {
                    var p=game.stage().slots().get(t.slot());
                    if(Math.hypot(p.x()-cx,p.y()-cy)<=r) disk(g,p.x(),p.y(),42,alpha(MINT,114));
                }
            } else {
                for(Enemy e:game.enemies()) {
                    if(Math.hypot(e.x()-cx,e.y()-cy)<=r) disk(g,e.x(),e.y(),e.type().boss()?49:31,alpha(color,158));
                }
            }
        }
    }

    private void dashStroke(Graphics2D g) {
        g.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND,1,
                new float[]{8,9},(float)(17-app.time*42%17)));
    }

    private void dashed(Graphics2D g,double x,double y,double tx,double ty,Color color) {
        dashStroke(g);
        g.setColor(color);
        g.draw(new Line2D.Double(x,y,tx,ty));
    }

    void draw(Graphics2D g,int mx,int my) {
        Spirit spirit=app.game.spirit();
        if(spirit==null) return;
        int x=(int)Math.round(spirit.x()), y=(int)Math.round(spirit.y());
        Color color=hue(spirit.type());
        boolean hot=app.spirits.hit(mx,my);
        var icon=app.spirits.icon(spirit);
        boolean offset=icon.x()!=x || icon.y()!=y;
        boolean picking=app.aiming || app.rallying || app.blueprint!=null || app.spirits.directing;
        Graphics2D p=(Graphics2D)g.create();
        if(hot && picking) p.setComposite(AlphaComposite.SrcOver.derive(.35f));
        else if(hot && !offset) p.setComposite(AlphaComposite.SrcOver.derive(.74f));
        if(!spirit.moving() && offset) {
            line(p,x,y,icon.x(),icon.y(),3,alpha(SKY,191));
            line(p,x,y,icon.x(),icon.y(),1.5f,color);
            star(p,x,y,7,4,color);
        }
        if(spirit.moving()) {
            double a=Math.atan2(spirit.targetY()-spirit.y(),spirit.targetX()-spirit.x());
            for(int i=1;i<7;i++) {
                double d=21+10*i;
                star(p,x-d*Math.cos(a),y-d*Math.sin(a)+4*Math.cos(i+app.time*13),9-i,4,alpha(color,225-30*i));
            }
        }
        int u=icon.x(), v=icon.y();
        glow(p,u,v,icon.size()*.75,alpha(color,130));
        p.setColor(alpha(SKY,183));
        p.fillOval(u-24,v+21,48,13);
        p.setColor(color);
        p.setStroke(new BasicStroke(2));
        p.drawOval(u-24,v+21,48,13);
        Art.spirit(p,spirit.type(),u,v,icon.size(),app.time,spirit.flip(),spirit.moving());
        if(!offset) {
            for(int i=0;i<spirit.level();i++) star(p,u+(2*i-spirit.level()+1)*7,v+30,6,4,GOLD);
        }
        p.dispose();
    }

    static void blessing(Graphics2D g,int x,int y,double time) {
        glow(g,x,y,59,alpha(MINT,147));
        int shift=(int)(3*Math.sin(time*6));
        for(int i=-1;i<=1;i+=2) {
            int u=x+i*35;
            line(g,u-6,y+shift,u,y-6+shift,4,MINT);
            line(g,u+6,y+shift,u,y-6+shift,4,MINT);
            star(g,u,y-15+shift,6,4,GOLD);
        }
    }
}
