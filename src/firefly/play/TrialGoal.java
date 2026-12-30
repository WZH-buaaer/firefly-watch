package firefly.play;

import firefly.data.Trial;
import firefly.engine.Game;
import firefly.engine.Phase;

import java.util.List;

import static firefly.play.Order.Op.*;

/**
 * 星灯试炼的第三颗星。战局和回放只累计成功执行的指令，雾中金库则取当前实际余额。
 * 结算从整局录像重新计算，同一判定也用于读档后恢复进度。
 */
public record TrialGoal(int map, int value) {
    public static final int VICTORY = 1;
    public static final int FLAWLESS = 2;
    public static final int SPECIAL = 4;

    private record Rule(String text, int limit, boolean maximum, String unit, List<Order.Op> orders) {}

    // 下标对应地图编号减一。建造计次数，出售不返还名额。专长每次加点均计入。
    private static final List<Rule> RULES = List.of(
            new Rule("累计建塔不超过 4 座", 4, true, "座", List.of(BUILD)),
            new Rule("施放守护灵技能 2 次", 2, false, "次", List.of(INVOKE)),
            new Rule("指挥兵营冲锋 3 次", 3, false, "次", List.of(COMMAND)),
            new Rule("结算保留 300 金币", 300, false, "金", List.of()),
            new Rule("不使用 Q 或 E", 0, true, "次", List.of(NOVA, FREEZE)),
            new Rule("启动地图机关 5 次", 5, false, "次", List.of(ACTIVATE)),
            new Rule("专长累计加点 4 次", 4, false, "次", List.of(TRAIN)));

    public static int threshold(int lantern) {
        if (lantern < 0 || lantern > 3) throw new IllegalArgumentException("未知的灯屋外观");
        return lantern * 7;
    }

    private static Rule rule(int map) {
        if (map < 1 || map > RULES.size()) throw new IllegalArgumentException("未知的试炼地图");
        return RULES.get(map - 1);
    }

    public static String objective(int map) {
        return rule(map).text();
    }

    /** 每次成功提交、撤销或回放指令时更新一次，避免在画面刷新时复制并遍历全部操作。 */
    static boolean tracks(Game game, Order order) {
        return game.stage().trial() && rule(game.stage().id()).orders().contains(order.op());
    }

    static int count(Recording record) {
        if (!record.trial()) return 0;
        var actions = rule(record.map()).orders();
        int count = 0;
        for (Order order : record.orders()) {
            if (actions.contains(order.op())) count++;
        }
        return count;
    }

    static TrialGoal live(Game game, int count) {
        if (!game.stage().trial()) throw new IllegalStateException("常规关卡没有试炼目标");
        return of(game.stage().id(), game.coins(), count);
    }

    private static TrialGoal of(int map, int coins, int count) {
        return new TrialGoal(map, rule(map).orders().isEmpty() ? coins : count);
    }

    private static TrialGoal of(Recording record) {
        if (!record.trial()) throw new IllegalArgumentException("常规录像没有试炼目标");
        return of(record.map(), record.coins(), count(record));
    }

    public boolean met() {
        Rule goal = rule(map);
        return goal.maximum() ? value <= goal.limit() : value >= goal.limit();
    }

    /** 只约束侦察建议。玩家即使放弃特殊目标，也能继续手动建塔。 */
    public boolean recommendBuild(int cost) {
        int limit = rule(map).limit();
        return switch (Trial.of(map)) {
            case HONEY -> value < limit;
            case VAULT -> value - cost >= limit;
            default -> true;
        };
    }

    public String progress() {
        Rule goal = rule(map);
        return goal.limit() == 0 ? "已用 " + value + " 次" : value + " / " + goal.limit() + " " + goal.unit();
    }

    public static boolean met(Recording record) {
        return record.trial() && of(record).met();
    }

    public static String progress(Recording record) {
        return of(record).progress();
    }

    /** 第二、三颗星相互独立，都要求本局获胜。试炼不掉落增加生命上限的遗物。 */
    public static int stamps(Recording record) {
        if (!record.trial() || record.phase() != Phase.WON) return 0;
        int result = VICTORY;
        if (record.lives() == record.stage().lives()) result |= FLAWLESS;
        if (met(record)) result |= SPECIAL;
        return result;
    }
}
