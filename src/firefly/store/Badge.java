package firefly.store;

import firefly.data.Difficulty;
import firefly.engine.Phase;
import firefly.play.Order;
import firefly.play.Recording;
import java.util.function.Predicate;

/** 每项勋章只依赖已完成的一局，读档和观看回放不会重复颁发。 */
public enum Badge {
    FIRST("初燃", "首次守住小屋", r -> r.phase() == Phase.WON),
    HANDS("星术师", "单局施法至少 5 次", r -> r.uses(Order.Op.NOVA) + r.uses(Order.Op.FREEZE) >= 5),
    TEAM("林中伙伴", "一局建过四种塔", Badge::builtEveryType),
    BRIGHT("长明灯", "任意关卡获得三星", r -> r.stars() == 3),
    STILL("静默守卫", "不使用技能通关", r -> r.phase() == Phase.WON &&
            r.uses(Order.Op.FREEZE) + r.uses(Order.Op.NOVA) == 0),
    NIGHT("破晓", "困难模式通关一次", r -> r.phase() == Phase.WON && r.difficulty() == Difficulty.HARD);

    private final String title;
    private final String hint;
    private final Predicate<Recording> condition;

    Badge(String title, String hint, Predicate<Recording> condition) {
        this.title = title;
        this.hint = hint;
        this.condition = condition;
    }

    public String title() {
        return title;
    }

    public String hint() {
        return hint;
    }

    public boolean earned(Recording recording) {
        return recording.finished() && condition.test(recording);
    }

    private static boolean builtEveryType(Recording r) {
        return r.orders().stream().filter(o -> o.op() == Order.Op.BUILD)
                .map(Order::q).distinct().count() == firefly.data.TowerType.values().length;
    }
}
