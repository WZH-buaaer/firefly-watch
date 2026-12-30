package firefly.ui;

import firefly.art.Art;
import firefly.data.Mechanism;
import firefly.data.Point;
import firefly.data.Stage;
import firefly.engine.Enemy;
import firefly.engine.Game;
import firefly.engine.Phase;
import firefly.engine.Tower;
import firefly.play.Order.Op;

import java.awt.*;
import java.awt.geom.*;
import static firefly.ui.Ink.*;

/** 大地图上的互动机关、视野导航和快捷栏。录像允许移动镜头，不接受战斗指令。 */
final class Expedition {
    private static final int TAB=121, BAR=787, TAB_HEIGHT=29;
    static final int HINT_X=570;
    private final ForestPanel app;
    private final BattleCamera camera;
    private final Controls ui;

    Expedition(ForestPanel app) {
        this.app=app;
        camera=app.camera;
        ui=app.controls;
    }

    static Color tint(Mechanism.Kind kind) {
        return switch (kind) {
            case SLUICE -> ICE;
            case VOLCANO -> c(0xFF9564);
            case BALLISTA -> GOLD;
        };
    }

    private static int seconds(int frames) {
        return (frames+Game.TICKS_PER_SECOND-1)/Game.TICKS_PER_SECOND;
    }

    int deviceAt(int x,int y) {
        var devices=app.game.stage().mechanisms();
        for(int i=0;i<devices.size();i++) {
            Point p=devices.get(i).center();
            if (Math.hypot(x-p.x(),y-p.y())<=43) return i;
        }
        return -1;
    }

    private int hover() {
        for(int i=0;i<app.game.stage().mechanisms().size();i++) {
            if(ui.over(20+i*TAB,BAR,TAB-6,TAB_HEIGHT)) return i;
        }
        if (app.rallying || app.aiming || app.spirits.directing || app.blueprint!=null) return -1;
        return deviceAt(camera.worldX(ui),camera.worldY(ui));
    }

    void use(int index) {
        Game game=app.game;
        var list=game.stage().mechanisms();
        if (index<0 || index>=list.size() || app.playback!=null || app.dialog!=ForestPanel.Dialog.NONE) return;
        Mechanism.Kind kind=list.get(index).kind();
        int wait=game.mechanismCooldown(index);
        if (game.phase()!=Phase.ACTIVE) {
            app.notice(kind.title()+"   "+kind.description()+"，迎敌后可用");
        } else if (wait>0) {
            app.notice(kind.title()+"冷却中，还需 "+seconds(wait)+" 秒");
        } else if (!app.order(Op.ACTIVATE,index,0)) {
            String target=kind==Mechanism.Kind.SLUICE?"地面敌人":"敌人";
            app.notice("范围内暂无"+target+"，未消耗冷却。按钮亮起时可用");
        } else {
            app.notice((char)('J'+index)+"    "+kind.title()+"已启动    "+kind.description());
        }
    }

    /** 按实际半径显示范围，入口字母与侦察页统一。 */
    void terrain(Graphics2D g) {
        Game game=app.game;
        Stage stage=game.stage();
        if(game.phase()==Phase.READY) {
            for(int i=0;i<stage.routes().size();i++) {
                int y=(int)stage.routes().get(i).at(0).y();
                Color hue=FieldGuide.laneColor(i);
                disk(g,29,y,21,SKY);
                mid(g,""+(char)('A'+i),29,y,23,hue);
                line(g,53,y-8,61,y,5,SKY);
                line(g,53,y+8,61,y,5,SKY);
                line(g,53,y-8,61,y,3,hue);
                line(g,53,y+8,61,y,3,hue);
            }
        }
        int lane=hoveredLane();
        if(lane>=0) trace(g,lane);
        int hot=hover();
        for(int i=0;i<stage.mechanisms().size();i++) {
            Mechanism device=stage.mechanisms().get(i);
            var kind=device.kind();
            int x=(int)device.center().x(), y=(int)device.center().y();
            Color hue=tint(kind);
            int wait=game.mechanismCooldown(i);
            boolean active=game.mechanismActive(i)>0;
            boolean available=game.canActivate(i);
            int r=kind.radius();
            if (hot==i || active) {
                disk(g,x,y,r,alpha(hue,active?57:39));
                g.setColor(hue);
                g.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND,
                        1,new float[]{11,7},(float)(app.time*24%18)));
                g.drawOval(x-r,y-r,2*r,2*r);
            }
            if (available || hot==i || active) {
                glow(g,x,y,71,alpha(hue,200));
                double radius=44+3*Math.cos(app.time*5);
                g.setStroke(new BasicStroke(3));
                g.setColor(hue);
                g.draw(new Ellipse2D.Double(x-radius,y-radius,2*radius,2*radius));
            }
            Art.mechanism(g,kind,x,y,82,app.time,active);
            if (wait>0) {
                if(!active) disk(g,x,y,37,alpha(SKY,137));
                g.setStroke(new BasicStroke(5));
                g.setColor(hue);
                g.drawArc(x-41,y-41,82,82,90,-360+360*wait/game.mechanismDuration(kind));
            }
            int keyX=x-27, keyY=y+26;
            disk(g,keyX,keyY,16,SKY);
            if (available) disk(g,keyX,keyY,14,hue);
            mid(g,""+(char)('J'+i),keyX,keyY,20,available?SKY:LIGHT);
            if(wait>0 && !active) mid(g,""+seconds(wait),x,y,24,LIGHT);
        }
    }

    /** 三个按钮始终位于视口外，放大后依然可以操作另一条路上的机关。 */
    void bar(Graphics2D g,String hint) {
        Game game=app.game;
        int hot=hover();
        var devices=game.stage().mechanisms();
        for (int i=0;i<devices.size();i++) {
            var kind=devices.get(i).kind();
            int x=20+i*TAB;
            boolean available=game.canActivate(i), active=game.mechanismActive(i)>0;
            Color hue=tint(kind);
            int wait=game.mechanismCooldown(i);
            box(g,x,BAR,TAB-6,TAB_HEIGHT,9,available?hue:hot==i?PANEL:DEEP,
                    available || hot==i || active?hue:EDGE);
            Art.mechanism(g,kind,x+16,801,27,app.time,active);
            String status=active?"运行中":wait>0?seconds(wait)+" 秒":kind.title();
            mid(g,(char)('J'+i)+"  "+status,x+70,801,15,available?INK:wait>0&&!active?MUTE:hue);
            if(wait>0) box(g,x+7,813,101-101*wait/game.mechanismDuration(kind),2,1,hue,null);
            int index=i;
            if (app.playback==null) ui.add(x,BAR,TAB-6,TAB_HEIGHT,() -> use(index));
            if(hot==i) hint=kind.title()+"    "+kind.description()+"    冷却 "+seconds(game.mechanismDuration(kind))+" 秒";
        }
        ui.button(g,385,BAR,34,27,"−",false,camera.zoomed()?() -> camera.step(-1):null);
        ui.button(g,424,BAR,91,27,camera.zoomed()?"全图  0":"全图",false,camera::home);
        ui.button(g,520,BAR,34,27,"＋",false,() -> camera.step(1));
        if(ui.over(385,BAR,169,TAB_HEIGHT)) hint="当前 "+Math.round(camera.zoom()*100)+"%    滚轮缩放，按住右键拖动或用方向键移动，按 0 回到全图";
        if (hoveredLane()>=0) hint="各路剩余包含待出现的敌人和召唤物，点击可放大到该路最前方的敌人。";
        int size=16;
        for(;size>13;size--) {
            if(g.getFontMetrics(g.getFont().deriveFont(Font.PLAIN,(float)size)).stringWidth(hint)<690) break;
        }
        FontMetrics metrics=g.getFontMetrics(g.getFont().deriveFont(Font.PLAIN,(float)size));
        if(metrics.stringWidth(hint)>690) {
            int end=hint.length();
            while(end>0 && metrics.stringWidth(hint.substring(0,end))>670) end--;
            hint=hint.substring(0,end)+"…";
        }
        left(g,hint,HINT_X,801,size,hot>=0?LIGHT:MUTE);
    }

    private int hoveredLane() {
        if (camera.zoomed() || app.game.phase()!=Phase.ACTIVE || app.lessons.hasCard()) return -1;
        int n=app.game.stage().routes().size(), span=276/n;
        for (int i=0;i<n;i++) {
            if (ui.over(1053+span*i,687,span-6,39)) return i;
        }
        return -1;
    }

    private void trace(Graphics2D g,int lane) {
        var road=app.game.stage().routes().get(lane);
        Color hue=FieldGuide.laneColor(lane);
        Path2D path=new Path2D.Double();
        path.moveTo(road.at(0).x(),road.at(0).y());
        for(Point p:road.points()) path.lineTo(p.x(),p.y());
        g.setColor(alpha(SKY,166));
        g.setStroke(new BasicStroke(11));
        g.draw(path);
        g.setColor(hue);
        g.setStroke(new BasicStroke(5,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND,
                1,new float[]{18,18},(float)(36-app.time*66%36)));
        g.draw(path);
        for (Enemy e:app.game.enemies()) {
            if (e.lane()==lane) disk(g,e.x(),e.y(),e.type().boss()?49:31,alpha(hue,172));
        }
    }

    private void focus(int lane) {
        Game game=app.game;
        Stage stage=game.stage();
        Enemy front=null;
        for (Enemy e:game.enemies()) {
            if(e.lane()==lane && (front==null || e.remainingDistance()<front.remainingDistance())) front=e;
        }
        Point p=front==null?stage.routes().get(lane).at(0):new Point(front.x(),front.y());
        camera.step(3);
        camera.center(p.x()/stage.width(),p.y()/stage.height());
    }

    void lanes(Graphics2D g) {
        Game game=app.game;
        label(g,"各路剩余",1054,661,17,LIGHT);
        right(g,game.remaining()+" / "+game.waveSize(),1322,661,18,MINT);
        int lanes=game.stage().routes().size(), span=276/lanes, hot=hoveredLane();
        for (int i=0;i<lanes;i++) {
            int x=1053+i*span, count=game.remainingOn(i), lane=i;
            Color hue=FieldGuide.laneColor(i);
            box(g,x,687,span-6,39,10,i==hot?PANEL:DEEP,i==hot?hue:EDGE);
            mid(g,(char)('A'+i)+"  "+count,x+(span-6)/2,707,16,count==0?MUTE:hue);
            if (count>0) ui.add(x,687,span-6,39,() -> focus(lane));
        }
        mid(g,"场上 "+game.enemies().size()+"     待出现 "+(game.waveSize()-game.spawned())+
                (game.summoned()>0?"     已召唤 "+game.summoned():""),1188,749,15,MUTE);
    }

    /** 缩略图中白框指示当前视野。点击可直接跨路，备战和实战都不遮住道路。 */
    void overview(Graphics2D g,boolean ready) {
        Game game=app.game;
        Stage stage=game.stage();
        int x=1053, y=ready?513:644, w=170, h=117;
        Graphics2D m=(Graphics2D)g.create();
        m.translate(x,y);
        m.clip(new RoundRectangle2D.Double(0,0,w,h,14,14));
        m.drawImage(app.mapImage(stage.id()),0,0,w,h,null);
        m.setColor(alpha(SKY,90));
        m.fillRect(0,0,w,h);
        double sx=w/(double)stage.width(), sy=h/(double)stage.height();
        for (Tower tower:game.towers()) {
            Point p=stage.slots().get(tower.slot());
            disk(m,p.x()*sx,p.y()*sy,2.7,MINT);
        }
        for (Enemy enemy:game.enemies()) {
            boolean boss=enemy.type().boss();
            disk(m,enemy.x()*sx,enemy.y()*sy,boss?5:3,SKY);
            disk(m,enemy.x()*sx,enemy.y()*sy,boss?4:2,boss?GOLD:ROSE);
        }
        for(var spec:stage.mechanisms()) {
            Point p=spec.center();
            star(m,p.x()*sx,p.y()*sy,5,4,tint(spec.kind()));
        }
        var spirit=game.spirit();
        if(spirit!=null) {
            double u=spirit.x()*sx,v=spirit.y()*sy;
            if(spirit.moving()) line(m,u,v,spirit.targetX()*sx,spirit.targetY()*sy,1.5f,LIGHT);
            disk(m,u,v,6,SKY);
            star(m,u,v,6,4,SpiritPanel.hue(spirit.type()));
        }
        m.setColor(LIGHT);
        m.setStroke(new BasicStroke(1.8f));
        m.draw(new Rectangle2D.Double(w*camera.leftFraction()+1,h*camera.topFraction()+1,
                w/camera.zoom()-2,h/camera.zoom()-2));
        m.dispose();
        box(g,x,y,w,h,7,null,ui.over(x,y,w,h)?GOLD:EDGE);
        ui.add(x,y,w,h,() -> {
            if(app.spirits.directing) app.spirits.move((int)((ui.x-x)/sx),(int)((ui.y-y)/sy));
            else camera.center((ui.x-x)/(double)w,(ui.y-y)/(double)h);
        });
        mid(g,Math.round(camera.zoom()*100)+"%",1276,y+15,18,ICE);
        mid(g,app.spirits.directing?"点击图中调遣":"点击图中定位",1276,y+42,14,MUTE);
        if (ready) {
            ui.button(g,1233,y+66,90,39,"撤销 Z",false,app.canUndo()?app::undo:null);
        } else {
            mid(g,"本波剩余",1276,y+77,15,LIGHT);
            mid(g,game.remaining()+" / "+game.waveSize(),1276,y+102,16,MINT);
        }
    }
}
