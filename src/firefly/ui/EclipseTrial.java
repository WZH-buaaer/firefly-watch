package firefly.ui;

import firefly.art.Art;
import firefly.data.Branch;
import firefly.data.EnemyType;
import firefly.data.TowerType;
import firefly.engine.*;
import firefly.sound.Chimes.Cue;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;

import static firefly.ui.Ink.*;

/** 一次演练只持有独立的战斗模拟，永远不创建 Session 或写入守夜记录。 */
final class EclipseTrial {
    private final ForestPanel app;
    private final Effects effects=new Effects();
    private Branch spore=Branch.MIASMA, prism=Branch.AURORA;
    private Game game;
    private boolean running;
    private double pending;
    private int exploded, broken, completed;

    EclipseTrial(ForestPanel app) { this.app=app; }

    void reset() {
        game=Game.gardenTrial(spore,prism);
        running=false;
        pending=0;
        exploded=broken=completed=0;
        effects.clear();
    }

    void pause() { running=false; }
    Game game() { return game; }
    int detonations() { return exploded; }
    int interruptions() { return broken; }
    int rituals() { return completed; }

    private void choose(Branch b) {
        if (b.type()==TowerType.SPORE) spore=b;
        else prism=b;
        reset();
        app.cue(Cue.BUILD);
    }

    private void toggle() {
        if (game.phase()!=Phase.ACTIVE) reset();
        running=!running;
        app.cue(Cue.CLICK);
    }

    private void freeze() {
        if (running && game.cast(Skill.FREEZE,0,0)) {
            consume();
            app.cue(Cue.SKILL);
        }
    }

    void handleKey(int key) {
        switch(key) {
            case KeyEvent.VK_SPACE -> toggle();
            case KeyEvent.VK_E -> freeze();
            case KeyEvent.VK_R -> reset();
            default -> { }
        }
    }

    private void consume() {
        var events=game.drainEffects();
        for (Fx fx:events) {
            if (fx.kind()==Fx.Kind.BEAM) exploded+=fx.amount();
            if (fx.kind()==Fx.Kind.BREAK) broken++;
            if (fx.kind()==Fx.Kind.ECLIPSE) completed++;
        }
        effects.add(events);
    }

    void advance(double dt) {
        if(!running) return;
        effects.update(dt);
        pending+=dt*Game.TICKS_PER_SECOND;
        while (pending+1e-9>=1 && running) {
            pending--;
            game.step();
            consume();
            if(game.phase()!=Phase.ACTIVE) {
                running=false;
                effects.clear();
                app.cue(Cue.CLEAR);
            }
        }
    }

    private void arena(Graphics2D g) {
        Graphics2D m=(Graphics2D)g.create();
        m.translate(65,201);
        m.scale(.74,.74);
        m.clip(new RoundRectangle2D.Double(0,0,1000,690,36,36));
        m.drawImage(app.mapImage(5),0,0,null);
        for (Tower t:game.towers()) {
            var p=game.stage().slots().get(t.slot());
            Color tint=ACCENT[t.type().ordinal()];
            if (game.tick()==0) {
                double radius=game.range(t.type(),t.level());
                disk(m,p.x(),p.y(),radius,alpha(tint,24));
                m.setColor(alpha(tint,165));
                m.setStroke(new BasicStroke(2));
                int r=(int)radius;
                m.drawOval((int)p.x()-r,(int)p.y()-r,2*r,2*r);
            }
            glow(m,p.x(),p.y(),60,alpha(tint,120));
            Art.tower(m,t.type(),3,(int)p.x(),(int)p.y(),92,app.time,t.flip(),t.branch());
        }
        for(Enemy e:game.enemies()) {
            TacticalOverlay.aura(m,e,-200,-200);
            Battlefield.body(m,e,(int)e.x(),(int)e.y(),e.type().boss()?94:65,app.time);
        }
        for(Shot s:game.shots()) {
            disk(m,s.x(),s.y(),8,DEEP);
            disk(m,s.x(),s.y(),5,ACCENT[s.type().ordinal()]);
        }
        effects.draw(m,game.stage().width());
        TacticalOverlay.regent(m,game,false,app.time);
        m.dispose();
    }

    private void option(Graphics2D g,Branch b,int x,int y,String caption) {
        boolean chosen=b==spore || b==prism;
        boolean hot=app.controls.over(x,y,195,88);
        Color accent=ACCENT[b.type().ordinal()];
        box(g,x,y,195,88,12,chosen?c(0x2B4753):DEEP,chosen?accent:hot?LIGHT:EDGE);
        Art.tower(g,b.type(),3,x+37,y+43,69,app.time,false,b);
        label(g,b.title(),x+76,y+29,18,chosen?accent:LIGHT);
        left(g,caption,x+76,y+57,15,MUTE);
        if (!chosen) app.controls.add(x,y,195,88,()->choose(b));
        else star(g,x+179,y+15,6,4,accent);
    }

    void draw(Graphics2D g) {
        boolean done=game.phase()!=Phase.ACTIVE;
        boolean fresh=game.tick()==0 && !running;
        boolean danger=game.enemies().stream().anyMatch(Enemy::charging);
        boolean ready=game.cooldown(Skill.FREEZE)==0;
        box(g,60,196,750,570,19,PANEL,EDGE);
        arena(g);
        label(g,"引爆 "+exploded+" 层",89,739,18,ACCENT[TowerType.SPORE.ordinal()]);
        mid(g,"成功打断 "+broken+" 次",350,739,18,ICE);
        right(g,"击退 "+game.kills()+" / "+game.waveSize()+"     灯屋 "+game.lives()+" / "+game.maxLives(),782,739,18,LIGHT);
        box(g,832,196,468,570,19,grad(196,570,PANEL,DEEP),EDGE);
        label(g,"搭配两种进阶",862,230,23,LIGHT);
        right(g,"切换后重新布阵",1270,230,15,MUTE);
        option(g,Branch.MIASMA,864,262,"范围传毒");
        option(g,Branch.BLIGHT,1074,262,"遇减速叠双毒");
        option(g,Branch.SUNLANCE,864,361,"穿盾引爆");
        option(g,Branch.AURORA,1074,361,"折射减速");
        String title="先叠毒，再用棱光引爆";
        String line1="菇塔命中会挂毒，敌人血条旁的绿点表示毒层。";
        String line2="棱光优先照射中毒敌人，消耗毒层追加伤害。";
        if (done) {
            title=broken>0?"打断成功":"本次演练结束";
            line1="引爆 "+exploded+" 层毒，打断 "+broken+" 次，蛾皇完成 "+completed+" 次施法。";
            line2=broken>0?"切换进阶组合，比较引爆层数和施法次数。":"下次等蛾皇开始蓄力，再按 E 冻结。";
        } else if(danger) {
            title=!running?"已暂停，按空格继续":ready?"现在按 E，打断蚀日！":"蛾皇正在蓄力";
            line1="如果蓄力完成，场上敌人将获得护盾，";
            line2="并在 5 秒内加速 35%。";
        } else if (!fresh) {
            title=broken>0?"打断成功，继续观察毒爆":"等待蚀日蛾皇蓄力";
            line1="蛾皇在 70% 和 35% 生命时各蓄力一次。";
            line2=ready?"看到蓄力倒计时再按 E，提早施法只能延后。":"霜之息冷却较长，实战可配合沉默或冰冻。";
        }
        label(g,title,863,486,21,danger?GOLD:MINT);
        left(g,line1,863,527,16,LIGHT);
        left(g,line2,863,555,16,MUTE);
        String button=done?"再次演练":running?"暂停":fresh?"开始演练":"继续演练";
        app.controls.button(g,863,594,405,54,button+"    空格",true,this::toggle);
        String skill=ready || done?"霜之息   E":"冷却 "+((game.cooldown(Skill.FREEZE)+29)/30)+" 秒";
        app.controls.button(g,863,667,226,48,skill,danger && ready,
                running && ready && !game.enemies().isEmpty()?this::freeze:null);
        app.controls.button(g,1102,667,166,48,"重置   R",false,this::reset);
        mid(g,"演练不会改变存档、战绩或图鉴进度。",1065,741,15,MUTE);
    }
}
