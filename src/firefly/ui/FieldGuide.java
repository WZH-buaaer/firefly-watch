package firefly.ui;

import firefly.art.Art;
import firefly.data.EnemyType;
import firefly.data.Point;
import firefly.data.Route;
import firefly.data.Trial;
import firefly.data.TowerType;
import firefly.engine.Enemy;
import firefly.engine.Game;
import firefly.engine.Tower;
import firefly.play.Order.Op;
import firefly.play.Scout;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Map;
import java.util.StringJoiner;
import static firefly.ui.Ink.*;

/** 侦察和图鉴只读。打开预览不会点亮敌人，收集进度只由实战出怪产生。 */
final class FieldGuide {
    private FieldGuide() { }

    static Color tint(EnemyType type) {
        return switch (type) {
            case DRUM, BOSS -> ROSE;
            case RAM -> c(0xBBF47F);
            case WICK -> ICE;
            case REGENT -> GOLD;
            case HEX, WISP -> c(0xE1B2FF);
            case MOTH, BAT -> ICE;
            default -> MINT;
        };
    }

    /** 首遇卡、战前建议和敌人详情共用短提示，避免建议依赖某一关禁用的塔。 */
    static String counter(ForestPanel app, EnemyType type) {
        if (app.screen==ForestPanel.Screen.PLAY && app.game.stage().trial()) {
            Trial trial=Trial.of(app.game.stage().id());
            if (trial==Trial.ECLIPSE) {
                if (type==EnemyType.REGENT) return "用霜羽鸮或极寒雪莲打断蓄力";
                if (type==EnemyType.SHAMAN) return "让荆棘弩手同时射击治疗组";
                if (type==EnemyType.SLIME) return "让瘴云菇在密集处传播毒素";
            }
            if (trial==Trial.HOOF && type==EnemyType.SHELL) return "用毒孢菇和冰晶花消耗重甲";
            if (trial==Trial.HONEY && type==EnemyType.WICK) return "用射手快速破盾，再用炮轰击";
        }
        return counter(type);
    }

    static String counter(EnemyType type) {
        return switch (type) {
            case SLIME -> "守卫拦在弯道，集中火力清群";
            case BAT -> "它能飞越守卫，在出口补射手";
            case SHELL -> "用重击或破甲游侠穿透厚甲";
            case MOTH -> "先用快射破盾，再用物理攻击";
            case SHAMAN -> "趁它靠近伤兵前用流星雨压制";
            case BOSS -> "召唤前先冻结，留火力清影灵";
            case DRUM -> "冻结战鼓兽，让周围敌人失去加速";
            case HEX -> "用魔法塔从诅咒圈外攻击";
            case RAM -> "拦住冲锋，用孢毒消耗重甲";
            case WICK -> "用沉默阻止加盾，或用光矛穿盾";
            case REGENT -> "见蓄力再按 E，沉默也能打断";
            case WISP -> "让守卫拦住影灵，留一座塔守出口";
        };
    }

    private static String trait(EnemyType t) {
        return switch (t) {
            case SLIME -> "成群行进，单只较弱，漏过多只也会危及灯屋。";
            case BAT -> "速度快，飞过拦截线。普通守卫不能对空。";
            case SHELL -> "每次塔击扣除 8 点伤害，至少保留原伤害的 20%。";
            case MOTH -> "护盾抵挡首次命中。破盾后依然具有魔法抗性。";
            case SHAMAN -> "每 2.5 秒为半径 95 内的普通敌人恢复 12% 最大生命。";
            case BOSS -> "生命降至 70% 和 35% 时，各召唤两只影灵。";
            case DRUM -> "半径 120 内的其他敌人提速 25%，同类效果不叠加。";
            case HEX -> "诅咒半径 155 内的防御塔，使其攻击间隔延长 50%。";
            case RAM -> "每 4 秒冲锋 1 秒，移速为平时的 2.2 倍。可拦截或冻结。";
            case WICK -> "每 3 秒给周围 140 内至多 3 个非首领同伴附加护盾。";
            case REGENT -> "在 70% 和 35% 血量蓄力 3 秒，成功则全队获盾并加速。";
            case WISP -> "从兽王身后出现。击退不会得到金币，仍需全部清理。";
        };
    }

    private static String movement(EnemyType t) {
        return t.boss() ? (t.flying() ? "飞行首领" : "首领") : t.flying() ? "飞行" : "地面";
    }

    private static String statuses(Enemy e) {
        StringJoiner list=new StringJoiner("  ");
        if (e.poisonStacks()>0) list.add("中毒 ×"+e.poisonStacks());
        if (e.charging()) list.add("蓄力 "+((e.chargeTicks()+29)/30)+" 秒");
        if (e.rushing()) list.add("冲锋");
        if (e.empowered()) list.add("蚀日加速");
        if (e.shielded()) list.add("护盾");
        if (e.frozen()) list.add("冻结");
        if (e.slowed()) list.add("减速");
        if (e.inspired()) list.add("鼓舞");
        if (e.silenced()) list.add("沉默");
        if (e.burning()) list.add("灼烧");
        if (e.blocked()) list.add("拦截中");
        return list.length()==0 ? "正常" : list.toString();
    }

    /** 在场个体显示实际生命和即时状态，图鉴和侦察仅展示基础数值。 */
    static void detail(Graphics2D g,ForestPanel app) {
        EnemyType t=app.inspectType;
        Enemy e=app.inspectEnemy;
        Color accent=tint(t);
        Controls ui=app.controls;
        ui.shade(g,824,552);
        String source=e!=null?"战场观察":app.book.known(t)?"怪物档案":"新敌预告";
        label(g,source,312,179,19,MUTE);
        right(g,"图鉴   "+String.format("%02d",t.ordinal()+1),1045,179,17,MUTE);
        line(g,311,205,1049,205,1,EDGE);

        glow(g,417,318,133,alpha(accent,95));
        disk(g,417,318,90,alpha(SKY,95));
        star(g,341,246,10,4,accent);
        star(g,505,344,7,4,accent);
        Art.enemy(g,t,417,316,173,app.time,false);
        mid(g,movement(t)+"   /   "+(t.blockable()?"可拦截":"无法拦截"),417,435,17,accent);

        label(g,t.title(),557,245,31,LIGHT);
        coin(g,992,246,11);
        boolean vault=app.screen==ForestPanel.Screen.PLAY && app.game.stage().trial()
                && app.game.stage().id()==Trial.VAULT.map();
        right(g,"+"+(vault?0:t.reward()),1046,245,18,GOLD);
        heart(g,902,245,9);
        right(g,"−"+t.leak(),950,245,18,ROSE);
        boolean live=e!=null;
        String hp= live ? (int)Math.ceil(e.hp())+" / "+(int)Math.ceil(e.maxHp()) : number(t.hp());
        label(g,live?"当前生命":"基础生命",558,300,17,MUTE);
        right(g,hp,1046,300,19,LIGHT);
        box(g,558,321,488,8,4,DEEP,null);
        int width=live?(int)Math.ceil(488*e.hp()/e.maxHp()):488;
        if (width>0) box(g,558,321,width,8,4,accent,null);
        if (t.boss()) {
            for (int percent:new int[]{35,70}) {
                int marker=558+488*percent/100;
                line(g,marker,319,marker,331,4,SKY);
                line(g,marker,319,marker,331,2,GOLD);
            }
        }
        String[] headings={"基础速度","护甲","物理抗性","魔法抗性"};
        String[] stats={number(t.speed()),number(t.armor()),t.resistPercent(false)+"%",t.resistPercent(true)+"%"};
        for (int i=0;i<4;i++) {
            int x=608+i*130;
            mid(g,headings[i],x,360,16,MUTE);
            mid(g,stats[i],x,392,21,i>=2 && !stats[i].equals("0%")?GOLD:LIGHT);
        }
        label(g,live?"当前状态":"数值说明",558,435,16,MUTE);
        String conditions=live?statuses(e):"实战生命与速度受波次或难度影响";
        left(g,conditions,649,435,conditions.length()>25?13:16,live?MINT:MUTE);

        box(g,306,474,748,100,16,DEEP,EDGE);
        label(g,"特殊能力",330,504,18,accent);
        left(g,trait(t),435,504,18,LIGHT);
        label(g,"应对建议",330,543,18,GOLD);
        left(g,counter(app,t),435,543,18,LIGHT);
        ui.button(g,548,602,264,48,"返回",true,app::closeDetail);
    }

    private static final int MAP_LEFT=168, MAP_TOP=206;
    private static final int WIDTH=478, HEIGHT=330;
    private static final Color[] LANES={MINT, ICE, GOLD, c(0xFFA5DA)};

    static Color laneColor(int index) { return LANES[index]; }

    static void scout(Graphics2D g, ForestPanel app) {
        Controls ui=app.controls;
        ui.shade(g,1100,584);
        mid(g,"第 "+(app.game.wave()+1)+" 波侦察",680,161,31,LIGHT);
        label(g,app.game.stage().name(),168,164,18,MUTE);
        right(g,"可用金币   "+app.game.coins(),1193,164,18,GOLD);
        Scout.Proposal plan=app.scout.proposal().orElse(null);
        boolean save=plan!=null && app.game.stage().trial() && !app.trialGoal().recommendBuild(plan.type().cost());
        map(g,app,save?null:plan);
        forecast(g,app);

        if (save) {
            boolean honey=app.game.stage().id()==Trial.HONEY.map();
            label(g,honey?"建塔次数已到目标上限":"留意结算时的金币余额",700,493,20,GOLD);
            left(g,honey?"优先升级已有的塔。出售不会返还建造次数。":
                    "建议留够 300 金币，也可以回到战场手动建塔。",700,536,17,MUTE);
        } else if (plan!=null) {
            box(g,680,451,513,125,14,DEEP,EDGE);
            label(g,"推荐建造   "+plan.type().title(),701,478,20,GOLD);
            coin(g,1117,478,10);
            label(g,""+plan.type().cost(),1136,478,18,GOLD);
            String reach=plan.type()==TowerType.CAMP ? "守卫集结后可警戒约 " : "射程覆盖约 ";
            left(g,reach+Math.round(plan.reach())+" 像素路程。",701,518,17,LIGHT);
            left(g,"按敌群和已有火力估算，重合路段按各路分别计入。",701,551,16,MUTE);
            ui.button(g,754,606,365,48,"按建议建造",true,() -> {
                app.dialog=ForestPanel.Dialog.NONE;
                app.clearSelection();
                if (app.order(Op.BUILD,plan.slot(),plan.type().ordinal()) && app.camera.zoomed()) {
                    var stage=app.game.stage();
                    Point p=stage.slots().get(plan.slot());
                    app.camera.center(p.x()/stage.width(),p.y()/stage.height());
                }
            });
        } else {
            label(g,"当前没有合适的新塔可建",700,493,20,GOLD);
            left(g,"可以升级已有的塔，或留到下一波再布阵。",700,536,17,MUTE);
        }
        ui.button(g,255,606,304,48,"返回布阵",false,() -> app.dialog=ForestPanel.Dialog.NONE);
        String tip=app.scout.lanes().size()>1?"悬停分路统计查看单条路线。":"";
        if(app.game.spirit()!=null) tip+="点击侦察地图可调遣"+app.game.spirit().type().title()+"，返回战场后按 Z 撤销。";
        mid(g,tip,680,679,15,MUTE);
    }

    /** 选择尚未见过的敌人作为提示重点。与图鉴进度无关的首领始终优先预警。 */
    private static final EnemyType[] THREATS={EnemyType.REGENT, EnemyType.BOSS, EnemyType.WICK, EnemyType.RAM, EnemyType.HEX, EnemyType.SHAMAN,
            EnemyType.DRUM, EnemyType.MOTH, EnemyType.SHELL, EnemyType.BAT, EnemyType.SLIME};

    private static EnemyType highlight(ForestPanel app) {
        Map<EnemyType,Integer> population=app.scout.population();
        for (EnemyType t:THREATS) {
            if (population.containsKey(t) && (t.boss() || !app.book.known(t))) return t;
        }
        for (EnemyType t:THREATS) if (population.containsKey(t)) return t;
        return population.keySet().iterator().next();
    }

    private static void forecast(Graphics2D g, ForestPanel app) {
        Controls ui=app.controls;
        Map<EnemyType,Integer> enemies=app.scout.population();
        EnemyType focus=highlight(app);
        int count=0, i=0;
        for (var entry:enemies.entrySet()) {
            EnemyType t=entry.getKey();
            boolean fresh=!app.book.known(t);
            boolean dense=enemies.size()>8;
            int cols=dense?5:4, span=520/cols, w=span-7;
            int x=680+i%cols*span, y=235+i/cols*61;
            boolean hot=ui.over(x,y,w,54);
            box(g,x,y,w,54,11,hot?PANEL:DEEP,hot?GOLD:fresh?alpha(GOLD,150):EDGE);
            if (hot) focus=t;
            Art.enemy(g,t,x+(dense?19:26),y+26,dense?36:45,app.time,false);
            int textX=x+(dense?39:53);
            label(g,t.title(),textX,y+16,dense?14:15,hot?GOLD:LIGHT);
            left(g,"× "+entry.getValue(),textX,y+39,dense?14:15,MUTE);
            if (fresh) {
                if (dense) disk(g,x+w-9,y+38,4,GOLD);
                else {
                    box(g,x+93,y+28,23,20,5,GOLD,null);
                    mid(g,"新",x+105,y+38,13,INK);
                }
            }
            ui.add(x,y,w,54,() -> app.inspect(t,null));
            count+=entry.getValue();
            i++;
        }
        label(g,"敌情   "+count+" 只",680,211,18,LIGHT);
        right(g,"点击头像查看详情",1193,211,16,MUTE);
        int y=enemies.size()>4 ? 385 : 348;
        String prefix=app.book.known(focus)?"重点关注":"新敌预告";
        label(g,prefix+"    "+focus.title(),680,y,18,GOLD);
        left(g,focus==EnemyType.BOSS?"每只兽王最多召唤四只影灵":focus.description(),881,y,16,LIGHT);
        label(g,"应对建议",680,y+37,17,MINT);
        left(g,counter(app,focus),781,y+37,17,LIGHT);
    }

    private static void map(Graphics2D g, ForestPanel app, Scout.Proposal plan) {
        Game game=app.game;
        Graphics2D m=(Graphics2D)g.create();
        m.translate(MAP_LEFT,MAP_TOP);
        m.clip(new RoundRectangle2D.Double(0,0,WIDTH,HEIGHT,24,24));
        m.drawImage(app.mapImage(game.stage().id()),0,0,WIDTH,HEIGHT,null);

        int lanes=app.scout.lanes().size();
        double scale=WIDTH/(double)game.stage().width();
        int selected=-1;
        int span=lanes>2 ? WIDTH/2 : WIDTH;
        for(int i=0; i<lanes; i++) {
            int x=MAP_LEFT+(i/2)*span, y=541+(i%2)*26;
            if (lanes>1 && app.controls.over(x,y,span,26)) selected=i;
        }
        for(int i=0; i<lanes; i++) {
            Color hue=laneColor(i);
            var info=app.scout.lanes().get(i);
            if (info.count()>0 && (selected<0 || selected==i)) {
                arrows(m,game.stage().routes().get(i),hue,app.time,i,selected<0?lanes:1,scale);
            }
            int row=(lanes==1?566:554)+(i%2)*26;
            int x=MAP_LEFT+(i/2)*span;
            if (selected==i) box(g,x,row-12,span,24,6,alpha(hue,35),null);
            disk(g,x+11,row,5,hue);
            if (lanes>2) {
                int entrance=(int)(game.stage().routes().get(i).at(0).y()*scale);
                disk(m,14,entrance,12,SKY);
                mid(m,""+(char)('A'+i),14,entrance,15,hue);
                label(g,(char)('A'+i)+" 路",x+22,row,15,hue);
                left(g,info.count()+" 只",x+70,row,15,LIGHT);
                left(g,"重甲 "+info.armorCount(),x+120,row,14,MUTE);
                left(g,"高速 "+info.fastCount(),x+180,row,14,MUTE);
            } else {
                label(g,lanes==1?"主路":i==0?"上路":"下路",x+30,row,16,hue);
                left(g,"共 "+info.count()+" 只",x+115,row,16,LIGHT);
                left(g,"重甲 "+info.armorCount()+" 只",x+240,row,16,MUTE);
                left(g,"高速 "+info.fastCount()+" 只",x+365,row,16,MUTE);
            }
        }
        for (var spec:game.stage().mechanisms()) {
            var p=spec.center();
            int x=(int)(p.x()*scale), y=(int)(p.y()*scale);
            if (app.controls.over(MAP_LEFT+x-14,MAP_TOP+y-14,28,28)) {
                disk(m,x,y,spec.kind().radius()*scale,alpha(Expedition.tint(spec.kind()),96));
            }
            Art.mechanism(m,spec.kind(),x,y,26,app.time,false);
        }
        for(Tower tower:game.towers()) {
            Point p=game.stage().slots().get(tower.slot());
            Art.tower(m,tower.type(),tower.level(),px(scale,p.x()),px(scale,p.y()),lanes>2?26:36,app.time,tower.flip(),tower.branch());
        }
        if(plan!=null) {
            Point p=game.stage().slots().get(plan.slot());
            int x=px(scale,p.x()), y=px(scale,p.y());
            int radius=px(scale,game.range(plan.type(),1));
            disk(m,x,y,radius,alpha(GOLD,46));
            m.setColor(GOLD);
            m.setStroke(new BasicStroke(2));
            m.drawOval(x-radius,y-radius,2*radius,2*radius);
            disk(m,x,y,21,GOLD);
            Art.tower(m,plan.type(),1,x,y,42,app.time,false);
            if (plan.type()==TowerType.CAMP) {
                Point post=game.defaultRally(plan.slot());
                if (post!=null) {
                    disk(m,px(scale,post.x()),px(scale,post.y()),px(scale,Game.guardRange(null)),alpha(MINT,80));
                    TacticalOverlay.flag(m,new Point(px(scale,post.x()),px(scale,post.y())),MINT);
                }
            }
        }
        var spirit=game.spirit();
        if (spirit!=null) {
            Controls ui=app.controls;
            int a=px(scale,spirit.x()), b=px(scale,spirit.y());
            Color hue=SpiritPanel.hue(spirit.type());
            if(ui.over(MAP_LEFT,MAP_TOP,WIDTH,HEIGHT)) {
                int u=ui.x-MAP_LEFT,v=ui.y-MAP_TOP;
                line(m,a,b,u,v,2,alpha(LIGHT,179));
                int r=px(scale,spirit.type().range());
                disk(m,u,v,r,alpha(hue,53));
                m.setStroke(new BasicStroke(1.6f));
                m.setColor(hue);
                m.drawOval(u-r,v-r,2*r,2*r);
                star(m,u,v,9,4,hue);
            }
            disk(m,a,b,19,alpha(SKY,190));
            Art.spirit(m,spirit.type(),a,b,35,app.time,spirit.flip(),false);
            ui.add(MAP_LEFT,MAP_TOP,WIDTH,HEIGHT,()->app.spirits.plan(
                    (ui.x-MAP_LEFT)*game.stage().width()/WIDTH,(ui.y-MAP_TOP)*game.stage().height()/HEIGHT));
        }
        m.dispose();
        box(g,MAP_LEFT,MAP_TOP,WIDTH,HEIGHT,12,null,EDGE);
    }

    private static int px(double scale,double distance) {
        return (int)Math.round(scale*distance);
    }

    /** 取道路切线旋转箭头。分线时反向偏移，沿共用路段也能同时看清各路颜色。 */
    private static void arrows(Graphics2D g,Route route,Color hue,double time,int lane,int lanes,double scale) {
        Path2D shape=new Path2D.Double();
        shape.moveTo(-5,-5);
        shape.lineTo(4,0);
        shape.lineTo(-5,5);
        double offset=lanes==1 ? 0 : (lane-(lanes-1)*.5)*6;
        double spacing=56/scale;
        double first=(time*84+lane*spacing/lanes)%spacing;
        for (double d=first;d<route.length()-60;d+=spacing) {
            Point p=route.at(d), ahead=route.at(d+8);
            Graphics2D symbol=(Graphics2D)g.create();
            symbol.translate(p.x()*scale,p.y()*scale);
            symbol.rotate(Math.atan2(ahead.y()-p.y(),ahead.x()-p.x()));
            symbol.translate(0,offset);
            symbol.setColor(alpha(SKY,198));
            symbol.setStroke(new BasicStroke(6,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            symbol.draw(shape);
            symbol.setColor(hue);
            symbol.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            symbol.draw(shape);
            symbol.dispose();
        }
    }
}
