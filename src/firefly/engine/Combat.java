package firefly.engine;

import firefly.data.Branch;
import firefly.data.EnemyType;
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
    private static final int DRUM_RADIUS = 120;
    private static final int CURSE_RADIUS = 155;
    private static final int TIDE_RADIUS = 74;
    private static final int OUTER_RING = 150;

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

    /** 光环取帧开始时的快照。所有伤害和卡位结算完，再移动仍存活的敌人。 */
    void advance() {
        updateAuras();
        for (Enemy enemy : enemies) {
            if (enemy.readyToHeal()) {
                healNearby(enemy);
            }
        }
        for (Tower tower : game.towers()) {
            if (tower.type() != TowerType.CAMP && tower.readyToShoot()) {
                Enemy selected = selectTarget(tower);
                if (selected != null) {
                    shoot(tower, selected);
                }
            }
        }
        advanceShots();
        game.advanceGuards(this);
        summonWisps();
        for (Enemy enemy : enemies) {
            if (enemy.alive()) {
                enemy.march();
            }
        }
        settle();
    }

    private void updateAuras() {
        for (Tower tower : game.towers()) tower.curse(false);
        for (Enemy enemy : enemies) {
            enemy.resetContacts();
            if (enemy.tickBurn()) game.emit(Fx.area(Kind.HIT,enemy.x(),enemy.y(),10));
        }
        for (Enemy source : enemies) {
            if (!source.canCast()) continue;
            switch (source.type()) {
                case DRUM -> inspireNearby(source);
                case HEX -> curseNearby(source);
                default -> { }
            }
        }
    }

    /** 多个光环只覆盖一次，不会把移速连续相乘。战鼓兽本身不受自己的光环影响。 */
    private void inspireNearby(Enemy source) {
        for (Enemy ally : enemies) {
            if (ally != source && ally.distanceSquared(source.x(),source.y()) <= DRUM_RADIUS*DRUM_RADIUS) {
                ally.inspire();
            }
        }
    }

    private void curseNearby(Enemy source) {
        for (Tower tower : game.towers()) {
            if (source.distanceSquared(tower.center().x(),tower.center().y()) <= CURSE_RADIUS*CURSE_RADIUS) {
                tower.curse(true);
            }
        }
    }

    /** 固定扫描开始时的长度，召唤物不会在同一次扫描中再次触发技能。 */
    private void summonWisps() {
        int before = enemies.size();
        for (int i=0; i<before; i++) {
            Enemy boss = enemies.get(i);
            int count = 0;
            while (boss.readyToCall()) {
                boss.called();
                count += 2;
            }
            // 爆发伤害或长时间沉默可能一次越过两道血线，此时四只影灵要排成一队。
            for (int index = 0; index < count; index++) {
                Enemy child = boss.minion(game.difficulty(),index,count);
                enemies.add(child);
                game.emit(Fx.area(Kind.BUILD,child.x(),child.y(),27));
            }
        }
        if (enemies.size() != before) game.onSummon(enemies.size()-before);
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
        return selectTarget(tower,List.of());
    }

    private Enemy selectTarget(Tower tower, List<Enemy> excluded) {
        Point center = tower.center();
        double range = game.range(tower.type(), tower.level());
        double bestPriority = Double.POSITIVE_INFINITY;
        Enemy best = null;
        for (Enemy candidate : enemies) {
            if (!candidate.alive() || excluded.contains(candidate)) {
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
    private double rollDamage(Tower tower) {
        double damage = game.damage(tower.type(), tower.level());
        if (game.owns(Relic.LUCK) && attackRandom.nextInt(100) < CRITICAL_CHANCE) {
            damage *= 2;
        }
        return damage;
    }

    void guardStrike(Guard guard, Enemy enemy) {
        Tower camp = guard.camp();
        if (camp.branch()==Branch.HUNTER) {
            game.emit(new Fx(Kind.SPARK,guard.x(),guard.y(),enemy.x(),enemy.y(),0,0));
        }
        attack(camp,camp.level(),camp.branch(),enemy,rollDamage(camp),false);
    }

    private void shoot(Tower tower, Enemy selected) {
        double damage = rollDamage(tower);
        tower.firedAt(selected, game.interval(tower.type(), tower.level()));
        if (tower.type() == TowerType.SPARK) {
            chainLightning(tower, selected, damage);
        } else {
            shots.add(new Shot(tower, selected, damage));
            if (tower.branch()==Branch.THORN) shootExtras(tower,selected,damage);
        }
    }

    private void shootExtras(Tower tower, Enemy first, double damage) {
        List<Enemy> targets = new ArrayList<>(3);
        targets.add(first);
        while (targets.size()<3) {
            Enemy next = selectTarget(tower,targets);
            if (next==null) break;
            targets.add(next);
            shots.add(new Shot(tower,next,damage*.5));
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
            attack(tower, tower.level(), tower.branch(), next, damage, false);
            hit.add(next);
            if (hit.size() == count) {
                break;
            }
            fromX = next.x();
            fromY = next.y();
            if (tower.branch() != Branch.STORM) damage *= CHAIN_FALLOFF;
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
                    attack(shot.owner(), shot.level(), shot.branch(), shot.target(), shot.damage(),shot.freezing());
                    if (shot.branch()==Branch.TIDE) spreadIce(shot);
                }
                it.remove();
            }
        }
    }

    private void explode(Shot shot) {
        double radius = shot.type().power(shot.level());
        double outer = shot.branch()==Branch.CLUSTER ? OUTER_RING : radius;
        game.emit(Fx.area(Kind.BLAST, shot.x(), shot.y(), outer));
        for (Enemy target : enemies) {
            double d2 = target.distanceSquared(shot.x(),shot.y());
            if (target.alive() && d2 <= outer * outer) {
                double power = d2 <= radius*radius ? 1 : .60;
                attack(shot.owner(), shot.level(), shot.branch(), target, shot.damage()*power, false);
            }
        }
    }

    private void spreadIce(Shot shot) {
        game.emit(Fx.area(Kind.FREEZE,shot.x(),shot.y(),TIDE_RADIUS));
        for (Enemy target : enemies) {
            if (target == shot.target() || !target.alive()) continue;
            if (target.distanceSquared(shot.x(),shot.y()) <= TIDE_RADIUS*TIDE_RADIUS) {
                attack(shot.owner(),shot.level(),shot.branch(),target,shot.damage()*.5,false);
            }
        }
    }

    private void attack(Tower tower, int level, Branch branch, Enemy enemy, double damage, boolean freezing) {
        game.emit(Fx.area(Kind.HIT, enemy.x(), enemy.y(), 12));
        if (!enemy.takeTowerHit(tower.type(),branch,damage)) {
            return;
        }
        if (!enemy.alive()) {
            tower.creditKill();
            return;
        }
        if (tower.type() == TowerType.FROST) {
            enemy.frost(level, tower.type().power(level));
            if (freezing) {
                enemy.freezeFor(48);
                game.emit(Fx.area(Kind.FREEZE,enemy.x(),enemy.y(),39));
            }
        }
        if (branch == Branch.VOLCANO) enemy.ignite(tower);
        if (branch == Branch.ECLIPSE) enemy.silence();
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
            summonWisps();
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
