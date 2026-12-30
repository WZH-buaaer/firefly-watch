package firefly.ui;

import firefly.art.Art;
import firefly.data.*;
import firefly.data.Point;
import firefly.engine.*;
import firefly.store.Badge;
import java.awt.*;
import java.awt.geom.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import static firefly.play.Order.Op;
import static firefly.ui.Ink.*;
import firefly.ui.ForestPanel.Dialog;
import firefly.ui.ForestPanel.Screen;

/** 实战页。所有塔的预览值取自引擎，升级、遗物和难度变化后不会显示过期数值。 */
final class Battlefield {
    private final ForestPanel app;
    private final Controls ui;
    private final BattleCamera camera;
    private final SpiritOverlay spirits;
    private int worldX, worldY;
    private Game game;
    private String hint;
    private int hover;
    private boolean live;
    private int forecastKey;
    private Map<EnemyType,Integer> forecast = Map.of();

    Battlefield(ForestPanel app) {
        this.app=app;
        this.ui=app.controls;
        this.camera=app.camera;
        this.spirits=new SpiritOverlay(app);
    }

    void draw(Graphics2D g) {
        game=app.game;
        live=app.playback==null && !app.ended() && game.phase()!=Phase.CHOICE;
        worldX=camera.worldX(ui);
        worldY=camera.worldY(ui);
        hover=app.slotAt(worldX,worldY);
        hint=spirits.hint(defaultHint());
        g.setPaint(grad(0,H,c(0x101F35),c(0x081726)));
        g.fillRect(0,0,W,H);
        header(g);
        terrain(g);
        sidebar(g);
        if (camera.large()) app.expedition.bar(g,hint);
        else left(g,hint,26,801,16,MUTE);
        right(g,clock(game.tick()),1334,801,16,MUTE);
        if(game.phase()==Phase.CHOICE) choose(g);
        if(app.ended()) finish(g);
    }

    private String defaultHint() {
        if(app.playback!=null) return "录像回放    操作会按原先的顺序自动执行，按 P 暂停，按 F 调速。";
        if(app.rallying) return "调整集结点    点击绿线覆盖的道路，金圈预览警戒范围。右键取消。";
        if(app.selected>=0 && game.tower(app.selected)!=null && game.tower(app.selected).type()==TowerType.CAMP)
            return "兵营指挥    R  调整集结点      C  冲锋并治疗守卫      U  升级或进阶      飞行敌人和首领不会被拦截";
        if(app.aiming) return "瞄准流星雨    左键点击敌群落点，右键取消。";
        if(app.blueprint!=null) return "已选 "+app.blueprint.title()+"    点击带加号的空位建造，右键取消。";
        if(app.selected>=0) return game.tower(app.selected)==null
                ? "已选中空位    移到右侧植物上可预览射程，点击或按数字键建造。"
                : "已选中防御塔    按 U 升级，点击目标模式更改攻击顺序。右键取消选择。";
        if (game.stage().trial()) return app.trials.hint();
        if (camera.large()) {
            if (camera.zoomed()) return "右键拖动或点击小地图定位，按 0 看全图。机关亮起时点按或用 J / K / L 启动。";
            return game.phase()==Phase.READY?"滚轮放大地图，右键拖动。移到机关上查看范围，按 Tab 侦察各路敌情。":
                    "机关亮起时点击或按 J / K / L 启动    滚轮缩放    Q 流星雨    E 冻结    P 暂停";
        }
        if(game.stage().id()==5 && game.phase()==Phase.READY)
            return game.wave()==5 || game.wave()==9
                    ?"蛾皇会在 70% 和 35% 生命时蓄力。看到倒计时再按 E，或让蚀月法师沉默它。"
                    :"花庭战术    按 6 选毒孢菇，按 7 选棱光花。让两塔射程在路上重叠，光束能引爆毒层。";
        if(game.phase()==Phase.READY && game.wave()==0) {
            return "先点地图上的加号，再选右侧植物。按 Z 撤销备战操作，按空格迎敌。";
        }
        if (!app.book.tutorialDone() && game.wave()==1 && game.phase()==Phase.ACTIVE)
            return "初次守夜    点击怪物查看弱点，按 E 冻结全场，按 Q 后点击敌群释放流星雨。按 P 暂停。";
        return "空格  迎敌       1 至 7  选塔       R  集结       C  冲锋       Q  流星雨       E  霜之息       F  调速       P  暂停       右键  取消";
    }

    private void header(Graphics2D g) {
        if (game.stage().trial()) app.trials.header(g);
        else {
            Art.cottage(g,48,44,56,app.book.lantern());
            label(g,game.stage().name(),84,31,22,LIGHT);
            left(g,(app.playback!=null?"回放   ":"第 "+game.stage().id()+" 关   ")+game.difficulty().title(),85,61,14,MUTE);
        }
        line(g,201,22,201,67,1.5f,EDGE);
        heart(g,233,45,15);
        label(g,game.lives()+" / "+game.maxLives(),255,45,20,LIGHT);
        coin(g,365,45,15);
        label(g,""+game.coins(),388,45,21,GOLD);
        int wave=game.wave()+(game.phase()==Phase.READY?1:0);
        label(g,"波次   "+wave+" / "+game.stage().waves(),473,33,18,LIGHT);
        for(int i=0;i<game.stage().waves();i++) {
            int w=128/game.stage().waves();
            box(g,474+i*w,57,w-3,7,3,i>=wave?EDGE:(i+1==wave?GOLD:MINT),null);
        }
        label(g,"击退  "+game.kills(),617,30,16,MINT);
        label(g,"得分  "+game.score(),617,58,16,LIGHT);
        for(int i=0;i<game.relics().size();i++) {
            Relic item=game.relics().get(i);
            int x=735+(i%3)*25, y=game.relics().size()<=3?45:29+i/3*31;
            relic(g,item,x,y,24);
            if(ui.over(x-12,y-14,25,28)) hint=item.title()+"    "+item.description();
        }
        hint=spirits.header(g,hint,live);
        ui.speaker(g,1092,22,app.book.sound(),app::toggleSound);
        ui.button(g,1151,22,86,44,app.speed+" 倍",false,app::cycleSpeed);
        ui.button(g,1248,22,90,44,"暂停",false,() -> app.dialog=Dialog.PAUSE);
    }

    private void terrain(Graphics2D g) {
        Graphics2D m=(Graphics2D)g.create();
        m.translate(MAP_X,MAP_Y);
        m.clip(new RoundRectangle2D.Double(0,0,1000,690,32,32));
        Graphics2D overlay=(Graphics2D)m.create();
        camera.apply(m);
        m.drawImage(app.mapImage(game.stage().id()),0,0,null);
        Landscape.fireflies(m,app.time,32,game.stage().width(),game.stage().height());
        if (camera.large()) app.expedition.terrain(m);
        spirits.ranges(m,worldX,worldY);
        if(live) {
            ui.add(MAP_X,MAP_Y,1000,690,app::clickField);
            preview(m);
        }
        for(Enemy e:game.enemies()) TacticalOverlay.aura(m,e,worldX,worldY);
        for(int i=0;i<game.stage().slots().size();i++) {
            Point p=game.stage().slots().get(i);
            int x=(int)p.x(),y=(int)p.y();
            Tower tower=game.tower(i);
            boolean highlight=live && !app.aiming && !app.spirits.directing && (app.selected==i || hover==i);
            if(tower==null) {
                Art.slot(m,x,y,highlight || app.blueprint!=null);
            } else {
                if(highlight) {
                    disk(m,x,y,43,alpha(GOLD,120));
                    glow(m,x,y,65,alpha(GOLD,135));
                }
                if(tower.blessing()>0) SpiritOverlay.blessing(m,x,y,app.time);
                Art.tower(m,tower.type(),tower.level(),x,y-4,81,app.time,tower.flip(),tower.branch());
                if (tower.cursed()) TacticalOverlay.curse(m,x,y);
                box(m,x-18,y+28,36,13,6,alpha(SKY,230),null);
                for(int k=0;k<3;k++) {
                    disk(m,x-10+10*k,y+34.5,3.2,k<tower.level()?GOLD:EDGE);
                }
            }
        }
        for(Enemy e:game.enemies()) drawEnemy(m,e);
        TacticalOverlay.soldiers(m,game,app.selected,app.time);
        for(Shot s:game.shots()) {
            Color color=ACCENT[s.type().ordinal()];
            double r=s.type()==TowerType.MORTAR?9:6;
            glow(m,s.x(),s.y(),r*2.8,alpha(color,192));
            disk(m,s.x(),s.y(),r+1,SKY);
            disk(m,s.x(),s.y(),r,color);
            disk(m,s.x()-1,s.y()-1,r*.51,LIGHT);
        }
        spirits.draw(m,worldX,worldY);
        app.effects.draw(m,game.stage().width());
        if(app.aiming && ui.over(MAP_X,MAP_Y,1000,690)) {
            int x=worldX, y=worldY;
            circle(m,x,y,Skill.NOVA.radius(),GOLD);
            star(m,x,y,23,4,GOLD);
        }
        m.dispose();
        if (camera.large() && ui.over(MAP_X+250,MAP_Y,500,98)) overlay.translate(0,595);
        TacticalOverlay.regent(overlay,game,app.playback!=null,app.time);
        overlay.dispose();
        box(g,MAP_X,MAP_Y,1000,690,16,null,EDGE);
    }

    private void preview(Graphics2D g) {
        int i=app.selected==-1 ? hover : app.selected;
        if(app.aiming || app.spirits.directing || i<0) return;
        Point point=game.stage().slots().get(i);
        Tower tower=game.tower(i);
        TowerType type=tower==null ? app.blueprint : tower.type();
        int level=tower==null ? 1 : tower.level();
        if(tower==null && app.selected!=-1) {
            for(TowerType t:TowerType.values()) {
                if(game.loadout().allows(t) && ui.over(1053,shopY(t),270,48)) type=t;
            }
        }
        if(type!=null) circle(g,point.x(),point.y(),game.range(type,level),ACCENT[type.ordinal()]);
        if(type==TowerType.CAMP) {
            if(tower!=null) TacticalOverlay.station(g,game,tower,app.rallying,worldX,worldY);
            else {
                Point post=game.defaultRally(i);
                if(post!=null) TacticalOverlay.flag(g,post,MINT);
            }
        }
    }

    private void circle(Graphics2D g,double x,double y,double r,Color tint) {
        disk(g,x,y,r,alpha(tint,38));
        g.setStroke(new BasicStroke(2.5f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND,1,
                new float[]{8,7},(float)(app.time*15%15)));
        g.setColor(alpha(tint,202));
        g.draw(new Ellipse2D.Double(x-r,y-r,2*r,2*r));
    }

    private void drawEnemy(Graphics2D g,Enemy e) {
        int x=(int)Math.round(e.x()), y=(int)Math.round(e.y());
        boolean boss=e.type().boss();
        int size=boss?86:e.type()==EnemyType.RAM?61:51;
        body(g,e,x,y,size,app.time);
        if(!app.rallying && !app.spirits.directing && !app.aiming && Math.hypot(worldX-e.x(),worldY-e.y())<size/2.0) {
            hint=e.type().title()+"    生命 "+(int)Math.ceil(e.hp())+" / "+(int)Math.ceil(e.maxHp())+
                    "    "+e.type().description()+"    "+TacticalOverlay.effects(e)+"    点击查看详情";
        }
    }

    static void body(Graphics2D g, Enemy e, int x, int y, int size, double time) {
        boolean boss=e.type().boss();
        if(e.shielded()) {
            disk(g,x,y,size*.59,alpha(ICE,67));
            g.setColor(LIGHT);
            g.setStroke(new BasicStroke(1.7f));
            int r=(int)(size*.59);
            g.drawOval(x-r,y-r,2*r,2*r);
        }
        Art.enemy(g,e.type(),x,y,size,e.frozen()?0:time+x*.006,e.flip());
        if(e.frozen()) {
            disk(g,x,y,size*.51,alpha(ICE,126));
            snow(g,x,y,17,LIGHT);
        } else if(e.slowed()) {
            snow(g,x+19,y+10,9,ICE);
        }
        int w=boss?76:38, top=y-size/2-10;
        box(g,x-w/2-2,top-2,w+4,9,4,SKY,null);
        int fill=(int)Math.ceil(w*e.hp()/e.maxHp());
        box(g,x-w/2,top,fill,5,2,e.frozen()?ICE:boss?GOLD:ROSE,null);
        TacticalOverlay.statuses(g,e,x,y,w,top);
    }

    private void sidebar(Graphics2D g) {
        box(g,1036,92,304,690,18,grad(92,690,PANEL,DEEP),EDGE);
        Tower selected=game.tower(app.selected);
        if(selected==null) shop(g);
        else manage(g,selected);
        line(g,1056,502,1320,502,1.5f,EDGE);
        if(game.phase()==Phase.READY) {
            previewWave(g);
            ui.button(g,1053,701,270,58,game.wave()==0?"开始第 1 波":"下一波  "+(game.wave()+1)+" / "+game.stage().waves(),true,app::launch);
            if (camera.zoomed()) app.expedition.overview(g,true);
            else app.lessons.ready(g,forecast);
        } else {
            if (game.stage().trial()) app.trials.track(g);
            else label(g,"主动技能",1055,529,18,LIGHT);
            for(Skill s:Skill.values()) skill(g,s);
            if(app.lessons.card(g)) return;
            if(camera.zoomed()) {
                app.expedition.overview(g,false);
                return;
            }
            if(camera.large() && game.phase()==Phase.ACTIVE) {
                app.expedition.lanes(g);
                return;
            }
            int left=game.remaining(), n=game.waveSize();
            label(g,app.playback==null?"本波剩余":"回放中",1056,674,18,LIGHT);
            right(g,left+" / "+n,1319,674,19,MINT);
            box(g,1056,703,263,11,5,SKY,null);
            if(n>0 && left>0) box(g,1056,703,263*left/n,11,5,MINT,null);
            mid(g,"场上 "+game.enemies().size()+"     待出现 "+(n-game.spawned())+(game.summoned()>0?"     已召唤 "+game.summoned():""),1188,744,16,MUTE);
        }
    }

    private static int shopY(TowerType type) { return 139+51*type.ordinal(); }

    private void shop(Graphics2D g) {
        label(g,app.selected>=0?"选择建造":"出战阵容",1054,116,19,LIGHT);
        right(g,"快捷键 1 至 "+TowerType.values().length,1320,116,15,MUTE);
        for(TowerType t:TowerType.values()) {
            int index=t.ordinal(), y=shopY(t);
            boolean allowed=game.loadout().allows(t);
            boolean hot=live && ui.over(1053,y,270,48);
            boolean available=game.coins()>=t.cost();
            Color tint=ACCENT[index];
            boolean lit=allowed && (app.blueprint==t || hot);
            box(g,1053,y,270,48,11,lit?c(0x304E61):DEEP,lit?tint:EDGE);
            Art.tower(g,t,1,1092,y+23,46,app.time,false);
            label(g,t.title(),1122,y+14,17,allowed?tint:MUTE);
            mid(g,Integer.toString(index+1),1065,y+14,12,MUTE);
            if (!allowed) {
                left(g,"本关不可携带",1122,y+35,14,MUTE);
                box(g,1053,y,270,48,11,alpha(SKY,90),null);
                continue;
            }
            coin(g,1261,y+15,8);
            right(g,""+t.cost(),1310,y+15,16,available?GOLD:ROSE);
            left(g,t.description(),1122,y+35,14,MUTE);
            if(live) ui.add(1053,y,270,48,() -> app.pickType(t));
            if(hot) {
                String note=switch(t) {
                    case SPORE -> "毒叠至 3 层，持续 3 秒。每层每半秒造成 "+number(t.power(1))+" 点伤害。";
                    case PRISM -> "优先攻击中毒敌人。每引爆 1 层毒，追加 "+number(t.power(1))+" 点魔法伤害。";
                    default -> t.description();
                };
                hint=t.title()+"    "+(t.magic()?"魔法":"物理")+"伤害 "+number(game.damage(t,1))+
                        "    "+(t==TowerType.CAMP?"部署距离 ":"射程 ")+number(game.range(t,1))+
                        "    "+(t==TowerType.CAMP?"单兵":"基础")+" DPS "+dps(t,1,null)+"    "+note;
            }
        }
    }

    private void manage(Graphics2D g,Tower tower) {
        TowerType t=tower.type();
        int level=tower.level();
        Art.tower(g,t,level,1097,154,85,app.time,false,tower.branch());
        label(g,tower.branch()==null?t.title():tower.branch().title(),1150,133,22,ACCENT[t.ordinal()]);
        boolean blessed=tower.blessing()>0;
        String buff="林歌 +"+SpiritType.BLESSING_PERCENT+"%    "+((tower.blessing()+29)/30)+" 秒";
        label(g,blessed?buff:"等级 "+level+"     击退 "+tower.kills(),1150,173,16,blessed?MINT:MUTE);
        ui.button(g,1282,108,40,37,"×",false,app::clearSelection);
        int next=Math.min(3,level+1);
        boolean camp=t==TowerType.CAMP;
        if (camp) {
            var guards=game.guards().stream().filter(s -> s.slot()==tower.slot()).toList();
            int col=0, gap=270/guards.size();
            for (Guard soldier:guards) {
                int x=1054+gap/2+col++*gap;
                String hp=soldier.alive()?""+(int)Math.ceil(soldier.hp()):(soldier.respawn()+29)/30+"s";
                mid(g,hp,x,202,14,soldier.alive()?MINT:ROSE);
                box(g,x-gap/2+5,215,gap-10,6,3,SKY,null);
                int fill=(int)Math.ceil((gap-10)*soldier.hp()/soldier.maxHp());
                if(fill>0) box(g,x-gap/2+5,215,fill,6,3,MINT,null);
                if(ui.over(x-gap/2,190,gap,40)) hint="守卫 "+col+"    生命 "+(int)Math.ceil(soldier.hp())+
                    " / "+(int)soldier.maxHp()+"    伤害 "+number(damage(t,level,tower))+
                    "    警戒 "+Game.guardRange(tower.branch())+"    单兵基础 DPS "+dps(t,level,tower);
            }
            left(g,"单兵 DPS "+dps(t,level,tower),1057,244,16,MUTE);
            right(g,guards.size()+" 人   警戒 "+Game.guardRange(tower.branch()),1319,244,16,tower.cursed()?ROSE:MUTE);
            ui.button(g,1054,268,124,40,app.rallying?"取消集结":"集结 R",app.rallying,app::rally);
            String status=tower.commandTime()>0?"冲锋中":tower.commandCooldown()>0?
                    "冷却 "+((tower.commandCooldown()+29)/30)+"s":"冲锋 C";
            ui.button(g,1188,268,134,40,status,game.phase()==Phase.ACTIVE && tower.commandCooldown()==0,app::command);
            if(ui.over(1188,268,134,40)) hint="冲锋    恢复存活守卫 40% 生命，攻速翻倍、移速提升 50%，持续 4 秒。每座兵营单独冷却 16 秒。";
        } else {
            String[] names={"伤害","射程","攻击间隔","基础 DPS"};
            for(int i=0;i<4;i++) {
                int y=200+25*i;
                left(g,names[i],1059,y,17,MUTE);
                right(g,stat(t,level,i,tower)+(level<3?"   →   "+stat(t,next,i,tower):""),1317,y,16,i==3?MINT:LIGHT);
                if(i==3 && ui.over(1055,y-11,264,23))
                    hint="基础 DPS 按主目标连续普攻估算，计入遗物、林歌与诅咒，不计毒伤、引爆、暴击、护甲与额外目标。";
            }
            String status=tower.cursed()?"受到诅咒，攻击间隔增加 50%":tower.branch()!=null?
                    Talent.of(tower.branch(),0).title()+" "+tower.rank(0)+"  /  "+Talent.of(tower.branch(),1).title()+" "+tower.rank(1)
                    :t.description();
            mid(g,status,1187,304,14,tower.cursed()?ROSE:ACCENT[t.ordinal()]);
        }
        ui.button(g,1054,323,268,48,(t==TowerType.PRISM?"优先有毒   /   ":"目标    ")+tower.target().title()+"    ›",false,() -> {
            int mode=(tower.target().ordinal()+1)%Target.values().length;
            app.order(Op.TARGET,tower.slot(),mode);
        });
        int cost=t.upgrade(level);
        boolean can=level<3 && game.coins()>=cost;
        String title=level==3?"训练专长    U":(level==2?"选择进阶    ":"升级    ")+cost+" 金币";
        if(level==3) {
            can=false;
            boolean maxed=true;
            for(int i=0;i<2;i++) {
                int price=Talent.of(tower.branch(),i).cost(tower.rank(i));
                if(price>0) maxed=false;
                if(price>0 && game.coins()>=price) can=true;
            }
            if(maxed) title="查看专长    已满级";
        }
        ui.button(g,1054,386,268,49,title,can,app::improve);
        ui.button(g,1054,450,268,36,"出售    +"+tower.refund()+" 金币",false,
                () -> app.dialog=Dialog.SELL);
    }

    private int interval(TowerType t,int rank,boolean cursed) {
        int ticks=game.interval(t,rank);
        return cursed?(ticks*3+1)/2:ticks;
    }

    private double damage(TowerType type,int rank,Tower tower) {
        return game.damage(type,rank)*(tower==null?1:tower.damageMultiplier());
    }

    private String dps(TowerType type,int rank,Tower tower) {
        int ticks=interval(type,rank,tower!=null && tower.cursed());
        return String.format(java.util.Locale.ROOT,"%.1f",damage(type,rank,tower)*Game.TICKS_PER_SECOND/ticks);
    }

    private String stat(TowerType type,int rank,int index,Tower tower) {
        return switch(index) {
            case 0 -> number(damage(type,rank,tower));
            case 1 -> number(game.range(type,rank));
            case 2 -> String.format(java.util.Locale.ROOT,"%.2f 秒",interval(type,rank,tower.cursed())/30.0);
            default -> dps(type,rank,tower);
        };
    }

    private void skill(Graphics2D g,Skill skill) {
        boolean nova=skill==Skill.NOVA;
        int x=nova?1053:1193;
        int wait=game.cooldown(skill);
        boolean hot=ui.over(x,554,130,74);
        Color color=nova?GOLD:ICE;
        box(g,x,554,130,74,12,nova && app.aiming?c(0x624936):DEEP,
                hot || nova && app.aiming?color:EDGE);
        if(nova) star(g,x+23,578,15,4,GOLD);
        else snow(g,x+23,578,13,ICE);
        mid(g,skill.title(),x+82,578,17,LIGHT);
        mid(g,wait>0 ? (int)Math.ceil(wait/30.0)+" 秒" : (nova?"Q  指定范围":"E  全场冻结"),
                x+65,609,14,wait>0?MUTE:color);
        if(wait>0) {
            box(g,x+7,623,116-116*wait/game.duration(skill),3,1,color,null);
        }
        boolean silent=game.stage().trial() && game.stage().id()==Trial.ECLIPSE.map() && app.trialGoal().met();
        if (silent) {
            if(hot) hint="双月蚀日    施放 Q 或 E 会失去本局第三颗星。可以用守护灵或极寒雪莲打断。";
        } else if (!nova && game.enemies().stream().anyMatch(Enemy::charging)) {
            box(g,x-1,553,132,76,12,null,wait>0?ROSE:GOLD);
        }
        if(hot && !silent) hint=skill.title()+"    "+skill.description()+"    冷却 "+number(game.duration(skill)/30.0)+" 秒";
        if(live) ui.add(x,554,130,74,() -> app.useSkill(skill));
    }

    private void previewWave(Graphics2D g) {
        int next=game.wave()+1;
        int key=game.stage().id()*100+next+(game.stage().trial()?10000:0);
        if(forecastKey!=key) {
            forecastKey=key;
            forecast=new LinkedHashMap<>();
            for(Spawn s:Waves.plan(game.stage(),next,game.difficulty())) {
                forecast.merge(s.type(),1,Integer::sum);
            }
        }
        int count=forecast.values().stream().mapToInt(Integer::intValue).sum();
        boolean hot=ui.over(1050,641,274,49);
        box(g,1053,641,270,49,12,DEEP,hot?GOLD:EDGE);
        label(g,"侦察 "+count,1063,666,16,GOLD);
        ui.add(1053,641,270,49,app::scout);
        int space=Math.min(26,176/forecast.size());
        int x=1302-(forecast.size()-1)*space;
        for(EnemyType t:forecast.keySet()) {
            Art.enemy(g,t,x,666,Math.min(space+7,36),app.time,true);
            if(!app.book.known(t)) disk(g,x+6,653,4,GOLD);
            x+=space;
        }
        if(ui.over(1050,641,274,49)) {
            hint="点击查看建塔建议    "+forecast.entrySet().stream()
                    .map(e -> e.getKey().title()+" × "+e.getValue()).collect(Collectors.joining("     "));
        }
    }

    private void choose(Graphics2D g) {
        ui.shade(g,1114,458);
        mid(g,"选择一件林间遗物",680,247,33,LIGHT);
        mid(g,"已守住第 "+game.wave()+" 波，遗物效果持续到本局结束。",680,302,18,MUTE);
        Spirit spirit=game.spirit();
        if(spirit!=null && (game.wave()==2 || game.wave()==4)) {
            SpiritType type=spirit.type();
            mid(g,type.title()+"升至 "+spirit.level()+" 级     "+type.skill()+"    "+type.skillDescription(spirit.level()),
                    680,619,17,SpiritPanel.hue(type));
        }
        int index=0;
        for(Relic item:game.offers()) {
            int x=158+index*353;
            boolean hot=ui.over(x,353,337,229);
            box(g,x,353,337,229,20,hot?PANEL:DEEP,hot?GOLD:EDGE);
            mid(g,""+(++index),x+31,383,17,MUTE);
            relic(g,item,x+168,423,79);
            mid(g,item.title(),x+168,500,23,GOLD);
            mid(g,item.description(),x+168,543,17,LIGHT);
            ui.add(x,353,337,229,() -> app.order(Op.CHOOSE,item.ordinal(),0));
        }
    }

    private void finish(Graphics2D g) {
        if (game.stage().trial()) {
            app.trials.finish(g);
            return;
        }
        ui.shade(g,666,512);
        boolean win=game.phase()==Phase.WON;
        boolean replay=app.playback!=null;
        mid(g,(replay?"回放结束    ":"")+(win?"灯火长明":"灯屋失守"),680,224,38,win?GOLD:ROSE);
        stars(g,680,303,31,app.book.last().stars());
        mid(g,game.stage().name()+"    "+game.difficulty().title()+"    第 "+game.wave()+" 波",680,371,21,LIGHT);
        mid(g,"得分 "+game.score()+"      击退 "+game.kills()+"      生命 "+game.lives()+
                "      用时 "+clock(game.tick()),680,423,20,MINT);
        String note=app.earned.isEmpty() ? (win?"守夜成功，森林又迎来了一次日出。":"试试在弯道内侧布塔，用霜之息留住敌群。")
                : "新勋章    "+app.earned.stream().sorted().map(Badge::title).collect(Collectors.joining("   "));
        mid(g,note,680,474,17,MUTE);
        String unlocks=app.earned.stream().sorted().map(Badge::unlock).filter(t -> !t.isEmpty())
                .collect(Collectors.joining("    "));
        if(!unlocks.isEmpty()) mid(g,unlocks,680,512,17,GOLD);
        if(game.spirit()!=null) {
            Spirit spirit=game.spirit();
            Art.spirit(g,spirit.type(),572,165,54,app.time,false,false);
            label(g,spirit.type().title()+" "+spirit.level()+"级    击退 "+spirit.kills(),612,166,17,SpiritPanel.hue(spirit.type()));
        }
        ui.button(g,399,554,174,53,"主菜单",false,app::returnHome);
        ui.button(g,593,554,174,53,"观看回放",false,app::replay);
        ui.button(g,787,554,174,53,win || replay ? "选择战场":"再试一次",true,
                win || replay ? () -> app.go(Screen.MAPS) : app::restart);
    }
}
