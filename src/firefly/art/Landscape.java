package firefly.art;

import firefly.data.Point;
import firefly.data.Route;
import firefly.data.Stage;

import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static firefly.art.Brush.*;

/** 只在首次加载关卡时绘制。场景种子与战斗随机数独立。 */
final class Landscape {
    private final Stage stage;
    private final Grove.Palette c;
    private final Random random;
    private final Point end;
    private final List<Point> trail = new ArrayList<>();

    Landscape(Stage stage) {
        this.stage = stage;
        c = Grove.colors(stage.id());
        random = new Random(44397L + stage.id());
        end = stage.routes().get(0).at(Double.POSITIVE_INFINITY);
        for (Route route : stage.routes()) {
            trail.addAll(route.points());
        }
    }

    BufferedImage image(Lantern house) {
        BufferedImage picture = new BufferedImage(stage.width(), stage.height(), BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = picture.createGraphics();
        Brush p = new Brush(graphics);
        graphics.dispose();
        if (stage.id() == 7) {
            FireRift.ground(p, stage, random);
        } else if (stage.id() == 6) {
            Tideway.ground(p, stage, random);
        } else if (stage.id() == 5) {
            FlowerCourt.garden(p, random);
        } else if (stage.id() == 4) {
            MoonMarsh.water(p, random);
        } else {
            grass(p);
            if (stage.id() > 1) creek(p);
        }
        road(p);
        if (stage.id() == 2) {
            bridge(p, 388, 341);
        } else if (stage.id() == 3) {
            bridge(p, 610, 148);
            bridge(p, 610, 533);
        }
        if (stage.id() <= 5) trees(p);
        if (stage.id() == 4) MoonMarsh.mist(p, random);
        twilight(p);
        for (Route route : stage.routes()) {
            Point origin = route.at(0);
            lamp(p, 23, (int) origin.y() - 39);
        }
        p.glow(end.x(), end.y() - 7, 100, house.light, 141);
        p.push((int) end.x(), (int) end.y() - 16, 136.0 / 256);
        house.draw(p);
        p.pop();
        if (stage.id() <= 5) lights(p);
        p.dispose();
        return picture;
    }

    /** 边缘的冷色阴影使中央可操作区域更突出。 */
    private void twilight(Brush p) {
        int w = stage.width(), h = stage.height();
        for (int edge : new int[]{0, h}) {
            int inner = edge == 0 ? 86 : h - 96;
            p.g.setPaint(new GradientPaint(0, edge, alpha(0x091432, 155),
                    0, inner, alpha(0x091432, 0)));
            p.g.fillRect(0, Math.min(edge, inner), w, Math.abs(edge - inner));
        }
        for (int edge : new int[]{0, w}) {
            int inner = edge == 0 ? 63 : w - 63;
            p.g.setPaint(new GradientPaint(edge, 0, alpha(0x091432, 108),
                    inner, 0, alpha(0x091432, 0)));
            p.g.fillRect(Math.min(edge, inner), 0, Math.abs(edge - inner), h);
        }
    }

    private void lamp(Brush p, int x, int y) {
        p.push(x, y, 1);
        p.wash(oval(0, 0, 15, 4), INK, 170);
        p.stroke(0, 0, 0, -40, INK, 9);
        p.stroke(0, -1, 0, -40, 0x9B594D, 4);
        p.stroke(-6, -35, 22, -35, INK, 8);
        p.stroke(-6, -35, 22, -35, 0xD49254, 4);
        p.stroke(17, -33, 17, -24, INK, 3);
        p.solid(poly(17, -28, 25, -22, 23, -11, 17, -8, 11, -11, 9, -22), GOLD, 3);
        p.stroke(10, -22, 24, -22, INK, 2.5);
        p.glow(17, -17, 38, 0xFFAA39, 187);
        p.star(17, -16, 4.5, LIGHT);
        p.pop();
    }

    private void grass(Brush p) {
        p.fill(oval(500, 345, 900, 700), c.floor());
        p.glow(485, 358, 570, c.grass(), 200);
        for (int i = 0; i < 800; i++) {
            double x = random.nextInt(1000);
            double y = random.nextInt(690);
            double r = 10 + random.nextDouble() * 49;
            p.wash(oval(x, y, r, r * .51), i % 2 == 0 ? c.shade() : c.grass(), 24);
        }
        for (int i = 0; i < 2350; i++) {
            double x = random.nextInt(1000);
            double y = random.nextInt(690);
            int ink = random.nextBoolean() ? c.rim() : c.shade();
            if (i % 5 == 0) {
                p.wash(poly(x, y, x - 3, y - 6, x + 1, y - 3, x + 5, y - 8,
                        x + 4, y - 1, x + 9, y - 4, x + 6, y + 1), ink, 61);
            } else {
                p.wash(oval(x, y, 1 + random.nextInt(4), 1.7), ink, 50);
            }
        }
    }

    private int channelX(double y) {
        if (stage.id() == 2) {
            return 388 + (int) (42 * Math.sin((y - 341) / 66) * Math.sin((y - 341) / 95));
        }
        return 610 + (int) (42 * Math.sin((y - 148) * Math.PI / 385));
    }

    private void creek(Brush p) {
        Path2D stream = new Path2D.Double();
        stream.moveTo(channelX(-10), -10);
        for (int y = -10; y <= 700; y += 5) {
            stream.lineTo(channelX(y), y);
        }
        p.stroke(stream, c.shade(), 67);
        p.stroke(stream, c.soil(), 62);
        p.stroke(stream, 0x193954, 54);
        p.stroke(stream, 0x235879, 48);
        p.stroke(stream, 0x347B91, 32);
        for (int i = 0; i < 160; i++) {
            int y = random.nextInt(690);
            int x = channelX(y) + random.nextInt(40) - 20;
            p.wash(oval(x, y, 2 + random.nextInt(10), 1.2), 0xA3F3FA, 95);
        }
    }

    private void bridge(Brush p, int x, int y) {
        p.push(x, y, 1);
        for (int i = -4; i <= 4; i++) {
            int dx = i * 10;
            p.solid(poly(dx - 5, -30, dx + 5, -30, dx + 5, 30, dx - 5, 30),
                    i % 2 == 0 ? 0xBE7252 : 0xD8915D, 1.7);
            p.stroke(dx - 3, -29, dx - 3, 27, 0xF2AA66, 1.8);
            int start = (int) (11 * Math.sin(i * 45));
            p.stroke(dx + 1, start - 7, dx + 1, start + 7, 0xA45745, 1.5);
            p.spot(dx, -23, 1.4, 0x683843);
            p.spot(dx, 23, 1.4, 0x683843);
        }
        for (int dy = -30; dy <= 30; dy += 60) {
            p.stroke(-44, dy, 44, dy, INK, 10);
            p.stroke(-44, dy, 44, dy, 0x97544A, 6);
            for (int dx = -43; dx <= 43; dx += 43) {
                p.solid(oval(dx, dy, 6, 6), 0xE19861, 2.4);
                p.spot(dx - 1, dy - 1, 2.7, GOLD);
            }
        }
        p.pop();
    }

    private void road(Brush p) {
        Path2D lanes = new Path2D.Double();
        for (Route route : stage.routes()) {
            Point start = route.at(0);
            lanes.moveTo(start.x(), start.y());
            for (Point q : route.points()) lanes.lineTo(q.x(), q.y());
        }
        // 先合并路径再描边，避免相交路段出现多余的边线。
        if (stage.id() == 6 || stage.id() == 7) {
            causeway(p, lanes);
        } else {
            p.stroke(lanes, mix(c.grass(), c.floor(), .32), 87);
        }
        p.stroke(lanes, c.shade(), 74);
        p.stroke(lanes, mix(c.soil(), c.shade(), .45), 69);
        p.stroke(lanes, c.soil(), 64);
        p.stroke(lanes, mix(c.sand(), c.soil(), .30), 57);
        p.stroke(lanes, c.sand(), 50);
        if (stage.id() == 5) FlowerCourt.paving(p, lanes, random);
        if (stage.id() == 6 || stage.id() == 7) {
            paving(p, lanes);
            if (stage.id() == 6) Tideway.bridges(p);
            else FireRift.bridge(p);
        }
        List<Point> marks = new ArrayList<>();
        for (Route route : stage.routes()) {
            for (int i = 3; stage.id() <= 5 && i < route.length(); i += 6) {
                Point pos = route.at(i);
                Point next = route.at(i + 1);
                p.push(pos.x(), pos.y(), 1);
                p.rotate(Math.atan2(next.y() - pos.y(), next.x() - pos.x()));
                pebbles(p);
                p.pop();
            }
            for (int i = 49; i < route.length() - 82; i += 202) {
                Point pos = route.at(i);
                if (marks.stream().anyMatch(m -> m.distance(pos) < 90)) continue;
                marks.add(pos);
                Point next = route.at(i + 3);
                p.push(pos.x(), pos.y(), i == 49 ? 1.2 : .85);
                p.rotate(Math.atan2(next.y() - pos.y(), next.x() - pos.x()));
                for (int dx : new int[] {-7, 3}) {
                    Shape chevron = poly(dx - 3, -10, dx + 5, 0, dx - 3, 10,
                            dx - 9, 10, dx - 1, 0, dx - 9, -10);
                    if (stage.id() == 6 || stage.id() == 7) {
                        p.stroke(chevron, stage.id() == 6 ? 0xC68E66 : 0x604C63, 2.5);
                        p.wash(chevron, LIGHT, i == 49 ? 250 : 202);
                    } else p.wash(chevron, LIGHT, i == 49 ? 230 : 147);
                }
                p.pop();
            }
        }
    }

    /** 大图的石路带立面，所有分叉一次描边，在合流处不会产生接缝。 */
    private void causeway(Brush p, Shape lanes) {
        boolean canal = stage.id() == 6;
        p.push(0,9,1);
        p.stroke(lanes, c.shade(), 85);
        p.stroke(lanes, canal ? 0x486880 : 0x372943, 78);
        p.pop();
        p.stroke(lanes, c.shade(), 84);
        p.stroke(lanes, canal ? 0xBAD1C8 : 0xE48150, 79);
        p.stroke(lanes, canal ? 0x799397 : 0x654055, 76);
    }

    private void paving(Brush p, Shape lanes) {
        Brush surface = new Brush(p.g);
        surface.g.clip(new java.awt.BasicStroke(51, java.awt.BasicStroke.CAP_ROUND,
                java.awt.BasicStroke.JOIN_ROUND).createStrokedShape(lanes));
        for (int y=0; y<stage.height(); y+=22) {
            for (int x=(y/22%2)*18-36; x<stage.width(); x+=36) {
                int inset = random.nextInt(4);
                surface.wash(poly(x,y+5,x+4,y,x+30-inset,y,x+34,y+3,x+34,y+17,
                        x+30,y+20,x+4,y+20,x,y+16), random.nextBoolean() ? INK : LIGHT, 27);
                surface.wash(poly(x+3,y+17,x+31,y+17,x+29,y+20,x+5,y+20), c.shade(), 47);
                if (inset==1) surface.wash(oval(x+6,y+6,4,1.3),LIGHT,82);
            }
        }
        surface.dispose();
    }

    private void pebbles(Brush p) {
        int dy = random.nextInt(46) - 23;
        int rx = 1 + random.nextInt(5);
        p.wash(oval(0, dy, rx, rx * .66), random.nextBoolean() ? c.soil() : LIGHT, 53);
        if (random.nextDouble() < .41) {
            p.wash(oval(0, random.nextBoolean() ? 28 : -28,
                    2 + random.nextInt(4), 2.4), c.shade(), 60);
        }
        if (random.nextDouble() < .22) {
            int y = random.nextInt(29) - 14;
            Shape flag = poly(-7, y, -4, y - 5, 6, y - 4, 9, y, 5, y + 5, -5, y + 4);
            p.wash(flag, LIGHT, 43);
            p.stroke(-4, y + 4, 4, y + 5, mix(c.soil(), c.sand(), .71), 1.5);
        }
    }

    private static boolean near(double x, double y, Point pt, double radius) {
        double dx = pt.x() - x;
        double dy = pt.y() - y;
        return dx * dx + dy * dy < radius * radius;
    }

    private boolean open(double x, double y, double r) {
        for (Point slot : stage.slots()) {
            if (near(x, y, slot, 36 + r)) return false;
        }
        for (Point pt : trail) {
            if (near(x, y, pt, 32 + r)) return false;
        }
        if (stage.id() == 5) {
            return !near(x, y, end, r + 55) && !FlowerCourt.nearAltar(x, y, r);
        }
        if (stage.id() == 4) {
            return !near(x, y, end, r + 55) && !MoonMarsh.nearReflection(x, y, r);
        }
        return !near(x, y, end, r + 55)
                && (stage.id() == 1 || Math.abs(x - channelX(y)) > 20 + r);
    }

    private record Plant(int kind, double x, double y, double size) { }

    private void trees(Brush p) {
        List<Plant> plants = new ArrayList<>();
        for (int y = -10; y < 770; y += 44) {
            for (int x = -15; x < 1050; x += 39) {
                int px = x + random.nextInt(36);
                int py = y + random.nextInt(34);
                boolean edge = px < 64 || px > 935 || py < 99 || py > 684;
                if (!edge && random.nextDouble() < .67) continue;
                double h = (edge ? 85 : 54) + random.nextInt(38);
                if (open(px, py - h * .35, h * .34) && open(px, py - h * .8, h * .2)) {
                    plants.add(new Plant(0, px, py, h / 100));
                }
            }
        }
        for (int i = 0; i < 390; i++) {
            double x = random.nextInt(1000);
            double y = random.nextInt(690);
            int kind = i < 124 ? 1 : 2;
            double size = .56 + random.nextDouble() * .62;
            if (open(x, y - size * 9, size * (kind == 1 ? 21 : 10))) {
                plants.add(new Plant(kind, x, y, size));
            }
        }
        plants.sort(Comparator.comparingDouble(Plant::y));
        for (Plant plant : plants) {
            p.push(plant.x, plant.y, plant.size);
            if (random.nextBoolean()) p.mirror();
            if (stage.id() == 5) {
                FlowerCourt.plant(p, plant.kind, random);
            } else if (stage.id() == 4) {
                MoonMarsh.plant(p, plant.kind, random);
            } else switch (plant.kind) {
                case 0 -> Grove.pine(p, c, .34 + random.nextDouble() * .53);
                case 1 -> Grove.shrub(p, c);
                case 2 -> Grove.groundCover(p, c, random.nextInt(4));
            }
            p.pop();
        }
    }

    private void lights(Brush p) {
        for (int i = 0; i < 160; i++) {
            int x = random.nextInt(1000);
            int y = random.nextInt(690);
            if (!open(x, y, 0)) continue;
            p.glow(x, y, 8 + random.nextInt(16), c.bloom(), 72);
            if (i % 5 == 0) p.star(x, y, 3.4, LIGHT);
            else p.spot(x, y, 1.2 + random.nextDouble(), c.bloom());
        }
    }
}
