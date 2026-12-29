package firefly.ui;

import firefly.art.Art;
import firefly.data.*;
import firefly.engine.Game;
import firefly.engine.Guard;
import firefly.engine.Tower;
import firefly.sound.Chimes;
import firefly.store.Logbook;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.List;

import static firefly.ui.Ink.*;

/** 选图与图鉴。只有演练页有独立的备战场景，不会影响实际存档和战绩。 */
final class AtlasPages {
    private enum Tab {
        TOWERS("防御塔与进阶"), ENEMIES("怪物与抗性"), GUARDS("兵营指挥"), TRIAL("蚀日演练");
        final String title;
        Tab(String title) { this.title = title; }
    }

    private final ForestPanel app;
    private final Controls ui;
    private final EnumMap<EnemyType,BufferedImage> shadows = new EnumMap<>(EnemyType.class);
    private Tab tab = Tab.TOWERS;
    private Game drill;

    AtlasPages(ForestPanel app) {
        this.app = app;
        this.ui = app.controls;
    }

    void maps(Graphics2D g) {
        for (Difficulty mode : Difficulty.values()) {
            ui.button(g,225 + 142*mode.ordinal(),124,126,46,mode.title(),mode == app.difficulty,() -> {
                app.difficulty = mode;
                app.cue(Chimes.Cue.CLICK);
            });
        }
        String tip=app.difficulty==Difficulty.NORMAL
                ? "初次守夜可从荧草小径开始。大地图支持滚轮缩放，按 J、K、L 启动机关。"
                : "困难模式下，怪物生命提高 25%，移速提高 12%，得分提高 50%。";
        for (int id=1; id<=Atlas.size(); id++) {
            Stage stage=Atlas.stage(id);
            boolean hot=stage.mechanisms().isEmpty() ? card(g,stage,38+(id-1)*259)
                    : expedition(g,stage,38+(id-6)*651);
            if(hot) tip=stage.description()+"    "+stage.slots().size()+" 个塔位    "+stage.lives()+" 点生命";
        }
        mid(g,app.spirits.rosterBar(g,tip),680,775,17,LIGHT);
    }

    private void thumbnail(Graphics2D g,Stage stage,int x,int y,int w,int h) {
        Graphics2D a=(Graphics2D)g.create();
        a.clip(new RoundRectangle2D.Double(x,y,w,h,23,23));
        a.drawImage(app.mapImage(stage.id()),x,y,w,h,null);
        for (var spec:stage.mechanisms()) {
            int u=x+(int)(spec.center().x()*w/stage.width());
            int v=y+(int)(spec.center().y()*h/stage.height());
            Art.mechanism(a,spec.kind(),u,v,23,app.time,false);
        }
        a.dispose();
        box(g,x+7,y+7,39,26,8,alpha(SKY,225),EDGE);
        mid(g,"0"+stage.id(),x+26,y+20,15,LIGHT);
    }

    private boolean expedition(Graphics2D g,Stage stage,int x) {
        boolean hot=ui.over(x,188,633,242);
        int y=hot?188:192;
        Logbook.Best best=app.book.best(stage.id(),app.difficulty);
        var kind=stage.mechanisms().get(0).kind();
        Color hue=Expedition.tint(kind);
        box(g,x,y+5,633,238,21,alpha(SKY,185),null);
        box(g,x,y,633,238,21,grad(y,238,hot?c(0x2B4C65):PANEL,DEEP),hot?GOLD:alpha(hue,160));
        thumbnail(g,stage,x+11,y+11,313,216);
        int left=x+345;
        label(g,stage.name(),left,y+33,27,hue);
        stars(g,x+563,y+34,15,best.stars());
        label(g,stage.routes().size()+" 路进攻",left,y+75,17,LIGHT);
        mid(g,stage.waves()+" 波",x+474,y+75,17,MINT);
        coin(g,x+555,y+75,10);
        right(g,""+stage.coins(),x+609,y+75,17,GOLD);
        Art.mechanism(g,kind,left+12,y+115,33,app.time,false);
        label(g,kind.title()+" × 2",left+37,y+115,16,hue);
        Art.mechanism(g,Mechanism.Kind.BALLISTA,left+175,y+115,33,app.time,false);
        label(g,"弩炮",left+200,y+115,16,GOLD);
        left(g,"全塔可用",left,y+153,15,MUTE);
        right(g,"最高分   "+best.score(),x+609,y+153,15,MUTE);
        Runnable enter=() -> app.requestMap(stage.id());
        ui.button(g,left,y+178,264,42,stage.id()==6?"挑战水道":"挑战裂谷",hot,enter);
        ui.add(x,188,633,242,enter);
        return hot;
    }

    private boolean card(Graphics2D g,Stage stage,int x) {
        boolean hot=ui.over(x,449,248,291);
        Logbook.Best best=app.book.best(stage.id(),app.difficulty);
        int y=hot?449:453;
        box(g,x,y+5,248,287,20,alpha(SKY,185),null);
        box(g,x,y,248,287,20,grad(y,287,hot?c(0x25516A):PANEL,DEEP),hot?GOLD:EDGE);
        thumbnail(g,stage,x+9,y+9,230,159);
        label(g,stage.name(),x+15,y+191,21,hot?GOLD:LIGHT);
        stars(g,x+187,y+191,13,best.stars());
        label(g,stage.waves()+" 波",x+16,y+224,15,MINT);
        coin(g,x+86,y+224,8);
        label(g,""+stage.coins(),x+100,y+224,15,GOLD);
        right(g,"最高 "+best.score(),x+232,y+224,14,MUTE);
        List<TowerType> allowed=Loadout.towers(stage.id());
        int span=Math.min(41,222/allowed.size());
        for(int j=0;j<allowed.size();j++) {
            Art.tower(g,allowed.get(j),1,x+124-span*(allowed.size()-1)/2+span*j,y+261,span+5,app.time,false);
        }
        ui.add(x,449,248,291,() -> app.requestMap(stage.id()));
        return hot;
    }

    boolean inTrial() { return tab==Tab.TRIAL; }
    void openGuide() { tab=Tab.TOWERS; }

    void selectTrial() {
        tab=Tab.TRIAL;
        app.trial.reset();
    }

    void guide(Graphics2D g) {
        for (Tab next:Tab.values()) {
            ui.button(g,282+next.ordinal()*208,123,200,46,next.title,tab==next,() -> {
                if (next==Tab.TRIAL && tab!=Tab.TRIAL) selectTrial();
                else if(tab==Tab.TRIAL && next!=tab) app.trial.pause();
                tab=next;
                app.cue(Chimes.Cue.CLICK);
                if (next==Tab.GUARDS && drill==null) resetDrill();
            });
        }
        switch (tab) {
            case TOWERS -> towers(g);
            case ENEMIES -> enemies(g);
            case GUARDS -> guards(g);
            case TRIAL -> app.trial.draw(g);
        }
    }

    private void towers(Graphics2D g) {
        // 主菜单查永久进度；暂停和回放时查当时的出战权限，避免提前显示后来解锁的分支。
        Loadout loadout = app.game==null || app.ended() ? new Loadout(1,app.book.unlockMask())
                : app.game.loadout();
        Branch preview=null;
        TowerType hovered=null;
        for (TowerType t:TowerType.values()) {
            int y=190+82*t.ordinal();
            boolean allowed=loadout.allows(t);
            if (ui.over(60,y,389,76)) hovered=t;
            Color color=ACCENT[t.ordinal()];
            box(g,60,y,1240,76,15,grad(y,76,PANEL,DEEP),EDGE);
            Art.tower(g,t,2,108,y+37,69,app.time,false);
            label(g,t.title(),155,y+23,20,allowed?color:MUTE);
            if (allowed) {
                coin(g,358,y+23,9);
                label(g,""+t.cost(),374,y+23,16,GOLD);
            } else {
                right(g,"本关禁用",427,y+23,15,ROSE);
            }
            left(g,t.description(),155,y+52,16,LIGHT);
            int column=0;
            for (Branch branch:Branch.values()) {
                if (branch.type()!=t) continue;
                int x=449+420*column++;
                if (ui.over(x,y,420,76)) {
                    preview=branch;
                    box(g,x+2,y+1,416,74,14,alpha(GOLD,14),GOLD);
                }
                branch(g,branch,x,y,loadout);
                ui.add(x,y,420,76,() -> app.showTalents(branch));
            }
        }
        if (hovered!=null) {
            String title=hovered==TowerType.CAMP?"每人伤害 ":"伤害 ";
            String range=hovered==TowerType.CAMP?"部署距离 ":"射程 ";
            mid(g,hovered.title()+"    一级    "+(hovered.magic()?"魔法":"物理")+title+
                    number(hovered.damage(1))+"    "+range+number(hovered.range(1))+
                    "    攻击间隔 "+number(hovered.interval(1)/30.0)+" 秒",680,787,17,LIGHT);
        } else if (preview==null) {
            mid(g,"点击进阶路线查看专长与逐级花费。勋章解锁的路线从下一局起生效。",
                    680,787,17,LIGHT);
        } else {
            label(g,preview.title()+"  ·  点开详情",68,787,18,GOLD);
            for (int i=0; i<2; i++) {
                Talent talent=Talent.of(preview,i);
                int x=315+483*i;
                label(g,talent.title(),x,787,17,LIGHT);
                left(g,"上限 "+talent.maxRank()+" 级",x+146,787,16,MUTE);
                coin(g,x+249,787,9);
                label(g,talent.cost(0)+" 金币起",x+265,787,16,GOLD);
            }
        }
    }

    private void branch(Graphics2D g,Branch branch,int x,int y,Loadout loadout) {
        line(g,x,y+11,x,y+65,1.5f,EDGE);
        boolean allowed=loadout.allows(branch);
        Art.tower(g,branch.type(),3,x+49,y+38,72,app.time,false,branch);
        label(g,branch.title(),x+94,y+23,19,allowed?LIGHT:MUTE);
        left(g,branch.description(),x+94,y+53,16,MUTE);
        String condition=Loadout.requirement(branch);
        if (!condition.isEmpty() && (loadout.mask() & Loadout.unlockBit(branch))==0) {
            right(g,condition+"后解锁",x+397,y+23,14,GOLD);
        } else if (!allowed) {
            right(g,"本关禁用",x+397,y+23,15,ROSE);
        } else {
            coin(g,x+346,y+23,8);
            right(g,""+branch.type().upgrade(2),x+397,y+23,15,GOLD);
        }
    }

    private static void lock(Graphics2D g,int x,int y) {
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(2.1f));
        g.drawRoundRect(x-4,y-8,8,10,7,7);
        box(g,x-7,y-2,14,11,3,GOLD,null);
        disk(g,x,y+3,1.8,INK);
    }

    private void enemies(Graphics2D g) {
        int found=0;
        for(EnemyType t:EnemyType.values()) {
            int i=t.ordinal(), x=60+i%4*313, y=200+i/4*187;
            if (!app.book.known(t)) {
                concealed(g,t,x,y);
                continue;
            }
            found++;
            boolean hot=ui.over(x,y,301,173);
            ui.add(x,y,301,173,() -> app.inspect(t,null));
            box(g,x,y,301,173,17,grad(y,173,hot?c(0x24526A):PANEL,DEEP),hot?GOLD:EDGE);
            Color hue=FieldGuide.tint(t);
            glow(g,x+49,y+47,50,alpha(hue,57));
            Art.enemy(g,t,x+49,y+47,80,app.time,false);
            label(g,t.title(),x+97,y+30,20,LIGHT);
            right(g,t.boss()?"首领":t.flying()?"飞行":"地面",x+284,y+30,15,hue);
            String defense="护甲 "+number(t.armor());
            if (!t.resistance().isEmpty()) defense+="   "+t.resistance();
            if (t==EnemyType.MOTH) defense+="   护盾";
            left(g,defense,x+97,y+63,15,GOLD);
            mid(g,t.description(),x+150,y+103,16,MUTE);
            line(g,x+16,y+125,x+285,y+125,1,EDGE);
            label(g,"生命 "+number(t.hp()),x+15,y+148,15,LIGHT);
            mid(g,"速度 "+number(t.speed()),x+150,y+148,15,MUTE);
            right(g,"突破扣 "+t.leak(),x+286,y+148,15,ROSE);
        }
        int total=EnemyType.values().length;
        label(g,"已发现   "+found+" / "+total,61,148,18,found==total?GOLD:MINT);
        for(int i=0; i<total; i++) {
            box(g,61+i*21,167,17,5,2,i<found?MINT:EDGE,null);
        }
        String tip=found==total ? "全部收集完成！点击任一怪物查看特殊能力与应对方法。" :
                "实战中遇到怪物即可点亮图鉴。点击已发现的怪物，查看能力和应对方法。";
        mid(g,tip,680,786,17,LIGHT);
    }

    private void concealed(Graphics2D g,EnemyType t,int x,int y) {
        box(g,x,y,301,173,18,grad(y,173,c(0x172F45),DEEP),EDGE);
        label(g,String.format("%02d",t.ordinal()+1),x+19,y+25,15,MUTE);
        lock(g,x+276,y+25);
        glow(g,x+150,y+69,85,alpha(ICE,92));
        g.drawImage(shadows.computeIfAbsent(t,AtlasPages::silhouette),x+76,y-4,null);
        mid(g,"?",x+150,y+68,29,LIGHT);
        mid(g,"尚未发现",x+150,y+142,17,MUTE);
    }

    /** 与实战使用同一张角色图。只替换已有像素的颜色，保留角色特有的轮廓。 */
    private static BufferedImage silhouette(EnemyType type) {
        BufferedImage image=new BufferedImage(148,148,BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g=image.createGraphics();
        quality(g);
        Art.enemy(g,type,74,74,113,0,false);
        g.setComposite(AlphaComposite.SrcIn);
        g.setColor(SKY);
        g.fillRect(0,0,148,148);
        g.dispose();
        return image;
    }

    // 练习只使用普通地图的一个真实塔位。通过原有的吸附和部署算法预览站位。
    private static final int POST = 1;
    private static final int MAP_LEFT = 75, MAP_TOP = 213;
    private static final int VIEW_W = 529, VIEW_H = 503;
    private static final double ZOOM = 1.25;
    private static final int CROP_X = 78, CROP_Y = 85;

    private void resetDrill() {
        drill=new Game(Atlas.stage(1),Difficulty.NORMAL,1L);
        if (!drill.build(POST,TowerType.CAMP)) throw new IllegalStateException("演练塔位不可用");
    }

    private int worldX() { return (int)Math.round((ui.x-MAP_LEFT)/ZOOM+CROP_X); }
    private int worldY() { return (int)Math.round((ui.y-MAP_TOP)/ZOOM+CROP_Y); }

    private void guards(Graphics2D g) {
        box(g,60,198,559,570,20,PANEL,EDGE);
        boolean hovering = ui.over(MAP_LEFT,MAP_TOP,VIEW_W,VIEW_H);
        Graphics2D a=(Graphics2D)g.create();
        a.clip(new RoundRectangle2D.Double(MAP_LEFT,MAP_TOP,VIEW_W,VIEW_H,22,22));
        a.translate(MAP_LEFT,MAP_TOP);
        a.scale(ZOOM,ZOOM);
        a.translate(-CROP_X,-CROP_Y);
        a.drawImage(app.mapImage(1),0,0,null);
        var camp=drill.stage().slots().get(POST);
        var post=drill.tower(POST).rally();
        var position=hovering ? drill.rallyPoint(POST,worldX(),worldY()) : null;
        double radius=drill.range(TowerType.CAMP,1);
        disk(a,camp.x(),camp.y(),radius,alpha(GOLD,33));
        a.setColor(alpha(GOLD,205));
        a.setStroke(new BasicStroke(2,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND,
                1,new float[]{8,6},0));
        a.draw(new Ellipse2D.Double(camp.x()-radius,camp.y()-radius,radius*2,radius*2));
        line(a,camp.x(),camp.y(),post.x(),post.y(),2.2f,alpha(MINT,185));
        disk(a,post.x(),post.y(),Game.guardRange(null),alpha(MINT,53));
        Art.tower(a,TowerType.CAMP,1,(int)camp.x(),(int)camp.y(),93,app.time,false);
        for (Guard guard:drill.guards()) {
            Art.guard(a,(int)guard.x(),(int)guard.y(),42,app.time,false,null);
        }
        if(position!=null) {
            disk(a,position.x(),position.y(),15,alpha(DEEP,185));
            star(a,position.x(),position.y(),11,4,MINT);
        }
        a.dispose();
        ui.add(MAP_LEFT,MAP_TOP,VIEW_W,VIEW_H,() -> {
            if (drill.rally(POST,worldX(),worldY())) app.cue(Chimes.Cue.BUILD);
        });
        box(g,92,230,129,37,11,alpha(SKY,222),EDGE);
        mid(g,"集结演练",157,248,18,GOLD);
        String hint=hovering && position==null ? "请点击金色圈内的道路" : "点击圈内道路，试着移动两名守卫";
        mid(g,hint,339,742,17,hovering && position==null ? GOLD:MINT);

        box(g,641,198,659,570,20,grad(198,570,PANEL,DEEP),EDGE);
        instruction(g,249,"R","移动集结点",
                "实战中选中兵营，按 R 再点击附近道路。备战时立即就位，",
                "战斗中需要步行，调兵途中无法拦截敌人。");
        line(g,670,365,1270,365,1,EDGE);
        instruction(g,408,"C","下达号令",
                "选中兵营后按 C，存活守卫恢复最大生命的 40%。接下来",
                Tower.COMMAND_DURATION/Game.TICKS_PER_SECOND+" 秒内移动和攻击加快，冷却 "+
                Tower.COMMAND_COOLDOWN/Game.TICKS_PER_SECOND+" 秒。阵亡守卫 "+
                Guard.RESPAWN_TICKS/Game.TICKS_PER_SECOND+" 秒后重生。");
        line(g,670,523,1270,523,1,EDGE);
        instruction(g,566,"U","升级与进阶",
                "按 U 将兵营升至二级，再选择进阶方向。守卫可以拦下",
                "普通地面敌人。飞行怪和首领无法被拦截。");
        Art.guard(g,706,705,66,app.time,true,Branch.SHIELD);
        label(g,Branch.SHIELD.title(),753,690,18,GOLD);
        left(g,"三人固守，生命更高",753,719,16,MUTE);
        Art.guard(g,1005,705,66,app.time,true,Branch.HUNTER);
        label(g,Branch.HUNTER.title(),1052,690,18,GOLD);
        left(g,"远射敌人，可对空",1052,719,16,MUTE);
    }

    private static void instruction(Graphics2D g,int y,String key,String title,String first,String second) {
        box(g,674,y-18,41,38,9,DEEP,EDGE);
        mid(g,key,694,y,20,GOLD);
        label(g,title,733,y,23,LIGHT);
        left(g,first,674,y+49,18,LIGHT);
        left(g,second,674,y+82,18,MUTE);
    }
}
