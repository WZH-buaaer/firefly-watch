package firefly.engine;

import firefly.data.Point;
import firefly.data.SpiritType;
import firefly.data.Stage;

import java.util.ArrayList;
import java.util.List;

import static firefly.engine.Fx.Kind;

/** 守护灵独立于塔座和巡林兵营。只有战斗帧推进位移和冷却，休整可直接重新驻守。 */
public final class Spirit {
    public static final int SPEED = 360;
    private static final double FLIGHT_STEP = (double) SPEED / Game.TICKS_PER_SECOND;
    private final Game game;
    private final SpiritType type;
    private Point position;
    private Point destination;
    private Point departure;
    private double flightLength;
    private int flightTick;
    private boolean flip;
    private int level = 1;
    private int attackCooldown;
    private int cooldown;
    private int kills;

    Spirit(Game game, SpiritType type, Spirit previous) {
        this.game = game;
        this.type = type;
        destination = position = previous == null ? initialPost(game.stage()) : previous.position;
        flip = previous == null || previous.flip;
    }

    /** 各图从弯道或合流处起飞，避开塔座和机关。自定义演练场没有对应站位时从中央出发。 */
    private static Point initialPost(Stage stage) {
        Point point = switch (stage.id()) {
            case 1 -> new Point(430, 270);
            case 2 -> new Point(380, 290);
            case 3 -> new Point(265, 390);
            case 4 -> new Point(740, 150);
            case 5 -> new Point(620, 310);
            case 6 -> new Point(360, 410);
            case 7 -> new Point(860, 480);
            default -> null;
        };
        if (point != null && point.x() < stage.width() && point.y() < stage.height()) return point;
        return new Point(stage.width() / 2, stage.height() / 2);
    }

    public SpiritType type() { return type; }
    public double x() { return position.x(); }
    public double y() { return position.y(); }
    public double targetX() { return destination.x(); }
    public double targetY() { return destination.y(); }
    public boolean moving() { return !position.equals(destination); }
    public boolean flip() { return flip; }
    public int level() { return level; }
    public int attackCooldown() { return attackCooldown; }
    public int cooldown() { return cooldown; }
    public int kills() { return kills; }

    boolean move(int x, int y) {
        if (destination.x() == x && destination.y() == y) return false;
        destination = new Point(x, y);
        if (x != position.x()) flip = x < position.x();
        if (game.phase() == Phase.READY) {
            position = destination;
        } else {
            departure = position;
            flightLength = departure.distance(destination);
            flightTick = 0;
        }
        return true;
    }

    /** 战斗结束即飞抵目的地，普攻重新就绪。主动技保留剩余冷却。 */
    void regroup(int cleared) {
        position = destination;
        attackCooldown = 0;
        level = Math.min(SpiritType.MAX_LEVEL, 1 + cleared / 2);
    }

    void advance(Combat combat) {
        if (cooldown > 0) cooldown--;
        if (attackCooldown > 0) attackCooldown--;
        if (moving()) {
            // 用本段起点和累计帧数插值，避免逐帧累加的浮点误差使整数帧航程延后。
            double traveled = ++flightTick * FLIGHT_STEP;
            if (traveled < flightLength) {
                position = departure.toward(destination, traveled / flightLength);
                return;
            }
            position = destination;
        }
        if (attackCooldown > 0) return;
        Enemy target = null;
        for (Enemy enemy : combat.enemies()) {
            if (!inRange(enemy, type.range())) continue;
            if (target == null || enemy.remainingDistance() < target.remainingDistance()) target = enemy;
        }
        if (target == null) return;
        attackCooldown = type.interval();
        flip = target.x() < x();
        int radius = type == SpiritType.EMBER ? SpiritType.SPLASH_RADIUS : 0;
        game.emit(new Fx(Kind.SPIRIT_SHOT, x(), y(), target.x(), target.y(), radius, type.ordinal()));
        int damage = type.damage(level);
        boolean landed = strike(target, damage);
        switch (type) {
            case EMBER -> {
                List<Enemy> hit = new ArrayList<>(3);
                hit.add(target);
                while (hit.size() < 3) {
                    Enemy next = combat.nearestUnhit(target.x(), target.y(), hit, radius);
                    if (next == null) break;
                    strike(next, damage * .5);
                    hit.add(next);
                }
            }
            case FROST -> {
                if (landed && target.alive()) target.chill();
            }
            case GROVE -> {
                if (landed) supportGuard();
            }
        }
    }

    private boolean strike(Enemy target, double damage) {
        boolean landed = target.takeSpiritHit(damage);
        if (!target.alive()) kills++;
        return landed;
    }

    private boolean inRange(Enemy enemy, int radius) {
        return enemy.alive() && enemy.distanceSquared(x(), y()) <= radius * radius;
    }

    private boolean wounded(Guard guard, int radius) {
        if (!guard.alive() || guard.hp() >= guard.maxHp()) return false;
        double dx = guard.x() - x(), dy = guard.y() - y();
        return dx * dx + dy * dy <= radius * radius;
    }

    /** 优先救助剩余生命比例最低的守卫，同一比例时按入伍顺序处理。 */
    private void supportGuard() {
        Guard lowest = null;
        for (Guard guard : game.guards()) {
            if (!wounded(guard, type.range())) continue;
            if (lowest == null || guard.hp() / guard.maxHp() < lowest.hp() / lowest.maxHp()) lowest = guard;
        }
        if (lowest != null) heal(lowest, .05);
    }

    private void heal(Guard guard, double ratio) {
        guard.restore(guard.maxHp() * ratio);
        game.emit(Fx.area(Kind.HEAL, guard.x(), guard.y(), 22));
    }

    boolean canInvoke(List<Enemy> enemies) {
        if (cooldown > 0 || moving()) return false;
        if (type == SpiritType.GROVE) {
            for (Tower tower : game.towers()) {
                if (position.distance(tower.center()) <= type.radius()) return true;
            }
            for (Guard guard : game.guards()) {
                if (wounded(guard, type.radius())) return true;
            }
        } else {
            for (Enemy enemy : enemies) {
                if (inRange(enemy, type.radius())) return true;
            }
        }
        return false;
    }

    /** 施法入口统一校验冷却和有效目标。技能以按键当帧的位置为准，不会追随守护灵移动。 */
    void invoke(List<Enemy> enemies) {
        cooldown = type.cooldown();
        int strength = type.power(level);
        game.emit(new Fx(Kind.SPIRIT_CAST, x(), y(), x(), y(), type.radius(), type.ordinal()));
        if (type == SpiritType.GROVE) {
            for (Tower tower : game.towers()) {
                if (position.distance(tower.center()) <= type.radius()) tower.bless(strength * Game.TICKS_PER_SECOND);
            }
            for (Guard guard : game.guards()) {
                if (wounded(guard, type.radius())) heal(guard, .50);
            }
            return;
        }
        for (Enemy enemy : enemies) {
            if (!inRange(enemy, type.radius())) continue;
            if (type == SpiritType.EMBER) {
                double bonus = enemy.blocked() || enemy.frozen() ? 1.5 : 1;
                enemy.takeHit(strength * bonus, true);
                if (!enemy.alive()) kills++;
            } else {
                enemy.freezeFor(strength * Game.TICKS_PER_SECOND);
                enemy.silence((strength + 2) * Game.TICKS_PER_SECOND);
                if (enemy.interruptRitual()) game.emit(Fx.area(Kind.BREAK, enemy.x(), enemy.y(), 88));
            }
        }
    }
}
