package firefly.ui;

import firefly.data.*;
import firefly.engine.*;
import firefly.play.*;
import firefly.store.Archive;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import static firefly.ui.ForestPanel.Dialog.*;
import static firefly.ui.ForestPanel.Screen.*;

/** 通过真实鼠标和按键输入验证两组新塔、演练隔离、首领预警、战局恢复与打断。 */
public final class GardenInterfaceTest {
    private final ForestPanel ui;
    private final Path output;
    private final BufferedImage canvas=new BufferedImage(1360,820,BufferedImage.TYPE_INT_RGB);

    private GardenInterfaceTest(ForestPanel app,Path directory) {
        ui=app;
        output=directory;
        ui.setSize(1360,820);
    }

    private static void check(boolean condition,String message) {
        if(!condition) throw new AssertionError(message);
    }

    private void draw(String name) throws Exception {
        var g=canvas.createGraphics();
        ui.paint(g);
        g.dispose();
        if(output!=null && name!=null) {
            Files.createDirectories(output);
            ImageIO.write(canvas,"png",output.resolve(name+".png").toFile());
        }
    }

    private void click(int x,int y) throws Exception {
        draw(null);
        for(int event:new int[]{MouseEvent.MOUSE_PRESSED,MouseEvent.MOUSE_RELEASED})
            ui.dispatchEvent(new MouseEvent(ui,event,0,0,x,y,1,false,MouseEvent.BUTTON1));
    }

    private void trial() throws Exception {
        click(374,630);
        check(ui.screen==GUIDE && ui.trial.game()!=null,"主菜单演练入口");
        draw("practice");
        for(Branch spore:new Branch[]{Branch.MIASMA,Branch.BLIGHT}) {
            for(Branch prism:new Branch[]{Branch.SUNLANCE,Branch.AURORA}) {
                click(spore==Branch.MIASMA?951:1140,302);
                click(prism==Branch.SUNLANCE?951:1140,400);
                Game g=ui.trial.game();
                check(g.tick()==0 && g.tower(0).branch()==spore && g.tower(8).branch()==prism,"可切换进阶");
                click(1090,627);
                ui.advance(1);
                ui.onMinimized();
                ui.advance(2);
                check(g.tick()==30,"最小化暂停演练");
                ui.onRestored();
                ui.handleKey(KeyEvent.VK_SPACE);
                for(int i=0;i<600 && g.enemies().stream().noneMatch(Enemy::charging);i++) ui.advance(1.0/30);
                check(g.enemies().stream().anyMatch(Enemy::charging),"蛾皇必须有打断窗口");
                ui.advance(.6);
                if(spore==Branch.BLIGHT && prism==Branch.AURORA) draw("practiceCharge");
                if(prism==Branch.AURORA) click(960,690);
                else ui.handleKey(KeyEvent.VK_E);
                check(ui.trial.interruptions()==1 && g.cooldown(Skill.FREEZE)>0,"按钮和快捷键均能打断");
                for(int i=0;i<1500 && g.phase()==Phase.ACTIVE;i++) ui.advance(1.0/30);
                check(g.phase()==Phase.WON && ui.trial.detonations()>0,"四种组合都能触发毒爆");
            }
        }
        draw("practiceEnd");
        ui.handleKey(KeyEvent.VK_R);
        ui.handleKey(KeyEvent.VK_SPACE);
        for(int i=0;i<1500 && ui.trial.game().phase()==Phase.ACTIVE;i++) ui.advance(1.0/30);
        check(ui.trial.rituals()>=1 && ui.trial.interruptions()==0,"未打断时蚀日要生效");
        check(ui.book.current()==null && ui.book.rounds()==0 && !ui.book.known(EnemyType.REGENT),
                "演练不能改写图鉴、战绩与断点");
        click(115,70);
    }

    private void setup() throws Exception {
        click(366,480);
        click(1190,674);
        check(ui.screen==PLAY && ui.game.stage().id()==5 && ui.game.coins()==335,"进入第五关");
        draw("garden");
        click(1177,421);
        click(228,332);
        ui.handleKey(KeyEvent.VK_7);
        click(228,542);
        check(ui.game.tower(0).type()==TowerType.SPORE && ui.game.tower(1).type()==TowerType.PRISM
                && ui.game.coins()==125,"6、7号塔鼠标与快捷键建造");
        ui.handleKey(KeyEvent.VK_Z);
        ui.handleKey(KeyEvent.VK_6);
        check(ui.blueprint==TowerType.SPORE,"孢菇快捷键");
        ui.handleKey(KeyEvent.VK_ESCAPE);
        click(1166,463);
        click(228,542);
        ui.handleKey(KeyEvent.VK_SPACE);
        ui.advance(.4);
        ui.handleKey(KeyEvent.VK_P);
        click(700,426);
        check(ui.screen==GUIDE,"暂停页进入森林图鉴");
        click(993,150);
        ui.handleKey(KeyEvent.VK_SPACE);
        ui.advance(3);
        check(ui.game.tick()==12 && ui.trial.game().tick()==90,"演练不能推进暂停中的正式战斗");
        ui.handleKey(KeyEvent.VK_ESCAPE);
        check(ui.dialog==PAUSE,"演练返回暂停页");
        ui.returnHome();
        ui.resume();
        check(ui.game.tick()==12 && ui.game.tower(1).type()==TowerType.PRISM,"两塔断点恢复");
        ui.returnHome();
    }

    private void boss() throws Exception {
        Recording log=PlaythroughTest.run(5,Difficulty.NORMAL);
        ui.attach(new Session(Atlas.stage(5),log.difficulty(),log.seed(),log.unlockMask()));
        int cursor=0;
        while(ui.game.tick()<log.tick() && ui.game.enemies().stream().noneMatch(Enemy::charging)) {
            while(cursor<log.orders().size() && log.orders().get(cursor).tick()==ui.game.tick()) {
                Order o=log.orders().get(cursor++);
                check(ui.order(o.op(),o.p(),o.q()),"前置布阵操作");
            }
            check(ui.game.phase()==Phase.ACTIVE,"实战驱动缺少指令");
            ui.advance(1.0/30);
        }
        check(ui.game.wave()==6 && ui.book.known(EnemyType.REGENT),"第六波登记蛾皇");
        ui.advance(.4);
        draw("charge");
        int tick=ui.game.tick();
        int left=ui.game.enemies().stream().filter(Enemy::charging).findFirst().orElseThrow().chargeTicks();
        ui.returnHome();
        ui.resume();
        check(ui.game.tick()==tick && ui.game.enemies().stream().anyMatch(e->e.chargeTicks()==left),
                "首领蓄力期间读档");
        click(1258,589);
        check(ui.game.cooldown(Skill.FREEZE)>0 && ui.game.enemies().stream().noneMatch(Enemy::charging),
                "实战点击霜之息立即打断");
        ui.advance(.12);
        draw("interrupted");
        ui.returnHome();
        ui.guide();
        click(550,145);
        draw("gardenCollection");
        click(1151,641);
        check(ui.dialog==DETAIL && ui.inspectType==EnemyType.REGENT,"第十二个图鉴条目");
        draw("regent");
    }

    public static void main(String[] args) throws Exception {
        Path folder=Files.createTempDirectory("firefly-garden-");
        try {
            SwingUtilities.invokeAndWait(()->{
                try(ForestPanel panel=new ForestPanel(folder)) {
                    var test=new GardenInterfaceTest(panel,args.length==0?null:Path.of(args[0]));
                    test.trial();
                    test.setup();
                    test.boss();
                } catch(Exception ex) { throw new AssertionError(ex); }
            });
            System.out.println("GardenInterfaceTest passed: four combos, practice, build, boss interrupt, reload, guide");
        } finally {
            Files.deleteIfExists(folder.resolve(Archive.FILE));
            Files.deleteIfExists(folder.resolve(Archive.BACKUP));
            Files.delete(folder);
        }
    }
}
