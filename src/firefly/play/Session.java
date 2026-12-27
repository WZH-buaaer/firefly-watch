package firefly.play;

import firefly.data.Difficulty;
import firefly.data.Stage;
import firefly.engine.Game;
import java.util.ArrayList;
import java.util.List;

/** 所有改变战局的输入经由本类提交，播放速度、选中状态等仅属于界面。 */
public final class Session {
    private final Game game;
    private final List<Order> history = new ArrayList<>();

    public Session(Stage stage, Difficulty difficulty, long seed) {
        this.game = new Game(stage, difficulty, seed);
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
                game.coins(), game.kills(), game.score(), history);
    }
}
