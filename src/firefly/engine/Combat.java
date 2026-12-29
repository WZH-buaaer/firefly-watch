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
import static firefly.data.Talent.*;

/**
 * 一波战斗的动态对象及其交互。
 * 命中时立即扣血，但敌人统一在本帧结尾移除，避免范围攻击时修改遍历中的列表。
 * 各次攻击先检查 alive，使同帧中更晚的攻击不会重复结算死亡。
 */
final class Combat {
    private static final int HEAL_RADIUS = 95;
    private static final int CRITICAL_CHANCE = 15;
    private static final int DRUM_RADIUS = 120;
    private static final int CURSE_RADIUS = 155;

    private final Game game;
    private final Random attackRandom;
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Shot> shots = new ArrayList<>();
    private final List<Enemy> enemyView = Collections.unmodifiableList(enemies);
    private final List<Shot> shotView = Collections.unmodifiableList(shots);
    private final List<MechanismState> mechanisms;

    Combat(Game game, long seed) {
        this.game = game;
        this.attackRandom = new Random(seed);
        mechanisms = game.stage().mechanisms().stream()
                .map(spec -> new MechanismState(spec, game, enemyView)).toList();
    }

    MechanismState mechanism(int index) {
        return index < 0 || index >= mechanisms.size() ? null : mechanisms.get(index);
    }

    boolean activate(int index) {
        MechanismState state = mechanism(index);
        if (state == null || !state.activate()) return false;
        settleInstant();
        return true;
    }

    void invoke(Spirit spirit) {
        spirit.invoke(enemyView);
        settleInstant();
    }

    /** 帧间的瞬发操作也要立即判定召唤和阵亡，避免结算遗漏最后一个敌人。 */
    private void settleInstant() {
        summonWisps();
        settle();
    }

    void endMechanisms() {
        for (MechanismState state : mechanisms) state.endWave();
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
        if (game.spirit() != null) {
            game.spirit().advance(this);
            for (Tower tower : game.towers()) tower.tickBlessing();
        }
        summonWisps();
        advanceRituals();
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
            if (enemy.tickPoison()) game.emit(Fx.area(Kind.SPORE,enemy.x(),enemy.y(),13));
        }
        // 机关伤害与持续伤害同阶段结算，阵亡的光环单位不能再给同伴增益。
        for (MechanismState state : mechanisms) state.advance();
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

    /** 先让本帧冰冻、沉默和击杀生效。连蓄力的最后一帧也允许玩家打断。 */
    private void advanceRituals() {
        for (Enemy caster : enemies) {
            if (!caster.alive()) continue;
            if (caster.readyToWard()) wardNearby(caster);
            if (caster.type() != EnemyType.REGENT) continue;
            if (!caster.charging()) {
                if (caster.beginRitual()) game.emit(Fx.area(Kind.RITUAL, caster.x(), caster.y(), 90));
            } else if (caster.interruptRitual()) {
                game.emit(Fx.area(Kind.BREAK, caster.x(), caster.y(), 88));
            } else if (caster.finishRitual()) {
                game.emit(Fx.area(Kind.ECLIPSE, caster.x(), caster.y(), 180));
                for (Enemy ally : enemies) {
                    if (!ally.alive()) continue;
                    ally.empower();
                    game.emit(Fx.area(Kind.BARRIER, ally.x(), ally.y(), 32));
                }
            }
        }
    }

    /** 按稳定的出场次序授予单次护盾，已有护盾不占用本次名额。 */
    private void wardNearby(Enemy caster) {
        int remaining = 3;
        for (Enemy ally : enemies) {
            if (ally == caster || ally.type().boss()) continue;
            if (ally.distanceSquared(caster.x(), caster.y()) > Enemy.BARRIER_RADIUS * Enemy.BARRIER_RADIUS)
                continue;
            if (!ally.grantShield()) continue;
            game.emit(Fx.area(Kind.BARRIER, ally.x(), ally.y(), 32));
            if (--remaining == 0) return;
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
        boolean chosenPoisoned = false;
        for (Enemy candidate : enemies) {
            if (!candidate.alive() || excluded.contains(candidate)) {
                continue;
            }
            double squared = candidate.distanceSquared(center.x(), center.y());
            if (squared > range * range) {
                continue;
            }
            // 棱光花先选可引爆的目标，同类之间仍遵循当前选敌规则。
            boolean poisoned = tower.type() == TowerType.PRISM && candidate.poisonStacks() > 0;
            if (chosenPoisoned && !poisoned) continue;
            double priority = tower.target().priority(candidate, squared);
            if (poisoned != chosenPoisoned || priority < bestPriority) {
                chosenPoisoned = poisoned;
                best = candidate;
                bestPriority = priority;
            }
        }
        return best;
    }

    /** 一次开火只抽取一次暴击，所有连锁或溅射目标共用结果。 */
    private double rollDamage(Tower tower) {
        double damage = game.damage(tower.type(), tower.level()) * tower.damageMultiplier();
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
        attack(camp, enemy, rollDamage(camp), null);
    }

    private void shoot(Tower tower, Enemy selected) {
        double damage = rollDamage(tower);
        tower.firedAt(selected, game.interval(tower.type(), tower.level()));
        if (tower.type() == TowerType.SPARK) {
            chainLightning(tower, selected, damage);
        } else if (tower.type() == TowerType.PRISM) {
            prism(tower, selected, damage);
        } else {
            shots.add(new Shot(tower, selected, damage));
            if (tower.branch()==Branch.THORN) shootExtras(tower,selected,damage);
        }
    }

    private void shootExtras(Tower tower, Enemy first, double damage) {
        int limit = VOLLEY.value(tower.rank(0));
        List<Enemy> targets = new ArrayList<>(limit);
        targets.add(first);
        while (targets.size() < limit) {
            Enemy next = selectTarget(tower,targets);
            if (next==null) break;
            targets.add(next);
            shots.add(new Shot(tower, next, damage * BARB.ratio(tower.rank(1))));
        }
    }

    /** 光束瞬时命中。普通光束被护盾抵消时毒层仍保留，光矛则先碎盾再引爆。 */
    private void beam(Tower tower, double x, double y, Enemy target, double damage) {
        boolean lance = tower.branch() == Branch.SUNLANCE;
        int stacks = target.poisonStacks();
        double perStack = lance ? FOCUS.value(tower.rank(0)) : tower.type().power(tower.level());
        if (lance && target.shielded()) damage += SUNDER.value(tower.rank(1));
        boolean landed = attack(tower, target, damage + stacks * perStack, null);
        if (landed) {
            target.clearPoison();
            if (target.alive() && tower.branch() == Branch.AURORA) target.aurora(tower.rank(1));
        }
        game.emit(new Fx(Kind.BEAM, x, y, target.x(), target.y(), 0, landed ? stacks : 0));
    }

    /** 折射以主目标为圆心分散到近邻，不得重复命中同一目标。 */
    private void prism(Tower tower, Enemy first, double damage) {
        beam(tower, tower.center().x(), tower.center().y(), first, damage);
        if (tower.branch() != Branch.AURORA) return;
        int extra = MIRROR.value(tower.rank(0));
        List<Enemy> hit = new ArrayList<>(1 + extra);
        hit.add(first);
        for (int i = 0; i < extra; i++) {
            Enemy next = nearestUnhit(first.x(), first.y(), hit, 120);
            if (next == null) break;
            beam(tower, first.x(), first.y(), next, damage * .55);
            hit.add(next);
        }
    }

    private void chainLightning(Tower tower, Enemy first, double damage) {
        boolean storm = tower.branch() == Branch.STORM;
        int count = storm ? FORK.value(tower.rank(0)) : (int) tower.type().power(tower.level());
        int jump = ARC.value(storm ? tower.rank(1) : 0);
        double falloff = storm ? 1.0 : CONDUCT.ratio(tower.rank(1));
        List<Enemy> hit = new ArrayList<>(count);
        double fromX = tower.center().x();
        double fromY = tower.center().y();
        Enemy next = first;

        while (next != null && hit.size() < count) {
            game.emit(new Fx(Kind.SPARK, fromX, fromY, next.x(), next.y(), 0, 0));
            attack(tower, next, damage, null);
            hit.add(next);
            if (hit.size() == count) {
                break;
            }
            fromX = next.x();
            fromY = next.y();
            damage *= falloff;
            next = nearestUnhit(fromX, fromY, hit, jump);
        }
    }

    Enemy nearestUnhit(double x, double y, List<Enemy> hit, int radius) {
        Enemy closest = null;
        double minimum = Double.POSITIVE_INFINITY;
        for (Enemy enemy : enemies) {
            if (!enemy.alive() || hit.contains(enemy)) {
                continue;
            }
            double squared = enemy.distanceSquared(x, y);
            if (squared <= radius * radius && squared < minimum) {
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
                    boolean landed = attack(shot.owner(), shot.target(), shot.damage(), shot);
                    if (shot.branch()==Branch.TIDE) spreadIce(shot);
                    if (landed && shot.branch() == Branch.MIASMA) spreadPoison(shot);
                }
                it.remove();
            }
        }
    }

    private void explode(Shot shot) {
        double radius = shot.type().power(shot.level());
        double outer = shot.branch() == Branch.CLUSTER ? SCATTER.value(shot.primary()) : radius;
        game.emit(Fx.area(Kind.BLAST, shot.x(), shot.y(), outer));
        for (Enemy target : enemies) {
            double d2 = target.distanceSquared(shot.x(),shot.y());
            if (target.alive() && d2 <= outer * outer) {
                double power = d2 <= radius*radius ? 1 : SHRAPNEL.ratio(shot.secondary());
                attack(shot.owner(), target, shot.damage() * power, shot);
            }
        }
    }

    private void spreadIce(Shot shot) {
        int radius = SURGE.value(shot.primary());
        game.emit(Fx.area(Kind.FREEZE,shot.x(),shot.y(),radius));
        for (Enemy target : enemies) {
            if (target == shot.target() || !target.alive()) continue;
            if (target.distanceSquared(shot.x(),shot.y()) <= radius * radius) {
                attack(shot.owner(), target, shot.damage() * SPRAY.ratio(shot.secondary()), shot);
            }
        }
    }

    private void spreadPoison(Shot shot) {
        int radius = BLOOM.value(shot.primary());
        game.emit(Fx.area(Kind.SPORE, shot.x(), shot.y(), radius));
        for (Enemy target : enemies) {
            if (target == shot.target() || !target.alive()) continue;
            if (target.distanceSquared(shot.x(), shot.y()) > radius * radius) continue;
            // 传播只附加一层毒，仍会消耗邻近敌人挡住这次传播的护盾。
            if (target.takeTowerHit(TowerType.SPORE, Branch.MIASMA, 0)) {
                target.poison(shot.owner(), MIST.value(shot.secondary()));
            }
        }
    }

    /** 直击读取当前专长，飞行弹只读取发射时的快照。目标状态以命中瞬间、附加新状态之前为准。 */
    private boolean attack(Tower tower, Enemy enemy, double damage, Shot shot) {
        Branch branch = shot == null ? tower.branch() : shot.branch();
        int primary = shot == null ? tower.rank(0) : shot.primary();
        int secondary = shot == null ? tower.rank(1) : shot.secondary();
        boolean coldVenom = branch == Branch.BLIGHT && (enemy.frozen() || enemy.slowed());
        if (branch == Branch.RANGER) {
            double bonus = enemy.type().armor() > 0 ? HUNT.ratio(primary) : 0;
            if (enemy.hp() <= enemy.maxHp() * .35) bonus += FINISH.ratio(secondary);
            damage *= 1 + bonus;
        } else if (branch == Branch.GLACIER && enemy.slowed()) {
            damage *= 1 + SHATTER.ratio(secondary);
        } else if (branch == Branch.VOLCANO && enemy.burning()) {
            damage *= 1 + KINDLE.ratio(secondary);
        } else if (branch == Branch.HUNTER && enemy.type().flying()) {
            damage *= 1 + SKY.ratio(primary);
        } else if (coldVenom) {
            damage *= 1 + FRACTURE.ratio(secondary);
        }
        game.emit(Fx.area(Kind.HIT, enemy.x(), enemy.y(), 12));
        if (!enemy.takeTowerHit(tower.type(),branch,damage)) {
            return false;
        }
        if (!enemy.alive()) {
            tower.creditKill();
            return true;
        }
        if (shot != null && tower.type() == TowerType.FROST) {
            int level = shot.level();
            enemy.frost(level, tower.type().power(level));
            if (shot.freezing()) {
                enemy.freezeFor(DEEP_FREEZE.value(primary));
                game.emit(Fx.area(Kind.FREEZE,enemy.x(),enemy.y(),39));
            }
        }
        if (branch == Branch.VOLCANO) enemy.ignite(tower, primary);
        if (branch == Branch.ECLIPSE) enemy.silence(HUSH.value(primary));
        if (branch == Branch.HUNTER && secondary > 0) enemy.snare(secondary);
        if (shot != null && tower.type() == TowerType.SPORE) {
            double strength = coldVenom ? VENOM.value(primary) : tower.type().power(shot.level());
            enemy.poison(tower, strength);
            if (coldVenom) enemy.poison(tower, strength);
        }
        if (game.owns(Relic.WINTER)) {
            enemy.chill();
        }
        return true;
    }

    /** 没有任何可命中的目标则取消本次施法，外层不会消耗冷却。 */
    boolean cast(Skill skill, int x, int y) {
        if (enemies.isEmpty()) {
            return false;
        }
        if (skill == Skill.FREEZE) {
            for (Enemy enemy : enemies) {
                enemy.freeze();
                if (enemy.interruptRitual()) game.emit(Fx.area(Kind.BREAK, enemy.x(), enemy.y(), 88));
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
            settleInstant();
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
