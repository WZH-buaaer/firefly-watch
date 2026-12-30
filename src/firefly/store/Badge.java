package firefly.store;

import firefly.data.Difficulty;
import firefly.data.Branch;
import firefly.data.Loadout;
import firefly.engine.Phase;
import firefly.play.Order;
import firefly.play.Recording;
import java.util.function.Predicate;

/** 每项勋章只依赖已完成的一局，读档和观看回放不会重复颁发。 */
public enum Badge {
    FIRST("初燃", Branch.TIDE, r -> r.phase() == Phase.WON),
    HANDS("星术师", Branch.CLUSTER, r -> r.uses(Order.Op.NOVA) + r.uses(Order.Op.FREEZE) >= 5),
    TEAM("林中伙伴", Branch.ECLIPSE, Badge::builtFourTypes),
    BRIGHT("长明灯", Branch.HUNTER, r -> r.stars() == 3),
    STILL("静默守卫", "不使用 Q / E 通关", r -> r.phase() == Phase.WON &&
            r.uses(Order.Op.FREEZE) + r.uses(Order.Op.NOVA) == 0),
    NIGHT("破晓", "困难模式通关一次", r -> r.phase() == Phase.WON && r.difficulty() == Difficulty.HARD);

    private final String title;
    private final String hint;
    private final Branch prize;
    private final Predicate<Recording> condition;

    Badge(String title, String hint, Predicate<Recording> condition) {
        this(title, hint, null, condition);
    }

    Badge(String title, Branch prize, Predicate<Recording> condition) {
        this(title, Loadout.requirement(prize), prize, condition);
    }

    Badge(String title, String hint, Branch prize, Predicate<Recording> condition) {
        this.title = title;
        this.hint = hint;
        this.prize = prize;
        this.condition = condition;
    }

    public String unlock() {
        return prize == null ? "" : "解锁" + prize.title();
    }

    int unlockBit() {
        return prize == null ? 0 : Loadout.unlockBit(prize);
    }

    public String title() {
        return title;
    }

    public String hint() {
        return hint;
    }

    public boolean earned(Recording recording) {
        return !recording.trial() && recording.finished() && condition.test(recording);
    }

    // 扩充关卡可带的塔后仍按四种计数，重复建造同类塔不增加进度。
    private static boolean builtFourTypes(Recording r) {
        return r.orders().stream().filter(o -> o.op() == Order.Op.BUILD)
                .map(Order::q).distinct().count() >= 4;
    }
}
