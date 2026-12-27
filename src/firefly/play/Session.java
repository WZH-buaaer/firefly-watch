package firefly.play;

import firefly.data.Difficulty;
import firefly.data.Loadout;
import firefly.data.Stage;
import firefly.engine.Game;
import java.util.ArrayList;
import java.util.List;

/** 所有改变战局的输入经由本类提交，播放速度、选中状态等仅属于界面。 */
public final class Session {
    private final Game game;
    private final List<Order> history = new ArrayList<>();

    public Session(Stage stage, Difficulty difficulty, long seed) {
        this(stage, difficulty, seed, 0);
    }

    public Session(Stage stage, Difficulty difficulty, long seed, int mask) {
        this.game = new Game(stage, difficulty, seed, new Loadout(stage.id(), mask));
    }

    public Session(Recording saved) {
        if (saved.finished()) {
            throw new IllegalArgumentException("已结束的记录只能回放");
        }
        this.game = new Playback(saved).fastForward();
        history.addAll(saved.orders());
    }

    public Game game() {
        return game;
    }

    public boolean submit(Order.Op op, int p, int q) {
        // 反复更改目标和集结点不消耗金币。即使达到录像容量，也要为开波和选遗物留位。
        int available = Recording.MAX_ORDERS-history.size();
        int protectedSlots = (game.stage().waves()-game.wave())*2;
        if (available <= 0 || (available <= protectedSlots && op != Order.Op.START && op != Order.Op.CHOOSE)) {
            return false;
        }
        Order order = new Order(game.tick(), op, p, q);
        if (!order.execute(game)) {
            return false;
        }
        history.add(order);
        return true;
    }

    public Recording snapshot() {
        return new Recording(game.stage().id(), game.difficulty(), game.seed(),
                game.tick(), game.phase(), game.wave(), game.lives(),
                game.coins(), game.kills(), game.score(), history, game.loadout().mask());
    }
}
