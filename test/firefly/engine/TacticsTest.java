package firefly.engine;

import firefly.data.*;
import java.util.List;
import static firefly.data.Branch.*;
import static firefly.data.EnemyType.*;
import static firefly.data.TowerType.*;

/**
 * 第二版战术规则测试。使用一条横向直路，直接调整敌人编队，避免依赖具体关卡的
 * 平衡数据。UI 选择和录像层验证之外，还需验证绕开 UI 时引擎自身会拒绝非法指令。
 */
public final class TacticsTest {
    private static final Route ROAD = new Route(List.of(new Point(0,200),new Point(950,200)));
    private static final Point SLOT = new Point(100,100);
    private static int checks;

    private TacticsTest() {}

    public static void main(String[] args) {
        checks = 0;
        restrictions();
        resistance();
        rangedBranches();
        elementalBranches();
        enemySupport();
        summons();
        deployment();
        rallyAndCommand();
        unitInteractions();
        System.out.println("TacticsTest passed: " + checks + " checks");
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        checks++;
    }

    private static void equal(double actual, double expected, String message) {
        require(Math.abs(actual-expected)<1e-7,message + "实际为 " + actual + "，预期 " + expected);
    }

    private static Game field(int mask) {
        Stage stage = new Stage(1,"测试小径","",List.of(ROAD),List.of(SLOT),1,2500,12);
        return new Game(stage,Difficulty.NORMAL,9,new Loadout(1,mask));
    }

    private static Game specialize(Branch branch) {
        Game game = field(15);
        require(game.build(0,branch.type()) && game.upgrade(0) && game.specialize(0,branch),
                branch.title() + " 应可进阶");
        return game;
    }

    private static Enemy place(Combat combat, EnemyType type, int ticks) {
        combat.spawn(new Spawn(0,0,type,10));
        Enemy enemy = combat.enemies().get(combat.enemies().size()-1);
        for (int i=0; i<ticks; i++) enemy.march();
        return enemy;
    }

    private static void advance(Combat combat, int ticks) {
        for (int i=0; i<ticks; i++) combat.advance();
    }

    private static void restrictions() {
        Game game = field(0);
        require(game.build(0,FROST) && !game.specialize(0,GLACIER),"一级不能直接进阶");
        require(game.upgrade(0),"一级正常升级");
        int money = game.coins();
        require(!game.upgrade(0),"二级不能跳过分支选择");
        require(!game.specialize(0,null) && !game.specialize(0,RANGER),"塔种不匹配");
        require(!game.specialize(0,TIDE),"未完成成就禁止使用潮汐花");
        require(game.coins()==money && game.tower(0).branch()==null,"失败不扣币、不记录分支");
        require(game.specialize(0,GLACIER) && !game.specialize(0,TIDE),"路线互斥");
        require(game.coins()==money-FROST.upgrade(2),"进阶只扣最后一级价差");
        require(game.tower(0).refund()==(2500-game.coins())*7/10,"进阶花费计入售价");
        require(!new Game(Atlas.stage(2),Difficulty.NORMAL,5).build(0,FROST),"地图禁用冰晶花");
        require(!new Game(Atlas.stage(3),Difficulty.NORMAL,5).build(0,MORTAR),"地图禁用南瓜炮");
        require(!new Game(Atlas.stage(4),Difficulty.NORMAL,5).build(0,SPARK),"地图禁用雷光菇");
    }

    private static void resistance() {
        Combat combat = new Combat(field(0),9);
        Enemy moth = place(combat,MOTH,0);
        require(!moth.takeTowerHit(BUD,RANGER,50),"穿甲无法穿过一次性护盾");
        moth.takeTowerHit(SPARK,null,100);
        equal(moth.maxHp()-moth.hp(),55,"魔抗抵挡45%魔法伤害");
        moth.takeTowerHit(MORTAR,null,100);
        equal(moth.maxHp()-moth.hp(),155,"物理伤害不受魔抗影响");
        Enemy hex = place(combat,HEX,0);
        hex.takeTowerHit(BUD,null,100);
        equal(hex.maxHp()-hex.hp(),65,"咒藤巫抵挡35%物理伤害");
        hex.takeTowerHit(BUD,RANGER,100);
        equal(hex.maxHp()-hex.hp(),165,"游侠可穿透物理抗性");
        hex.takeHit(100,true);
        equal(hex.maxHp()-hex.hp(),265,"流星雨无视抗性");
    }

    private static void rangedBranches() {
        Combat pierce = new Combat(specialize(RANGER),9);
        Enemy shell = place(pierce,SHELL,0);
        advance(pierce,8);
        equal(shell.maxHp()-shell.hp(),BUD.damage(3),"游侠无视护甲");
        Combat thorn = new Combat(specialize(THORN),9);
        for (int i=0;i<4;i++) place(thorn,SLIME,0);
        thorn.advance();
        require(thorn.shots().size()==3,"荆棘弩手同时瞄准三个不同目标");
        advance(thorn,7);
        for (int i=0;i<4;i++) {
            Enemy target = thorn.enemies().get(i);
            double scale = i==0 ? 1 : i<3 ? .5 : 0;
            equal(target.maxHp()-target.hp(),BUD.damage(3)*scale,"分裂箭矢单独结算");
        }
        Game game = field(15);
        require(game.build(0,BUD) && game.upgrade(0),"备好二级射手");
        Combat old = new Combat(game,9);
        Enemy previous = place(old,SHELL,0);
        old.advance();
        game.specialize(0,RANGER);
        advance(old,7);
        equal(previous.maxHp()-previous.hp(),BUD.damage(2)-SHELL.armor(),"飞行中的二级弹丸不会获得穿甲");
    }

    private static void elementalBranches() {
        Combat glacier = new Combat(specialize(GLACIER),9);
        Enemy cold = place(glacier,SLIME,0);
        advance(glacier,60);
        require(cold.slowed() && !cold.frozen(),"雪莲前三发减速");
        advance(glacier,8);
        require(cold.frozen(),"雪莲第四发冻结");

        Combat tide = new Combat(specialize(TIDE),9);
        place(tide,SLIME,0);
        Enemy neighbour = place(tide,SLIME,0);
        advance(tide,9);
        equal(neighbour.maxHp()-neighbour.hp(),FROST.damage(3)*.5,"潮汐花次目标半伤");
        require(neighbour.slowed(),"次目标附带减速");

        Game game = specialize(VOLCANO);
        Combat fire = new Combat(game,9);
        Enemy burned = place(fire,SLIME,0);
        advance(fire,12);
        require(burned.burning(),"熔岩火炮附加灼烧");
        game.sell(0);
        advance(fire,90);
        require(!burned.burning(),"灼烧三秒后消退");
        equal(burned.maxHp()-burned.hp(),MORTAR.damage(3)+42,"拆塔后六次灼烧照常结算");

        Combat barrage = new Combat(specialize(CLUSTER),9);
        place(barrage,SLIME,55);
        Enemy outer = place(barrage,SLIME,0);
        advance(barrage,11);
        equal(outer.maxHp()-outer.hp(),MORTAR.damage(3)*.6,"蜂巢炮外圈六成伤害");

        Combat storm = new Combat(specialize(STORM),9);
        for(int i=0; i<5; i++) place(storm,SLIME,0);
        storm.advance();
        for (Enemy enemy : storm.enemies()) {
            equal(enemy.maxHp()-enemy.hp(),SPARK.damage(3),"风暴之心全额连锁");
        }

        Combat eclipse = new Combat(specialize(ECLIPSE),9);
        Enemy hex = place(eclipse,HEX,0);
        eclipse.advance();
        require(hex.silenced() && !hex.canCast(),"蚀月法师立即沉默");
        advance(eclipse,1);
        require(!hex.canCast(),"沉默期间中断施法");
    }

    private static void enemySupport() {
        Game game = field(0);
        game.build(0,BUD);
        Combat encounter = new Combat(game,1);
        Enemy a = place(encounter,DRUM,0);
        Enemy b = place(encounter,DRUM,0);
        Enemy hex = place(encounter,HEX,0);
        Enemy slime = place(encounter,SLIME,0);
        encounter.advance();
        require(slime.inspired(),"战鼓使友军进入鼓舞状态");
        equal(slime.x(),SLIME.speed()*1.25/30,"两个战鼓不重复叠乘");
        require(game.tower(0).cursed(),"进入咒藤巫光环");
        require(game.tower(0).cooldown()==24,"攻击间隔由16延长至24");
        a.freeze();
        b.silence();
        hex.silence();
        encounter.advance();
        require(!slime.inspired() && !game.tower(0).cursed(),"冻结与沉默中断光环");
        require(game.tower(0).cooldown()==23,"解咒不会取消正在进行的冷却");
    }

    private static void summons() {
        Game game = field(0);
        Combat combat = new Combat(game,1);
        Enemy boss = place(combat,BOSS,120);
        boss.takeHit(boss.hp()*.31,true);
        boss.silence();
        advance(combat,24);
        require(combat.enemies().size()==1,"首领沉默期间无法召唤");
        combat.advance();
        require(combat.enemies().size()==3 && game.summoned()==2,"恢复后在首个门槛召唤两只");
        Enemy child = combat.enemies().get(1);
        require(child.type()==WISP && child.x()<boss.x(),"影灵从同一路线的首领身后生成");
        equal(child.maxHp(),WISP.hp()*10,"召唤物继承生命倍率");
        boss.takeHit(boss.maxHp()*.36,true);
        advance(combat,5);
        require(game.summoned()==4 && combat.enemies().size()==5,"第二个门槛只触发一次");
        require(game.waveSize()==4 && game.spawned()==4,"召唤计数与时间表游标分离");
        int initial = game.coins();
        child.takeHit(child.hp(),true);
        combat.advance();
        require(game.kills()==1 && game.coins()==initial && game.score()==0,"影灵计入击杀但无金币分数");

        Combat burst = new Combat(field(0),1);
        Enemy weakened = place(burst,BOSS,20);
        weakened.takeHit(weakened.hp()*.8,true);
        burst.advance();
        require(burst.enemies().size()==5,"一次越过两条血线仍会召唤两批影灵");
        for (int i=1; i<5; i++) {
            require(burst.enemies().get(i-1).x()>burst.enemies().get(i).x(),
                    "入口附近同帧召唤时队形错开");
        }

        Combat sealed = new Combat(field(0),1);
        Enemy target = place(sealed,BOSS,100);
        target.silence();
        target.takeHit(target.hp()*.9,true);
        sealed.advance();
        target.takeHit(target.hp(),true);
        advance(sealed,25);
        require(sealed.enemies().isEmpty(),"沉默期击杀首领可以阻止其补召影灵");
    }

    private static void deployment() {
        for (int id=1;id<=Atlas.size();id++) {
            Stage stage = Atlas.stage(id);
            boolean ok = true;
            for (int slot=0; slot<stage.slots().size();slot++) {
                Game game = new Game(stage,Difficulty.NORMAL,19);
                Point post = game.defaultRally(slot);
                ok &= post!=null && game.build(slot,CAMP) && game.tower(slot).rally().equals(post);
            }
            require(ok,"每个塔座都可部署兵营，阵地与侦察一致");
        }
        Game game = field(0);
        require(game.build(0,CAMP) && game.guards().size()==2,"一级兵营有两人");
        require(game.defaultRally(0)==null,"不能在已占用的塔座预建");
        require(!game.rally(0,-1,0) && !game.rally(0,999,200),"无效落点与超范围落点");
        Point expected = game.rallyPoint(0,195,221);
        require(expected!=null && expected.y()==200 && game.rally(0,195,221),"点击路旁自动吸附");
        require(game.tower(0).rally().equals(expected),"预览与下令后位置一致");
        require(!game.rally(0,195,221),"重复调兵不产生无效命令");
        require(!game.command(0),"备战时不可冲锋");
        require(game.upgrade(0) && game.specialize(0,SHIELD),"兵营进阶橡盾卫队");
        require(game.guards().size()==3,"卫队扩编至三人");
        for (Guard guard:game.guards()) {
            equal(guard.maxHp(),CAMP.power(3)*1.5,"盾卫生命增加五成");
        }
    }

    private static void rallyAndCommand() {
        Game game = field(0);
        require(game.build(0,CAMP) && game.startWave(),"兵营开战");
        for (int i=0;i<120 && game.enemies().stream().noneMatch(Enemy::blocked);i++) game.step();
        Enemy first = game.enemies().get(0);
        require(first.blocked(),"地面敌人被阻拦");
        double x = first.x();
        game.step();
        equal(first.x(),x,"卡位时敌人不前进");
        Guard guard = game.guards().stream().filter(Guard::fighting).findFirst().orElseThrow();
        require(guard.hp()<guard.maxHp(),"实际受到敌人反击");
        require(game.command(0) && !game.command(0),"冲锋不能连续发动");
        equal(guard.hp(),guard.maxHp(),"冲锋恢复生命且不超过上限");
        require(game.tower(0).commandTime()==120 && game.tower(0).commandCooldown()==480,
                "记录持续与冷却帧数");
        require(game.rally(0,220,200),"交战期间移动阵地");
        require(!first.blocked(),"改变集结点立刻释放阻拦");
        game.step();
        require(first.x()>x && game.tower(0).commandTime()==119,"调兵有行军时间且不会刷新技能");
        require(game.sell(0) && game.guards().isEmpty() && !game.command(0),"售出后撤出全部士兵");
    }

    private static void unitInteractions() {
        Game camp = field(0);
        camp.build(0,CAMP);
        Combat flight = new Combat(camp,1);
        Enemy bat = place(flight,BAT,26);
        flight.advance();
        require(!bat.blocked() && bat.hp()==bat.maxHp(),"普通兵营不能攻击飞行目标");
        Combat hunting = new Combat(specialize(HUNTER),1);
        Enemy flying = place(hunting,BAT,26);
        hunting.advance();
        require(!flying.blocked() && flying.hp()<flying.maxHp(),"猎手射击飞行目标且不拦截");
        Combat charge = new Combat(camp,1);
        Enemy boss = place(charge,BOSS,62);
        charge.advance();
        require(!boss.blocked() && boss.hp()<boss.maxHp(),"首领受到近战伤害但仍前行");
        Combat attrition = new Combat(camp,1);
        Enemy shell = place(attrition,SHELL,57);
        for (int i=0; i<110 && camp.guards().get(0).alive(); i++) attrition.advance();
        Guard dead = camp.guards().get(0);
        require(!dead.alive() && dead.respawn()==Guard.RESPAWN_TICKS,"士兵倒下后进入复活倒计时");
        shell.takeHit(shell.hp(),true);
        advance(attrition,Guard.RESPAWN_TICKS-1);
        require(!dead.alive(),"复活时间未到");
        attrition.advance();
        require(dead.alive() && dead.hp()==dead.maxHp(),"五秒后在营地满血复活");
    }
}
