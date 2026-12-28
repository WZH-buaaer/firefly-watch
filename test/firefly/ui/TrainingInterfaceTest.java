package firefly.ui;

import firefly.data.*;
import firefly.engine.*;
import firefly.play.*;
import firefly.store.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import static firefly.ui.ForestPanel.Dialog.*;
import firefly.play.Order.Op;

/** 在真实面板中验证新手流程和专长。后期资金通过正常的紫雾沼泽战局取得。 */
public final class TrainingInterfaceTest {
    private final BufferedImage canvas=new BufferedImage(1360,820,BufferedImage.TYPE_INT_RGB);
    private final Path output;
    private final ForestPanel panel;

    private TrainingInterfaceTest(ForestPanel ui,Path screenshots) {
        output=screenshots;
        panel=ui;
        panel.setSize(1360,820);
    }

    private void draw(String name) throws Exception {
        var g=canvas.createGraphics();
        panel.paint(g);
        g.dispose();
        if(output!=null && name!=null) {
            Files.createDirectories(output);
            ImageIO.write(canvas,"png",output.resolve(name+".png").toFile());
        }
    }

    private void mouse(int id,int x,int y) {
        panel.dispatchEvent(new MouseEvent(panel,id,0,0,x,y,1,false,MouseEvent.BUTTON1));
    }

    private void click(int x,int y) throws Exception {
        draw(null);
        mouse(MouseEvent.MOUSE_PRESSED,x,y);
        mouse(MouseEvent.MOUSE_RELEASED,x,y);
    }

    private static void check(boolean condition,String reason) {
        if(!condition) throw new AssertionError(reason);
    }

    private void tutorial() throws Exception {
        click(988,55);
        check(panel.dialog==SETTINGS,"设置入口");
        draw(null);
        mouse(MouseEvent.MOUSE_PRESSED,770,244);
        mouse(MouseEvent.MOUSE_DRAGGED,746,244);
        mouse(MouseEvent.MOUSE_RELEASED,746,244);
        click(820,317);
        check(panel.book.musicVolume()==50 && panel.book.soundVolume()==75,"独立拖动两个音量");
        click(950,416);
        check(!panel.book.tips(),"关闭新敌提示");
        click(950,416);
        draw("settings");
        click(667,650);
        click(278,560);
        click(622,550);
        check(panel.dialog==CATALOG && panel.catalog==Branch.SHIELD,"查看专长图鉴");
        draw("catalog");
        panel.handleKey(KeyEvent.VK_ESCAPE);
        click(145,73);
        panel.start(1);
        check(panel.lessons.teaching(),"全新档案有教程");
        click(1160,665);
        click(713,258);
        check(panel.dialog==DETAIL && panel.inspectType==EnemyType.SLIME,"侦察中打开详情");
        check(!panel.book.known(EnemyType.SLIME),"预览不收录");
        panel.handleKey(KeyEvent.VK_ESCAPE);
        check(panel.dialog==SCOUT,"从详情返回侦察");
        click(830,620);
        check(panel.game.towers().size()==1,"跟随引导建造");
        click(1254,524);
        check(panel.game.towers().isEmpty() && panel.game.coins()==190,"按钮撤销");
        click(1285,574);
        check(panel.book.tutorialDone(),"可跳过教程");
        panel.advance(3);
        panel.handleKey(KeyEvent.VK_1);
        click(322,368);
        click(1168,730);
        panel.advance(1.3);
        check(panel.book.known(EnemyType.SLIME) && panel.dialog==NONE,"实战首次发现且不暂停");
        draw("newcomer");
        int frame=panel.game.tick();
        click(1120,699);
        check(panel.dialog==DETAIL && panel.inspectEnemy!=null,"初遇卡打开个体详情");
        panel.advance(.4);
        check(panel.game.tick()==frame,"只在详情页暂停");
        click(680,624);
        Enemy enemy=panel.game.enemies().get(0);
        click(20+(int)enemy.x(),92+(int)enemy.y());
        check(panel.dialog==DETAIL && panel.inspectEnemy==enemy,"点选具体怪物");
        draw("inspect");
        panel.handleKey(KeyEvent.VK_ESCAPE);
        panel.handleKey(KeyEvent.VK_Z);
        check(!panel.game.towers().isEmpty(),"开波后不能撤销");
        panel.handleKey(KeyEvent.VK_P);
        click(680,640);
        check(panel.dialog==SETTINGS,"暂停页设置");
        panel.handleKey(KeyEvent.VK_ESCAPE);
        check(panel.dialog==PAUSE,"从设置返回暂停层");
        panel.returnHome();
        panel.guide();
        click(680,145);
        draw("collection");
        click(230,268);
        check(panel.dialog==DETAIL,"已发现的怪物可以查看详情");
        panel.closeDetail();
        panel.leaveGuide();
    }

    private void lateBattle() throws Exception {
        Recording log=PlaythroughTest.run(4,Difficulty.NORMAL);
        panel.attach(new Session(Atlas.stage(4),log.difficulty(),log.seed(),log.unlockMask()));
        int next=0;
        while(!(panel.game.wave()==10 && panel.game.phase()==Phase.READY)) {
            check(!panel.ended() && panel.game.tick()<log.tick(),"应达到第十波结束");
            if(next<log.orders().size() && log.orders().get(next).tick()==panel.game.tick()) {
                Order o=log.orders().get(next++);
                check(panel.order(o.op(),o.p(),o.q()),"实战前置指令");
            } else {
                check(panel.game.phase()==Phase.ACTIVE,"缺失战斗指令");
                panel.advance(1.0/30);
            }
        }
        panel.advance(3);
        panel.scout();
        draw("scoutLate");
        panel.handleKey(KeyEvent.VK_ESCAPE);
        for(Tower t:java.util.List.copyOf(panel.game.towers())) {
            if(t.slot()==4 || panel.game.coins()<2100) panel.order(Op.SELL,t.slot(),0);
        }
        panel.handleKey(KeyEvent.VK_P);
        click(680,640);
        check(panel.dialog==SETTINGS,"后期备战可以进入设置");
        click(950,515);
        panel.handleKey(KeyEvent.VK_ESCAPE);
        panel.handleKey(KeyEvent.VK_P);
        int before=panel.game.coins();
        check(panel.order(Op.BUILD,4,TowerType.CAMP.ordinal()),"建营");
        check(!panel.book.tutorialDone(),"后期重新开启教程应留到下一局");
        var p=panel.game.stage().slots().get(4);
        click((int)p.x()+20,(int)p.y()+92);
        click(1180,407);
        click(1180,407);
        click(440,544);
        check(panel.game.tower(4).branch()==Branch.SHIELD,"选择橡盾");
        click(1180,407);
        check(panel.dialog==TRAIN,"三级可训练");
        panel.advance(3);
        draw("talents");
        click(451,519);
        click(451,519);
        check(panel.game.guards().size()==5 && panel.game.tower(4).rank(0)==2,"两次扩编");
        panel.handleKey(KeyEvent.VK_2);
        panel.handleKey(KeyEvent.VK_2);
        check(panel.game.tower(4).rank(1)==1 && panel.game.coins()==before-940,"橡木守护只购买一次");
        panel.advance(3);
        draw("oak");
        click(680,661);
        panel.advance(3);
        draw("guards5");
        panel.handleKey(KeyEvent.VK_Z);
        check(panel.game.tower(4).rank(1)==0 && panel.game.guards().size()==5,"撤销守护");
        panel.handleKey(KeyEvent.VK_Z);
        check(panel.game.guards().size()==4,"撤销扩编");
        panel.returnHome();
        panel.resume();
        check(panel.game.guards().size()==4 && panel.game.tower(4).rank(0)==1,"专长随断点恢复");
        check(panel.order(Op.SELL,4,0) && panel.order(Op.BUILD,4,TowerType.FROST.ordinal()),"更换冰晶花");
        check(panel.order(Op.UPGRADE,4,0) && panel.order(Op.SPECIALIZE,4,Branch.GLACIER.ordinal()),"进阶极寒雪莲");
        click((int)p.x()+20,(int)p.y()+92);
        panel.handleKey(KeyEvent.VK_U);
        int coins=panel.game.coins();
        for(int n=0;n<3;n++) {
            panel.handleKey(KeyEvent.VK_1);
            if(n==1) {
                panel.advance(3);
                draw("frost");
            }
        }
        check(panel.game.tower(4).rank(0)==3 && coins-panel.game.coins()==365,"长冬三级");
        panel.handleKey(KeyEvent.VK_ESCAPE);
        panel.returnHome();
    }

    public static void main(String[] args) throws Exception {
        Path dir=Files.createTempDirectory("firefly-training-");
        try {
            SwingUtilities.invokeAndWait(()->{
                try(ForestPanel ui=new ForestPanel(dir)) {
                    TrainingInterfaceTest test=new TrainingInterfaceTest(ui,args.length>0?Path.of(args[0]):null);
                    test.tutorial();
                    check(new Archive(dir).load().tutorialDone(),"跳过教程后写入档案");
                    test.lateBattle();
                } catch(Exception ex) {throw new AssertionError(ex);}
            });
            var profile=new Archive(dir).load();
            check(profile.musicVolume()==50 && profile.soundVolume()==75,"音量可持久化");
            check(profile.known(EnemyType.SLIME) && !profile.tutorialDone(),"保存图鉴与重开引导的选择");
            System.out.println("TrainingInterfaceTest passed: guidance, settings, encounters, inspection, training, undo, resume");
        } finally {
            Files.deleteIfExists(dir.resolve(Archive.FILE));
            Files.deleteIfExists(dir.resolve(Archive.BACKUP));
            Files.delete(dir);
        }
    }
}
