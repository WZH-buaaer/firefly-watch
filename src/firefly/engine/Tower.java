package firefly.engine;

import firefly.data.Branch;
import firefly.data.Point;
import firefly.data.SpiritType;
import firefly.data.Talent;
import firefly.data.TowerType;

/**
 * 一座塔的运行状态。属性数值由类型、等级和本局遗物共同计算。
 * 已射出的弹药保留对发射者的引用，拆塔后仍按发射时的数值结算。
 */
public final class Tower {
    public static final int MAX_LEVEL = 3;
    public static final int COMMAND_DURATION = 4 * Game.TICKS_PER_SECOND;
    public static final int COMMAND_COOLDOWN = 16 * Game.TICKS_PER_SECOND;

    private final int slot;
    private final TowerType type;
    private final Point center;
    private int level = 1;
    private int spent;
    private Target target = Target.FIRST;
    private int kills;
    private int cooldown;
    private boolean flip;
    private boolean cursed;
    private Branch branch;
    private final int[] ranks = new int[2];
    private int volleys;
    private Point rally;
    private int commandTime;
    private int commandCooldown;
    private int blessing;

    Tower(int slot, TowerType type, Point center) {
        this.slot = slot;
        this.type = type;
        this.center = center;
        this.spent = type.cost();
    }

    public int slot() {
        return slot;
    }

    public TowerType type() {
        return type;
    }

    public int level() {
        return level;
    }

    public Target target() {
        return target;
    }

    public int kills() {
        return kills;
    }

    /** 退还总投入的七成，最后一次性向下取整，避免多次升级引入舍入误差。 */
    public int refund() {
        return spent * 7 / 10;
    }

    public boolean flip() {
        return flip;
    }

    public int cooldown() {
        return cooldown;
    }

    public Branch branch() {
        return branch;
    }

    public int rank(int index) {
        return ranks[index];
    }

    /** 编制人数包含等待复活的守卫。 */
    public int guardCount() {
        if (type != TowerType.CAMP) return 0;
        return branch == Branch.SHIELD ? Talent.RECRUIT.value(rank(0)) : 2;
    }

    void train(int index, int price) {
        ranks[index]++;
        spent += price;
    }

    public boolean cursed() {
        return cursed;
    }

    public Point rally() {
        return rally;
    }

    public int commandTime() {
        return commandTime;
    }

    public int commandCooldown() {
        return commandCooldown;
    }

    /** 林歌在施放时选定塔，增益按出手帧计入基础伤害，含兵营派出的守卫。 */
    public int blessing() { return blessing; }

    public double damageMultiplier() {
        return blessing > 0 ? 1 + SpiritType.BLESSING_PERCENT / 100.0 : 1;
    }

    void bless(int ticks) { blessing = ticks; }

    void tickBlessing() {
        if (blessing > 0) blessing--;
    }

    void curse(boolean active) {
        cursed = active;
    }

    int adjustedInterval(int ticks) {
        return cursed ? (ticks * 3 + 1) / 2 : ticks;
    }

    void rally(Point point) {
        rally = point;
    }

    void orderCharge() {
        commandTime = COMMAND_DURATION;
        commandCooldown = COMMAND_COOLDOWN;
    }

    void tickCommand() {
        if (commandTime > 0) commandTime--;
        if (commandCooldown > 0) commandCooldown--;
    }

    Point center() {
        return center;
    }

    void upgrade() {
        spent += type.upgrade(level);
        level++;
    }

    void specialize(Branch option) {
        upgrade();
        branch = option;
        volleys = 0;
    }

    void target(Target next) {
        target = next;
    }

    void creditKill() {
        kills++;
    }

    void reload() {
        cooldown = 0;
        cursed = false;
        blessing = 0;
    }

    boolean readyToShoot() {
        if (cooldown > 0) {
            cooldown--;
        }
        return cooldown == 0;
    }

    void firedAt(Enemy enemy, int interval) {
        flip = enemy.x() < center.x();
        cooldown = adjustedInterval(interval);
        volleys++;
    }

    boolean freezingShot() {
        return branch == Branch.GLACIER && volleys % 4 == 0;
    }
}
