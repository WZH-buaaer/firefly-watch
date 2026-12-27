package firefly.engine;

/**
 * 逻辑层发出的单次效果通知。消费通知不会改变战局，关闭动画也可完整重演。
 * SPARK 的两组坐标表示连锁边的起止点。普通区域事件仅使用第一组坐标。
 * KILL 和 REWARD 的 amount 为本次收入，LEAK 的 amount 为实际损失的生命。
 */
public record Fx(Kind kind, double x, double y, double toX, double toY,
                 double radius, int amount) {

    public enum Kind {
        HIT, SPARK, BLAST, FREEZE, HEAL, KILL, LEAK, BUILD, NOVA, REWARD
    }

    static Fx area(Kind kind, double x, double y, double radius) {
        return new Fx(kind, x, y, x, y, radius, 0);
    }

    static Fx change(Kind kind, double x, double y, int amount) {
        return new Fx(kind, x, y, x, y, 0, amount);
    }
}
