package firefly.ui;

import firefly.data.*;
import firefly.engine.*;
import firefly.play.*;
import firefly.store.*;
import java.awt.Graphics2D;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/** 在独立临时目录和离屏画布中运行实际的 Swing 面板，派发鼠标事件。 */
public final class InterfaceTest {
    private final BufferedImage frame=new BufferedImage(1360,820,BufferedImage.TYPE_INT_RGB);
    private final Path screenshots;
    private ForestPanel panel;

    private InterfaceTest(Path screenshots) {
        this.screenshots=screenshots;
    }

    private void render(String name) {
        Graphics2D g=frame.createGraphics();
        panel.paint(g);
        g.dispose();
        if(name!=null && screenshots!=null) {
            try {
                Files.createDirectories(screenshots);
                ImageIO.write(frame,"PNG",screenshots.resolve(name+".png").toFile());
            } catch(Exception ex) {
                throw new AssertionError(ex);
            }
        }
    }

    private void click(int x,int y) {
        render(null);
        panel.dispatchEvent(new MouseEvent(panel,MouseEvent.MOUSE_PRESSED,0,0,
                x,y,1,false,MouseEvent.BUTTON1));
    }

    private static void check(boolean ok,String description) {
        if(!ok) throw new AssertionError(description);
    }

    private void testInterface(Path directory) {
        try(ForestPanel ui=new ForestPanel(directory)) {
            panel=ui;
            ui.setSize(1360,820);
            ui.advance(.1);
            render("home");
            click(1283,54);
            render("help");
            click(683,679);
            click(280,559);
            render("guide");
            click(680,147);
            render("monsters");
            click(898,147);
            click(408,310);
            render("drill");
            check(ui.book.current()==null && ui.book.rounds()==0,"兵营演练不会生成战绩");
            click(120,76);
            click(366,480);
            check(ui.screen==ForestPanel.Screen.MAPS,"选关页");
            render("maps");
            click(240,490);
            check(ui.screen==ForestPanel.Screen.PLAY,"开启新局");
            render("ready");
            click(1166,671);
            check(ui.dialog==ForestPanel.Dialog.SCOUT,"打开侦察");
            render("scout");
            click(840,619);
            check(ui.game.towers().size()==1,"按建议建造");
            int slot=ui.game.towers().get(0).slot();
            var at=ui.game.stage().slots().get(slot);
            click(20+(int)at.x(),92+(int)at.y());
            render("manage");
            click(1179,349);
            check(ui.game.tower(slot).target()==Target.STRONG,"切换目标");
            click(1170,465);
            check(ui.dialog==ForestPanel.Dialog.SELL,"弹出出售确认");
            click(798,482);
            check(ui.game.towers().isEmpty(),"确认出售");
            click(122,406);
            click(1111,184);
            click(1140,185);
            click(322,368);
            check(ui.game.towers().size()==2,"两种建造顺序");
            ui.onMinimized();
            check(ui.dialog==ForestPanel.Dialog.NONE,"备战不自动弹出暂停");
            click(1174,730);
            check(ui.dialog==ForestPanel.Dialog.NONE && ui.game.wave()==1 &&
                    ui.game.phase()==Phase.ACTIVE,"点击首波直接开战");
            for(int i=0;i<21;i++) ui.advance(.1);
            check(ui.game.tick()==63,"推进逻辑帧");
            ui.handleKey(KeyEvent.VK_E);
            check(ui.game.cooldown(Skill.FREEZE)>0,"释放冻结");
            click(1292,43);
            ui.advance(.2);
            check(ui.game.tick()==63,"暂停计时");
            render("pause");
            click(680,570);
            check(ui.screen==ForestPanel.Screen.HOME,"保存退出");
            render("saved");
            click(351,449);
            check(ui.game.tick()==63 && ui.game.towers().size()==2,"继续游戏");
            ui.handleKey(KeyEvent.VK_Q);
            click(110,530);
            check(ui.game.cooldown(Skill.NOVA)>0,"瞄准施法");
            for(int i=0;i<800 && ui.game.phase()==Phase.ACTIVE;i++) ui.advance(.1);
            check(ui.game.phase()==Phase.READY,"第一波结束");
            click(1174,730);
            check(ui.game.phase()==Phase.ACTIVE && ui.game.wave()==2 &&
                    ui.dialog==ForestPanel.Dialog.NONE,"点击下一波直接迎敌");
            int oldTick=ui.game.tick();
            ui.advance(.1);
            check(ui.game.tick()>oldTick,"点击下一波后正常推进");
            for(int i=0;i<800 && ui.game.phase()==Phase.ACTIVE;i++) ui.advance(.1);
            check(ui.game.phase()==Phase.CHOICE,"触发三选一");
            render("choice");
            click(324,495);
            check(ui.game.relics().size()==1 && ui.game.phase()==Phase.READY,"应用遗物");
            ui.returnHome();
            testCamp(ui);
            testBranches(ui);
        }
    }

    private void testCamp(ForestPanel ui) {
        ui.start(1);
        click(1140,455);
        click(322,368);
        Tower camp=ui.game.tower(1);
        check(camp!=null && camp.type()==TowerType.CAMP && ui.game.guards().size()==2,"建造兵营");
        Point original=camp.rally();
        click(322,368);
        click(1105,285);
        check(ui.rallying,"进入集结模式");
        click(980,688);
        check(ui.rallying && original.equals(camp.rally()),"无效集结位置");
        ui.controls.x=222;
        ui.controls.y=305;
        ui.advance(3);
        render("rally");
        click(222,305);
        check(!ui.rallying && !camp.rally().equals(original),"重新部署士兵");
        click(1168,732);
        for(int i=0;i<78;i++) ui.advance(.1);
        ui.handleKey(KeyEvent.VK_C);
        check(camp.commandTime()>0 && camp.commandCooldown()>0,"冲锋并治疗");
        ui.advance(.1);
        render("command");
        ui.onMinimized();
        check(ui.dialog==ForestPanel.Dialog.PAUSE,"战斗最小化暂停");
        ui.onRestored();
        ui.returnHome();
        ui.resume();
        check(ui.game.tower(1).commandTime()==camp.commandTime() &&
                ui.game.tower(1).rally().equals(camp.rally()),"集结点及冲锋状态随存档还原");
    }

    private void testBranches(ForestPanel ui) {
        ui.start(4);
        ui.handleKey(KeyEvent.VK_4);
        check(ui.blueprint==null,"地图限塔");
        ui.handleKey(KeyEvent.VK_2);
        Point point=ui.game.stage().slots().get(0);
        int x=(int)point.x()+20, y=(int)point.y()+92;
        click(x,y);
        click(x,y);
        click(1150,410);
        check(ui.game.tower(0).level()==2,"普通升级");
        ui.handleKey(KeyEvent.VK_U);
        check(ui.dialog==ForestPanel.Dialog.SPECIALIZE,"打开进阶二选一");
        ui.advance(3);
        render("specialize");
        int coins=ui.game.coins();
        click(882,444);
        check(ui.dialog==ForestPanel.Dialog.SPECIALIZE && ui.game.coins()==coins,"未解锁进阶拦截");
        ui.handleKey(KeyEvent.VK_ESCAPE);
        ui.start(1);
        // 用完整通关录像中的合法操作达到进阶时机，再由真实鼠标事件接管。
        Recording log=PlaythroughTest.run(1,Difficulty.NORMAL);
        ui.attach(new Session(Atlas.stage(1),log.difficulty(),log.seed(),log.unlockMask()));
        for(Order next:log.orders()) {
            while (ui.game.tick()<next.tick()) {
                check(ui.game.phase()==Phase.ACTIVE,"进阶演示遇到异常阶段");
                ui.advance(1.0/30);
            }
            if (next.op()==Order.Op.SPECIALIZE) {
                Point at=ui.game.stage().slots().get(next.p());
                click((int)at.x()+20,(int)at.y()+92);
                click(1180,410);
                check(ui.dialog==ForestPanel.Dialog.SPECIALIZE,"打开进阶窗口");
                render("upgrade");
                click(450,545);
                check(ui.game.tower(next.p()).branch()!=null && ui.dialog==ForestPanel.Dialog.NONE,"确认选择进阶");
                return;
            }
            check(ui.order(next.op(),next.p(),next.q()),"执行进阶前置指令");
        }
        throw new AssertionError("缺少进阶指令");
    }

    private void testReplay(Path directory) throws Exception {
        Recording result=PlaythroughTest.run(3,Difficulty.NORMAL);
        Logbook book=new Archive(directory).load();
        book.finish(result);
        new Archive(directory).save(book);
        try(ForestPanel ui=new ForestPanel(directory)) {
            panel=ui;
            ui.setSize(1360,820);
            click(454,552);
            render("log");
            click(1103,705);
            check(ui.playback!=null,"观看录像");
            boolean seen=false;
            for(int i=0;i<=result.tick() && !ui.ended();i++) {
                ui.advance(1.0/30);
                if(!seen && ui.game.wave()==10 && ui.game.enemies().size()>=7) {
                    render("replay");
                    seen=true;
                }
            }
            check(ui.ended() && result.agreesWith(ui.game) && ui.book.rounds()==1,"回放无重复结算");
            render("end");
        }
    }

    /** 用真实操作记录驱动正常战斗界面，方便离屏检查后期波次。 */
    private void drawLateWave(Path directory) {
        try(ForestPanel ui=new ForestPanel(directory)) {
            panel=ui;
            ui.setSize(1360,820);
            for(int map=1;map<=Atlas.size();map++) {
                Recording log=PlaythroughTest.run(map,Difficulty.NORMAL);
                ui.attach(new Session(Atlas.stage(map),log.difficulty(),log.seed(),log.unlockMask()));
                int step=0, peak=0;
                for(int tick=0;tick<log.tick();tick++) {
                    while(step<log.orders().size() && log.orders().get(step).tick()==tick) {
                        Order order=log.orders().get(step++);
                        check(ui.order(order.op(),order.p(),order.q()),"指令失败");
                    }
                    ui.advance(1.0/30);
                    if(ui.game.wave()==ui.game.stage().waves() && ui.game.enemies().size()>peak) {
                        peak=ui.game.enemies().size();
                        if(peak>=5 && screenshots!=null) render("battle"+map);
                    }
                }
                check(log.agreesWith(ui.game),"实战结算与操作记录不符");
            }
            ui.advance(3);
            render("victory");
        }
    }

    private void run() {
        try {
            Path folder=Files.createTempDirectory("firefly-ui-");
            try {
                testInterface(folder);
                testReplay(folder);
                drawLateWave(folder);
                System.out.println("InterfaceTest passed: waves, branches, rally, command, save, replay, four full games");
            } finally {
                Files.deleteIfExists(folder.resolve(Archive.FILE));
                Files.deleteIfExists(folder.resolve(Archive.BACKUP));
                Files.delete(folder);
            }
        } catch(Exception ex) {
            throw new AssertionError(ex);
        }
    }

    public static void main(String[] args) throws Exception {
        Path output=args.length==0 ? null : Path.of(args[0]);
        SwingUtilities.invokeAndWait(() -> new InterfaceTest(output).run());
    }
}
