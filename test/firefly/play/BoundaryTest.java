package firefly.play;

import firefly.data.*;
import firefly.store.*;
import java.nio.file.*;
import java.util.List;
import static firefly.play.Order.Op.*;

/** 路段与射程的边界、侦察的只读性、异常指令和存档恢复。 */
public final class BoundaryTest {
    private static void require(boolean condition) {
        if (!condition) throw new AssertionError("边界条件未满足");
    }

    private static void close(double actual, double expected) {
        require(Math.abs(actual - expected) < 1e-8);
    }

    private static void coverage() {
        Route route = new Route(List.of(new Point(0,0), new Point(20,0)));
        close(Scout.covered(route,new Point(2.5,0),1),2);
        close(Scout.covered(route,new Point(10,3),5),8);
        close(Scout.covered(route,new Point(0,0),7),7);
        close(Scout.covered(route,new Point(10,5),5),0);
        close(Scout.covered(route,new Point(10,0),50),20);
        close(Scout.covered(route,new Point(20,9),1),0);
    }

    private static void scout() {
        for(int id=1;id<=Atlas.size();id++) {
            Session session=new Session(Atlas.stage(id),Difficulty.NORMAL,356);
            while(session.game().coins()>=70) {
                Recording before=session.snapshot();
                Scout analysis=new Scout(session.game());
                require(before.equals(session.snapshot()));
                var proposal=analysis.proposal().orElseThrow();
                require(proposal.reach()>0);
                require(session.game().loadout().allows(proposal.type()));
                require(session.submit(BUILD,proposal.slot(),proposal.type().ordinal()));
                require(!session.submit(BUILD,proposal.slot(),proposal.type().ordinal()));
            }
            require(new Scout(session.game()).proposal().isEmpty());
        }
    }

    private static void damagedArchive() throws Exception {
        Path path=Files.createTempDirectory("firefly-restore-");
        try {
            Session session = new Session(Atlas.stage(1),Difficulty.NORMAL,275);
            Logbook book = new Logbook();
            Archive disk = new Archive(path);
            Recording initial = session.snapshot();
            book.checkpoint(initial);
            disk.save(book);
            require(session.submit(BUILD,0,0));
            book.checkpoint(session.snapshot());
            disk.save(book);
            byte[] damaged=Files.readAllBytes(path.resolve(Archive.FILE));
            damaged[damaged.length-1]^=1;
            Files.write(path.resolve(Archive.FILE),damaged);
            Archive recovery=new Archive(path);
            require(recovery.load().current().equals(initial));
            require(!recovery.warning().isEmpty());
            Files.write(path.resolve(Archive.BACKUP),new byte[]{42});
            require(new Archive(path).load().current()==null);
        } finally {
            Files.deleteIfExists(path.resolve(Archive.FILE));
            Files.deleteIfExists(path.resolve(Archive.BACKUP));
            Files.delete(path);
        }
    }

    private static void orderCapacity() {
        Session session = new Session(Atlas.stage(1),Difficulty.NORMAL,520);
        require(session.submit(BUILD,0,TowerType.BUD.ordinal()));
        int remaining = Recording.MAX_ORDERS-session.game().stage().waves()*2-1;
        for (int i=0; i<remaining; i++) {
            require(session.submit(TARGET,0,i%2==0?1:0));
        }
        require(!session.submit(TARGET,0,2));
        require(session.submit(START,0,0));
        require(new Playback(session.snapshot()).fastForward().wave()==1);
    }

    public static void main(String[] args) throws Exception {
        coverage();
        scout();
        damagedArchive();
        orderCapacity();
        ProgressTest.main(args);
        System.out.println("BoundaryTest passed: coverage, advice, corrupted files and backup");
    }
}
