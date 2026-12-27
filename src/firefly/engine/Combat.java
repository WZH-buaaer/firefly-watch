package firefly.engine;

import firefly.data.Point;
import firefly.data.Relic;
import firefly.data.Spawn;
import firefly.data.TowerType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import static firefly.engine.Fx.Kind;

/**
 * 一波战斗的动态对象及其交互。
 * 命中时立即扣血，但敌人统一在本帧结尾移除，避免范围攻击时修改遍历中的列表。
 * 各次攻击先检查 alive，使同帧中更晚的攻击不会重复结算死亡。
 */
final class Combat {
    private static final int HEAL_RADIUS = 95;
    private static final int CHAIN_RADIUS = 124;
    private static final double CHAIN_FALLOFF = 0.78;
    private static final int CRITICAL_CHANCE = 15;

    private final Game game;
    private final Random attackRandom;
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Shot> shots = new ArrayList<>();
    private final List<Enemy> enemyView = Collections.unmodifiableList(enemies);
    private final List<Shot> shotView = Collections.unmodifiableList(shots);

    Combat(Game game, long seed) {
        this.game = game;
        this.attackRandom = new Random(seed);
    }

    List<Enemy> enemies() {
        return enemyView;
    }

    List<Shot> shots() {
        return shotView;
    }

    void spawn(Spawn spawn) {
        enemies.add(new Enemy(spawn, game.stage().routes().get(spawn.route()), game.difficulty()));
    }

    void clearShots() {
        shots.clear();
    }

    /** 先治疗，随后塔瞄准开火，飞行中的弹药结算，幸存敌人再前进。 */
    void advance() {
        for (Enemy enemy : enemies) {
            if (enemy.readyToHeal()) {
                healNearby(enemy);
            }
        }
        for (Tower tower : game.towers()) {
            if (tower.readyToShoot()) {
                Enemy selected = selectTarget(tower);
                if (selected != null) {
                    shoot(tower, selected);
                }
            }
        }
        advanceShots();
        for (Enemy enemy : enemies) {
            if (enemy.alive()) {
                enemy.march();
            }
        }
        settle();
    }

    private void healNearby(Enemy caster) {
        for (Enemy ally : enemies) {
            double squared = ally.distanceSquared(caster.x(), caster.y());
            if (squared <= HEAL_RADIUS * HEAL_RADIUS && ally.heal()) {
                game.emit(Fx.area(Kind.HEAL, ally.x(), ally.y(), 22));
            }
        }
    }

    /** 先按射程筛选，再根据策略比较。只比较距离时用平方值，避免重复开方。 */
    private Enemy selectTarget(Tower tower) {
        Point center = tower.center();
        double range = game.range(tower.type(), tower.level());
        double bestPriority = Double.POSITIVE_INFINITY;
        Enemy best = null;
        for (Enemy candidate : enemies) {
            if (!candidate.alive()) {
                continue;
            }
            double squared = candidate.distanceSquared(center.x(), center.y());
            if (squared > range * range) {
                continue;
            }
            double priority = tower.target().priority(candidate, squared);
            if (priority < bestPriority) {
                best = candidate;
                bestPriority = priority;
            }
        }
        return best;
    }

    /** 一次开火只抽取一次暴击，所有连锁或溅射目标共用结果。 */
    private void shoot(Tower tower, Enemy selected) {
        double damage = game.damage(tower.type(), tower.level());
        if (game.owns(Relic.LUCK) && attackRandom.nextInt(100) < CRITICAL_CHANCE) {
            damage *= 2;
        }
        tower.firedAt(selected, game.interval(tower.type(), tower.level()));
        if (tower.type() == TowerType.SPARK) {
            chainLightning(tower, selected, damage);
        } else {
            shots.add(new Shot(tower, selected, damage));
        }
    }

    private void chainLightning(Tower tower, Enemy first, double damage) {
        int count = (int) tower.type().power(tower.level());
        List<Enemy> hit = new ArrayList<>(count);
        double fromX = tower.center().x();
        double fromY = tower.center().y();
        Enemy next = first;

        while (next != null && hit.size() < count) {
            game.emit(new Fx(Kind.SPARK, fromX, fromY, next.x(), next.y(), 0, 0));
            attack(tower, tower.level(), next, damage);
            hit.add(next);
            if (hit.size() == count) {
                break;
            }
            fromX = next.x();
            fromY = next.y();
            damage *= CHAIN_FALLOFF;
            next = nearestUnhit(fromX, fromY, hit);
        }
    }

    private Enemy nearestUnhit(double x, double y, List<Enemy> hit) {
        Enemy closest = null;
        double minimum = Double.POSITIVE_INFINITY;
        for (Enemy enemy : enemies) {
            if (!enemy.alive() || hit.contains(enemy)) {
                continue;
            }
            double squared = enemy.distanceSquared(x, y);
            if (squared <= CHAIN_RADIUS * CHAIN_RADIUS && squared < minimum) {
                minimum = squared;
                closest = enemy;
            }
        }
        return closest;
    }

    private void advanceShots() {
        Iterator<Shot> it = shots.iterator();
        while (it.hasNext()) {
            Shot shot = it.next();
            if (shot.hasLostTarget()) {
                it.remove();
            } else if (shot.arrived()) {
                if (shot.type() == TowerType.MORTAR) {
                    explode(shot);
                } else {
                    attack(shot.owner(), shot.level(), shot.target(), shot.damage());
                }
                it.remove();
            }
        }
    }

    private void explode(Shot shot) {
        double radius = shot.type().power(shot.level());
        game.emit(Fx.area(Kind.BLAST, shot.x(), shot.y(), radius));
        for (Enemy target : enemies) {
            if (target.alive() && target.distanceSquared(shot.x(), shot.y()) <= radius * radius) {
                attack(shot.owner(), shot.level(), target, shot.damage());
            }
        }
    }

    private void attack(Tower tower, int level, Enemy enemy, double damage) {
        game.emit(Fx.area(Kind.HIT, enemy.x(), enemy.y(), 12));
        if (!enemy.takeHit(damage, false)) {
            return;
        }
        if (!enemy.alive()) {
            tower.creditKill();
            return;
        }
        if (tower.type() == TowerType.FROST) {
            enemy.frost(level, tower.type().power(level));
        }
        if (game.owns(Relic.WINTER)) {
            enemy.chill();
        }
    }

    /** 没有任何可命中的目标则取消本次施法，外层不会消耗冷却。 */
    boolean cast(Skill skill, int x, int y) {
        if (enemies.isEmpty()) {
            return false;
        }
        if (skill == Skill.FREEZE) {
            for (Enemy enemy : enemies) {
                enemy.freeze();
                game.emit(Fx.area(Kind.FREEZE, enemy.x(), enemy.y(), 28));
            }
            return true;
        }

        double radius = skill.radius();
        boolean affected = false;
        for (Enemy enemy : enemies) {
            if (enemy.distanceSquared(x, y) <= radius * radius) {
                enemy.takeHit(Skill.NOVA_DAMAGE, true);
                affected = true;
            }
        }
        if (affected) {
            game.emit(Fx.area(Kind.NOVA, x, y, radius));
            settle();
        }
        return affected;
    }

    private void settle() {
        Iterator<Enemy> it = enemies.iterator();
        while (it.hasNext()) {
            Enemy enemy = it.next();
            if (!enemy.alive()) {
                if (enemy.hp() <= 0) {
                    game.onKill(enemy);
                } else {
                    game.onLeak(enemy);
                }
                it.remove();
            }
        }
    }
}
