package firefly.play;

import firefly.data.*;
import firefly.engine.*;

/**
 * 一次玩家操作。p、q 只存位置和枚举序号，不记录鼠标的物理坐标。
 * 同一帧可连续建造、升级和开波，记录时保留调用顺序。
 */
public record Order(int tick, Op op, int p, int q) {
    public enum Op {
        BUILD, UPGRADE, SELL, TARGET, NOVA, FREEZE, START, CHOOSE,
        SPECIALIZE, RALLY, COMMAND, TRAIN, ACTIVATE,
        SPIRIT, MOVE_SPIRIT, INVOKE
    }

    public Order {
        if (tick < 0 || op == null) {
            throw new IllegalArgumentException("操作时间或类型无效");
        }
        boolean valid = switch (op) {
            case BUILD -> p >= 0 && inRange(q, TowerType.values().length);
            case UPGRADE, SELL, COMMAND, ACTIVATE -> p >= 0 && q == 0;
            case SPECIALIZE -> p >= 0 && inRange(q, Branch.values().length);
            case TRAIN -> p >= 0 && inRange(q, 2);
            case RALLY -> p >= 0 && validRally(q);
            case TARGET -> p >= 0 && inRange(q, Target.values().length);
            // -1 表示取消出战。未录制指令的旧战局也从无守护灵开始。
            case SPIRIT -> (p == -1 || inRange(p, SpiritType.values().length)) && q == 0;
            case NOVA, MOVE_SPIRIT -> inRange(p, Stage.MAX_WIDTH) && inRange(q, Stage.MAX_HEIGHT);
            case FREEZE, START, INVOKE -> p == 0 && q == 0;
            case CHOOSE -> inRange(p, Relic.values().length) && q == 0;
        };
        if (!valid) {
            throw new IllegalArgumentException("操作参数无效");
        }
    }

    private static boolean inRange(int value, int bound) {
        return value >= 0 && value < bound;
    }

    // 格式常量不可随地图大小变化，否则旧录像会解出错误的集结点。
    private static final int OLD_WIDTH = 1000;
    private static final int OLD_HEIGHT = 690;
    private static final int EXTENDED = OLD_WIDTH * OLD_HEIGHT;
    private static final int STRIDE = 2048;

    /** 保留原画布内所有坐标的编码。其余点另设偏移，执行时再校验当前关卡的实际范围。 */
    public static int rallyKey(int x, int y) {
        if (!inRange(x, Stage.MAX_WIDTH) || !inRange(y, Stage.MAX_HEIGHT)) {
            throw new IllegalArgumentException("集结坐标超出地图");
        }
        if (x < OLD_WIDTH && y < OLD_HEIGHT) return y * OLD_WIDTH + x;
        return EXTENDED + y * STRIDE + x;
    }

    private static int rallyX(int key) {
        return key < EXTENDED ? key % OLD_WIDTH : (key - EXTENDED) % STRIDE;
    }

    private static int rallyY(int key) {
        return key < EXTENDED ? key / OLD_WIDTH : (key - EXTENDED) / STRIDE;
    }

    private static boolean validRally(int key) {
        if (key < EXTENDED) return key >= 0;
        int x = rallyX(key);
        int y = rallyY(key);
        return x < Stage.MAX_WIDTH && y < Stage.MAX_HEIGHT && (x >= OLD_WIDTH || y >= OLD_HEIGHT);
    }

    public boolean execute(Game game) {
        if (game.tick() != tick) {
            return false;
        }
        return switch (op) {
            case BUILD -> game.build(p, TowerType.values()[q]);
            case UPGRADE -> game.upgrade(p);
            case SPECIALIZE -> game.specialize(p, Branch.values()[q]);
            case TRAIN -> game.train(p, q);
            case RALLY -> game.rally(p, rallyX(q), rallyY(q));
            case COMMAND -> game.command(p);
            case ACTIVATE -> game.activate(p);
            case SPIRIT -> game.selectSpirit(p == -1 ? null : SpiritType.values()[p]);
            case MOVE_SPIRIT -> game.moveSpirit(p, q);
            case INVOKE -> game.invokeSpirit();
            case SELL -> game.sell(p);
            case TARGET -> game.target(p, Target.values()[q]);
            case NOVA -> game.cast(Skill.NOVA, p, q);
            case FREEZE -> game.cast(Skill.FREEZE, 0, 0);
            case START -> game.startWave();
            case CHOOSE -> game.choose(Relic.values()[p]);
        };
    }
}
