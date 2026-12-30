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
    enum Screen { HOME, MAPS, TRIALS, GUIDE, LOG, PLAY }
    enum Dialog { NONE, PAUSE, HELP, REPLACE, RESTART, SELL, SCOUT, SPECIALIZE, TRAIN, SETTINGS, DETAIL, CATALOG, SPIRITS, GOALS }

    Dialog detailReturn = Dialog.NONE;
    Branch catalog;
    EnemyType inspectType;
    Enemy inspectEnemy;
    final FirstWatch lessons = new FirstWatch(this);
    final Preferences settings = new Preferences(this);
    final Controls controls = new Controls();
    final BattleCamera camera = new BattleCamera();
    final SpiritPanel spirits = new SpiritPanel(this);
    final Expedition expedition = new Expedition(this);
    final EclipseTrial trial = new EclipseTrial(this);
    final StarTrials trials = new StarTrials(this);
    Landscape scene;
    final Logbook book;
    final Effects effects = new Effects();
    private final Chimes audio = new Chimes();
    private final ForestMusic score = new ForestMusic();
    boolean musicEnabled = true;
    private final Archive archive;
    private final BufferedImage[] fields = new BufferedImage[Atlas.size()];
    private final Menus menus = new Menus(this);
    private final Battlefield field = new Battlefield(this);
    private final Timer clock;
    private long previous;
    private double pending;
    private String message = "";
    private double messageUntil;
    private int requestedMap;
    private boolean requestedTrial;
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
    boolean rallying;
    TowerType blueprint;
    double time;

    public ForestPanel(Path saves) {
        archive = new Archive(saves);
        book = archive.load();
        scene = new Landscape(book.lantern());
        musicEnabled = book.music();
        score.volume(book.musicVolume());
        audio.volume(book.soundVolume());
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
                    if (canNavigate() && camera.zoomed() && camera.contains(controls)) camera.beginDrag(controls);
                    else if (dialog == Dialog.NONE) clearSelection();
                } else if (SwingUtilities.isLeftMouseButton(e)) {
                    if (e.isShiftDown() && spirits.canDirect() && camera.contains(controls)) {
                        spirits.move(camera.worldX(controls),camera.worldY(controls));
                    } else controls.press();
                }
                repaint();
            }
            @Override public void mouseDragged(MouseEvent e) {
                locateMouse(e);
                settings.drag();
                if (canNavigate()) camera.drag(controls);
                repaint();
            }
            @Override public void mouseReleased(MouseEvent e) {
                settings.release();
                if (SwingUtilities.isRightMouseButton(e) && camera.release() && canNavigate()) clearSelection();
                repaint();
            }
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                locateMouse(e);
                if (!canNavigate() || !camera.contains(controls)) return;
                camera.magnify(-e.getPreciseWheelRotation(),controls.x-MAP_X,controls.y-MAP_Y);
                repaint();
            }
            @Override public void mouseMoved(MouseEvent e) { locateMouse(e); }
            @Override public void mouseExited(MouseEvent e) { controls.x = controls.y = -1; }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
        Set<Integer> down = new java.util.HashSet<>();
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (down.add(e.getKeyCode())) handleKey(e.getKeyCode());
            }
            @Override public void keyReleased(KeyEvent e) { down.remove(e.getKeyCode()); }
        });
        // 切换窗口时系统可能吞掉松键事件，不因此暂停战斗。
        addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) {
                down.clear();
                camera.release();
                settings.release();
            }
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

    private boolean canNavigate() {
        return screen==Screen.PLAY && dialog==Dialog.NONE && camera.large()
                && !ended() && game.phase()!=Phase.CHOICE;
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
            fields[id-1] = Art.field(Atlas.stage(id),book.lantern());
        }
        return fields[id-1];
    }

    void equip(int id) {
        if (book.lantern()==id) return;
        if (!book.lantern(id)) {
            notice("收集 "+TrialGoal.threshold(id)+" 颗试炼星即可点亮"+Art.lanternName(id));
            return;
        }
        java.util.Arrays.fill(fields,null);
        scene = new Landscape(id);
        cue(Cue.BUILD);
        if (writeBook()) notice("已换上"+Art.lanternName(id)+"，所有地图生效");
    }

    void go(Screen destination) {
        screen = destination;
        message = "";
        dialog = Dialog.NONE;
        controls.reset();
        clearSelection();
        cue(Cue.CLICK);
    }

    void guide() {
        guideReturn = screen;
        menus.openGuide();
        go(Screen.GUIDE);
    }

    void leaveGuide() {
        trial.pause();
        go(guideReturn);
        if (screen == Screen.PLAY) dialog = Dialog.PAUSE;
    }

    void requestMap(int id) {
        request(id,false);
    }

    void request(int id,boolean starTrial) {
        requestedMap = id;
        requestedTrial = starTrial;
        if (book.current() != null) {
            dialog = Dialog.REPLACE;
        } else {
            confirmMap();
        }
    }

    void confirmMap() {
        start(requestedMap,spirits.roster,requestedTrial);
    }

    void start(int id) {
        start(id,spirits.roster,false);
    }

    void restart() {
        start(game.stage().id(),game.spirit()==null?null:game.spirit().type(),game.stage().trial());
    }

    private void start(int id,SpiritType type,boolean starTrial) {
        if (starTrial) {
            Trial mission=Trial.of(id);
            attach(new Session(mission.stage(),Difficulty.NORMAL,mission.seed()));
        } else {
            attach(new Session(Atlas.stage(id),difficulty,ThreadLocalRandom.current().nextLong(),book.unlockMask()));
        }
        if (type!=null) order(Op.SPIRIT,type.ordinal(),0);
        checkpoint();
    }

    void attach(Session next) {
        session = next;
        game = session.game();
        if (!game.stage().trial()) difficulty = game.difficulty();
        playback = null;
        resetBattle();
    }

    TrialGoal trialGoal() {
        return playback==null ? session.trialGoal() : playback.trialGoal();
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
        camera.reset(game.stage());
        if(game.stage().trial()) trials.select(game.stage().id());
        speed = 1;
        lessons.reset();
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
        if (book.sound() && book.soundVolume()>0 && !GraphicsEnvironment.isHeadless()) audio.play(cue);
    }

    void toggleSound() {
        book.sound(!book.sound());
        if(book.sound() && book.soundVolume()==0) adjustVolume(false,50);
        cue(Cue.CLICK);
        writeBook();
    }

    void toggleMusic() {
        musicEnabled = !musicEnabled;
        book.music(musicEnabled);
        if(musicEnabled && book.musicVolume()==0) adjustVolume(true,50);
        writeBook();
        if (!GraphicsEnvironment.isHeadless()) score.setEnabled(musicEnabled);
        notice(musicEnabled ? "已打开背景音乐" : "已关闭背景音乐");
    }

    String musicLabel() {
        return score.unavailable() ? "音轨不可用" : musicEnabled ? "音乐 开" : "音乐 关";
    }

    void adjustVolume(boolean music, int volume) {
        if(music) {
            book.musicVolume(volume);
            book.music(volume>0);
            musicEnabled=book.music();
            score.volume(volume);
            if(!GraphicsEnvironment.isHeadless()) score.setEnabled(musicEnabled);
        } else {
            book.soundVolume(volume);
            book.sound(volume>0);
            audio.volume(volume);
        }
    }

    boolean writeBook() {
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
        if (screen==Screen.GUIDE && menus.inTrial()) trial.pause();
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
        if (screen==Screen.GUIDE && dialog==Dialog.NONE && menus.inTrial()) trial.advance(dt);
        if (screen != Screen.PLAY || dialog != Dialog.NONE) return;
        effects.update(dt);
        if (playback==null) lessons.advance(dt);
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
        lessons.record(old);
        var events = game.drainEffects();
        if (events.stream().anyMatch(e -> e.kind() == Fx.Kind.LEAK)) cue(Cue.LEAK);
        effects.add(events);
        if (old == game.phase()) return;
        controls.reset();
        aiming = false;
        if (ended()) {
            clearSelection();
            if(game.stage().trial()) trials.beforeFinish();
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
            case BUILD, UPGRADE, CHOOSE, SPECIALIZE, TRAIN, RALLY, SPIRIT -> Cue.BUILD;
            case START -> Cue.START;
            case NOVA, FREEZE, COMMAND, ACTIVATE, INVOKE -> Cue.SKILL;
            default -> Cue.CLICK;
        });
        afterChange(phase);
        return true;
    }

    void clearSelection() {
        spirits.directing=false;
        aiming = false;
        rallying = false;
        blueprint = null;
        selected = -1;
    }

    void pickType(TowerType type) {
        if (!game.loadout().allows(type)) {
            notice("本关不能携带"+type.title()+"，请从右侧列表选择");
            return;
        }
        if (game.coins() < type.cost()) {
            notice("还差 " + (type.cost()-game.coins()) + " 枚金币");
            return;
        }
        spirits.directing=false;
        aiming = false;
        rallying = false;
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
        if (!camera.contains(controls)) return;
        int x=camera.worldX(controls), y=camera.worldY(controls);
        if (spirits.directing) {
            spirits.move(x,y);
            return;
        }
        if (rallying) {
            if (order(Op.RALLY,selected,Order.rallyKey(x,y))) {
                rallying = false;
                notice("集结点已移动");
            } else notice("请点击兵营圈内的另一处道路");
            return;
        }
        if (aiming) {
            if (order(Op.NOVA,x,y)) clearSelection();
            else notice("范围内没有敌人，技能尚未消耗");
            return;
        }
        if (blueprint==null) {
            int device=expedition.deviceAt(x,y);
            if (device>=0) {
                expedition.use(device);
                return;
            }
        }
        int slot = slotAt(x,y);
        if (slot == -1) {
            if (blueprint==null && game.phase()==Phase.ACTIVE) {
                Enemy nearest=null;
                double best=Double.POSITIVE_INFINITY;
                for (Enemy e : game.enemies()) {
                    double d=Math.hypot(x-e.x(),y-e.y());
                    if (d <= (e.type().boss() ? 43 : 27) && d<=best) {
                        nearest=e;
                        best=d;
                    }
                }
                if(nearest!=null) {
                    inspect(nearest.type(),nearest);
                    return;
                }
            }
            if (blueprint==null && spirits.hit(x,y)) {
                spirits.direct();
                return;
            }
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

    void improve() {
        Tower tower=game.tower(selected);
        if (tower==null) return;
        rallying=false;
        if (tower.level()==2) {
            dialog=Dialog.SPECIALIZE;
            controls.reset();
        } else if (tower.level()==3) {
            dialog=Dialog.TRAIN;
            controls.reset();
        } else if (!order(Op.UPGRADE,selected,0)) notice("升级需要 "+tower.type().upgrade(1)+" 枚金币");
    }

    void promote(Branch branch) {
        if (dialog!=Dialog.SPECIALIZE) return;
        if (!game.loadout().allows(branch)) {
            notice("永久解锁条件    "+Loadout.requirement(branch));
            return;
        }
        if (order(Op.SPECIALIZE,selected,branch.ordinal())) {
            dialog=Dialog.NONE;
            notice(branch.title()+"已进阶，按 U 可提升两项专长");
            checkpoint();
        } else notice("金币还不够，可稍后再来");
    }

    void showTalents(Branch branch) {
        catalog=branch;
        dialog=Dialog.CATALOG;
        controls.reset();
    }

    void train(int index) {
        if(dialog!=Dialog.TRAIN || playback!=null || index<0 || index>1) return;
        Tower tower=game.tower(selected);
        if(tower==null || tower.branch()==null) return;
        Talent talent=Talent.of(tower.branch(),index);
        int rank=tower.rank(index);
        if (rank==talent.maxRank()) {notice("此项专长已满级"); return;}
        if (game.coins()<talent.cost(rank)) {
            notice("还差 "+(talent.cost(rank)-game.coins())+" 金币");
        } else if (order(Op.TRAIN,selected,index)) {
            notice(talent.title()+"    "+talent.effect(tower.rank(index)));
            checkpoint();
        } else notice("暂时无法训练专长");
    }

    void inspect(EnemyType type,Enemy enemy) {
        if(dialog==Dialog.DETAIL) return;
        inspectType=type;
        inspectEnemy=enemy;
        detailReturn=dialog;
        dialog=Dialog.DETAIL;
        controls.reset();
    }

    void closeDetail() {
        dialog=detailReturn;
        inspectEnemy=null;
        inspectType=null;
        controls.reset();
    }

    boolean canUndo() {
        return session!=null && game.phase()==Phase.READY && session.canUndo();
    }

    void undo() {
        if (!canUndo() || !session.undo()) {
            notice("仅可撤销本次备战的操作");
            return;
        }
        game=session.game();
        dialog=Dialog.NONE;
        clearSelection();
        effects.clear();
        controls.reset();
        cue(Cue.CLICK);
        if (checkpoint()) notice("已撤销上一步，可继续按 Z");
    }

    /** 多个兵营独立冷却。未选中时，优先定位到可号令的兵营。 */
    private Tower selectCamp(boolean preferReady) {
        Tower current=game.tower(selected);
        if (current!=null && current.type()==TowerType.CAMP) return current;
        Tower candidate=null;
        for (Tower tower:game.towers()) {
            if (tower.type()!=TowerType.CAMP) continue;
            if (candidate==null) candidate=tower;
            if (!preferReady || tower.commandCooldown()==0) {candidate=tower; break;}
        }
        if (candidate==null) notice("请先建造巡林兵营");
        else {
            clearSelection();
            selected=candidate.slot();
        }
        return candidate;
    }

    void rally() {
        Tower camp=selectCamp(false);
        if (camp!=null) {
            rallying=!rallying;
            cue(Cue.CLICK);
        }
    }

    void command() {
        Tower camp=selectCamp(true);
        if (camp==null) return;
        if (game.phase()!=Phase.ACTIVE) { notice("战斗中可下达冲锋命令"); return; }
        if (camp.commandCooldown()>0) {
            notice("冲锋冷却中，还需 "+((camp.commandCooldown()+29)/30)+" 秒");
        } else if (order(Op.COMMAND,camp.slot(),0)) {
            rallying=false;
            notice("冲锋！守卫恢复生命并加速 4 秒");
        } else notice("守卫正在重整，请稍候");
    }

    void scout() {
        if (game.phase()==Phase.READY && playback==null) {
            lessons.scouted();
            scout = new Scout(game);
            dialog = Dialog.SCOUT;
        }
    }

    void handleKey(int key) {
        controls.reset();
        if (key == KeyEvent.VK_ESCAPE) {
            if (dialog==Dialog.DETAIL) closeDetail();
            else if (dialog==Dialog.SETTINGS) settings.close();
            else if (dialog != Dialog.NONE) {
                dialog = dialog == Dialog.RESTART ? Dialog.PAUSE : Dialog.NONE;
            } else if (screen == Screen.GUIDE) leaveGuide();
            else if (screen != Screen.PLAY) go(Screen.HOME);
            else if (ended()) returnHome();
            else if (aiming || spirits.directing || blueprint != null || selected != -1) clearSelection();
            else dialog = Dialog.PAUSE;
            return;
        }
        if (dialog != Dialog.NONE) {
            if (dialog==Dialog.GOALS && key==KeyEvent.VK_T) {
                dialog=Dialog.NONE;
                return;
            }
            if (dialog==Dialog.SPIRITS) {
                spirits.key(key);
                return;
            }
            if (dialog==Dialog.TRAIN) {
                if (key==KeyEvent.VK_1 || key==KeyEvent.VK_2) train(key-KeyEvent.VK_1);
                if (key==KeyEvent.VK_U) dialog=Dialog.NONE;
                if (key==KeyEvent.VK_Z) undo();
                return;
            }
            if (dialog==Dialog.SPECIALIZE && (key==KeyEvent.VK_1 || key==KeyEvent.VK_2)) {
                int index=game.tower(selected).type().ordinal()*2+key-KeyEvent.VK_1;
                promote(Branch.values()[index]);
            }
            if (key == KeyEvent.VK_P && dialog == Dialog.PAUSE) dialog = Dialog.NONE;
            return;
        }
        if (screen==Screen.GUIDE && menus.inTrial()) {
            trial.handleKey(key);
            return;
        }
        if (screen==Screen.TRIALS) {
            trials.key(key);
            return;
        }
        if (key==KeyEvent.VK_T) {
            if (screen==Screen.HOME || screen==Screen.MAPS) go(Screen.TRIALS);
            else if (screen==Screen.PLAY && game.stage().trial()) trials.inspect();
            return;
        }
        if (key==KeyEvent.VK_H && (screen==Screen.HOME || screen==Screen.MAPS || screen==Screen.PLAY)) {
            spirits.open();
            return;
        }
        if (screen == Screen.HOME && key == KeyEvent.VK_ENTER) go(Screen.MAPS);
        if (screen != Screen.PLAY || ended()) return;
        if (key == KeyEvent.VK_P) { dialog = Dialog.PAUSE; return; }
        if (key == KeyEvent.VK_F) { cycleSpeed(); return; }
        if (canNavigate() && camera.key(key)) return;
        if (key==KeyEvent.VK_X && game.phase()!=Phase.CHOICE) spirits.locate();
        if (playback != null) return;
        int index = key - KeyEvent.VK_1;
        if (game.phase() == Phase.CHOICE) {
            if (index >= 0 && index < game.offers().size()) {
                order(Op.CHOOSE,game.offers().get(index).ordinal(),0);
            }
            return;
        }
        if (key==KeyEvent.VK_V) spirits.direct();
        if (key==KeyEvent.VK_G) spirits.cast();
        if (key>=KeyEvent.VK_J && key<=KeyEvent.VK_L) expedition.use(key-KeyEvent.VK_J);
        if (index >= 0 && index < TowerType.values().length) pickType(TowerType.values()[index]);
        if (key == KeyEvent.VK_Z) undo();
        if (key == KeyEvent.VK_SPACE) launch();
        if (key == KeyEvent.VK_TAB) scout();
        if (key == KeyEvent.VK_Q) useSkill(Skill.NOVA);
        if (key == KeyEvent.VK_E) useSkill(Skill.FREEZE);
        if (key == KeyEvent.VK_U) improve();
        if (key == KeyEvent.VK_R) rally();
        if (key == KeyEvent.VK_C) command();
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
        if (time < messageUntil && !message.isEmpty() && dialog!=Dialog.SPIRITS) {
            if (screen==Screen.PLAY && dialog==Dialog.NONE) {
                // 战斗中的提示暂时替换底部操作说明，避免挡住金币、波数或首领血条。
                int x=camera.large()?Expedition.HINT_X:27;
                box(g,x-6,785,W-x-102,33,8,SKY,null);
                label(g,message,x,801,17,GOLD);
            } else {
                int width = Math.max(265,20*message.length()+44);
                box(g,(W-width)/2,17,width,48,18,DEEP,GOLD);
                mid(g,message,W/2,41,18,LIGHT);
            }
        }
        int cursor = (aiming || rallying || spirits.directing) && dialog == Dialog.NONE && controls.over(MAP_X,MAP_Y,1000,690)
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
