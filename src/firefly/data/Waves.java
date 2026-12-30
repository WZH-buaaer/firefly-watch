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
        if (stage.trial()) return TrialWaves.plan(stage, wave);
        double factor = health(stage.id(), wave) * difficulty.healthFactor();
        Timeline timeline = new Timeline(stage.routes().size(), factor);
        switch (stage.id()) {
            case 1 -> meadow(timeline, wave);
            case 2 -> maple(timeline, wave);
            case 3 -> moon(timeline, wave);
            case 4 -> marsh(timeline, wave);
            case 5 -> garden(timeline, wave);
            case 6 -> canal(timeline, wave);
            case 7 -> rift(timeline, wave);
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
            case 4 -> 1.05 + 0.065 * n + 0.031 * n * n;
            case 5 -> 1.12 + 0.09 * n + 0.043 * n * n;
            case 6 -> 1.06 + 0.085 * n + 0.039 * n * n;
            case 7 -> 1.08 + 0.090 * n + 0.036 * n * n;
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
                t.north(75, 1, 1, DRUM);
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
                t.north(117, 1, 1, HEX);
                t.north(296, 22, 3, MOTH, BAT);
            }
            case 6 -> {
                t.north(0, 23, 2, SHELL, MOTH, DRUM);
                t.north(145, 1, 1, BOSS);
                t.north(168, 21, 3, HEX, SLIME, BAT, MOTH);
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
                t.south(9, 1, 1, DRUM);
                t.north(228, 24, 2, BAT);
            }
            case 3 -> {
                t.south(0, 42, 3, SHELL, SLIME);
                t.north(12, 40, 4, MOTH, BAT);
            }
            case 4 -> {
                t.north(0, 38, 3, SHELL, HEX, MOTH);
                t.south(10, 28, 3, DRUM, MOTH, BAT);
            }
            case 5 -> {
                t.south(0, 33, 3, SHELL, SHAMAN, SLIME);
                t.north(15, 32, 3, MOTH, MOTH, BAT);
            }
            case 6 -> {
                t.north(0, 30, 3, SHELL, SHAMAN, MOTH);
                t.south(10, 26, 3, DRUM, MOTH, BAT, BAT);
            }
            case 7 -> {
                t.north(0, 30, 4, MOTH, SHAMAN, SHELL);
                t.south(10, 30, 4, SHELL, HEX, BAT);
            }
            case 8 -> {
                t.north(0, 29, 2, SHELL, MOTH, SHAMAN);
                t.south(15, 28, 4, SLIME, SHELL, BAT);
                t.north(183, 1, 1, BOSS);
                t.north(211, 27, 3, DRUM, MOTH, BAT);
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
                t.north(18, 36, 3, DRUM, MOTH, BAT);
            }
            case 4 -> {
                t.north(0, 38, 3, SHELL, SHAMAN, SLIME);
                t.south(14, 36, 4, MOTH, BAT);
            }
            case 5 -> {
                t.south(0, 36, 3, SHELL, HEX, MOTH);
                t.north(15, 30, 5, MOTH, BAT);
            }
            case 6 -> {
                t.north(0, 30, 4, SHELL, BAT, BAT);
                t.south(12, 30, 3, MOTH, MOTH, SHAMAN);
            }
            case 7 -> {
                t.south(0, 29, 4, SHELL, SHAMAN, SLIME);
                t.north(15, 30, 4, DRUM, BAT, MOTH);
            }
            case 8 -> {
                t.north(0, 30, 4, SHELL, SHAMAN, MOTH);
                t.south(14, 30, 4, MOTH, HEX, BAT);
            }
            case 9 -> {
                t.north(0, 27, 5, SHELL, DRUM, BAT);
                t.south(12, 28, 5, MOTH, HEX, BAT);
            }
            case 10 -> {
                t.north(0, 31, 2, MOTH, SHAMAN, SHELL);
                t.south(10, 33, 2, SHELL, SHAMAN, MOTH);
                t.north(190, 1, 1, BOSS);
                t.south(214, 1, 1, BOSS);
                t.north(222, 27, 3, DRUM, MOTH);
                t.south(244, 27, 3, MOTH, HEX);
            }
            default -> throw new IllegalArgumentException("霜月双桥波次错误");
        }
    }

    /**
     * 沼泽的两条路线从不同方向汇入上方环道。前四波独立展示两种光环；
     * 中段加入治疗和飞行突袭，最后用错开的多批援军掩护首领。
     * 首领在战斗过程中召唤的影灵不在预设表中。
     */
    private static void marsh(Timeline t, int wave) {
        switch (wave) {
            case 1 -> {
                t.north(0, 45, 6, SLIME);
                t.south(22, 48, 6, SLIME);
            }
            case 2 -> {
                t.north(0, 36, 3, DRUM, SLIME, SLIME);
                t.south(19, 38, 4, SLIME, BAT);
            }
            case 3 -> {
                t.north(0, 33, 4, BAT, SLIME);
                t.south(4, 37, 3, SHELL, HEX, SLIME);
            }
            case 4 -> {
                t.north(0, 32, 4, MOTH, BAT, BAT);
                t.south(18, 33, 3, DRUM, SHELL, HEX);
            }
            case 5 -> {
                t.north(0, 36, 4, SHELL, SHAMAN, SLIME);
                t.south(23, 25, 4, DRUM, MOTH, SLIME);
            }
            case 6 -> {
                t.north(0, 29, 3, SHELL, HEX, MOTH, BAT);
                t.south(5, 34, 4, MOTH, SHAMAN, SHELL);
                t.south(176, 1, 1, BOSS);
            }
            case 7 -> {
                t.south(0, 26, 5, DRUM, SLIME, BAT);
                t.north(33, 29, 4, HEX, SHELL, SLIME);
            }
            case 8 -> {
                t.south(0, 25, 5, SHELL, HEX, SHAMAN);
                t.north(14, 28, 5, MOTH, BAT, DRUM);
            }
            case 9 -> {
                t.south(0, 32, 5, MOTH, SHAMAN, BAT);
                t.north(13, 28, 5, DRUM, MOTH, SHELL);
                t.north(131, 1, 1, BOSS);
            }
            case 10 -> {
                t.north(0, 31, 5, SHELL, HEX, MOTH);
                t.south(10, 29, 6, BAT, DRUM, SHELL);
            }
            case 11 -> {
                t.south(0, 24, 6, HEX, BAT, SHELL);
                t.north(35, 25, 6, SHAMAN, DRUM, MOTH);
            }
            case 12 -> {
                t.north(0, 28, 3, SHELL, DRUM, SHAMAN);
                t.south(15, 30, 3, MOTH, HEX, SHELL);
                t.north(126, 1, 1, BOSS);
                t.south(240, 1, 1, BOSS);
                t.north(290, 26, 3, HEX, MOTH, DRUM);
                t.south(320, 26, 3, SHAMAN, MOTH, SHELL);
            }
            default -> throw new IllegalArgumentException("紫雾沼泽波次错误");
        }
    }

    /** 前三波依次展示叠毒、冲锋和护盾。蛾皇第一次独自进场，最后一波有援军掩护。 */
    private static void garden(Timeline t, int wave) {
        switch (wave) {
            case 1 -> {
                t.north(0, 41, 6, SLIME);
                t.south(19, 39, 3, SLIME, SLIME);
                t.south(258, 46, 2, SHELL);
            }
            case 2 -> {
                t.north(0, 46, 3, RAM, SLIME);
                t.south(20, 33, 4, SHELL, BAT);
                t.north(275, 27, 3, BAT);
            }
            case 3 -> {
                t.south(0, 29, 3, SLIME, WICK, SHELL);
                t.north(20, 34, 3, RAM, SLIME, BAT);
            }
            case 4 -> {
                t.north(0, 24, 3, BAT, MOTH, WICK, BAT);
                t.south(20, 31, 3, SHELL, DRUM, RAM);
            }
            case 5 -> {
                t.north(0, 34, 3, RAM, SHAMAN, SHELL, WICK);
                t.south(14, 27, 4, MOTH, BAT, HEX);
            }
            case 6 -> {
                t.north(0, 1, 1, REGENT);
                t.south(130, 25, 3, SLIME, SHELL, SLIME);
                t.north(205, 31, 3, MOTH, BAT);
                t.south(355, 38, 3, RAM);
            }
            case 7 -> {
                t.south(0, 28, 4, RAM, DRUM, SHAMAN);
                t.north(12, 26, 4, HEX, WICK, BAT, MOTH);
            }
            case 8 -> {
                t.north(0, 28, 4, SHELL, WICK, RAM, HEX);
                t.south(20, 25, 5, DRUM, MOTH, BAT);
                t.south(196, 1, 1, BOSS);
            }
            case 9 -> {
                t.north(0, 24, 5, RAM, SHELL, SHAMAN);
                t.south(12, 22, 5, BAT, WICK, DRUM, MOTH);
                t.north(340, 19, 4, BAT);
            }
            case 10 -> {
                t.north(0, 28, 3, SHELL, RAM, WICK);
                t.south(12, 23, 3, MOTH, HEX, BAT);
                t.south(147, 1, 1, REGENT);
                t.north(273, 25, 3, DRUM, SHAMAN, RAM);
                t.south(310, 22, 3, MOTH, WICK, BAT, BAT);
            }
            default -> throw new IllegalArgumentException("蚀日花庭波次错误");
        }
    }

    /**
     * 水道三路按自上而下的顺序编号。首波延迟中路，让三队在西闸附近会合。
     * 飞行队绕过水闸，第五波起交替考验入弯处的拦截和弩炮的补漏时机。
     */
    private static void canal(Timeline t, int wave) {
        switch (wave) {
            case 1 -> {
                t.add(0, 0, 46, 5, SLIME);
                t.add(1, 56, 43, 3, SLIME, SHELL);
                t.add(2, 17, 46, 5, SLIME);
            }
            case 2 -> {
                t.add(0, 0, 44, 3, SLIME, RAM);
                t.add(1, 94, 34, 3, SLIME, BAT);
                t.add(2, 37, 40, 3, SHELL, SLIME);
            }
            case 3 -> {
                t.add(0, 0, 39, 3, MOTH, BAT);
                t.add(1, 32, 34, 3, DRUM, SHELL, SLIME);
                t.add(2, 48, 35, 3, BAT, MOTH);
            }
            case 4 -> {
                t.add(0, 0, 38, 3, SHELL, SHAMAN, SLIME);
                t.add(1, 110, 33, 3, WICK, SLIME);
                t.add(2, 16, 36, 3, RAM, HEX, BAT);
            }
            case 5 -> {
                t.add(0, 0, 32, 3, MOTH, DRUM, BAT);
                t.add(1, 58, 1, 1, BOSS);
                t.add(2, 22, 36, 3, SHELL, SHAMAN, RAM);
                t.add(1, 215, 33, 3, WICK, SHELL);
            }
            case 6 -> {
                t.add(0, 0, 31, 4, BAT, MOTH, BAT);
                t.add(1, 131, 32, 3, RAM, HEX);
                t.add(2, 86, 31, 4, MOTH, DRUM, BAT);
            }
            case 7 -> {
                t.add(0, 0, 34, 3, SHELL, SHAMAN, RAM);
                t.add(2, 14, 33, 3, RAM, WICK, SHELL);
                t.add(1, 160, 26, 4, DRUM, HEX, BAT);
            }
            case 8 -> {
                t.add(0, 0, 1, 1, REGENT);
                t.add(2, 64, 29, 4, SHELL, WICK, RAM);
                t.add(1, 126, 29, 4, BAT, MOTH);
                t.add(0, 228, 28, 3, DRUM, BAT, HEX);
            }
            case 9 -> {
                t.add(0, 0, 31, 4, RAM, DRUM, BAT);
                t.add(1, 105, 28, 4, SHAMAN, WICK, SHELL);
                t.add(2, 36, 28, 4, MOTH, BAT, HEX);
            }
            case 10 -> {
                t.add(2, 0, 1, 1, BOSS);
                t.add(0, 14, 25, 4, HEX, WICK, SHAMAN);
                t.add(1, 109, 25, 4, BAT, MOTH, BAT);
                t.add(2, 210, 27, 4, RAM, SHELL, DRUM);
            }
            case 11 -> {
                t.add(0, 0, 25, 4, RAM, WICK, SHELL);
                t.add(1, 118, 1, 1, REGENT);
                t.add(2, 38, 28, 4, MOTH, SHAMAN, HEX);
                t.add(1, 230, 24, 4, BAT, DRUM, MOTH);
                t.add(0, 414, 23, 3, RAM, BAT);
            }
            default -> throw new IllegalArgumentException("潮汐水道波次错误");
        }
    }

    /** 铁桥处密集交汇，首领由不同支路切入。尾波两位首领先后入场。 */
    private static void rift(Timeline t, int wave) {
        switch (wave) {
            case 1 -> {
                t.add(0, 0, 48, 5, SLIME);
                t.add(1, 63, 46, 2, SLIME, SHELL);
                t.add(2, 82, 46, 2, SHELL, SLIME);
                t.add(3, 20, 48, 5, SLIME);
            }
            case 2 -> {
                t.add(0, 0, 41, 3, RAM, SLIME);
                t.add(1, 46, 40, 2, BAT, MOTH);
                t.add(2, 76, 39, 2, MOTH, BAT);
                t.add(3, 21, 40, 3, SHELL, SLIME);
            }
            case 3 -> {
                t.add(3, 0, 35, 3, HEX, SHELL);
                t.add(2, 46, 40, 3, SLIME, SHAMAN);
                t.add(1, 83, 36, 3, DRUM, BAT);
                t.add(0, 115, 33, 3, WICK, RAM);
            }
            case 4 -> {
                t.add(1, 0, 30, 3, SHELL, SHAMAN);
                t.add(0, 110, 1, 1, BOSS);
                t.add(2, 90, 30, 3, RAM, HEX);
                t.add(3, 160, 25, 4, BAT, MOTH, BAT);
            }
            case 5 -> {
                t.add(1, 0, 26, 4, DRUM, BAT);
                t.add(2, 40, 26, 4, WICK, MOTH);
                t.add(0, 155, 34, 3, SHELL, RAM);
                t.add(3, 200, 32, 3, RAM, SHAMAN);
            }
            case 6 -> {
                t.add(3, 0, 1, 1, REGENT);
                t.add(0, 34, 31, 3, SHELL, DRUM, HEX);
                t.add(1, 76, 29, 3, SHAMAN, WICK, MOTH);
                t.add(2, 167, 27, 3, BAT, BAT, RAM);
            }
            case 7 -> {
                t.add(0, 0, 29, 3, RAM, WICK, SHELL);
                t.add(3, 34, 29, 3, SHELL, WICK, RAM);
                t.add(1, 125, 28, 4, SHAMAN, HEX);
                t.add(2, 162, 28, 4, DRUM, MOTH);
            }
            case 8 -> {
                t.add(2, 0, 1, 1, BOSS);
                t.add(1, 52, 27, 4, SHAMAN, RAM, WICK);
                t.add(0, 97, 26, 4, MOTH, BAT, DRUM);
                t.add(3, 143, 26, 4, HEX, SHELL, RAM);
            }
            case 9 -> {
                t.add(0, 0, 25, 4, DRUM, BAT, BAT);
                t.add(3, 35, 25, 4, BAT, WICK, MOTH);
                t.add(1, 180, 35, 4, SHAMAN, SHELL);
                t.add(2, 201, 33, 4, HEX, RAM);
            }
            case 10 -> {
                t.add(1, 0, 1, 1, BOSS);
                t.add(0, 48, 29, 4, RAM, WICK, SHELL);
                t.add(2, 126, 25, 4, MOTH, SHAMAN, HEX);
                t.add(3, 191, 28, 4, BAT, DRUM, BAT);
                t.add(1, 418, 22, 4, RAM);
            }
            case 11 -> {
                t.add(3, 0, 27, 4, RAM, DRUM, MOTH);
                t.add(2, 53, 28, 4, WICK, SHELL, SHAMAN);
                t.add(1, 114, 27, 4, MOTH, HEX, BAT);
                t.add(0, 166, 26, 4, WICK, BAT, RAM);
            }
            case 12 -> {
                t.add(3, 0, 1, 1, BOSS);
                t.add(2, 28, 30, 4, RAM, DRUM, SHELL);
                t.add(1, 114, 27, 4, SHAMAN, WICK, MOTH);
                t.add(0, 321, 1, 1, REGENT);
                t.add(0, 315, 25, 4, HEX, MOTH, BAT);
                t.add(3, 374, 24, 4, RAM, DRUM, BAT);
            }
            default -> throw new IllegalArgumentException("熔火裂谷波次错误");
        }
    }

    /** 把分组编队展开成事件列表，按时间稳定排序以固定同帧敌人的编号。 */
    static final class Timeline {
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

        void add(int route, int start, int gap, int repeat, EnemyType... pattern) {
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
