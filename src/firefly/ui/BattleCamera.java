package firefly.ui;

import firefly.data.Stage;
import java.awt.Graphics2D;
import static java.awt.event.KeyEvent.*;
import static firefly.ui.Ink.*;

/** 镜头只改变显示。鼠标和绘图共用这组变换，战斗命令始终记录地图坐标。 */
final class BattleCamera {
    static final int WIDTH=1000, HEIGHT=690;
    private static final double MAX=2.5;
    private double fit=1, zoom=1, offsetX, offsetY;
    private boolean held, dragged;
    private int anchorX, anchorY;

    void reset(Stage stage) {
        fit=WIDTH/(double)stage.width();
        home();
    }

    boolean large() { return fit<1; }
    boolean zoomed() { return zoom>1; }
    double zoom() { return zoom; }
    double scale() { return fit*zoom; }
    double leftFraction() { return offsetX/(WIDTH*zoom); }
    double topFraction() { return offsetY/(HEIGHT*zoom); }

    void apply(Graphics2D g) {
        g.translate(-offsetX,-offsetY);
        g.scale(scale(),scale());
    }

    boolean contains(Controls ui) {
        return ui.over(MAP_X,MAP_Y,WIDTH,HEIGHT);
    }

    int worldX(Controls ui) {
        return contains(ui) ? (int)Math.floor((ui.x-MAP_X+offsetX)/scale()) : -1000;
    }

    int worldY(Controls ui) {
        return contains(ui) ? (int)Math.floor((ui.y-MAP_Y+offsetY)/scale()) : -1000;
    }

    void home() {
        held=false;
        zoom=1;
        offsetX=offsetY=0;
    }

    private void move(double x,double y) {
        offsetX=Math.max(0,Math.min(x,WIDTH*(zoom-1)));
        offsetY=Math.max(0,Math.min(y,HEIGHT*(zoom-1)));
    }

    void center(double fractionX,double fractionY) {
        move(WIDTH*(fractionX*zoom-.5),HEIGHT*(fractionY*zoom-.5));
    }

    void magnify(double steps,int x,int y) {
        if (!large()) return;
        double next=Math.min(MAX,zoom*Math.pow(1.25,steps));
        if (next<=1.00001) {
            home();
            return;
        }
        double ratio=next/zoom;
        zoom=next;
        move((offsetX+x)*ratio-x,(offsetY+y)*ratio-y);
    }

    void step(int steps) {
        magnify(steps,WIDTH/2,HEIGHT/2);
    }

    void beginDrag(Controls ui) {
        held=true;
        dragged=false;
        anchorX=ui.x;
        anchorY=ui.y;
    }

    void drag(Controls ui) {
        if (!held) return;
        int dx=anchorX-ui.x, dy=anchorY-ui.y;
        if (!dragged && Math.abs(dx)+Math.abs(dy)<4) return;
        dragged=true;
        move(offsetX+dx,offsetY+dy);
        anchorX=ui.x;
        anchorY=ui.y;
    }

    /** 只有按下并原地松开才是取消选择，拖动地图时保留当前建造或瞄准状态。 */
    boolean release() {
        boolean click=held && !dragged;
        held=false;
        return click;
    }

    boolean key(int key) {
        if (!large()) return false;
        switch (key) {
            case VK_EQUALS, VK_PLUS, VK_ADD -> step(1);
            case VK_MINUS, VK_SUBTRACT -> step(-1);
            case VK_0, VK_NUMPAD0, VK_HOME -> home();
            case VK_RIGHT, VK_D -> move(offsetX+168,offsetY);
            case VK_LEFT, VK_A -> move(offsetX-168,offsetY);
            case VK_DOWN, VK_S -> move(offsetX,offsetY+126);
            case VK_UP, VK_W -> move(offsetX,offsetY-126);
            default -> { return false; }
        }
        return true;
    }
}
