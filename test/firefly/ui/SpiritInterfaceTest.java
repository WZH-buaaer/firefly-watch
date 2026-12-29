package firefly.ui;

import firefly.data.*;
import firefly.engine.*;
import firefly.play.Order;
import firefly.play.Session;
import firefly.store.Archive;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

import static firefly.ui.ForestPanel.Dialog.*;
import static firefly.ui.ForestPanel.Screen.*;
import static firefly.ui.Ink.*;
import static java.awt.event.KeyEvent.*;
import static java.awt.event.MouseEvent.*;

/** 从主界面选灵到实战、撤销、保存和结算。事件使用正常面板入口，存档只写临时目录。 */
public final class SpiritInterfaceTest {
    private final ForestPanel ui;
    private final Path output;
    private final BufferedImage canvas=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);

    private SpiritInterfaceTest(ForestPanel app,Path output) {
        ui=app;
        this.output=output;
        ui.setSize(W,H);
        ui.book.tutorialDone(true);
        ui.book.tips(false);
    }

    private static void check(boolean condition,String message) {
        if(!condition) throw new AssertionError(message);
    }

    private void draw(String name) throws Exception {
        var graphics=canvas.createGraphics();
        ui.paint(graphics);
        graphics.dispose();
        if (name!=null && output!=null) {
            Files.createDirectories(output);
            ImageIO.write(canvas,"png",output.resolve(name+".png").toFile());
        }
    }

    private void hover(int x,int y) {
        ui.dispatchEvent(new MouseEvent(ui,MOUSE_MOVED,0,0,x,y,0,false,NOBUTTON));
    }

    private void press(int x,int y,int button,int modifiers) throws Exception {
        hover(x,y);
        draw(null);
        for(int event:new int[]{MOUSE_PRESSED,MOUSE_RELEASED})
            ui.dispatchEvent(new MouseEvent(ui,event,0,modifiers,x,y,1,false,button));
    }

    private void click(int x,int y) throws Exception { press(x,y,BUTTON1,0); }
    private void quick(int x,int y) throws Exception { press(x,y,BUTTON1,SHIFT_DOWN_MASK); }
    private Spirit spirit() { return ui.game.spirit(); }

    private void recruit() throws Exception {
        click(980,517);
        check(ui.dialog==SPIRITS && ui.screen==HOME,"主页入口");
        hover(70,405);
        draw("companions");
        click(311,617);
        check(ui.screen==MAPS && ui.spirits.roster==SpiritType.EMBER,"主页选择赤焰狐");
        click(964,144);
        check(ui.spirits.roster==SpiritType.FROST,"地图页切换守护灵");
        draw("roster");
        click(202,523);
        check(ui.game.stage().id()==1 && spirit().type()==SpiritType.FROST && ui.game.coins()==190,"新局携带选择");
        click(846,52);
        ui.handleKey(VK_0);
        check(spirit()==null && ui.game.coins()==190,"首波前撤下");
        click(873,40);
        ui.handleKey(VK_3);
        check(spirit().type()==SpiritType.GROVE,"从顶栏选择森角鹿");
        ui.handleKey(VK_Z);
        check(spirit()==null,"撤销守护灵出战");
        ui.handleKey(VK_Z);
        check(spirit().type()==SpiritType.FROST,"撤销撤下恢复前一只");
        ui.handleKey(VK_H);
        ui.handleKey(VK_1);
        check(spirit().type()==SpiritType.EMBER,"按键换灵");
        double x=spirit().x(),y=spirit().y();
        click(MAP_X+(int)x,MAP_Y+(int)y);
        check(ui.spirits.directing,"点击地图角色准备调遣");
        press(257,285,BUTTON3,0);
        check(!ui.spirits.directing && spirit().x()==x,"右键取消");
        click(937,35);
        hover(303,302);
        ui.advance(3);
        draw("station");
        click(303,302);
        check(spirit().x()==283 && spirit().y()==210 && !spirit().moving(),"备战落地");
        ui.handleKey(VK_TAB);
        click(259,386);
        check(ui.dialog==SCOUT && spirit().x()==190 && spirit().y()==376,"侦察图换位");
        hover(487,412);
        draw("companionScout");
        ui.handleKey(VK_ESCAPE);
        ui.handleKey(VK_Z);
        check(spirit().x()==283 && spirit().y()==210,"撤销侦察定位");
        ui.handleKey(VK_V);
        ui.handleKey(VK_1);
        check(!ui.spirits.directing && ui.blueprint==TowerType.BUD,"选塔结束调遣");
        quick(86,498);
        check(ui.blueprint==TowerType.BUD && spirit().x()==66,"快捷调遣保留建造选择");
        click(322,368);
        check(ui.game.tower(1).type()==TowerType.BUD,"正常建造");
    }

    private void flight() throws Exception {
        ui.handleKey(VK_SPACE);
        ui.handleKey(VK_G);
        check(spirit().cooldown()==0,"空放不消耗技能");
        ui.advance(1.75);
        ui.handleKey(VK_H);
        int frame=ui.game.tick();
        ui.advance(2);
        ui.handleKey(VK_3);
        quick(389,364);
        check(ui.dialog==SPIRITS && ui.game.tick()==frame && spirit().type()==SpiritType.EMBER
                && !spirit().moving(),"开波后锁定，图鉴暂停且拒绝点穿");
        draw("spiritInfo");
        ui.handleKey(VK_H);
        check(ui.game.canInvokeSpirit(),"敌人已入圈");
        click(1034,39);
        check(spirit().cooldown()>0 && spirit().kills()>0,"顶栏燎原");
        ui.advance(.28);
        draw("embers");
        ui.handleKey(VK_V);
        click(908,611);
        ui.advance(.5);
        check(spirit().moving() && spirit().targetX()==888,"跨路飞行");
        draw("flight");
        double x=spirit().x();
        int wait=spirit().cooldown();
        ui.handleKey(VK_P);
        quick(289,452);
        ui.advance(2);
        check(spirit().x()==x && spirit().cooldown()==wait && spirit().targetX()==888,"暂停冻结飞行");
        click(673,567);
        check(ui.screen==HOME && ui.book.current().uses(Order.Op.INVOKE)==1,"保存并退出");
        click(386,443);
        check(spirit().x()==x && spirit().moving() && spirit().cooldown()==wait
                && spirit().type()==SpiritType.EMBER,"空中恢复，不受之前菜单选择影响");
        ui.advance(3);
        check(!spirit().moving() && spirit().x()==888,"按原目的地飞行");
        ui.handleKey(VK_P);
        click(651,493);
        click(764,484);
        check(ui.game.wave()==0 && spirit().type()==SpiritType.EMBER,"重新挑战保留当局选择");
        ui.returnHome();
    }

    private void enlarged() throws Exception {
        ui.attach(new Session(Atlas.stage(7),Difficulty.NORMAL,24));
        ui.handleKey(VK_H);
        ui.handleKey(VK_3);
        quick(20,92);
        check(spirit().x()==0 && spirit().y()==0,"边界仍可驻守");
        click(38,112);
        check(ui.spirits.directing,"边界图标未被裁掉且可点");
        ui.handleKey(VK_ESCAPE);
        ui.handleKey(VK_Z);
        ui.handleKey(VK_X);
        check(ui.camera.zoomed(),"X 定位并放大");
        ui.handleKey(VK_V);
        click(1194,610);
        check(spirit().x()>1200 && spirit().y()>890 && !ui.spirits.directing,"小地图调遣至右下角");
        ui.handleKey(VK_0);
        ui.dispatchEvent(new MouseWheelEvent(ui,MOUSE_WHEEL,0,0,766,657,0,false,
                MouseWheelEvent.WHEEL_UNIT_SCROLL,1,-2));
        ui.handleKey(VK_V);
        click(766,657);
        check(Math.abs(spirit().x()-1194)<2 && Math.abs(spirit().y()-904)<2,"放大后调遣");
        ui.handleKey(VK_5);
        click(766,657);
        check(ui.game.tower(13).type()==TowerType.CAMP,"伙伴不挡塔座");
        click(766,609);
        check(ui.spirits.directing,"可点击错开后的守护灵图标");
        ui.handleKey(VK_ESCAPE);
        click(766,657);
        check(ui.selected==13,"可点选重叠建筑");
        ui.launch();
        ui.handleKey(VK_G);
        check(ui.game.tower(13).blessing()>0,"林歌强化兵营");
        ui.advance(.22);
        click(766,657);
        draw("blessing");
        ui.handleKey(VK_0);
        quick(396,387);
        check(spirit().moving() && ui.game.mechanismCooldown(0)==0,"快捷移动至机关不消耗机关");
        ui.advance(3);
        check(!spirit().moving(),"已抵达喷口");
        for(int i=0;i<1200 && !ui.game.canActivate(0);i++) ui.advance(1.0/30);
        click(396,387);
        check(ui.game.mechanismCooldown(0)>0,"重叠机关可用");
        ui.returnHome();
    }

    private void levelsAndReplay() throws Exception {
        ui.attach(new Session(Atlas.stage(1),Difficulty.NORMAL,2026));
        ui.handleKey(VK_H);
        ui.handleKey(VK_2);
        ui.handleKey(VK_3);
        var site=ui.game.stage().slots().get(7);
        click(MAP_X+(int)site.x(),MAP_Y+(int)site.y());
        ui.handleKey(VK_1);
        click(322,368);
        quick(234,439);
        int[] upgrades={1,7,1,7};
        while (ui.game.phase()==Phase.READY) {
            int cleared=ui.game.wave();
            check(spirit().level()==Math.min(3,1+cleared/2),"成长时点");
            if(cleared>=1 && cleared<=upgrades.length) {
                int slot=upgrades[cleared-1];
                if(cleared<=2) ui.order(Order.Op.UPGRADE,slot,0);
                else ui.order(Order.Op.SPECIALIZE,slot,(slot==1?Branch.RANGER:Branch.VOLCANO).ordinal());
            }
            ui.handleKey(VK_SPACE);
            while(ui.game.phase()==Phase.ACTIVE) {
                check(ui.game.tick()<18000,"超出时限");
                ui.advance(1.0/30);
                if(ui.game.canInvokeSpirit()) {
                    ui.handleKey(VK_G);
                    if(ui.game.wave()==1) {
                        check(spirit().cooldown()>0,"霜寂");
                        ui.advance(.20);
                        draw("frost");
                    }
                }
            }
            if(ui.game.phase()==Phase.CHOICE) {
                ui.handleKey(VK_H);
                check(ui.dialog==NONE,"不能用守护灵覆盖遗物选择");
                draw("growth");
                ui.handleKey(VK_1);
            }
        }
        check(ui.ended() && spirit().level()==3,"完成战斗并升至三级");
        var result=ui.book.last();
        int rounds=ui.book.rounds();
        draw("spiritResult");
        click(684,580);
        check(ui.playback!=null && spirit().type()==SpiritType.FROST,"进入守护灵回放");
        quick(510,475);
        ui.handleKey(VK_V);
        ui.handleKey(VK_G);
        check(!ui.spirits.directing && !spirit().moving(),"回放屏蔽战斗指令");
        for(int i=0;i<=result.tick() && !ui.ended();i++) ui.advance(1.0/60);
        check(result.agreesWith(ui.game) && ui.book.rounds()==rounds && spirit().level()==3,"回放结算一致");
    }

    public static void main(String[] args) throws Exception {
        Path dir=Files.createTempDirectory("firefly-spirits-");
        try {
            SwingUtilities.invokeAndWait(()->{
                try(ForestPanel panel=new ForestPanel(dir)) {
                    var test=new SpiritInterfaceTest(panel,args.length==0?null:Path.of(args[0]));
                    test.recruit();
                    test.flight();
                    test.enlarged();
                    test.levelsAndReplay();
                } catch(Exception ex) {
                    throw new AssertionError(ex);
                }
            });
            System.out.println("SpiritInterfaceTest passed: select, deploy, flight, cast, scout, zoom, save, levels, replay");
        } finally {
            Files.deleteIfExists(dir.resolve(Archive.FILE));
            Files.deleteIfExists(dir.resolve(Archive.BACKUP));
            Files.delete(dir);
        }
    }
}
