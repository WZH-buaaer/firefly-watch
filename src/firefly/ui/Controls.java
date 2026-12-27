package firefly.ui;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import static firefly.ui.Ink.*;

/** 绘制一个控件时同步登记命中区域。模态层清空下层区域，避免点穿。 */
final class Controls {
    private record Hit(Rectangle bounds, Runnable action) {}
    private final List<Hit> hits = new ArrayList<>();
    int x = -1, y = -1;

    void reset() {
        hits.clear();
    }

    boolean over(int u, int v, int w, int h) {
        return x >= u && x < u+w && y >= v && y < v+h;
    }

    void add(int x,int y,int w,int h,Runnable action) {
        hits.add(new Hit(new Rectangle(x,y,w,h),action));
    }

    private Runnable hit() {
        for(int i=hits.size()-1;i>=0;i--) {
            Hit h = hits.get(i);
            if(h.bounds.contains(x,y)) return h.action;
        }
        return null;
    }

    boolean hovering() {
        return hit() != null;
    }

    boolean press() {
        Runnable selected = hit();
        if(selected == null) return false;
        reset();
        selected.run();
        return true;
    }

    void button(Graphics2D g,int x,int y,int w,int h,String text,
                boolean primary,Runnable action) {
        boolean hot = over(x,y,w,h);
        int r = Math.min(18, h/3);
        if(action == null) {
            box(g,x,y,w,h,r,DEEP,EDGE);
            mid(g,text,x+w/2,y+h/2,Math.min(21,h/2-2),alpha(MUTE,152));
            return;
        }
        add(x,y,w,h,action);
        box(g,x,y+4,w,h,r,primary ? c(0xA3592E) : alpha(c(0x031020),145),null);
        if(primary) {
            box(g,x,y,w,h,r,grad(y,h,hot?LIGHT:c(0xFFE58A), hot?GOLD:c(0xF8AD3D)),c(0xFFF09B));
            line(g,x+20,y+3,x+w-20,y+3,2,alpha(LIGHT,165));
        } else {
            box(g,x,y,w,h,r,grad(y,h,hot?c(0x335873):c(0x25425B),PANEL),hot ? GOLD : EDGE);
        }
        mid(g,text,x+w/2,y+h/2,Math.min(24,h/2-2),primary ? INK : hot?GOLD:LIGHT);
    }

    void speaker(Graphics2D g,int x,int y,boolean sound,Runnable action) {
        button(g,x,y,48,44,"",false,action);
        g.setColor(sound ? GOLD : MUTE);
        g.fillPolygon(new int[]{x+11,x+17,x+23,x+23,x+17,x+11},
                new int[]{y+18,y+18,y+12,y+32,y+26,y+26},6);
        if(sound) {
            g.setStroke(new BasicStroke(2.5f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
            g.drawArc(x+18,y+14,12,16,-53,106);
            g.drawArc(x+15,y+10,21,24,-53,106);
        } else {
            line(g,x+28,y+18,x+36,y+26,2.5f,MUTE);
            line(g,x+28,y+26,x+36,y+18,2.5f,MUTE);
        }
    }

    void shade(Graphics2D g,int w,int h) {
        reset();
        g.setColor(alpha(c(0x040E22),191));
        g.fillRect(0,0,W,H);
        box(g,(W-w)/2,(H-h)/2,w,h,28,grad((H-h)/2,h,c(0x223F56),DEEP),EDGE);
    }
}
