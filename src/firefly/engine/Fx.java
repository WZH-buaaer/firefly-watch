package firefly.engine;

/**
 * 逻辑层发出的单次效果通知。消费通知不会改变战局，关闭动画也可完整重演。
 * SPARK、BEAM 与 BALLISTA 的两组坐标表示起止点，光束的 amount 为此次引爆层数。
 * SLUICE 表示开闸，VOLCANO 表示一次喷发，二者使用机关圆心与半径。
 * SPIRIT_SHOT 是守护灵普攻（起止点、溅射半径），SPIRIT_CAST 是主动技（圆心、半径）。
 * 两种守护灵特效使用 amount 传递 SpiritType 序号。
 * RITUAL、BREAK 与 ECLIPSE 分别表示蛾皇施法开始、打断和成功强化。
 * KILL 和 REWARD 的 amount 为本次收入，LEAK 的 amount 为实际损失的生命。
 */
public record Fx(Kind kind, double x, double y, double toX, double toY,
                 double radius, int amount) {

    public enum Kind {
        HIT, SPARK, BLAST, FREEZE, HEAL, KILL, LEAK, BUILD, NOVA, REWARD,
        SPORE, BEAM, BARRIER, RITUAL, BREAK, ECLIPSE,
        SLUICE, VOLCANO, BALLISTA, SPIRIT_SHOT, SPIRIT_CAST
    }

    static Fx area(Kind kind, double x, double y, double radius) {
        return new Fx(kind, x, y, x, y, radius, 0);
    }

    static Fx change(Kind kind, double x, double y, int amount) {
        return new Fx(kind, x, y, x, y, 0, amount);
    }
}
