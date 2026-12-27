package firefly.play;

import firefly.data.*;
import firefly.engine.*;

/**
 * 一次玩家操作。p、q 只存位置和枚举序号，不记录鼠标的物理坐标。
 * 同一帧可连续建造、升级和开波，记录时保留调用顺序。
 */
public record Order(int tick, Op op, int p, int q) {
    public enum Op { BUILD, UPGRADE, SELL, TARGET, NOVA, FREEZE, START, CHOOSE }

    public Order {
        if (tick < 0 || op == null) {
            throw new IllegalArgumentException("操作时间或类型无效");
        }
        boolean valid = switch (op) {
            case BUILD -> p >= 0 && inRange(q, TowerType.values().length);
            case UPGRADE, SELL -> p >= 0 && q == 0;
            case TARGET -> p >= 0 && inRange(q, Target.values().length);
            case NOVA -> inRange(p, 1000) && inRange(q, 690);
            case FREEZE, START -> p == 0 && q == 0;
            case CHOOSE -> inRange(p, Relic.values().length) && q == 0;
        };
        if (!valid) {
            throw new IllegalArgumentException("操作参数无效");
        }
    }

    private static boolean inRange(int value, int bound) {
        return value >= 0 && value < bound;
    }

    public boolean execute(Game game) {
        if (game.tick() != tick) {
            return false;
        }
        return switch (op) {
            case BUILD -> game.build(p, TowerType.values()[q]);
            case UPGRADE -> game.upgrade(p);
            case SELL -> game.sell(p);
            case TARGET -> game.target(p, Target.values()[q]);
            case NOVA -> game.cast(Skill.NOVA, p, q);
            case FREEZE -> game.cast(Skill.FREEZE, 0, 0);
            case START -> game.startWave();
            case CHOOSE -> game.choose(Relic.values()[p]);
        };
    }
}
