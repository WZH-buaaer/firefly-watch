package firefly.play;

import firefly.data.*;
import firefly.engine.Game;
import firefly.engine.Phase;
import firefly.engine.Tower;
import java.util.*;

/**
 * 只读的战前侦察。根据下一波编队和已有火力，估算每个空塔座的单位造价收益。
 * 这里的分数只用于横向比较，无法预测弹丸提前丢失目标、施法或实际击杀数。
 */
public final class Scout {
    public record Proposal(int slot, TowerType type, double reach, double value) {}
    public record Lane(int count, int armorCount, int fastCount, int threat, double seconds,
                       int blockable, double physicalResistance, double magicResistance) {}
    private final Game game;
    private final List<Lane> lanes;
    private final Map<EnemyType,Integer> population;
    private final Proposal proposal;

    public Scout(Game game) {
        if (game.phase() != Phase.READY) {
            throw new IllegalStateException("只可在备战时侦察");
        }
        this.game = game;
        List<Spawn> plan = Waves.plan(game.stage(),game.wave()+1,game.difficulty());
        List<Lane> reports = new ArrayList<>();
        for (int i = 0; i < game.stage().routes().size(); i++) {
            reports.add(summarize(plan,i));
        }
        lanes = List.copyOf(reports);
        Map<EnemyType,Integer> counts = new EnumMap<>(EnemyType.class);
        for (Spawn event : plan) {
            counts.merge(event.type(),1,Integer::sum);
        }
        population = Collections.unmodifiableMap(counts);
        proposal = rankSites();
    }

    public List<Lane> lanes() {
        return lanes;
    }

    public Map<EnemyType,Integer> population() {
        return population;
    }

    public Optional<Proposal> proposal() {
        return Optional.ofNullable(proposal);
    }

    private Lane summarize(List<Spawn> plan,int index) {
        int first = Integer.MAX_VALUE, last = 0;
        int count = 0, armored = 0, fast = 0, threat = 0;
        int blockable = 0, physical = 0, magic = 0;
        for (Spawn event : plan) {
            if (event.route() != index) continue;
            first = Math.min(first,event.tick());
            last = Math.max(last,event.tick());
            count++;
            if (event.type().armor() > 0) armored++;
            if (event.type().speed() >= 100) fast++;
            if (event.type().blockable()) blockable++;
            physical += event.type().resistPercent(false);
            magic += event.type().resistPercent(true);
            threat += event.type().leak();
        }
        double seconds = count > 1 ? (last-first)/(double)Game.TICKS_PER_SECOND : 0;
        double scale = Math.max(1,count)*100.0;
        return new Lane(count,armored,fast,threat,seconds,blockable,physical/scale,magic/scale);
    }

    private Proposal rankSites() {
        Proposal best = null;
        double[] weights = weights();
        List<Point> slots = game.stage().slots();
        for (int slot = 0; slot < slots.size(); slot++) {
            if (game.tower(slot) != null) continue;
            for (TowerType type : Loadout.towers(game.stage().id())) {
                if (type.cost() > game.coins()) continue;
                Proposal current = evaluate(slot,type,weights);
                if (current.value() > 0 && (best == null || current.value() > best.value())) {
                    best = current;
                }
            }
        }
        return best;
    }

    /** 突破代价高的路线值得多投入，已有多座塔覆盖的路线边际收益递减。 */
    private double[] weights() {
        double[] result = new double[lanes.size()];
        for (int i=0; i<result.length; i++) {
            Route route = game.stage().routes().get(i);
            double existing = 0;
            for (Tower tower : game.towers()) {
                Point site = game.stage().slots().get(tower.slot());
                double radius = game.range(tower.type(),tower.level());
                if (tower.type()==TowerType.CAMP) {
                    site = tower.rally();
                    radius = Game.guardRange(tower.branch());
                }
                existing += covered(route,site,radius) * tower.level();
            }
            result[i] = lanes.get(i).threat() / (1 + existing / 350.0);
        }
        return result;
    }

    private Proposal evaluate(int slot,TowerType type,double[] weights) {
        Point center = game.stage().slots().get(slot);
        double reach = 0, score = 0;
        double radius = game.range(type,1);
        double dps = game.damage(type,1)*Game.TICKS_PER_SECOND/game.interval(type,1);
        // 孢子按一层毒生效两跳估值。射程相交时，棱光花有机会在毒消散前引爆。
        if (type == TowerType.SPORE) dps += type.power(1) * 2;
        if (type == TowerType.PRISM) {
            for (Tower other : game.towers()) {
                if (other.type() == TowerType.SPORE &&
                        game.stage().slots().get(other.slot()).distance(center) < radius + game.range(other.type(),other.level())) {
                    dps += type.power(1) * Game.TICKS_PER_SECOND / game.interval(type,1);
                    break;
                }
            }
        }
        // 新兵营的范围取决于自动集结点、士兵的警戒圈和两名初始守卫。
        // 不能把任意调兵时的部署半径当成全程可输出的距离。
        if (type == TowerType.CAMP) {
            center = game.defaultRally(slot);
            if (center == null) return new Proposal(slot,type,0,0);
            radius = Game.guardRange(null);
            dps *= 2;
        }
        for (int i=0; i<lanes.size(); i++) {
            if (weights[i] == 0) continue;
            Route route = game.stage().routes().get(i);
            double length = covered(route,center,radius);
            reach += length;
            score += weights[i]*length*affinity(type,lanes.get(i));
        }
        return new Proposal(slot,type,reach,score*dps/type.cost());
    }

    /** 经常遭遇护甲时偏向重炮，密集编队更适合范围攻击。系数是启发式估计。 */
    private double affinity(TowerType type,Lane lane) {
        double armor = (double)lane.armorCount()/lane.count();
        double fast = (double)lane.fastCount()/lane.count();
        double density = Math.min(2.0,(lane.count()-1)/Math.max(1,lane.seconds()));
        double resistance = type.magic() ? lane.magicResistance() : lane.physicalResistance();
        double rating = switch (type) {
            case SPORE -> 1 + .65*armor - .40*fast;
            case PRISM -> 1 + .30*armor + .10*fast;
            case BUD -> 1 - .65*armor;
            case MORTAR -> 1 + .48*density + .32*armor;
            case FROST -> 1.35 + 1.15*fast;
            case SPARK -> 1 + .68*density - .4*armor;
            case CAMP -> (double)lane.blockable()/lane.count() * (1.4 + .5*fast - .4*armor);
        };
        return rating*(1-resistance);
    }

    /**
     * 每段折线与射程圆相交于一个参数区间。以线段起点为零，在单位方向上投影圆心，
     * 用勾股定理得到半弦长，再与 [0, length] 取交集。线段两端都在圆外也能计入。
     */
    public static double covered(Route route,Point center,double radius) {
        if (!Double.isFinite(radius) || radius < 0) {
            throw new IllegalArgumentException("射程必须是非负有限值");
        }
        double total = 0;
        List<Point> path = route.points();
        for (int i=1; i<path.size(); i++) {
            Point a = path.get(i-1), b = path.get(i);
            double length = a.distance(b);
            if (length == 0) continue;
            double ux = (b.x()-a.x())/length;
            double uy = (b.y()-a.y())/length;
            double dx = center.x()-a.x();
            double dy = center.y()-a.y();
            double along = dx*ux + dy*uy;
            double offset = dx*uy - dy*ux;
            double square = radius*radius - offset*offset;
            if (square <= 0) continue;
            double half = Math.sqrt(square);
            double from = Math.max(0,along-half);
            double to = Math.min(length,along+half);
            total += Math.max(0,to-from);
        }
        return total;
    }
}
