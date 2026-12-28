package firefly.ui;

import firefly.data.*;
import firefly.engine.*;
import firefly.play.*;
import firefly.store.Archive;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import static java.awt.event.KeyEvent.*;
import static java.awt.event.MouseEvent.*;
import static firefly.ui.ForestPanel.Dialog.*;
import static firefly.ui.Ink.*;

/** 用真实 Swing 命中区域测试大地图。鼠标所在的位置和进入录像的战斗坐标必须一致。 */
public final class ExpeditionInterfaceTest {
    private final ForestPanel ui;
    private final BattleCamera camera;
    private final Path output;
    private final BufferedImage frame=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);

    private ExpeditionInterfaceTest(ForestPanel panel,Path directory) {
        ui=panel;
        camera=ui.camera;
        output=directory;
        ui.setSize(W,H);
        ui.book.tutorialDone(true);
        ui.book.tips(false);
    }

    private static void check(boolean condition,String detail) {
        if(!condition) throw new AssertionError(detail);
    }

    private void draw(String name) throws Exception {
        var graphics=frame.createGraphics();
        ui.paint(graphics);
        graphics.dispose();
        if(output!=null && name!=null) {
            Files.createDirectories(output);
            ImageIO.write(frame,"png",output.resolve(name+".png").toFile());
        }
    }

    private void mouse(int type,int x,int y,int button) {
        ui.dispatchEvent(new MouseEvent(ui,type,0,0,x,y,1,false,button));
    }

    private void click(int x,int y) throws Exception {
        draw(null);
        mouse(MOUSE_PRESSED,x,y,BUTTON1);
        mouse(MOUSE_RELEASED,x,y,BUTTON1);
    }

    private void wheel(int x,int y,int amount) {
        ui.dispatchEvent(new MouseWheelEvent(ui,MOUSE_WHEEL,0,0,x,y,0,false,
                MouseWheelEvent.WHEEL_UNIT_SCROLL,1,amount));
    }

    private void drag(int x,int y,int dx,int dy) {
        mouse(MOUSE_PRESSED,x,y,BUTTON3);
        mouse(MOUSE_DRAGGED,x+dx,y+dy,NOBUTTON);
        mouse(MOUSE_RELEASED,x+dx,y+dy,BUTTON3);
    }

    private void openCanal() throws Exception {
        ui.handleKey(VK_ENTER);
        click(422,385);
        check(ui.game.stage().id()==6 && camera.large() && !camera.zoomed(),"从选图页进入水道");
        mouse(MOUSE_MOVED,281,492,NOBUTTON);
        draw("tides");
        click(281,492);
        check(ui.game.mechanismCooldown(0)==0,"不得提前使用机关");
        ui.handleKey(VK_TAB);
        check(ui.dialog==SCOUT && ui.scout.lanes().size()==3,"三路侦察");
        wheel(520,434,-3);
        ui.handleKey(VK_ADD);
        check(!camera.zoomed(),"模态窗口阻止缩放");
        ui.handleKey(VK_ESCAPE);
        click(1170,728);
        ui.handleKey(VK_J);
        check(ui.game.phase()==Phase.ACTIVE && ui.game.mechanismCooldown(0)==0,"空放不占冷却");
        awaitDevice(0);
        click(281,492);
        check(ui.game.mechanismActive(0)>0 && !ui.game.canActivate(0),"地图点击开闸");
        ui.advance(.25);
        draw("sluice");
        int wait=ui.game.mechanismCooldown(0);
        ui.handleKey(VK_P);
        ui.handleKey(VK_K);
        ui.advance(2);
        check(ui.game.mechanismCooldown(0)==wait && ui.game.mechanismCooldown(1)==0,"暂停阻止启动和计时");
        ui.handleKey(VK_P);
        ui.returnHome();
        ui.resume();
        check(ui.game.mechanismCooldown(0)==wait && ui.game.mechanismActive(0)>0,"水闸运转中恢复");
        awaitDevice(1);
        click(176,800);
        check(ui.game.mechanismActive(1)>0,"快捷栏启动第二道水闸");
        awaitDevice(2);
        for (int i=0;i<450 && ui.game.enemies().stream().noneMatch(e->e.x()>1030);i++) ui.advance(1.0/30);
        Enemy east=ui.game.enemies().stream().filter(e->e.x()>1030).findFirst().orElseThrow();
        int x=MAP_X+(int)Math.round(east.x()/1.4), y=MAP_Y+(int)Math.round(east.y()/1.4);
        wheel(x,y,-3);
        click(x,y);
        check(ui.dialog==DETAIL && ui.inspectEnemy!=null,"放大后选取东侧敌人");
        ui.handleKey(VK_ESCAPE);
        ui.handleKey(VK_Q);
        click(x,y);
        check(ui.game.cooldown(Skill.NOVA)>0 && !ui.aiming,"扩展区域流星雨");
        awaitDevice(2);
        ui.handleKey(VK_L);
        check(ui.game.mechanismCooldown(2)>0,"远程触发弩炮");
        ui.checkpoint();
        var record=ui.book.current();
        check(record.orders().stream().anyMatch(o->o.op()==Order.Op.NOVA && o.p()>1000)
                && record.uses(Order.Op.ACTIVATE)==3,"录像只记录成功机关与地图坐标");
        ui.returnHome();
    }

    private void awaitDevice(int index) {
        for(int i=0;i<1800 && !ui.game.canActivate(index) && ui.game.phase()==Phase.ACTIVE;i++)
            ui.advance(1.0/30);
        check(ui.game.canActivate(index),"等待机关进入可用状态失败 "+index);
    }

    private void riftCamera() throws Exception {
        ui.handleKey(VK_ENTER);
        click(1051,380);
        check(ui.dialog==REPLACE,"已有进度需要确认");
        click(790,485);
        check(ui.game.stage().id()==7 && !camera.zoomed(),"进入裂谷时恢复全图");
        mouse(MOUSE_MOVED,500,789,NOBUTTON);
        draw("lava");
        ui.handleKey(VK_TAB);
        check(ui.scout.lanes().size()==4,"四路侦察");
        mouse(MOUSE_MOVED,490,582,NOBUTTON);
        draw("scout4");
        click(339,630);
        check(ui.dialog==NONE,"第四路统计不可挡住返回按钮");
        wheel(1180,400,-2);
        check(!camera.zoomed(),"侧栏不缩放");
        // 在非整数比例、上下留黑的窗口上验证光标锚点。
        ui.setSize(1020,700);
        wheel(575,536,-3);
        check(camera.zoomed() && Math.abs(camera.worldX(ui.controls)-1194)<3
                && Math.abs(camera.worldY(ui.controls)-904)<3,"窗口缩放与镜头缩放应可叠加");
        ui.handleKey(VK_5);
        click(575,536);
        check(ui.game.tower(13)!=null && ui.game.tower(13).type()==TowerType.CAMP,"放大后在右下角建兵营");
        ui.setSize(W,H);
        ui.handleKey(VK_R);
        drag(550,450,1700,1700);
        check(camera.leftFraction()==0 && camera.topFraction()==0 && ui.rallying,"右拖至左上角保留调兵");
        click(1180,609);
        check(camera.leftFraction()>.45 && camera.topFraction()>.45 && ui.rallying,"点击缩略图定位");
        int x=MAP_X+1000-(int)Math.round((1600-1240)*camera.scale());
        int y=MAP_Y+690-(int)Math.round((1104-805)*camera.scale());
        mouse(MOUSE_MOVED,x,y,NOBUTTON);
        draw("zoom");
        click(x,y);
        Point rally=ui.game.tower(13).rally();
        check(!ui.rallying && rally.x()>1230 && rally.y()>780,"大地图跨界集结");
        ui.returnHome();
        ui.resume();
        check(ui.game.tower(13).rally().equals(rally) && !camera.zoomed(),"旧画布外的集结点存档");
        ui.handleKey(VK_ADD);
        ui.handleKey(VK_RIGHT);
        check(camera.leftFraction()>0,"键盘平移");
        ui.handleKey(VK_1);
        drag(450,446,0,0);
        check(ui.blueprint==null,"右键轻点仍取消选塔");
        click(467,799);
        check(!camera.zoomed(),"快捷栏恢复全图");
        ui.handleKey(VK_SPACE);
        ui.advance(4);
        mouse(MOUSE_MOVED,1297,712,NOBUTTON);
        draw("lanes");
        click(1297,712);
        check(camera.zoomed() && camera.topFraction()>.4,"追踪 D 路最前方的敌人");
        draw("overview");
        ui.handleKey(VK_0);
        awaitDevice(0);
        mouse(MOUSE_MOVED,396,387,NOBUTTON);
        draw("volcanoReady");
        ui.handleKey(VK_J);
        check(ui.game.mechanismActive(0)>0,"喷口快捷键");
        ui.advance(.20);
        draw("eruption");
        ui.returnHome();
    }

    private void lastWave() throws Exception {
        Recording log=PlaythroughTest.run(7,Difficulty.NORMAL);
        Session session=new Session(Atlas.stage(7),log.difficulty(),log.seed(),log.unlockMask());
        for(Order order:log.orders()) {
            while(session.game().tick()<order.tick()) {
                check(session.game().phase()==Phase.ACTIVE,"缺少前置命令");
                session.game().step();
            }
            if(order.op()==Order.Op.START && session.game().wave()==11) break;
            check(session.submit(order.op(),order.p(),order.q()),"重现末波布阵");
        }
        ui.attach(session);
        ui.handleKey(VK_TAB);
        check(ui.scout.population().size()==10,"末波十种敌人");
        mouse(MOUSE_MOVED,651,362,NOBUTTON);
        draw("scout10");
        click(1146,319);
        check(ui.dialog==DETAIL,"十种敌人中最后一项可点击");
        ui.book.finish(log);
        ui.replay();
        wheel(520,434,-2);
        ui.handleKey(VK_J);
        check(ui.playback!=null && camera.zoomed() && ui.game.mechanismCooldown(0)==0,"录像导航不能手动施放");
        for(int i=0;i<=log.tick() && !ui.ended();i++) ui.advance(1.0/60);
        check(log.agreesWith(ui.game),"放大观看不改变录像结算");
        ui.start(1);
        wheel(522,340,-3);
        check(!camera.large() && !camera.zoomed(),"旧地图坐标保持不变");
    }

    public static void main(String[] args) throws Exception {
        Path folder=Files.createTempDirectory("firefly-expedition-");
        try {
            SwingUtilities.invokeAndWait(()->{
                try(ForestPanel panel=new ForestPanel(folder)) {
                    var test=new ExpeditionInterfaceTest(panel,args.length==0?null:Path.of(args[0]));
                    test.openCanal();
                    test.riftCamera();
                    test.lastWave();
                } catch(Exception ex) { throw new AssertionError(ex); }
            });
            System.out.println("ExpeditionInterfaceTest passed: map, lanes, camera, rally, mechanisms, nova, save, replay");
        } finally {
            Files.deleteIfExists(folder.resolve(Archive.FILE));
            Files.deleteIfExists(folder.resolve(Archive.BACKUP));
            Files.delete(folder);
        }
    }
}
