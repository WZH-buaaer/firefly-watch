package firefly.play;

import firefly.data.Atlas;
import firefly.data.Difficulty;
import firefly.data.Loadout;
import firefly.data.Stage;
import firefly.data.Trial;
import firefly.engine.Game;
import firefly.engine.Phase;
import java.util.List;
import java.util.Objects;

/**
 * 可独立重演的一局游戏。只携带输入和少量校验状态，避免序列化界面、随机数对象、
 * 飞行中的弹丸和它指向的敌人。修改平衡参数时要同步升级文件格式版本。
 */
public record Recording(int map, Difficulty difficulty, long seed, int tick,
                        Phase phase, int wave, int lives, int coins, int kills,
                        int score, List<Order> orders, int unlockMask, boolean trial) {
    public static final int MAX_TICKS = 30 * 60 * 60;
    public static final int MAX_ORDERS = 20000;

    public Recording(int map, Difficulty difficulty, long seed, int tick, Phase phase,
                     int wave, int lives, int coins, int kills, int score, List<Order> orders) {
        this(map, difficulty, seed, tick, phase, wave, lives, coins, kills, score, orders, 0);
    }

    public Recording(int map, Difficulty difficulty, long seed, int tick, Phase phase,
                     int wave, int lives, int coins, int kills, int score, List<Order> orders, int unlockMask) {
        this(map, difficulty, seed, tick, phase, wave, lives, coins, kills, score, orders, unlockMask, false);
    }

    public Recording {
        Objects.requireNonNull(difficulty);
        Objects.requireNonNull(phase);
        orders = List.copyOf(orders);
        if (map < 1 || map > Atlas.size() || tick < 0 || tick > MAX_TICKS ||
                wave < 0 || wave > stage(map, trial).waves() || orders.size() > MAX_ORDERS) {
            throw new IllegalArgumentException("场次数据超出范围");
        }
        if (trial && (difficulty != Difficulty.NORMAL || seed != Trial.of(map).seed() || unlockMask != 15)) {
            throw new IllegalArgumentException("无法识别的试炼配置");
        }
        new Loadout(map, unlockMask, trial);
        int previous = 0;
        for (Order order : orders) {
            if (order.tick() < previous || order.tick() > tick) {
                throw new IllegalArgumentException("指令时间倒序或越界");
            }
            previous = order.tick();
        }
    }

    private static Stage stage(int map, boolean trial) {
        return trial ? Trial.of(map).stage() : Atlas.stage(map);
    }

    public Stage stage() {
        return stage(map, trial);
    }

    public boolean agreesWith(Game game) {
        return game.stage().id() == map && game.stage().trial() == trial && game.difficulty() == difficulty &&
               game.seed() == seed && game.loadout().mask() == unlockMask &&
               game.tick() == tick && game.phase() == phase &&
               game.wave() == wave && game.lives() == lives &&
               game.coins() == coins && game.kills() == kills &&
               game.score() == score;
    }

    public boolean finished() {
        return phase == Phase.WON || phase == Phase.LOST;
    }

    /** 试炼按本局完成的目标计星，常规关卡按剩余灯火计星。 */
    public int stars() {
        if (trial) return Integer.bitCount(TrialGoal.stamps(this));
        if (phase != Phase.WON) {
            return 0;
        }
        int initial = Atlas.stage(map).lives();
        return lives >= initial ? 3 : (2 * lives >= initial ? 2 : 1);
    }

    public long uses(Order.Op action) {
        return orders.stream().filter(o -> o.op() == action).count();
    }
}
