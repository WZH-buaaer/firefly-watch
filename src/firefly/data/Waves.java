package firefly.data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import static firefly.data.EnemyType.*;

/**
 * 根据关卡、波次和难度编排出怪时间表。每一波都从第 0 帧开始，
 * 表内一秒等于 30 帧。预览和实战均调用 plan，避免预告与实际不符。
 */
public final class Waves {
    private Waves() {
    }

    public static List<Spawn> plan(Stage stage, int wave, Difficulty difficulty) {
        Objects.requireNonNull(stage);
        Objects.requireNonNull(difficulty);
        if (wave < 1 || wave > stage.waves()) {
            throw new IllegalArgumentException("波次超出关卡范围 " + wave);
        }
        double factor = health(stage.id(), wave) * difficulty.healthFactor();
        Timeline timeline = new Timeline(stage.routes().size(), factor);
        switch (stage.id()) {
            case 1 -> meadow(timeline, wave);
            case 2 -> maple(timeline, wave);
            case 3 -> moon(timeline, wave);
            default -> throw new IllegalArgumentException("关卡不存在");
        }
        return timeline.finish();
    }

    /**
     * 后期玩家既有高级塔又有数件遗物，增加二次项以抬升最后几波的耐久。
     * 血量与出场数量分别控制，调整耐久不会影响击杀收入。
     */
    private static double health(int stage, int wave) {
        int n = wave - 1;
        return switch (stage) {
            case 1 -> 1.0 + 0.04 * n + 0.030 * n * n;
            case 2 -> 0.95 + 0.04 * n + 0.036 * n * n;
            case 3 -> 0.95 + 0.05 * n + 0.032 * n * n;
            default -> throw new IllegalArgumentException("缺少关卡血量表");
        };
    }

    /** 每波引入一种新敌人，先展示独有能力，再与已经登场的单位组合。 */
    private static void meadow(Timeline t, int wave) {
        switch (wave) {
            case 1 -> t.north(0, 36, 8, SLIME);
            case 2 -> {
                t.north(0, 28, 6, SLIME);
                t.north(165, 22, 4, BAT);
                t.north(268, 28, 2, SLIME);
            }
            case 3 -> {
                t.north(0, 36, 3, SHELL);
                t.north(95, 24, 4, SLIME, BAT);
                t.north(292, 29, 2, SLIME);
            }
            case 4 -> {
                t.north(0, 22, 4, MOTH, SLIME);
                t.north(196, 28, 2, SHELL, MOTH, BAT);
                t.north(364, 16, 3, BAT);
            }
            case 5 -> {
                t.north(0, 23, 3, SHELL, SHAMAN, SLIME, SLIME);
                t.north(296, 22, 3, MOTH, BAT);
            }
            case 6 -> {
                t.north(0, 23, 2, SHELL, MOTH, SLIME);
                t.north(145, 1, 1, BOSS);
                t.north(168, 21, 3, SHAMAN, SLIME, BAT, MOTH);
            }
            default -> throw new IllegalArgumentException("荧草小径波次错误");
        }
    }

    /** 两入口交替施压，利用中段的短暂合流为范围攻击创造机会。 */
    private static void maple(Timeline t, int wave) {
        switch (wave) {
            case 1 -> {
                t.north(0, 52, 5, SLIME);
                t.south(26, 52, 5, SLIME);
            }
            case 2 -> {
                t.north(0, 36, 6, SLIME);
                t.south(36, 31, 3, SLIME, BAT);
                t.north(228, 24, 2, BAT);
            }
            case 3 -> {
                t.south(0, 42, 3, SHELL, SLIME);
                t.north(12, 40, 4, MOTH, BAT);
            }
            case 4 -> {
                t.north(0, 38, 3, SHELL, SLIME, MOTH);
                t.south(10, 28, 4, MOTH, BAT);
            }
            case 5 -> {
                t.south(0, 33, 3, SHELL, SHAMAN, SLIME);
                t.north(15, 32, 3, MOTH, MOTH, BAT);
            }
            case 6 -> {
                t.north(0, 30, 3, SHELL, SHAMAN, MOTH);
                t.south(10, 26, 3, SLIME, MOTH, BAT, BAT);
            }
            case 7 -> {
                t.north(0, 30, 4, MOTH, SHAMAN, SHELL);
                t.south(10, 30, 4, SHELL, BAT, BAT);
            }
            case 8 -> {
                t.north(0, 29, 2, SHELL, MOTH, SHAMAN);
                t.south(15, 28, 4, SLIME, SHELL, BAT);
                t.north(183, 1, 1, BOSS);
                t.north(211, 27, 3, MOTH, BAT);
            }
            default -> throw new IllegalArgumentException("枫糖溪谷波次错误");
        }
    }

    /** 十字路口的双线攻势。速度不同的队伍会在路口相遇，最后两路各有一只首领。 */
    private static void moon(Timeline t, int wave) {
        switch (wave) {
            case 1 -> {
                t.south(0, 49, 6, SLIME);
                t.north(28, 49, 5, SLIME);
            }
            case 2 -> {
                t.north(0, 41, 4, SLIME, BAT);
                t.south(20, 44, 3, SLIME, MOTH);
            }
            case 3 -> {
                t.south(0, 40, 3, SHELL, SLIME);
                t.north(18, 36, 4, MOTH, BAT);
            }
            case 4 -> {
                t.north(0, 38, 3, SHELL, SHAMAN, SLIME);
                t.south(14, 36, 4, MOTH, BAT);
            }
            case 5 -> {
                t.south(0, 36, 3, SHELL, SHAMAN, MOTH);
                t.north(15, 30, 5, MOTH, BAT);
            }
            case 6 -> {
                t.north(0, 30, 4, SHELL, BAT, BAT);
                t.south(12, 30, 3, MOTH, MOTH, SHAMAN);
            }
            case 7 -> {
                t.south(0, 29, 4, SHELL, SHAMAN, SLIME);
                t.north(15, 30, 4, BAT, BAT, MOTH);
            }
            case 8 -> {
                t.north(0, 30, 4, SHELL, SHAMAN, MOTH);
                t.south(14, 30, 4, MOTH, SHELL, BAT);
            }
            case 9 -> {
                t.north(0, 27, 5, SHELL, MOTH, BAT);
                t.south(12, 28, 5, MOTH, SHAMAN, BAT);
            }
            case 10 -> {
                t.north(0, 31, 2, MOTH, SHAMAN, SHELL);
                t.south(10, 33, 2, SHELL, SHAMAN, MOTH);
                t.north(190, 1, 1, BOSS);
                t.south(214, 1, 1, BOSS);
                t.north(222, 27, 3, BAT, MOTH);
                t.south(244, 27, 3, MOTH, BAT);
            }
            default -> throw new IllegalArgumentException("霜月双桥波次错误");
        }
    }

    /** 把分组编队展开成事件列表，按时间稳定排序以固定同帧敌人的编号。 */
    private static final class Timeline {
        private final List<Spawn> spawns = new ArrayList<>();
        private final int routes;
        private final double factor;

        Timeline(int routes, double factor) {
            this.routes = routes;
            this.factor = factor;
        }

        void north(int start, int gap, int repeat, EnemyType... pattern) {
            add(0, start, gap, repeat, pattern);
        }

        void south(int start, int gap, int repeat, EnemyType... pattern) {
            add(1, start, gap, repeat, pattern);
        }

        private void add(int route, int start, int gap, int repeat, EnemyType[] pattern) {
            if (route >= routes || gap < 1 || repeat < 1 || pattern.length == 0) {
                throw new IllegalArgumentException("出怪编队参数错误");
            }
            int tick = start;
            for (int i = 0; i < repeat; i++) {
                for (EnemyType type : pattern) {
                    spawns.add(new Spawn(tick, route, type, factor));
                    tick += gap;
                }
            }
        }

        List<Spawn> finish() {
            spawns.sort(Comparator.comparingInt(Spawn::tick));
            if (spawns.isEmpty() || spawns.get(0).tick() != 0) {
                throw new IllegalStateException("波次需要在第 0 帧开始出怪");
            }
            return List.copyOf(spawns);
        }
    }
}
