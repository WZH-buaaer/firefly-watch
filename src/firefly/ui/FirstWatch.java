package firefly.ui;

import firefly.art.Art;
import firefly.data.EnemyType;
import firefly.data.SpiritType;
import firefly.engine.Enemy;
import firefly.engine.Phase;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayDeque;
import java.util.Map;
import static firefly.ui.Ink.*;

/** 首夜引导和新敌侧栏。计时按真实显示秒数计算，三倍速不会缩短阅读时间。 */
final class FirstWatch {
    private static final double SHOW_SECONDS=7.5;
    private final ForestPanel app;
    private final ArrayDeque<EnemyType> pending=new ArrayDeque<>();
    private double left;
    private int processed;
    private boolean scouted;

    FirstWatch(ForestPanel app) { this.app=app; }

    void reset() {
        dismissAll();
        processed=0;
        scouted=false;
    }

    void dismissAll() {
        pending.clear();
        left=0;
    }

    void scouted() { scouted=true; }

    void record(Phase old) {
        if(app.playback!=null) return;
        var types=app.game.encountered();
        if(processed!=types.size()) {
            processed=types.size();
            boolean modified=false;
            for(EnemyType type:types) {
                if(!app.book.discover(type)) continue;
                modified=true;
                if(app.book.tips()) {
                    if(pending.isEmpty()) left=SHOW_SECONDS;
                    pending.addLast(type);
                }
            }
            if(modified) app.writeBook();
        }
        if(!app.game.stage().trial() && old==Phase.ACTIVE && app.game.wave()==1 && app.game.phase()!=Phase.ACTIVE && !app.book.tutorialDone())
            app.book.tutorialDone(true);
    }

    void advance(double dt) {
        if(pending.isEmpty() || app.game.phase()!=Phase.ACTIVE) return;
        if(!app.controls.over(1048,661,282,110)) left-=dt;
        if(left<=0) dismiss();
    }

    private void dismiss() {
        pending.pollFirst();
        left=SHOW_SECONDS;
    }

    /** 同波多种新敌按出场先后排队。只占用下方进度区，保留剩余计数和所有作战按钮。 */
    boolean hasCard() {
        return !pending.isEmpty() && app.book.tips() && app.game.phase()==Phase.ACTIVE;
    }

    boolean card(Graphics2D g) {
        if(!hasCard()) return false;
        EnemyType type=pending.peekFirst();
        Controls ui=app.controls;
        Color accent=FieldGuide.tint(type);
        label(g,"本波剩余  "+app.game.remaining()+" / "+app.game.waveSize(),1054,649,15,MUTE);
        right(g,pending.size()>1?"另有 "+(pending.size()-1)+" 种":"点击查阅",1322,649,14,accent);
        box(g,1049,665,278,104,14,grad(665,104,PANEL,SKY),accent);
        glow(g,1084,698,37,alpha(accent,80));
        Art.enemy(g,type,1084,698,53,app.time,true);
        label(g,"初遇   "+type.title(),1120,687,18,accent);
        left(g,type==EnemyType.REGENT?"首领  ·  飞行":type.flying()?"飞行  ·  越过拦截":type==EnemyType.BOSS?"首领  ·  可召唤":"地面  ·  可拦截",1120,713,14,MUTE);
        mid(g,FieldGuide.counter(app,type),1188,739,15,LIGHT);
        box(g,1063,758,(int)(250*left/SHOW_SECONDS),3,1,accent,null);
        ui.add(1049,665,278,104,() -> {
            Enemy seen=app.game.enemies().stream().filter(e->e.type()==type).findFirst().orElse(null);
            app.inspect(type,seen);
            dismiss();
        });
        mid(g,"×",1306,686,22,ui.over(1287,666,39,40)?GOLD:MUTE);
        ui.add(1287,666,39,40,this::dismiss);
        return true;
    }

    boolean teaching() {
        return !app.game.stage().trial() && app.playback==null && !app.book.tutorialDone() && app.game.wave()==0;
    }

    private void outline(Graphics2D g,int x,int y,int w,int h) {
        box(g,x-2,y-2,w+4,h+4,16,null,alpha(GOLD,(int)(175+74*Math.sin(app.time*5))));
    }

    /** 教学只观察现有操作。两种下塔顺序、侦察推荐、快捷键、撤销都会推导出正确下一步。 */
    void ready(Graphics2D g,Map<EnemyType,Integer> forecast) {
        Controls ui=app.controls;
        if (app.game.stage().trial()) {
            app.trials.ready(g);
            return;
        }
        boolean teach=teaching();
        boolean garden=app.game.stage().id()==5;
        label(g,teach?"初次守夜":"战前情报",1054,527,18,LIGHT);
        ui.button(g,1197,510,126,32,"撤销  Z",false,app.canUndo()?app::undo:null);
        box(g,1053,552,270,77,12,alpha(SKY,145),teach?GOLD:EDGE);
        if (!teach) {
            var fresh=forecast.keySet().stream().filter(t -> !app.book.known(t)).toList();
            int count=app.game.stage().routes().size();
            String lane="单双三四".charAt(count-1)+"路进攻";
            String tip="Tab 查看路线与布阵建议";
            if(forecast.containsKey(EnemyType.REGENT))
                tip=app.game.spirit()!=null && app.game.spirit().type()==SpiritType.FROST
                        ?"可用霜寂或霜之息打断蛾皇":"蛾皇蓄力时按 E 打断";
            else if(count>=3 && app.game.wave()==0) tip=count==3?"开闸将地面敌人冲回弯道":"在铁桥上拦敌，再启动喷口";
            else if(app.game.stage().id()==5 && app.game.wave()==0) tip="先建毒孢菇，再配棱光花";
            else if(!fresh.isEmpty()) {
                tip="新敌  "+fresh.get(0).title();
                if(fresh.size()==2) tip+="、"+fresh.get(1).title();
                if(fresh.size()>2) tip+="等 "+fresh.size()+" 种";
            } else if(forecast.containsKey(EnemyType.BOSS)) tip="兽王将至，预留清场技能";
            else if(forecast.keySet().stream().anyMatch(EnemyType::flying)) tip="有飞行敌人，注意补防空";
            label(g,lane,1068,575,17,MUTE);
            right(g,"Tab  侦察",1307,575,15,ICE);
            left(g,tip,1068,606,16,fresh.isEmpty()?LIGHT:GOLD);
            ui.add(1053,552,270,77,app::scout);
            return;
        }
        String title;
        String instruction;
        if (app.spirits.directing) {
            title="调遣守护灵";
            instruction="点击地图驻守，开战后按 G 施法。";
        } else if (app.rallying) {
            title="移动集结点";
            instruction="点击亮起的道路，右键可取消。";
        } else if (app.blueprint!=null) {
            title="选个塔位";
            instruction="点击弯道旁的加号完成建造。";
        } else if(app.selected>=0 && app.game.tower(app.selected)==null) {
            title="选择防御塔";
            instruction="点击右侧能买得起的塔。";
            outline(g,1053,139,270,48);
        } else if(!app.game.towers().isEmpty()) {
            title="准备迎敌";
            instruction="点开始或按空格，试试 E 冻结。";
            if (garden && app.game.towers().size()==1) instruction="让毒孢菇与棱光花射程重叠。";
            outline(g,1053,701,270,58);
        } else if(!scouted) {
            title="侦察第一波";
            instruction=switch(app.game.stage().id()) {
                case 5 -> "按 6 选毒孢菇，按 7 选棱光花。";
                case 6 -> "在水闸旁布塔，开闸击退地面敌人。";
                case 7 -> "四路汇合时，按 J 启动铁桥喷口。";
                default -> "点下方侦察，或直接按 1 选射手。";
            };
            outline(g,1053,641,270,49);
        } else {
            title="建造第一座塔";
            instruction=garden?"按 6 选毒孢菇，再点左侧弯道。":"按 1 选射手，再点击地图加号。";
            outline(g,1053,garden?394:139,270,48);
        }
        label(g,title,1066,574,17,GOLD);
        right(g,"跳过",1311,574,14,ui.over(1256,552,66,40)?GOLD:MUTE);
        left(g,instruction,1066,606,15,LIGHT);
        ui.add(1256,552,66,40,() -> {
            app.book.tutorialDone(true);
            app.writeBook();
            app.notice("可在设置中重新开启新手引导");
        });
    }
}
