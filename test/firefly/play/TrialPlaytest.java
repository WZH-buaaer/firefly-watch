package firefly.play;

import firefly.data.*;
import firefly.engine.*;
import java.util.List;

import static firefly.data.Branch.*;
import static firefly.data.Relic.*;
import static firefly.data.SpiritType.*;
import static firefly.play.Order.Op.*;

/** 每场试炼给出一套能同时完成三颗星的合法操作，不跳波、不补钱、不修改战局。 */
public final class TrialPlaytest {
    private TrialPlaytest() {}

    private record Plan(SpiritType spirit, int x, int y, int[] slots, List<Branch> upgrades) {}

    private static Plan plan(Trial trial) {
        return switch (trial) {
            case HONEY -> new Plan(EMBER, 486, 390, new int[]{7, 1, 4, 10},
                    List.of(CLUSTER, THORN, SHIELD, RANGER));
            case SKY -> new Plan(EMBER, 359, 340, new int[]{4, 5, 7, 8, 11, 12},
                    List.of(STORM, THORN, THORN, THORN, RANGER, RANGER));
            case HOOF -> new Plan(GROVE, 323, 345, new int[]{2, 1, 8, 4, 5, 9},
                    List.of(MIASMA, TIDE, HUNTER, BLIGHT, MIASMA, GLACIER));
            case VAULT -> new Plan(EMBER, 715, 345, new int[]{9, 4, 8, 5},
                    List.of(THORN, VOLCANO, TIDE, RANGER));
            case ECLIPSE -> new Plan(SpiritType.FROST, 212, 345, new int[]{0, 1, 8, 7, 6, 4},
                    List.of(THORN, THORN, MIASMA, GLACIER, THORN, SUNLANCE));
            case FLOOD -> new Plan(EMBER, 445, 483, new int[]{1, 4, 0, 2, 3, 5},
                    List.of(THORN, THORN, VOLCANO, THORN, RANGER, TIDE));
            case BEACONS -> new Plan(GROVE, 620, 550, new int[]{1, 2, 0, 3, 5, 4, 6},
                    List.of(THORN, THORN, CLUSTER, TIDE, RANGER, THORN, RANGER));
        };
    }

    // 索引指向上方的塔座表。首次建造，再次出现则升级或进阶，余额不足时下波继续。
    private static final int[] PRIORITY = {
            0,1,1,0,1,2,0,2,3,2,4,4,4,3,3,5,6,5,6,5,6
    };

    private static boolean buy(Session run, Plan plan, int index) {
        int slot = plan.slots[index];
        Branch path = plan.upgrades.get(index);
        Tower tower = run.game().tower(slot);
        int cost = tower == null ? path.type().cost() : path.type().upgrade(tower.level());
        if (run.game().stage().id() == Trial.VAULT.map() && run.game().coins() - cost < 300) return false;
        if (tower == null) return run.submit(BUILD, slot, path.type().ordinal());
        if (tower.level() == 1) return run.submit(UPGRADE, slot, 0);
        return run.submit(SPECIALIZE, slot, path.ordinal());
    }

    private static void train(Session run) {
        for (Tower tower : run.game().towers()) {
            if (tower.branch() == null) continue;
            for (int side = 0; side < 2; side++) {
                while (run.submit(TRAIN, tower.slot(), side)) {
                    // 依次点到满级或用尽预算。
                }
            }
        }
    }

    /** 每半秒观察一次战局。双月蚀日仅靠伙伴和塔，避免使用 Q / E。 */
    private static void command(Session run, Trial trial) {
        Game game = run.game();
        if (game.canInvokeSpirit()) run.submit(INVOKE, 0, 0);
        for (int i = 0; i < game.stage().mechanisms().size(); i++) {
            if (game.canActivate(i)) run.submit(ACTIVATE, i, 0);
        }
        for (Tower camp : game.towers()) {
            if (camp.type() == TowerType.CAMP && camp.commandCooldown() == 0 && !game.enemies().isEmpty()) {
                run.submit(COMMAND, camp.slot(), 0);
            }
        }
        if (trial == Trial.ECLIPSE) return;
        if (game.enemies().size() >= 7 || game.enemies().stream().anyMatch(Enemy::charging)) {
            run.submit(FREEZE, 0, 0);
        }
        if (game.enemies().size() >= 6 && game.cooldown(Skill.NOVA) == 0) {
            Enemy middle = game.enemies().get(2);
            if (middle.x() >= 0) run.submit(NOVA, (int) middle.x(), (int) middle.y());
        }
    }

    public static Recording run(int map) {
        Trial trial = Trial.of(map);
        Plan plan = plan(trial);
        Session run = new Session(trial.stage(), Difficulty.NORMAL, trial.seed());
        Game game = run.game();
        run.submit(SPIRIT, plan.spirit.ordinal(), 0);
        run.submit(MOVE_SPIRIT, plan.x, plan.y);
        int index = 0;
        while (game.phase() == Phase.READY) {
            while (index < PRIORITY.length) {
                int site = PRIORITY[index];
                if (site < plan.slots.length && !buy(run, plan, site)) break;
                index++;
            }
            if (trial != Trial.VAULT && (trial == Trial.BEACONS && game.wave() >= 3 || index == PRIORITY.length)) {
                train(run);
            }
            if (!run.submit(START, 0, 0)) throw new AssertionError("无法开始试炼");
            while (game.phase() == Phase.ACTIVE) {
                game.step();
                game.drainEffects();
                if (game.tick() % 15 == 0 && game.phase() == Phase.ACTIVE) command(run, trial);
                if (game.tick() >= Recording.MAX_TICKS) throw new AssertionError("试炼超时");
            }
            if (game.phase() == Phase.CHOICE) {
                if (game.offers().contains(HEART) || (trial == Trial.VAULT && game.offers().contains(COIN))) {
                    throw new AssertionError("出现禁用遗物");
                }
                for (Relic pick : List.of(GEAR, SUN, LENS, WINTER, LUCK, COIN, HOURGLASS)) {
                    if (run.submit(CHOOSE, pick.ordinal(), 0)) break;
                }
            }
        }
        return run.snapshot();
    }

    public static void main(String[] args) {
        for (Trial trial : Trial.values()) {
            Recording result = run(trial.map());
            System.out.printf("trial=%d wave=%d lives=%d stars=%d gold=%d kills=%d ticks=%d goal=%s%n",
                    result.map(), result.wave(), result.lives(), result.stars(), result.coins(),
                    result.kills(), result.tick(), TrialGoal.met(result));
            if (result.stars() != 3 || TrialGoal.stamps(result) != 7 || !result.agreesWith(new Playback(result).fastForward())) {
                throw new AssertionError(trial.title() + " 未能三星通关并回放");
            }
        }
    }
}
