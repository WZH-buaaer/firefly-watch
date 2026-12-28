package firefly.data;

import java.util.ArrayList;
import java.util.List;

import static firefly.data.Mechanism.Kind.*;

/** 关卡图集。排在前面的路线从较高的入口出发，塔座与机关按录像索引排列。 */
public final class Atlas {
    private static final List<Stage> STAGES = List.of(
            meadow(), maple(), moon(), marsh(), garden(), canal(), rift());

    private Atlas() {
    }

    public static int size() {
        return STAGES.size();
    }

    public static Stage stage(int id) {
        if (id < 1 || id > STAGES.size()) {
            throw new IllegalArgumentException("未知关卡编号 " + id);
        }
        return STAGES.get(id - 1);
    }

    private static Stage meadow() {
        Route trail = new Route(points(
                -15, 438, 202, 438, 202, 168, 486, 168,
                486, 514, 748, 514, 748, 274, 935, 274));
        List<Point> slots = points(
                102, 314, 302, 276, 351, 80, 589, 214,
                339, 399, 117, 540, 240, 512, 608, 402,
                515, 610, 735, 608, 856, 410, 813, 179);
        return new Stage(1, "荧草小径", "守住蜿蜒的林间小路，弯道适合布塔。",
                List.of(trail), slots, 6, 190, 12);
    }

    private static Stage maple() {
        // 中段共用一段直道，离开直道后重新分流。
        Route north = new Route(points(
                -15, 176, 239, 176, 239, 341, 475, 341,
                475, 173, 744, 173, 744, 347, 935, 347));
        Route south = new Route(points(
                -15, 527, 239, 527, 239, 341, 475, 341,
                475, 517, 744, 517, 744, 347, 935, 347));
        List<Point> slots = points(
                105, 292, 142, 410, 143, 82, 138, 610,
                345, 212, 344, 462, 594, 347, 600, 252,
                607, 437, 612, 84, 611, 611, 843, 203, 836, 481);
        return new Stage(2, "枫糖溪谷", "两路怪物会在谷心合流，随后再次分开。",
                List.of(north, south), slots, 8, 240, 12);
    }

    private static Stage moon() {
        // 上路在十字路口向下穿越，下路则直穿路口后向上绕行。
        Route north = new Route(points(
                -15, 172, 323, 172, 323, 533, 714, 533, 714, 343, 935, 343));
        Route south = new Route(points(
                -15, 507, 129, 507, 129, 342, 497, 342,
                497, 148, 714, 148, 714, 343, 935, 343));
        List<Point> slots = points(
                93, 256, 219, 256, 209, 438, 90, 607,
                405, 222, 413, 444, 377, 89, 470, 609,
                570, 394, 587, 241, 816, 168, 818, 485,
                675, 610, 99, 84);
        return new Stage(3, "霜月双桥", "两条桥道十字交错，留意怪物的行进方向。",
                List.of(north, south), slots, 10, 255, 12);
    }

    /**
     * 两队在沼泽中央共用一段环路。上路从环路底部折返，穿过十字路口；
     * 下路则经东南角的小径抵达灯屋。两路入口分离，中段适合布置拦截线。
     */
    private static Stage marsh() {
        Route north = new Route(points(
                -15, 158, 718, 158, 718, 530, 413, 530,
                413, 346, 935, 346));
        Route south = new Route(points(
                -15, 530, 204, 530, 204, 346, 413, 346, 413, 158,
                718, 158, 718, 530, 872, 530, 872, 346, 935, 346));
        List<Point> slots = points(
                116, 253, 116, 438, 307, 254, 308, 438, 521, 251,
                627, 440, 822, 247, 797, 430, 510, 438, 627, 246,
                352, 80, 617, 78, 519, 616, 185, 620);
        return new Stage(4, "紫雾沼泽", "两队共用环路，守住东侧的交叉口。",
                List.of(north, south), slots, 12, 275, 12);
    }

    /** 花庭西侧只有一处短暂交汇。两路绕开日环，再沿东侧长廊反向穿行。 */
    private static Stage garden() {
        Route north = new Route(points(
                -15, 145, 125, 145, 125, 345, 290, 345, 290, 545,
                670, 545, 670, 145, 836, 145, 836, 345, 935, 345));
        Route south = new Route(points(
                -15, 545, 125, 545, 125, 345, 290, 345, 290, 145,
                670, 145, 670, 545, 836, 545, 836, 345, 935, 345));
        List<Point> slots = points(
                208, 240, 208, 450, 377, 236, 377, 454,
                582, 236, 582, 454, 754, 232, 754, 458, 754, 345,
                51, 255, 51, 435, 913, 218, 913, 472,
                210, 99, 210, 597, 394, 618, 564, 618);
        return new Stage(5, "蚀日花庭", "孢毒与棱光在此交汇，留住冰冻打断蛾皇。",
                List.of(north, south), slots, 10, 335, 12);
    }

    /** 上下两路共用西侧水闸的弯道，互换方向后再会合。中路沿水渠抄近道。 */
    private static Stage canal() {
        Route north = new Route(points(
                -15, 185, 295, 185, 295, 480, 555, 480, 555, 775,
                920, 775, 920, 480, 1335, 480));
        Route middle = new Route(points(
                -15, 480, 145, 480, 145, 330, 410, 330, 410, 480,
                745, 480, 745, 330, 1065, 330, 1065, 480, 1335, 480));
        Route south = new Route(points(
                -15, 775, 295, 775, 295, 480, 555, 480, 555, 185,
                920, 185, 920, 480, 1335, 480));
        List<Point> slots = points(
                476, 564, 486, 397, 652, 395, 1010, 560, 1155, 390,
                825, 568, 831, 682, 647, 680, 653, 265, 829, 260,
                216, 406, 212, 579, 391, 247, 383, 691, 211, 692,
                113, 273, 99, 590, 1011, 228, 1163, 250, 1007, 706,
                1270, 592, 1281, 362);
        List<Mechanism> devices = List.of(
                new Mechanism(SLUICE, new Point(365, 560)),
                new Mechanism(SLUICE, new Point(847, 408)),
                new Mechanism(BALLISTA, new Point(1170, 570)));
        return new Stage(6, "潮汐水道", "三路交错，开闸击退地面敌人，用弩炮守住出口。",
                List.of(north, middle, south), slots, 11, 390, 12, 1400, 966, devices);
    }

    /** 四路先两两合流，穿过中央铁桥后重新分成四路，最后沿东侧岩壁汇入灯屋。 */
    private static Stage rift() {
        Route north = new Route(points(
                -15, 190, 245, 190, 245, 305, 520, 305, 520, 555, 810, 555,
                810, 920, 1110, 920, 1110, 805, 1300, 805, 1300, 555, 1535, 555));
        Route upper = new Route(points(
                -15, 420, 390, 420, 390, 305, 520, 305, 520, 555, 810, 555,
                810, 685, 1110, 685, 1110, 805, 1300, 805, 1300, 555, 1535, 555));
        Route lower = new Route(points(
                -15, 690, 390, 690, 390, 805, 520, 805, 520, 555, 810, 555,
                810, 425, 1110, 425, 1110, 305, 1300, 305, 1300, 555, 1535, 555));
        Route south = new Route(points(
                -15, 920, 245, 920, 245, 805, 520, 805, 520, 555, 810, 555,
                810, 210, 1110, 210, 1110, 305, 1300, 305, 1300, 555, 1535, 555));
        List<Point> slots = points(
                433, 555, 605, 639, 719, 469, 717, 643, 905, 553,
                1210, 557, 1390, 638, 1215, 393, 1007, 322, 906, 320,
                908, 800, 1010, 800, 1004, 565, 1194, 904, 1406, 782,
                1398, 329, 629, 333, 636, 786, 420, 212, 430, 901,
                302, 548, 144, 329, 135, 793, 155, 563, 708, 906,
                704, 225);
        List<Mechanism> devices = List.of(
                new Mechanism(VOLCANO, new Point(602, 472)),
                new Mechanism(VOLCANO, new Point(1190, 726)),
                new Mechanism(BALLISTA, new Point(1385, 470)));
        return new Stage(7, "熔火裂谷", "四路争夺中央铁桥，让熔岩喷口覆盖密集敌群。",
                List.of(north, upper, lower, south), slots, 12, 420, 12, 1600, 1104, devices);
    }

    private static List<Point> points(int... xy) {
        if (xy.length % 2 != 0) {
            throw new IllegalArgumentException("坐标必须成对给出");
        }
        List<Point> result = new ArrayList<>();
        for (int i = 0; i < xy.length; i += 2) {
            result.add(new Point(xy[i], xy[i + 1]));
        }
        return List.copyOf(result);
    }
}
