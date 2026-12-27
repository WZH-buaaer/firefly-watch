package firefly.ui;

import firefly.art.Art;
import firefly.data.*;
import firefly.engine.*;
import firefly.play.*;
import firefly.sound.Chimes;
import firefly.sound.ForestMusic;
import firefly.sound.Chimes.Cue;
import firefly.store.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import static firefly.ui.Ink.*;
import static firefly.play.Order.Op;

/**
 * 主控制器。Swing 的输入、时钟和绘图都由事件派发线程顺序处理。
 * 窗口大小只影响最终显示，鼠标使用同一缩放系数的逆变换。
 */
@SuppressWarnings("serial") // Swing 面板不参与档案序列化，存档只记录命令。
public final class ForestPanel extends JPanel implements AutoCloseable {
    private static final long serialVersionUID = 1L;
    enum Screen { HOME, MAPS, GUIDE, LOG, PLAY }
    enum Dialog { NONE, PAUSE, HELP, REPLACE, RESTART, SELL, SCOUT }

    final Controls controls = new Controls();
    final Landscape scene = new Landscape();
    final Logbook book;
    final Effects effects = new Effects();
    private final Chimes audio = new Chimes();
    private final ForestMusic score = new ForestMusic();
    boolean musicEnabled = true;
    private final Archive archive;
    private final BufferedImage[] fields = new BufferedImage[3];
    private final Menus menus = new Menus(this);
    private final Battlefield field = new Battlefield(this);
    private final Timer clock;
    private long previous;
    private double pending;
    private String message = "";
    private double messageUntil;
    private int requestedMap;
    private Session session;
    private Screen guideReturn = Screen.HOME;
    Screen screen = Screen.HOME;
    Dialog dialog = Dialog.NONE;
    Difficulty difficulty = Difficulty.NORMAL;
    Game game;
    Scout scout;
    Playback playback;
    Set<Badge> earned = Set.of();
    int selected = -1;
    int speed = 1;
    boolean aiming;
    TowerType blueprint;
    double time;

    public ForestPanel(Path saves) {
        archive = new Archive(saves);
        book = archive.load();
        if (!archive.warning().isEmpty()) notice(archive.warning());
        setBackground(SKY);
        setPreferredSize(new Dimension(W,H));
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                locateMouse(e);
                if (SwingUtilities.isRightMouseButton(e)) {
                    if (dialog == Dialog.NONE) clearSelection();
                } else if (SwingUtilities.isLeftMouseButton(e)) {
                    controls.press();
                }
                repaint();
            }
            @Override public void mouseDragged(MouseEvent e) { locateMouse(e); }
            @Override public void mouseMoved(MouseEvent e) { locateMouse(e); }
            @Override public void mouseExited(MouseEvent e) { controls.x = controls.y = -1; }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { handleKey(e.getKeyCode()); }
        });
        clock = new Timer(16, e -> {
            long now = System.nanoTime();
            advance(Math.min(.2, (now - previous) * 1e-9));
            previous = now;
            repaint();
        });
    }

    public void begin() {
        previous = System.nanoTime();
        if (!GraphicsEnvironment.isHeadless()) score.setEnabled(musicEnabled);
        clock.start();
        requestFocusInWindow();
    }

    private double scale() {
        return Math.max(.01,Math.min(getWidth()/(double)W,getHeight()/(double)H));
    }

    private void locateMouse(MouseEvent e) {
        double s = scale();
        controls.x = (int)Math.floor((e.getX() - (getWidth()-W*s)/2)/s);
        controls.y = (int)Math.floor((e.getY() - (getHeight()-H*s)/2)/s);
    }

    BufferedImage mapImage(int id) {
        if (fields[id-1] == null) {
            fields[id-1] = Art.field(Atlas.stage(id));
        }
        return fields[id-1];
    }

    void go(Screen destination) {
        screen = destination;
        dialog = Dialog.NONE;
        controls.reset();
        clearSelection();
        cue(Cue.CLICK);
    }

    void guide() {
        guideReturn = screen;
        go(Screen.GUIDE);
    }

    void leaveGuide() {
        go(guideReturn);
        if (screen == Screen.PLAY) dialog = Dialog.PAUSE;
    }

    void requestMap(int id) {
        requestedMap = id;
        if (book.current() != null) {
            dialog = Dialog.REPLACE;
        } else {
            start(id);
        }
    }

    void confirmMap() {
        start(requestedMap);
    }

    void start(int id) {
        attach(new Session(Atlas.stage(id),difficulty,ThreadLocalRandom.current().nextLong()));
        checkpoint();
    }

    void attach(Session next) {
        session = next;
        game = session.game();
        difficulty = game.difficulty();
        playback = null;
        resetBattle();
    }

    void resume() {
        try {
            attach(new Session(book.current()));
            notice("已恢复守夜进度");
        } catch (RuntimeException ex) {
            notice("战局记录不兼容，无法继续。可以重新选择地图");
        }
    }

    void replay() {
        try {
            Playback viewer = new Playback(book.last());
            playback = viewer;
            game = viewer.game();
            session = null;
            resetBattle();
            speed = 2;
        } catch (RuntimeException ex) {
            notice("录像无法还原");
        }
    }

    private void resetBattle() {
        go(Screen.PLAY);
        speed = 1;
        earned = Set.of();
        pending = 0;
        effects.clear();
        message = "";
    }

    void notice(String text) {
        message = text;
        messageUntil = time + 2.6;
    }

    void cue(Cue cue) {
        if (book.sound() && !GraphicsEnvironment.isHeadless()) audio.play(cue);
    }

    void toggleSound() {
        book.sound(!book.sound());
        cue(Cue.CLICK);
        writeBook();
    }

    void toggleMusic() {
        musicEnabled = !musicEnabled;
        if (!GraphicsEnvironment.isHeadless()) score.setEnabled(musicEnabled);
        notice(musicEnabled ? "已打开背景音乐" : "已关闭背景音乐");
    }

    String musicLabel() {
        return score.unavailable() ? "音轨不可用" : musicEnabled ? "音乐 开" : "音乐 关";
    }

    private boolean writeBook() {
        try {
            archive.save(book);
            return true;
        } catch (IOException | SecurityException ex) {
            notice("无法写入存档，本次进度仅在内存中保留");
            return false;
        }
    }

    boolean ended() {
        return game.phase() == Phase.LOST || game.phase() == Phase.WON;
    }

    boolean checkpoint() {
        if (session == null || ended()) return true;
        book.checkpoint(session.snapshot());
        return writeBook();
    }

    void returnHome() {
        checkpoint();
        session = null;
        playback = null;
        game = null;
        go(Screen.HOME);
    }

    /** 普通焦点变化不等同于暂停。只有最小化正在运行的战斗才自动暂停。 */
    public void onMinimized() {
        score.minimized(true);
        if (screen == Screen.PLAY && game.phase() == Phase.ACTIVE && dialog == Dialog.NONE) {
            dialog = Dialog.PAUSE;
            controls.reset();
            checkpoint();
        }
    }

    public void onRestored() {
        score.minimized(false);
    }

    void cycleSpeed() {
        speed = speed == 1 ? 2 : speed == 2 ? 3 : 1;
        cue(Cue.CLICK);
    }

    void advance(double dt) {
        time += dt;
        if (screen != Screen.PLAY || dialog != Dialog.NONE) return;
        effects.update(dt);
        if (game.phase() != Phase.ACTIVE) return;
        pending += dt * Game.TICKS_PER_SECOND * speed;
        while (pending + 1e-9 >= 1 && game.phase() == Phase.ACTIVE) {
            pending -= 1;
            if (playback != null) {
                try {
                    playback.step();
                    effects.add(game.drainEffects());
                } catch (RuntimeException ex) {
                    returnHome();
                    notice("录像和当前规则不一致，已停止回放");
                    return;
                }
            } else {
                game.step();
                afterChange(Phase.ACTIVE);
                if (game.phase() == Phase.ACTIVE && game.tick()%300 == 0) {
                    checkpoint();
                }
            }
        }
        if (game.phase() != Phase.ACTIVE) pending = 0;
    }

    private void afterChange(Phase old) {
        var events = game.drainEffects();
        if (events.stream().anyMatch(e -> e.kind() == Fx.Kind.LEAK)) cue(Cue.LEAK);
        effects.add(events);
        if (old == game.phase()) return;
        controls.reset();
        aiming = false;
        if (ended()) {
            clearSelection();
            earned = book.finish(session.snapshot());
            cue(game.phase()==Phase.WON ? Cue.CLEAR : Cue.LEAK);
            writeBook();
        } else {
            if (old == Phase.ACTIVE) {
                clearSelection();
                cue(Cue.CLEAR);
                if (game.phase() == Phase.READY) {
                    notice("第 " + game.wave() + " 波守住了！获得 " + (18+game.wave()*3) + " 金币");
                }
            }
            checkpoint();
        }
    }

    /** 鼠标和键盘复用相同的交易入口，回放时所有主动操作都被拒绝。 */
    boolean order(Op op,int p,int q) {
        if (session == null || screen != Screen.PLAY || ended()) return false;
        Phase phase = game.phase();
        if (!session.submit(op,p,q)) return false;
        cue(switch (op) {
            case BUILD, UPGRADE, CHOOSE -> Cue.BUILD;
            case START -> Cue.START;
            case NOVA, FREEZE -> Cue.SKILL;
            default -> Cue.CLICK;
        });
        afterChange(phase);
        return true;
    }

    void clearSelection() {
        aiming = false;
        blueprint = null;
        selected = -1;
    }

    void pickType(TowerType type) {
        if (game.coins() < type.cost()) {
            notice("还差 " + (type.cost()-game.coins()) + " 枚金币");
            return;
        }
        aiming = false;
        if (selected >= 0 && game.tower(selected) == null) {
            order(Op.BUILD,selected,type.ordinal());
            clearSelection();
        } else {
            selected = -1;
            blueprint = type == blueprint ? null : type;
            cue(Cue.CLICK);
        }
    }

    int slotAt(int x,int y) {
        var slots = game.stage().slots();
        for(int i=0;i<slots.size();i++) {
            var p = slots.get(i);
            if(Math.hypot(p.x()-x,p.y()-y) <= 38) return i;
        }
        return -1;
    }

    void clickField() {
        int x = controls.x - MAP_X, y = controls.y - MAP_Y;
        if (aiming) {
            if (order(Op.NOVA,x,y)) clearSelection();
            else notice("范围内没有敌人，技能尚未消耗");
            return;
        }
        int slot = slotAt(x,y);
        if (slot == -1) {
            clearSelection();
        } else if (blueprint != null && game.tower(slot) == null) {
            if (order(Op.BUILD, slot, blueprint.ordinal())) clearSelection();
        } else {
            blueprint = null;
            selected = selected == slot ? -1 : slot;
            cue(Cue.CLICK);
        }
    }

    void useSkill(Skill skill) {
        if (game.phase() != Phase.ACTIVE) { notice("敌人来袭时才能施法"); return; }
        if (game.cooldown(skill) > 0) { notice("技能正在冷却"); return; }
        boolean toggle = !aiming;
        clearSelection();
        if (skill == Skill.NOVA) {
            aiming = toggle;
            cue(Cue.CLICK);
        } else if (!order(Op.FREEZE,0,0)) notice("场上还没有敌人");
    }

    void launch() {
        if (screen == Screen.PLAY && dialog == Dialog.NONE && playback == null
                && game.phase() == Phase.READY) {
            clearSelection();
            order(Op.START,0,0);
        }
    }

    void scout() {
        if (game.phase()==Phase.READY && playback==null) {
            scout = new Scout(game);
            dialog = Dialog.SCOUT;
        }
    }

    void handleKey(int key) {
        controls.reset();
        if (key == KeyEvent.VK_ESCAPE) {
            if (dialog != Dialog.NONE) {
                dialog = dialog == Dialog.RESTART ? Dialog.PAUSE : Dialog.NONE;
            } else if (screen == Screen.GUIDE) leaveGuide();
            else if (screen != Screen.PLAY) go(Screen.HOME);
            else if (ended()) returnHome();
            else if (aiming || blueprint != null || selected != -1) clearSelection();
            else dialog = Dialog.PAUSE;
            return;
        }
        if (dialog != Dialog.NONE) {
            if (key == KeyEvent.VK_P && dialog == Dialog.PAUSE) dialog = Dialog.NONE;
            return;
        }
        if (screen == Screen.HOME && key == KeyEvent.VK_ENTER) go(Screen.MAPS);
        if (screen != Screen.PLAY || ended()) return;
        if (key == KeyEvent.VK_P) { dialog = Dialog.PAUSE; return; }
        if (key == KeyEvent.VK_F) { cycleSpeed(); return; }
        if (playback != null) return;
        int index = key - KeyEvent.VK_1;
        if (game.phase() == Phase.CHOICE) {
            if (index >= 0 && index < game.offers().size()) {
                order(Op.CHOOSE,game.offers().get(index).ordinal(),0);
            }
            return;
        }
        if (index >= 0 && index < 4) pickType(TowerType.values()[index]);
        if (key == KeyEvent.VK_SPACE) launch();
        if (key == KeyEvent.VK_TAB) scout();
        if (key == KeyEvent.VK_Q) useSkill(Skill.NOVA);
        if (key == KeyEvent.VK_E) useSkill(Skill.FREEZE);
        if (key == KeyEvent.VK_U && game.tower(selected) != null) {
            if (!order(Op.UPGRADE,selected,0)) notice("金币不足或防御塔已满级");
        }
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D)graphics.create();
        quality(g);
        double s = scale();
        g.translate((getWidth()-s*W)/2,(getHeight()-s*H)/2);
        g.scale(s,s);
        g.clipRect(0,0,W,H);
        controls.reset();
        if (screen == Screen.PLAY) field.draw(g);
        else menus.draw(g);
        if (dialog != Dialog.NONE) menus.dialog(g);
        if (time < messageUntil && !message.isEmpty()) {
            int width = Math.max(265,20*message.length()+44);
            box(g,(W-width)/2,17,width,48,18,DEEP,GOLD);
            mid(g,message,W/2,41,18,LIGHT);
        }
        int cursor = aiming && dialog == Dialog.NONE && controls.over(MAP_X,MAP_Y,1000,690)
                ? Cursor.CROSSHAIR_CURSOR : controls.hovering() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR;
        if (getCursor().getType()!=cursor) setCursor(Cursor.getPredefinedCursor(cursor));
        g.dispose();
    }

    @Override public void close() {
        clock.stop();
        checkpoint();
        audio.close();
        score.close();
    }
}
