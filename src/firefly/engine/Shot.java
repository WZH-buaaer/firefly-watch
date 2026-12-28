package firefly.engine;

import firefly.data.Branch;
import firefly.data.TowerType;

/**
 * 抛射物在创建时拍下威力与等级，不受飞行期间的升级或拆除影响。
 * 普通弹在失去目标后消失，南瓜炮仍飞向目标的最后位置并爆炸。
 */
public final class Shot {
    private final Tower owner;
    private final Enemy target;
    private final int level;
    private final Branch branch;
    private final int primary;
    private final int secondary;
    private final boolean freezing;
    private final double damage;
    private final double speed;
    private double x;
    private double y;

    Shot(Tower owner, Enemy target, double damage) {
        this.owner = owner;
        this.target = target;
        this.level = owner.level();
        this.branch = owner.branch();
        this.primary = owner.rank(0);
        this.secondary = owner.rank(1);
        this.freezing = owner.freezingShot();
        this.damage = damage;
        this.x = owner.center().x();
        this.y = owner.center().y();
        speed = switch (owner.type()) {
            case BUD -> 670;
            case FROST -> 600;
            case MORTAR -> 430;
            case SPORE -> 520;
            case SPARK, CAMP, PRISM -> throw new IllegalArgumentException("雷击、光束和士兵攻击直接结算");
        } / (double) Game.TICKS_PER_SECOND;
    }

    public TowerType type() {
        return owner.type();
    }

    public Branch branch() {
        return branch;
    }

    boolean freezing() {
        return freezing;
    }

    int primary() {
        return primary;
    }

    int secondary() {
        return secondary;
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    Tower owner() {
        return owner;
    }

    Enemy target() {
        return target;
    }

    int level() {
        return level;
    }

    double damage() {
        return damage;
    }

    boolean hasLostTarget() {
        return !target.alive() && type() != TowerType.MORTAR;
    }

    /** 每步朝当前目标移动一段固定距离，最后一步吸附到目标，避免越过目标后折返。 */
    boolean arrived() {
        double dx = target.x() - x;
        double dy = target.y() - y;
        double d = StrictMath.sqrt(dx * dx + dy * dy);
        if (d <= speed) {
            x = target.x();
            y = target.y();
            return true;
        }
        x += speed * dx / d;
        y += speed * dy / d;
        return false;
    }
}
