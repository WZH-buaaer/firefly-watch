package firefly.data;

import java.util.Objects;

/** 当前波内的一次出怪安排。tick 和 route 都从零起算，血量系数已计入难度。 */
public record Spawn(int tick, int route, EnemyType type, double hpFactor) {
    public Spawn {
        Objects.requireNonNull(type);
        if (tick < 0 || route < 0 || !Double.isFinite(hpFactor) || hpFactor <= 0) {
            throw new IllegalArgumentException("出怪时间、路线编号或血量系数无效");
        }
    }
}
