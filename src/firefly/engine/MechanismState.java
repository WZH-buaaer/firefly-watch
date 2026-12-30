package firefly.engine;

import firefly.data.Mechanism;
import firefly.data.Point;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 一处地图机关的战斗状态。同种机关也独立计时，跨波只保留冷却。 */
final class MechanismState {
    private static final int PULSE = Game.TICKS_PER_SECOND / 2;
    private final Mechanism.Kind kind;
    private final Point center;
    private final Game game;
    private final List<Enemy> enemies;
    private final Set<Enemy> swept = new HashSet<>();
    private int cooldown;
    private int active;

    MechanismState(Mechanism spec, Game game, List<Enemy> enemies) {
        this.kind = spec.kind();
        this.center = spec.center();
        this.game = game;
        this.enemies = enemies;
    }

    int cooldown() { return cooldown; }
    int active() { return active; }

    private boolean inRange(Enemy e) {
        if (!e.alive() || (kind == Mechanism.Kind.SLUICE && e.type().flying())) return false;
        return e.distanceSquared(center.x(), center.y()) <= kind.radius() * kind.radius();
    }

    boolean canActivate() {
        if (cooldown > 0) return false;
        for (Enemy enemy : enemies) {
            if (inRange(enemy)) return true;
        }
        return false;
    }

    boolean activate() {
        if (!canActivate()) return false;
        cooldown = game.mechanismDuration(kind);
        active = kind.duration();
        switch (kind) {
            case SLUICE -> {
                game.emit(Fx.area(Fx.Kind.SLUICE, center.x(), center.y(), kind.radius()));
                sweep();
            }
            case VOLCANO -> erupt();
            case BALLISTA -> fire();
        }
        return true;
    }

    /** 首次效果在点击时结算。熔岩在第 15、30、45、60、75、90 帧再各伤害一次。 */
    void advance() {
        if (cooldown > 0) cooldown--;
        if (active == 0) return;
        active--;
        if (kind == Mechanism.Kind.SLUICE) sweep();
        if (kind == Mechanism.Kind.VOLCANO && active % PULSE == 0) erupt();
        if (active == 0) swept.clear();
    }

    void endWave() {
        active = 0;
        swept.clear();
    }

    /** 新进入水流的敌人也会被冲走，但同一次开闸最多冲走每个目标一次。 */
    private void sweep() {
        for (Enemy enemy : enemies) {
            if (!inRange(enemy) || !swept.add(enemy)) continue;
            for (Guard guard : game.guards()) guard.disengage(enemy);
            enemy.washBack();
        }
    }

    private void erupt() {
        game.emit(Fx.area(Fx.Kind.VOLCANO, center.x(), center.y(), kind.radius()));
        for (Enemy enemy : enemies) {
            if (inRange(enemy)) enemy.mechanismHit(32, false);
        }
    }

    /** 比较各自路线上的剩余路程。路程相同时稳定排序，先出场者优先。 */
    private void fire() {
        enemies.stream().filter(this::inRange)
                .sorted(Comparator.comparingDouble(Enemy::remainingDistance))
                .limit(4).forEachOrdered(enemy -> {
                    game.emit(new Fx(Fx.Kind.BALLISTA, center.x(), center.y(), enemy.x(), enemy.y(), 0, 0));
                    enemy.mechanismHit(200, true);
                });
    }
}
