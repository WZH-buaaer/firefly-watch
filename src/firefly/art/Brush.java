package firefly.art;

import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayDeque;

/** 局部坐标下的矢量画笔。颜色常量用 RGB 表示，透明度独立设置。 */
final class Brush {
    static final int INK = 0x101D32;
    static final int GOLD = 0xFFC863;
    static final int LIGHT = 0xFFF6CC;
    final Graphics2D g;
    private final ArrayDeque<AffineTransform> transforms = new ArrayDeque<>();

    Brush(Graphics2D original) {
        g = (Graphics2D) original.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    void dispose() {
        g.dispose();
    }

    void push(double x, double y, double size) {
        transforms.push(g.getTransform());
        g.translate(x, y);
        g.scale(size, size);
    }

    void pop() {
        g.setTransform(transforms.pop());
    }

    void mirror() {
        g.scale(-1, 1);
    }

    void rotate(double radians) {
        g.rotate(radians);
    }

    static Color alpha(int color, int value) {
        return new Color((value << 24) | (color & 0xffffff), true);
    }

    static int mix(int first, int second, double t) {
        int r = (int) ((first >> 16 & 255) * (1 - t) + (second >> 16 & 255) * t);
        int g = (int) ((first >> 8 & 255) * (1 - t) + (second >> 8 & 255) * t);
        int b = (int) ((first & 255) * (1 - t) + (second & 255) * t);
        return (r << 16) + (g << 8) + b;
    }

    void glow(double x, double y, double radius, int rgb, int strength) {
        Color[] stops = { alpha(rgb, strength), alpha(rgb, strength / 3), alpha(rgb, 0) };
        g.setPaint(new RadialGradientPaint((float) x, (float) y, (float) radius,
                new float[] {0, 0.48f, 1}, stops));
        g.fill(oval(x, y, radius, radius));
    }

    void fill(Shape shape, int color) {
        g.setColor(new Color(color));
        g.fill(shape);
    }

    void wash(Shape shape, int color, int amount) {
        g.setColor(alpha(color, amount));
        g.fill(shape);
    }

    void stroke(Shape shape, int color, double width) {
        g.setColor(new Color(color));
        g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
    }

    void solid(Shape shape, int color, double width) {
        fill(shape, color);
        stroke(shape, INK, width);
    }

    void stroke(double x, double y, double endX, double endY, int color, double width) {
        stroke(new Line2D.Double(x, y, endX, endY), color, width);
    }

    static Shape oval(double x, double y, double rx, double ry) {
        return new Ellipse2D.Double(x - rx, y - ry, rx * 2, ry * 2);
    }

    void spot(double x, double y, double radius, int color) {
        fill(oval(x, y, radius, radius), color);
    }

    void star(double x, double y, double radius, int color) {
        push(x, y, radius);
        fill(poly(0, -1.3, .24, -.3, 1, 0, .24, .3, 0, 1.3, -.24, .3, -1, 0, -.24, -.3), color);
        pop();
    }

    static Path2D poly(double x, double y, double... points) {
        Path2D p = new Path2D.Float();
        p.moveTo(x, y);
        for (int i = 0; i < points.length; i += 2) {
            p.lineTo(points[i], points[i + 1]);
        }
        p.closePath();
        return p;
    }

    /** 将每组四个数作为二次贝塞尔曲线的控制点和终点。 */
    static Path2D curve(double x, double y, double... controls) {
        Path2D p = new Path2D.Float();
        p.moveTo(x, y);
        for (int i = 0; i < controls.length; i += 4) {
            p.quadTo(controls[i], controls[i + 1], controls[i + 2], controls[i + 3]);
        }
        return p;
    }
}
