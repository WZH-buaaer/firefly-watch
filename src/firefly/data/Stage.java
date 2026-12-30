package firefly.data;

import java.util.List;

/**
 * 一章关卡的只读配置。地图在载入时检查一次，防止塔座挡路或终点错位。
 * 路程单位为逻辑像素，关卡编号从 1 开始，塔座和路线索引从 0 开始。
 */
public record Stage(int id, String name, String description, List<Route> routes,
                    List<Point> slots, int waves, int coins, int lives,
                    int width, int height, List<Mechanism> mechanisms, boolean trial) {
    public static final int MAX_WIDTH = 1600;
    public static final int MAX_HEIGHT = 1104;

    /** 保留常规地图的构造方式，试炼共用同一套道路、塔座和机关。 */
    public Stage(int id, String name, String description, List<Route> routes,
                 List<Point> slots, int waves, int coins, int lives,
                 int width, int height, List<Mechanism> mechanisms) {
        this(id, name, description, routes, slots, waves, coins, lives, width, height, mechanisms, false);
    }

    /** 旧版地图沿用原有画布和塔座坐标，不附加机关。 */
    public Stage(int id, String name, String description, List<Route> routes,
                 List<Point> slots, int waves, int coins, int lives) {
        this(id, name, description, routes, slots, waves, coins, lives, 1000, 690, List.of());
    }

    public Stage {
        routes = List.copyOf(routes);
        slots = List.copyOf(slots);
        mechanisms = List.copyOf(mechanisms);
        if (width < 1 || height < 1 || width > MAX_WIDTH || height > MAX_HEIGHT) {
            throw new IllegalArgumentException("地图尺寸超出范围");
        }
        if (id < 1 || waves < 1 || coins < 0 || lives < 1 || name.isBlank()) {
            throw new IllegalArgumentException("关卡基础参数错误");
        }
        if (routes.isEmpty() || slots.isEmpty()) {
            throw new IllegalArgumentException("关卡缺少入口或塔座");
        }
        Point home = routes.get(0).at(routes.get(0).length());
        for (Route route : routes) {
            if (home.distance(route.at(route.length())) > 0.01) {
                throw new IllegalArgumentException("各条路线必须共用灯屋终点");
            }
        }
        for (int i = 0; i < slots.size(); i++) {
            Point slot = slots.get(i);
            if (slot.x() < 40 || slot.y() < 45 || slot.x() > width - 40 || slot.y() > height - 45
                    || slot.distance(home) < 98) {
                throw new IllegalArgumentException("塔座超出范围或挡住灯屋 " + slot);
            }
            for (int j = 0; j < i; j++) {
                if (slot.distance(slots.get(j)) < 86) {
                    throw new IllegalArgumentException("塔座间距过小 " + slot);
                }
            }
            for (Route route : routes) {
                for (Point sample : route.points()) {
                    if (slot.distance(sample) < 68) {
                        throw new IllegalArgumentException("塔座挡住道路 " + slot);
                    }
                }
            }
        }
        for (int i = 0; i < mechanisms.size(); i++) {
            Point center = mechanisms.get(i).center();
            if (center.x() < 40 || center.y() < 45 || center.x() > width - 40
                    || center.y() > height - 45 || center.distance(home) < 98) {
                throw new IllegalArgumentException("机关超出范围或挡住灯屋 " + center);
            }
            for (Point slot : slots) {
                if (slot.distance(center) <= 85) {
                    throw new IllegalArgumentException("机关离塔座过近 " + center);
                }
            }
            for (int j = 0; j < i; j++) {
                if (center.distance(mechanisms.get(j).center()) <= 85) {
                    throw new IllegalArgumentException("机关间距过小 " + center);
                }
            }
            for (Route route : routes) {
                for (Point sample : route.points()) {
                    if (center.distance(sample) < 54) {
                        throw new IllegalArgumentException("机关挡住道路 " + center);
                    }
                }
            }
        }
    }
}
