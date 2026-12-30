package firefly.engine;

import firefly.data.*;
import firefly.play.Scout;
import firefly.play.TrialGoal;

/** 固定试炼与常规关卡共用地图，互不改变出怪、初始遗物、权限及机关冷却。 */
public final class TrialTest {
    private TrialTest() {}

    private static void check(boolean condition,String message) {
        if(!condition) throw new AssertionError(message);
    }

    private static Game start(Trial trial) {
        return new Game(trial.stage(),Difficulty.NORMAL,trial.seed());
    }

    private static void missions() {
        int waves=0;
        for(Trial trial:Trial.values()) {
            Stage stage=trial.stage();
            Stage base=Atlas.stage(trial.map());
            Game game=start(trial);
            check(!base.trial() && stage.trial() && stage.waves()==5 &&
                    base.slots().equals(stage.slots()) && stage.routes().equals(base.routes()),"地图布局");
            check(game.relics().size()==(trial.relic()==null?0:1)
                    && (trial.relic()==null || game.relics().contains(trial.relic())),"初始遗物");
            Scout scout=new Scout(game);
            check(scout.proposal().isPresent() && trial.roster().contains(scout.proposal().get().type()),
                    "侦察不能推荐禁用塔");
            for(TowerType type:TowerType.values()) {
                boolean allowed=trial.roster().contains(type);
                Game attempt=start(trial);
                check(attempt.build(0,type)==allowed,"试炼出战阵容");
                if(!allowed) check(attempt.coins()==stage.coins(),"拒绝建造不扣款");
                for(Branch path:Branch.values()) {
                    if(path.type()==type) check(game.loadout().allows(path)==allowed,"试炼临时进阶");
                }
            }
            for(int wave=1;wave<=5;wave++) {
                var plan=Waves.plan(stage,wave,Difficulty.NORMAL);
                check(!plan.isEmpty() && !plan.equals(Waves.plan(base,wave,Difficulty.NORMAL)),"独立编队");
                int previous=-1;
                for(Spawn spawn:plan) {
                    check(spawn.tick()>=previous && spawn.route()<stage.routes().size(),"出怪时间或入口");
                    previous=spawn.tick();
                    if(trial==Trial.SKY) check(spawn.type().flying(),"全程空袭");
                }
                if(wave==1) {
                    check(game.startWave() && game.waveSize()==plan.size() &&
                            scout.lanes().stream().mapToInt(Scout.Lane::count).sum()==game.waveSize(),
                            "战前侦察与实战编队相同");
                }
                if(wave==5 && trial==Trial.ECLIPSE) {
                    check(plan.stream().filter(s->s.type()==EnemyType.REGENT).count()==2,"双蛾皇");
                }
                if(wave==5 && trial==Trial.BEACONS) {
                    check(plan.stream().filter(s->s.type().boss()).map(Spawn::route).distinct().count()==4,
                            "末波四路首领");
                }
                waves++;
            }
        }
        check(waves==35,"试炼总波数");
    }

    private static void specialRules() {
        Game vault=start(Trial.VAULT);
        check(vault.startWave(),"金库开波");
        vault.step();
        int coins=vault.coins();
        vault.onKill(vault.enemies().get(0));
        check(vault.coins()==coins && vault.score()>0,"击退保留分数，不发金币");
        check(!new TrialGoal(4,369).recommendBuild(70) && new TrialGoal(4,370).recommendBuild(70)
                && !new TrialGoal(1,4).recommendBuild(70) && new TrialGoal(1,3).recommendBuild(70),
                "金库和蜜雨的侦察建议尊重三星目标");

        for(boolean trial:new boolean[]{false,true}) {
            Game game=trial?start(Trial.FLOOD):new Game(Atlas.stage(6),Difficulty.NORMAL,2025);
            check(game.startWave(),"水道开波");
            int activated=0;
            while(game.phase()==Phase.ACTIVE && activated!=7) {
                game.step();
                for(int i=0;i<3;i++) {
                    if((activated&(1<<i))==0 && game.canActivate(i)) {
                        check(game.activate(i),"机关可用");
                        activated|=1<<i;
                        int cooldown=game.stage().mechanisms().get(i).kind().cooldown();
                        check(game.mechanismCooldown(i)==(trial?cooldown/2:cooldown),"水道机关实际冷却");
                    }
                }
            }
            check(activated==7,"水道全部机关已验证");
        }
    }

    public static void main(String[] args) {
        missions();
        specialRules();
        System.out.println("TrialTest passed: 35 waves, branches, previews, vault, siege, mechanism cooldowns");
    }
}
