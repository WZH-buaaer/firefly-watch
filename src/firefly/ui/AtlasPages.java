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
        TOWERS("防御塔与进阶"), ENEMIES("怪物与抗性"), GUARDS("兵营指挥");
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
            ui.button(g,546 + 142*mode.ordinal(),124,126,46,mode.title(),mode == app.difficulty,() -> {
                app.difficulty = mode;
                app.cue(Chimes.Cue.CLICK);
            });
        }
        for (int i=0; i<Atlas.size(); i++) {
            card(g,Atlas.stage(i+1),40+i*324);
        }
        String tip = app.difficulty==Difficulty.NORMAL ?
                "初次守夜可从荧草小径开始，按 Tab 查看布阵建议。" :
                "困难模式下，怪物生命提高 25%，移速提高 12%，得分提高 50%。";
        mid(g,tip,680,771,18,LIGHT);
    }

    private void card(Graphics2D g,Stage stage,int x) {
        boolean hot = ui.over(x,201,308,520);
        Logbook.Best best = app.book.best(stage.id(),app.difficulty);
        int top = hot ? 201 : 207;
        box(g,x,top+6,308,514,22,alpha(SKY,185),null);
        box(g,x,top,308,514,22,grad(top,514,hot ? c(0x25516A):PANEL,DEEP),hot?GOLD:EDGE);
        Graphics2D a=(Graphics2D)g.create();
        a.clip(new RoundRectangle2D.Double(x+10,top+10,288,199,26,26));
        a.drawImage(app.mapImage(stage.id()),x+10,top+10,288,199,null);
        a.dispose();
        box(g,x+20,top+20,43,32,9,alpha(SKY,215),EDGE);
        mid(g,"0"+stage.id(),x+42,top+36,17,LIGHT);
        label(g,stage.name(),x+19,top+242,26,LIGHT);
        stars(g,x+237,top+244,15,best.stars());

        // 描述按语意断行，窄卡片也不会只把最后一个标点挤到下一行。
        String description=stage.description();
        int comma=description.indexOf('，');
        if (comma>=0) {
            left(g,description.substring(0,comma+1),x+20,top+282,17,MUTE);
            left(g,description.substring(comma+1),x+20,top+307,17,MUTE);
        } else {
            left(g,description,x+20,top+294,15,MUTE);
        }
        label(g,stage.waves()+" 波",x+20,top+345,17,MINT);
        coin(g,x+98,top+345,10);
        label(g,""+stage.coins(),x+113,top+345,17,GOLD);
        right(g,"最高分  "+best.score(),x+288,top+345,16,MUTE);
        line(g,x+20,top+371,x+288,top+371,1,EDGE);

        List<TowerType> available=Loadout.towers(stage.id());
        label(g,"可用",x+19,top+405,16,MUTE);
        int span=220 / available.size();
        for(int j=0;j<available.size();j++) {
            Art.tower(g,available.get(j),1,x+67+span*j+span/2,top+404,45,app.time,false);
        }
        Runnable enter=() -> app.requestMap(stage.id());
        ui.button(g,x+18,top+446,272,47,"进入林地",hot,enter);
        ui.add(x,201,308,520,enter);
    }

    void guide(Graphics2D g) {
        for (Tab next:Tab.values()) {
            ui.button(g,360+next.ordinal()*218,123,204,46,next.title,tab==next,() -> {
                tab=next;
                app.cue(Chimes.Cue.CLICK);
                if (next==Tab.GUARDS && drill==null) resetDrill();
            });
        }
        switch (tab) {
            case TOWERS -> towers(g);
            case ENEMIES -> enemies(g);
            case GUARDS -> guards(g);
        }
    }

    private void towers(Graphics2D g) {
        // 主菜单查永久进度；暂停和回放时查当时的出战权限，避免提前显示后来解锁的分支。
        Loadout loadout = app.game==null || app.ended() ? new Loadout(1,app.book.unlockMask())
                : app.game.loadout();
        Branch preview=null;
        for (TowerType t:TowerType.values()) {
            int y=197+113*t.ordinal();
            boolean allowed=loadout.allows(t);
            Color color=t==TowerType.CAMP?GOLD:ACCENT[t.ordinal()];
            box(g,60,y,1240,103,18,grad(y,103,PANEL,DEEP),EDGE);
            Art.tower(g,t,2,115,y+52,88,app.time,false);
            label(g,t.title(),172,y+26,22,allowed?color:MUTE);
            if (allowed) {
                coin(g,356,y+26,10);
                label(g,""+t.cost(),372,y+26,17,GOLD);
            } else {
                right(g,"本关禁用",422,y+26,16,ROSE);
            }
            left(g,t.description(),172,y+55,16,LIGHT);
            String range=t==TowerType.CAMP?"每人伤害 ":"伤害 ";
            left(g,(t.magic()?"魔法":"物理")+"   "+range+number(t.damage(1))+
                    (t==TowerType.CAMP?"   部署 ":"   射程 ")+number(t.range(1)),172,y+81,15,MUTE);
            int column=0;
            for (Branch branch:Branch.values()) {
                if (branch.type()==t) {
                    int x=453+418*column++;
                    boolean hot=ui.over(x,y,418,103);
                    if (hot) {
                        preview=branch;
                        box(g,x+3,y+2,410,99,15,alpha(GOLD,14),GOLD);
                    }
                    branch(g,branch,x,y,loadout);
                    ui.add(x,y,418,103,() -> app.showTalents(branch));
                }
            }
        }
        if (preview==null) {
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
        line(g,x,y+16,x,y+87,1.5f,EDGE);
        boolean allowed=loadout.allows(branch);
        Art.tower(g,branch.type(),3,x+58,y+52,88,app.time,false,branch);
        label(g,branch.title(),x+112,y+26,20,allowed?LIGHT:MUTE);
        left(g,branch.description(),x+112,y+54,16,MUTE);
        String condition=Loadout.requirement(branch);
        if (!condition.isEmpty() && (loadout.mask() & Loadout.unlockBit(branch))==0) {
            lock(g,x+120,y+79);
            left(g,condition+"后解锁",x+137,y+79,15,GOLD);
        } else if (!loadout.allows(branch.type())) {
            left(g,"本关无法建造此塔",x+112,y+79,15,ROSE);
        } else {
            coin(g,x+121,y+79,8);
            label(g,""+branch.type().upgrade(2),x+136,y+79,15,GOLD);
            if (!condition.isEmpty()) left(g,"已永久解锁",x+187,y+79,15,MINT);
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
            int i=t.ordinal(), x=60+i%3*420, y=203+i/3*188;
            if (!app.book.known(t)) {
                concealed(g,t,x,y);
                continue;
            }
            found++;
            boolean hot=ui.over(x,y,400,171);
            ui.add(x,y,400,171,() -> app.inspect(t,null));
            box(g,x,y,400,171,18,grad(y,171,hot?c(0x24526A):PANEL,DEEP),hot?GOLD:EDGE);
            Color hue=FieldGuide.tint(t);
            glow(g,x+63,y+73,61,alpha(hue,46));
            Art.enemy(g,t,x+62,y+73,96,app.time,false);
            label(g,t.title(),x+126,y+32,22,LIGHT);
            right(g,t.flying()?"飞行":t==EnemyType.BOSS?"首领":"地面",x+376,y+32,16,hue);
            left(g,t.description(),x+126,y+68,15,MUTE);
            String defense="护甲 "+number(t.armor());
            if (!t.resistance().isEmpty()) defense+="     "+t.resistance();
            if (t==EnemyType.MOTH) defense+="     护盾";
            left(g,defense,x+126,y+102,16,GOLD);
            line(g,x+20,y+125,x+380,y+125,1,EDGE);
            label(g,"生命 "+number(t.hp()),x+23,y+148,16,LIGHT);
            mid(g,"速度 "+number(t.speed()),x+200,y+148,16,MUTE);
            right(g,"突破扣 "+t.leak(),x+377,y+148,16,ROSE);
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
        box(g,x,y,400,171,18,grad(y,171,c(0x172F45),DEEP),EDGE);
        label(g,"0"+(t.ordinal()+1),x+19,y+25,15,MUTE);
        lock(g,x+372,y+25);
        glow(g,x+200,y+69,85,alpha(ICE,92));
        g.drawImage(shadows.computeIfAbsent(t,AtlasPages::silhouette),x+126,y-4,null);
        mid(g,"?",x+200,y+68,29,LIGHT);
        mid(g,"尚未发现",x+200,y+142,17,MUTE);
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
                "普通地面敌人。飞行怪和兽王无法被拦截。");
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
