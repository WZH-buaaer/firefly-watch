package firefly.ui;

import firefly.data.Difficulty;
import firefly.data.SpiritType;
import firefly.data.TowerType;
import firefly.data.Trial;
import firefly.engine.Game;
import firefly.engine.Phase;
import firefly.play.Order;
import firefly.play.Recording;
import firefly.play.TrialPlaytest;
import firefly.store.Archive;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import static firefly.ui.ForestPanel.Dialog.*;
import static firefly.ui.ForestPanel.Screen.*;
import static firefly.ui.Ink.*;
import static java.awt.event.KeyEvent.*;
import static java.awt.event.MouseEvent.*;

/** 真实鼠标命中、快捷键、双模式切换、断点保护、星灯兑换与结算。只使用临时存档。 */
public final class TrialInterfaceTest {
    private final Path output;
    private final ForestPanel app;
    private final BufferedImage image=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);

    private TrialInterfaceTest(ForestPanel app,Path output) {
        this.app=app;
        this.output=output;
        app.setSize(W,H);
        app.book.tips(false);
    }

    private static void check(boolean ok,String detail) {
        if(!ok) throw new AssertionError(detail);
    }

    private void render(String name) throws Exception {
        var g=image.createGraphics();
        app.paint(g);
        g.dispose();
        if(name!=null && output!=null) {
            Files.createDirectories(output);
            ImageIO.write(image,"png",output.resolve(name+".png").toFile());
        }
    }

    private void click(int x,int y) throws Exception {
        app.dispatchEvent(new MouseEvent(app,MOUSE_MOVED,0,0,x,y,0,false,NOBUTTON));
        render(null);
        for(int event:new int[]{MOUSE_PRESSED,MOUSE_RELEASED})
            app.dispatchEvent(new MouseEvent(app,event,0,0,x,y,1,false,BUTTON1));
        app.controls.x=app.controls.y=-1;
    }

    private void navigation() throws Exception {
        render("home");
        click(461,634);
        check(app.screen==TRIALS,"主界面入口");
        render("hall");
        click(901,708);
        check(app.book.lantern()==0,"上锁外观不可切换");
        app.advance(3);
        app.handleKey(VK_UP);
        click(841,575);
        render("lastTrial");
        app.handleKey(VK_H);
        app.handleKey(VK_1);
        check(app.screen==TRIALS && app.dialog==NONE && app.spirits.roster==SpiritType.EMBER,
                "选灵后停留在试炼大厅");
        app.handleKey(VK_ESCAPE);
        app.handleKey(VK_ENTER);
        click(415,147);
        check(app.difficulty==Difficulty.HARD,"常规模式难度");
        app.start(1);
        app.handleKey(VK_1);
        click(142,499);
        Recording checkpoint=app.book.current();
        check(!checkpoint.trial(),"常规断点");
        app.returnHome();
        checkpoint=app.book.current();
        click(474,718);
        click(141,509);
        render("thirdLane");
        click(1166,572);
        check(app.dialog==REPLACE && app.book.current()==checkpoint,"必须确认覆盖常规断点");
        click(524,486);
        check(app.screen==TRIALS && app.book.current()==checkpoint,"取消后保留原档");
        app.handleKey(VK_ENTER);
        click(808,484);
        check(app.game.stage()==Trial.FLOOD.stage() && app.game.difficulty()==Difficulty.NORMAL
                && app.difficulty==Difficulty.HARD && app.game.spirit().type()==SpiritType.EMBER,"固定难度与阵容");
        render("ready");
        click(1179,662);
        check(app.dialog==SCOUT,"试炼可以侦察");
        render("scout");
        app.handleKey(VK_ESCAPE);
        click(1225,726);
        app.advance(.5);
        int tick=app.game.tick();
        click(1186,529);
        app.advance(2);
        check(tick>0 && app.dialog==GOALS && app.game.tick()==tick,"目标卡暂停逻辑帧");
        render("goals");
        app.handleKey(VK_T);
        app.handleKey(VK_P);
        click(684,570);
        check(app.screen==HOME && app.book.current().trial(),"存下试炼");
        click(327,442);
        check(app.game.tick()==tick && app.game.stage().trial(),"继续试炼");
        app.handleKey(VK_P);
        click(716,492);
        click(768,474);
        check(app.game.wave()==0 && app.game.spirit().type()==SpiritType.EMBER &&
                app.game.stage()==Trial.FLOOD.stage(),"重新挑战保留试炼和守护灵");
        app.returnHome();
        app.handleKey(VK_T);
        app.handleKey(VK_1);
        click(646,571);
        app.handleKey(VK_ENTER);
        click(788,482);
        check(app.game.stage().trial() && app.game.spirit()==null,"不携带");
        app.pickType(TowerType.FROST);
        check(app.blueprint==null,"试炼限制可用塔种");
        check(app.order(Order.Op.BUILD,0,0) && app.trialGoal().value()==1,"实时建塔进度");
        app.handleKey(VK_Z);
        check(app.trialGoal().value()==0,"目标同步撤销");
        for(int i=0;i<4;i++) {
            check(app.order(Order.Op.BUILD,0,0) && app.order(Order.Op.SELL,0,0),"建造后出售");
        }
        app.handleKey(VK_TAB);
        check(app.scout.proposal().isPresent(),"有足够金币和空位");
        click(859,628);
        check(app.dialog==SCOUT && app.game.towers().isEmpty(),"侦察不引导玩家建第五座塔");
        app.handleKey(VK_ESCAPE);
        app.handleKey(VK_SPACE);
        app.advance(60);
        check(app.ended() && app.book.totalStars()==0 && !app.book.tutorialDone(),"失败不发星、不消耗常规教学");
        render("defeat");
        click(450,611);
        check(app.game.phase()==Phase.READY && app.game.stage()==Trial.HONEY.stage(),"结算后重试");
    }

    /** 将已验证的通关操作逐条送进界面，保障主动技直接清波时也能正确结算。 */
    private void play(Recording solution) throws Exception {
        for(Order o:solution.orders()) {
            if(o.tick()>app.game.tick()) app.advance((o.tick()-app.game.tick())/(double)Game.TICKS_PER_SECOND);
            check(o.tick()==app.game.tick() && app.order(o.op(),o.p(),o.q()),"试炼操作 "+o);
        }
        app.advance(120);
        check(app.game.phase()==Phase.WON && app.book.last().equals(solution),"试炼三星结算一致");
        render("victory");
        click(680,618);
        check(app.playback!=null && app.game.stage().trial(),"试炼录像");
        app.advance(3);
        click(95,48);
        check(app.dialog==GOALS,"回放中可看目标");
        click(680,614);
        app.advance(180);
        check(app.ended() && app.book.totalStars()==3 && app.book.rounds()==0,"回放不重复计分");
        click(882,610);
        check(app.screen==TRIALS,"返回试炼大厅");
    }

    private void rewards() throws Exception {
        var original=app.mapImage(1);
        for(int i=2;i<=7;i++) app.book.finish(TrialPlaytest.run(i));
        check(app.book.totalStars()==21 && app.book.unlockMask()==0,"集星与常规进阶隔离");
        for(int i=1;i<=3;i++) {
            click(260+i*278,691);
            check(app.book.lantern()==i && app.mapImage(1)!=original,"灯屋缓存刷新");
        }
        app.advance(3);
        app.handleKey(VK_7);
        click(930,575);
        render("fullHall");
        app.handleKey(VK_ESCAPE);
        render("crown");
        app.handleKey(VK_ENTER);
        click(1122,69);
        check(app.screen==TRIALS,"选关页入口");
        app.handleKey(VK_ENTER);
        check(app.game.stage()==Trial.BEACONS.stage(),"键盘切关");
        app.returnHome();
        Recording before=app.book.current();
        app.replay();
        app.advance(180);
        check(app.ended(),"四路录像播放完毕");
        click(450,615);
        check(app.screen==HOME && app.book.current()==before,"回放不得覆盖断点");
    }

    public static void main(String[] args) throws Exception {
        Path folder=Files.createTempDirectory("firefly-trials-ui-");
        try {
            SwingUtilities.invokeAndWait(() -> {
                try(ForestPanel app=new ForestPanel(folder)) {
                    TrialInterfaceTest test=new TrialInterfaceTest(app,args.length>0?Path.of(args[0]):null);
                    test.navigation();
                    test.play(TrialPlaytest.run(1));
                    test.rewards();
                } catch(Exception ex) { throw new IllegalStateException(ex); }
            });
            var loaded=new Archive(folder).load();
            check(loaded.totalStars()==21 && loaded.lantern()==3 && loaded.current().trial()
                    && loaded.last().trial() && loaded.rounds()==0,"星灯与试炼存档持久化");
            System.out.println("TrialInterfaceTest passed: navigation, goals, saves, replay, rewards, campaign isolation");
        } finally {
            Files.deleteIfExists(folder.resolve(Archive.FILE));
            Files.deleteIfExists(folder.resolve(Archive.BACKUP));
            Files.delete(folder);
        }
    }
}
