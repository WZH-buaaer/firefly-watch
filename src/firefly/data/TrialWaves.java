package firefly.data;

import java.util.List;
import firefly.data.Waves.Timeline;

import static firefly.data.EnemyType.*;

/** 五波独立编队。先按路线和帧数排队，再用每波的生命系数控制压力，避免连带改变金币。 */
final class TrialWaves {
    private TrialWaves() {}

    static List<Spawn> plan(Stage stage, int wave) {
        Trial trial = Trial.of(stage.id());
        int routes = stage.routes().size();
        Timeline t = switch (trial) {
            case HONEY -> new Timeline(routes, health(wave, 1.2, 1.5, 1.9, 2.4, 3.1));
            case SKY -> new Timeline(routes, health(wave, 1.2, 1.5, 1.8, 2.2, 2.7));
            case HOOF -> new Timeline(routes, health(wave, 1.1, 1.4, 1.8, 2.2, 2.6));
            case VAULT -> new Timeline(routes, health(wave, 1.4, 1.6, 1.8, 2.0, 2.2));
            case ECLIPSE -> new Timeline(routes, health(wave, 1.3, 1.7, 2.1, 2.7, 3.1));
            case FLOOD -> new Timeline(routes, health(wave, 1.4, 1.9, 2.5, 3.2, 4.0));
            case BEACONS -> new Timeline(routes, health(wave, 1.6, 2.1, 2.8, 3.6, 4.2));
        };
        switch (trial) {
            case HONEY -> honey(t, wave);
            case SKY -> sky(t, wave);
            case HOOF -> hoof(t, wave);
            case VAULT -> vault(t, wave);
            case ECLIPSE -> eclipse(t, wave);
            case FLOOD -> flood(t, wave);
            case BEACONS -> beacons(t, wave);
        }
        return t.finish();
    }

    private static double health(int wave, double... factors) {
        return factors[wave - 1];
    }

    /** 短间隔果冻团，由战鼓加速、菌灵治疗，考验四座塔之间的配合。 */
    private static void honey(Timeline t, int wave) {
        switch (wave) {
            case 1 -> {
                t.north(0, 13, 7, SLIME);
                t.north(138, 11, 8, SLIME);
            }
            case 2 -> {
                t.north(0, 13, 3, DRUM, SLIME, SLIME, SLIME);
                t.north(215, 10, 8, SLIME);
            }
            case 3 -> {
                t.north(0, 18, 3, SHELL, SLIME, SHAMAN, SLIME);
                t.north(249, 11, 3, DRUM, SLIME, SLIME);
            }
            case 4 -> {
                t.north(0, 16, 4, SLIME, HEX, SLIME, SHELL);
                t.north(292, 12, 3, SLIME, WICK, SLIME);
            }
            case 5 -> {
                t.north(0, 14, 3, SHELL, SLIME, DRUM, SLIME);
                t.north(190, 1, 1, BOSS);
                t.north(220, 11, 4, SLIME, SLIME, SHAMAN, SLIME);
            }
        }
    }

    /** 全部是飞行单位。月光蛾先行消耗攻击，后发的蝙蝠会在合流处追上。 */
    private static void sky(Timeline t, int wave) {
        switch (wave) {
            case 1 -> {
                t.north(0, 35, 7, BAT);
                t.south(17, 35, 7, BAT);
            }
            case 2 -> {
                t.south(0, 39, 6, MOTH);
                t.north(58, 22, 10, BAT);
            }
            case 3 -> {
                t.north(0, 27, 5, MOTH, BAT);
                t.south(15, 28, 5, BAT, MOTH);
            }
            case 4 -> {
                t.north(0, 31, 8, MOTH);
                t.south(0, 31, 8, MOTH);
                t.north(280, 10, 6, BAT);
                t.south(299, 10, 6, BAT);
            }
            case 5 -> {
                t.south(0, 1, 1, REGENT);
                t.north(56, 24, 5, MOTH, BAT, BAT);
                t.south(95, 28, 5, MOTH, BAT);
            }
        }
    }

    /** 地面重甲沿双桥压入，南北两线轮换冲锋。 */
    private static void hoof(Timeline t, int wave) {
        switch (wave) {
            case 1 -> {
                t.north(0, 44, 5, SHELL);
                t.south(25, 51, 3, RAM, SLIME);
            }
            case 2 -> {
                t.north(0, 41, 3, RAM, DRUM);
                t.south(48, 35, 4, SHELL, SLIME);
            }
            case 3 -> {
                t.south(0, 36, 3, SHELL, RAM, SHAMAN);
                t.north(72, 29, 4, SHELL, HEX);
            }
            case 4 -> {
                t.north(0, 35, 4, RAM, WICK, SHELL);
                t.south(90, 35, 3, DRUM, RAM, SHAMAN);
            }
            case 5 -> {
                t.north(0, 30, 4, SHELL, HEX, RAM);
                t.south(33, 33, 4, RAM, DRUM, SHELL);
                t.south(201, 1, 1, BOSS);
            }
        }
    }

    /** 没有击杀收入，首波就能布置主力，各波轮换防空、破甲和控制需求。 */
    private static void vault(Timeline t, int wave) {
        switch (wave) {
            case 1 -> {
                t.north(0, 29, 4, SHELL, SLIME);
                t.south(25, 31, 4, DRUM, BAT);
            }
            case 2 -> {
                t.south(0, 30, 4, MOTH, WICK, BAT);
                t.north(76, 23, 5, BAT, MOTH);
            }
            case 3 -> {
                t.north(0, 33, 4, RAM, WICK, SLIME);
                t.south(38, 38, 4, HEX, SHELL);
            }
            case 4 -> {
                t.south(0, 31, 4, RAM, SHAMAN, DRUM);
                t.north(61, 27, 4, MOTH, BAT, HEX);
            }
            case 5 -> {
                t.south(0, 1, 1, BOSS);
                t.south(50, 29, 4, RAM, HEX, SHELL);
                t.north(142, 24, 5, DRUM, SHAMAN, BAT);
            }
        }
    }

    /** 先用灯芯灵和治疗组引出沉默需求，最后两位蛾皇错开入场。 */
    private static void eclipse(Timeline t, int wave) {
        switch (wave) {
            case 1 -> {
                t.north(0, 35, 4, WICK, SLIME);
                t.south(28, 31, 4, SHELL, DRUM);
            }
            case 2 -> {
                t.south(0, 25, 4, MOTH, BAT, WICK);
                t.north(34, 30, 3, RAM, SHELL, SHAMAN);
            }
            case 3 -> {
                t.north(0, 29, 4, DRUM, RAM, WICK);
                t.south(29, 25, 4, SLIME, SHAMAN, HEX);
            }
            case 4 -> {
                t.south(0, 24, 5, RAM, WICK, SHELL);
                t.north(62, 24, 5, MOTH, HEX, DRUM);
            }
            case 5 -> {
                t.north(0, 1, 1, REGENT);
                t.south(52, 24, 4, WICK, MOTH, BAT);
                t.south(230, 1, 1, REGENT);
                t.north(275, 24, 4, DRUM, RAM, HEX);
            }
        }
    }

    /** 形成西闸汇流后再从中路派出援军，第二次开闸与启用东闸均可行。 */
    private static void flood(Timeline t, int wave) {
        switch (wave) {
            case 1 -> {
                t.add(0, 0, 38, 3, SLIME, RAM);
                t.add(2, 14, 36, 3, SHELL, SLIME);
                t.add(1, 80, 29, 4, SLIME, DRUM);
            }
            case 2 -> {
                t.add(2, 0, 35, 4, RAM, SHELL);
                t.add(0, 29, 31, 4, SHELL, SHAMAN);
                t.add(1, 140, 28, 5, MOTH, BAT);
            }
            case 3 -> {
                t.add(0, 0, 27, 4, DRUM, WICK, SLIME);
                t.add(2, 39, 28, 3, RAM, HEX, SHELL);
                t.add(1, 163, 24, 3, SHAMAN, MOTH, RAM);
            }
            case 4 -> {
                t.add(1, 0, 1, 1, BOSS);
                t.add(2, 30, 27, 4, DRUM, BAT, MOTH);
                t.add(0, 90, 29, 4, SHELL, WICK, HEX);
                t.add(1, 320, 22, 4, RAM, SHAMAN);
            }
            case 5 -> {
                t.add(0, 0, 1, 1, BOSS);
                t.add(2, 19, 1, 1, BOSS);
                t.add(1, 53, 25, 5, MOTH, WICK, BAT);
                t.add(0, 181, 27, 4, DRUM, HEX, RAM);
                t.add(2, 215, 24, 4, RAM, SHAMAN, SHELL);
            }
        }
    }

    /** 四路轮流冲击铁桥，最终两对首领交叉入场。 */
    private static void beacons(Timeline t, int wave) {
        switch (wave) {
            case 1 -> {
                t.add(0, 0, 37, 3, SHELL, SLIME);
                t.add(3, 19, 37, 3, SLIME, RAM);
                t.add(1, 85, 31, 3, BAT, DRUM);
                t.add(2, 112, 32, 3, WICK, MOTH);
            }
            case 2 -> {
                t.add(1, 0, 32, 4, RAM, WICK);
                t.add(2, 38, 33, 4, HEX, SHELL);
                t.add(0, 98, 31, 4, BAT, MOTH);
                t.add(3, 173, 30, 4, DRUM, SHAMAN);
            }
            case 3 -> {
                t.add(0, 0, 29, 4, RAM, DRUM, SLIME);
                t.add(3, 20, 31, 4, SHELL, SHAMAN, WICK);
                t.add(1, 213, 24, 4, MOTH, HEX);
                t.add(2, 242, 23, 4, WICK, BAT);
            }
            case 4 -> {
                t.add(3, 0, 25, 4, RAM, WICK, SHELL);
                t.add(0, 52, 26, 4, HEX, SHAMAN, RAM);
                t.add(2, 136, 24, 4, MOTH, DRUM, BAT);
                t.add(1, 198, 26, 4, BAT, WICK, MOTH);
            }
            case 5 -> {
                t.add(0, 0, 1, 1, BOSS);
                t.add(3, 35, 1, 1, REGENT);
                t.add(2, 85, 24, 3, SHELL, DRUM, HEX);
                t.add(1, 105, 24, 3, WICK, MOTH, BAT);
                t.add(1, 271, 1, 1, REGENT);
                t.add(2, 309, 1, 1, BOSS);
                t.add(3, 350, 25, 3, SHAMAN, RAM, WICK);
                t.add(0, 375, 25, 3, DRUM, HEX, BAT);
            }
        }
    }
}
