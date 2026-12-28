package firefly.data;

import java.util.ArrayList;
import java.util.List;

/** 关卡图集。依次引入单路回折、双路合流、十字交汇和环形双向分流与日环对穿。 */
public final class Atlas {
    private static final List<Stage> STAGES = List.of(meadow(), maple(), moon(), marsh(), garden());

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
