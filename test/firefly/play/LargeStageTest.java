package firefly.play;

import firefly.data.Atlas;
import firefly.data.Difficulty;
import firefly.data.Mechanism;
import firefly.data.Point;
import firefly.data.Route;
import firefly.data.Spawn;
import firefly.data.Stage;
import firefly.data.Waves;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static firefly.data.Mechanism.Kind.*;

/** 校验扩展画布上的可用塔位、机关、不同入口与逐波出怪表。 */
public final class LargeStageTest {
    private LargeStageTest() {}

    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }

    private static double roadDistance(Stage stage, Point center) {
        return stage.routes().stream().flatMap(r -> r.points().stream())
                .mapToDouble(center::distance).min().orElseThrow();
    }

    private static void geometry(Stage stage, int width, int height, int lanes, int slots,
                                 Mechanism.Kind primary) {
        check(stage.width() == width && stage.height() == height, "大地图尺寸不符");
        check(stage.slots().size() == slots && stage.routes().size() == lanes, "路线或塔位数不符");
        Set<Point> entrances = new HashSet<>();
        for (Route route : stage.routes()) {
            check(entrances.add(route.at(0)), "入口重叠");
            check(route.at(route.length()).x() > 1000, "灯屋未使用扩展地图");
            for (Point sample : route.points()) {
                check(sample.y() >= 110 && sample.y() < height && sample.x() < width, "道路越界或遮挡首领栏");
            }
        }
        check(stage.slots().stream().anyMatch(p -> p.x() > 1000), "缺少东侧塔位");
        check(stage.slots().stream().anyMatch(p -> p.y() > 690), "缺少南侧塔位");
        for (Point slot : stage.slots()) {
            check(slot.y() >= 110 && roadDistance(stage, slot) < 160, "塔座无法覆盖道路 " + slot);
        }
        check(stage.mechanisms().stream().map(Mechanism::kind).toList()
                .equals(List.of(primary, primary, BALLISTA)), "机关顺序或类型不符");
        for (Mechanism device : stage.mechanisms()) {
            double distance = roadDistance(stage, device.center());
            check(device.center().y() >= 110 && distance >= 54 && distance < device.kind().radius(),
                    "机关压住道路或无法命中");
            check(stage.slots().stream().allMatch(p -> p.distance(device.center()) > 85),
                    "机关妨碍点选塔位");
        }
    }

    private static void timeline(Stage stage, int waves, int count) {
        check(stage.waves() == waves, "波数错误");
        int total = 0;
        for (int wave = 1; wave <= waves; wave++) {
            List<Spawn> easy = Waves.plan(stage, wave, Difficulty.NORMAL);
            List<Spawn> hard = Waves.plan(stage, wave, Difficulty.HARD);
            check(easy.size() == hard.size() && easy.get(0).tick() == 0, "出怪表为空或数量不同");
            total += easy.size();
            Set<Integer> lanes = new HashSet<>();
            int previous = 0;
            for (int i = 0; i < easy.size(); i++) {
                Spawn a = easy.get(i);
                Spawn b = hard.get(i);
                check(a.route() < stage.routes().size() && a.tick() >= previous, "路线越界或时间倒序");
                check(a.tick() == b.tick() && a.type() == b.type() && a.route() == b.route()
                        && a.hpFactor() < b.hpFactor(), "切换难度改变编队或未增强敌人");
                previous = a.tick();
                lanes.add(a.route());
            }
            check(lanes.size() == stage.routes().size(), "本波有空置入口 " + wave);
        }
        check(total == count, "出怪总数异常");
    }

    private static void reject(Stage template, int width, int height, List<Mechanism> devices) {
        try {
            new Stage(template.id(), template.name(), template.description(), template.routes(),
                    template.slots(), template.waves(), template.coins(), template.lives(),
                    width, height, devices);
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("错误地图通过了校验");
    }

    public static void main(String[] args) {
        for (int i = 1; i <= 5; i++) {
            Stage old = Atlas.stage(i);
            check(old.width() == 1000 && old.height() == 690 && old.mechanisms().isEmpty(),
                    "旧地图不应改变画布或附加机关");
        }
        Stage canal = Atlas.stage(6);
        Stage rift = Atlas.stage(7);
        geometry(canal, 1400, 966, 3, 22, SLUICE);
        geometry(rift, 1600, 1104, 4, 26, VOLCANO);
        timeline(canal, 11, 310);
        timeline(rift, 12, 393);
        reject(rift, Stage.MAX_WIDTH + 1, rift.height(), List.of());
        reject(rift, rift.width(), Stage.MAX_HEIGHT + 1, List.of());
        reject(canal, canal.width(), canal.height(), List.of(new Mechanism(SLUICE, canal.slots().get(0))));
        reject(canal, canal.width(), canal.height(), List.of(new Mechanism(SLUICE, canal.routes().get(0).at(230))));
        Mechanism same = rift.mechanisms().get(0);
        reject(rift, rift.width(), rift.height(), List.of(same, same));
        System.out.println("LargeStageTest passed: 7 stages, 48 new slots, 6 devices, 23 new waves");
    }
}
