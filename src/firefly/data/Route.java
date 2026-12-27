package firefly.data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 将关卡草图中的拐点转换为圆滑折线，记录每个采样点到入口的累计路程。
 * 地图绘制与怪物移动共用同一组采样点，保证怪物走在可见道路上。
 */
public final class Route {
    private static final double CORNER_CUT = 82;
    private static final double STEP = 5;
    private final List<Point> points;
    private final double[] prefix;

    public Route(List<Point> anchors) {
        Objects.requireNonNull(anchors);
        if (anchors.size() < 2) {
            throw new IllegalArgumentException("路线至少需要起点和终点");
        }
        List<Point> line = new ArrayList<>();
        line.add(anchors.get(0));
        for (int i = 1; i < anchors.size(); i++) {
            Point from = anchors.get(i - 1);
            Point corner = anchors.get(i);
            if (from.equals(corner)) {
                throw new IllegalArgumentException("路线中有重复的相邻拐点");
            }
            if (i == anchors.size() - 1) {
                appendLine(line, corner);
                break;
            }
            Point to = anchors.get(i + 1);
            // 各边最多裁去 45%，为相邻转弯留出空间。
            double entry = Math.min(CORNER_CUT, from.distance(corner) * 0.45);
            double exit = Math.min(CORNER_CUT, corner.distance(to) * 0.45);
            if (exit == 0 || entry == 0) {
                throw new IllegalArgumentException("相邻拐点间距为零");
            }
            Point a = corner.toward(from, entry / from.distance(corner));
            Point b = corner.toward(to, exit / corner.distance(to));
            appendLine(line, a);
            appendBend(line, a, corner, b);
        }
        points = List.copyOf(line);
        prefix = new double[points.size()];
        for (int i = 1; i < prefix.length; i++) {
            prefix[i] = prefix[i - 1] + points.get(i - 1).distance(points.get(i));
        }
    }

    private static void appendLine(List<Point> line, Point end) {
        Point start = line.get(line.size() - 1);
        int count = (int) Math.ceil(start.distance(end) / STEP);
        for (int i = 1; i <= count; i++) {
            line.add(start.toward(end, (double) i / count));
        }
    }

    /** 二次贝塞尔曲线。用两次线性插值计算，切线方向与两侧直路一致。 */
    private static void appendBend(List<Point> line, Point a, Point control, Point b) {
        double longestSide = Math.max(a.distance(control), control.distance(b));
        int count = (int) Math.ceil(2 * longestSide / STEP);
        for (int i = 1; i <= count; i++) {
            double t = (double) i / count;
            Point left = a.toward(control, t);
            Point right = control.toward(b, t);
            line.add(left.toward(right, t));
        }
    }

    public List<Point> points() {
        return points;
    }

    public double length() {
        return prefix[prefix.length - 1];
    }

    /** 按路程查找位置。用二分查找避免每次移动都从入口重新遍历。 */
    public Point at(double distance) {
        if (Double.isNaN(distance)) {
            throw new IllegalArgumentException("路程不能为 NaN");
        }
        if (distance <= 0) {
            return points.get(0);
        }
        if (distance >= length()) {
            return points.get(points.size() - 1);
        }
        int i = Arrays.binarySearch(prefix, distance);
        if (i >= 0) {
            return points.get(i);
        }
        int right = -i - 1;
        int left = right - 1;
        double ratio = (distance - prefix[left]) / (prefix[right] - prefix[left]);
        return points.get(left).toward(points.get(right), ratio);
    }
}
