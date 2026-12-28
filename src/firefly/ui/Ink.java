package firefly.ui;

import firefly.data.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.Locale;

/** 界面统一使用 1360×820 的逻辑坐标。绘图方法中的文字纵坐标指向行中心。 */
final class Ink {
    static final int W = 1360, H = 820;
    static final int MAP_X = 20, MAP_Y = 92;
    static final Color SKY = c(0x0B1830), PANEL = c(0x182F46), DEEP = c(0x102539);
    static final Color EDGE = c(0x38546A), LIGHT = c(0xFFF5D7), MUTE = c(0xACCAD0);
    static final Color GOLD = c(0xFFCD61), MINT = c(0x86F1C0), ROSE = c(0xFF938D);
    static final Color INK = c(0x432929), ICE = c(0x87E5FF);
    static final Color[] ACCENT = {MINT, ICE, c(0xFFAD67), c(0xD5B2FF), GOLD, c(0xBBF47F), c(0xFFE29C)};
    private static final String FONT = supports("Microsoft YaHei") ? "Microsoft YaHei" : "Dialog";
    static final String TITLE_FONT = supports("STXinwei") ? "STXinwei" : FONT;

    private static boolean supports(String name) {
        Font f = new Font(name, Font.PLAIN, 16);
        return !f.getFamily().equalsIgnoreCase("Dialog") && f.canDisplay('萤');
    }

    static void quality(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    static Color c(int rgb) {
        return new Color(rgb);
    }

    static Color alpha(Color value, int amount) {
        return new Color(value.getRed(), value.getGreen(), value.getBlue(), Math.max(0, Math.min(255, amount)));
    }

    static GradientPaint grad(int y, int h, Color start, Color end) {
        return new GradientPaint(0, y, start, 0, y + h, end);
    }

    static void box(Graphics2D g, int x, int y, int w, int h, int radius, Paint bg, Color border) {
        Shape shape = new RoundRectangle2D.Double(x, y, w, h, radius * 2, radius * 2);
        if (bg != null) {
            g.setPaint(bg);
            g.fill(shape);
        }
        if (border != null) {
            g.setStroke(new BasicStroke(1.6f));
            g.setColor(border);
            g.draw(shape);
        }
    }

    static void disk(Graphics2D g, double x, double y, double r, Color fill) {
        g.setColor(fill);
        g.fill(new Ellipse2D.Double(x - r, y - r, 2*r, 2*r));
    }

    static void glow(Graphics2D g, double x, double y, double radius, Color fill) {
        g.setPaint(new RadialGradientPaint((float)x, (float)y, (float)radius,
                new float[]{0, 1}, new Color[]{fill, alpha(fill, 0)}));
        g.fill(new Ellipse2D.Double(x-radius, y-radius, 2*radius, 2*radius));
    }

    static void line(Graphics2D g, double x, double y, double u, double v, float width, Color color) {
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(color);
        g.draw(new Line2D.Double(x,y,u,v));
    }

    static void text(Graphics2D g, String s, int x, int y, int pt, Color color, int align, boolean bold) {
        g.setFont(new Font(FONT, bold ? Font.BOLD : Font.PLAIN, pt));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(color);
        g.drawString(s, x - align * fm.stringWidth(s)/2, y + (fm.getAscent() - fm.getDescent())/2 - 1);
    }

    static void left(Graphics2D g, String s, int x, int y, int pt, Color color) {
        text(g, s, x, y, pt, color, 0, false);
    }

    static void label(Graphics2D g, String s, int x, int y, int pt, Color color) {
        text(g, s, x, y, pt, color, 0, true);
    }

    static void mid(Graphics2D g, String s, int x, int y, int pt, Color color) {
        text(g, s, x, y, pt, color, 1, true);
    }

    static void right(Graphics2D g, String s, int x, int y, int pt, Color color) {
        text(g, s, x, y, pt, color, 2, true);
    }

    static String number(double d) {
        return d == Math.rint(d) ? Integer.toString((int)d) : String.format(Locale.ROOT, "%.1f", d);
    }

    static String clock(int tick) {
        int sec = tick / 30;
        return String.format(Locale.ROOT, "%02d:%02d", sec / 60, sec % 60);
    }

    static void star(Graphics2D g, double x, double y, double r, int rays, Color color) {
        Path2D p = new Path2D.Double();
        for (int i=0; i<rays*2; i++) {
            double a = Math.PI * i/rays - Math.PI/2;
            double radius = (i%2==0 ? 1 : rays == 4 ? .31 : .53)*r;
            double u = x+radius*Math.cos(a), v = y+radius*Math.sin(a);
            if (i==0) p.moveTo(u,v);
            else p.lineTo(u,v);
        }
        p.closePath();
        g.setColor(color);
        g.fill(p);
    }

    static void stars(Graphics2D g, int x, int y, int r, int stars) {
        for (int i=0; i<3; i++) {
            star(g, x+(i-1)*r*2.4, y+(i==1 ? -r*.26 : 0), r, 5, i<stars ? GOLD : EDGE);
        }
    }

    static void heart(Graphics2D g, int x, int y, double r) {
        Path2D p = new Path2D.Double();
        p.moveTo(x, y+r);
        p.curveTo(x-2.2*r,y-.45*r, x-.7*r,y-1.55*r, x,y-.64*r);
        p.curveTo(x+.7*r,y-1.55*r, x+2.2*r,y-.45*r, x,y+r);
        g.setPaint(grad(y-(int)r,(int)r*2,c(0xFFA79D),c(0xF55066)));
        g.fill(p);
        disk(g, x-r*.48, y-r*.45, r*.16, LIGHT);
    }

    static void coin(Graphics2D g, int x, int y, double r) {
        disk(g, x,y+1.5,r,c(0xAB5C29));
        disk(g, x,y,r,c(0xFFE388));
        disk(g, x,y,r*.77,c(0xEC9433));
        star(g, x,y,r*.73,4,c(0xFFF396));
    }

    static void snow(Graphics2D g, int x, int y, double r, Color color) {
        for (int i=0; i<6; i++) {
            double a = i*Math.PI/3 + Math.PI/2;
            double u = Math.cos(a)*r, v = Math.sin(a)*r;
            line(g,x,y,x+u,y+v,2.5f,color);
            for (int sign : new int[]{1,-1}) {
                line(g,x+u*.53,y+v*.53,x+u*.77+sign*v*.25, y+v*.77-sign*u*.25,2,color);
            }
        }
    }

    static void relic(Graphics2D g, Relic relic, int x, int y, double size) {
        Graphics2D b = (Graphics2D)g.create();
        b.translate(x,y);
        b.scale(size/48,size/48);
        Color a = switch (relic) {
            case WINTER, LENS -> ICE;
            case LUCK -> MINT;
            case HEART -> ROSE;
            default -> GOLD;
        };
        glow(b,0,0,37,alpha(a,76));
        switch (relic) {
            case WINTER -> snow(b,0,0,21,ICE);
            case HEART -> heart(b,0,0,19);
            case SUN -> {
                star(b,0,0,25,9,GOLD);
                disk(b,0,0,12,c(0xF49128));
                disk(b,0,0,9,LIGHT);
            }
            case COIN -> coin(b,0,0,19);
            case LENS -> {
                line(b,3,4,16,18,7,GOLD);
                disk(b,-4,-4,16,LIGHT);
                disk(b,-4,-4,12,c(0x5DBBDD));
                star(b,-7,-7,9,4,LIGHT);
            }
            case GEAR -> {
                star(b,0,0,24,10,GOLD);
                disk(b,0,0,15,GOLD);
                disk(b,0,0,8,DEEP);
            }
            case LUCK -> {
                for (int i=0;i<4;i++) {
                    disk(b,0,-11,10,MINT);
                    b.rotate(Math.PI/2);
                }
                star(b,0,0,9,4,LIGHT);
            }
            case HOURGLASS -> {
                for (int i=0;i<2;i++) {
                    line(b,-15,18,15,18,5,GOLD);
                    line(b,-12,17,12,-17,3,LIGHT);
                    line(b,-7,13,7,13,5,GOLD);
                    line(b,-4,9,4,9,4,GOLD);
                    b.rotate(Math.PI);
                }
            }
        }
        b.dispose();
    }
}
