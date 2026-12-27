package firefly.data;

/** 逻辑地图中的坐标。画面缩放不会改变坐标，也不会影响碰撞判断。 */
public record Point(double x, double y) {
    public Point {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("坐标必须是有限值");
        }
    }

    public double distance(Point other) {
        return StrictMath.hypot(other.x - x, other.y - y);
    }

    /** 在线段上取点，比例为 0 时取起点，1 时取终点。 */
    public Point toward(Point other, double ratio) {
        return new Point(x + (other.x - x) * ratio, y + (other.y - y) * ratio);
    }
}
