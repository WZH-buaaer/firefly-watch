package firefly.play;

import firefly.data.Difficulty;
import firefly.data.Loadout;
import firefly.data.Stage;
import firefly.engine.Game;
import firefly.engine.Phase;
import java.util.ArrayList;
import java.util.List;

/** 所有改变战局的输入经由本类提交，播放速度、选中状态等仅属于界面。 */
public final class Session {
    private Game game;
    private final List<Order> history = new ArrayList<>();
    private int trialCount;

    public Session(Stage stage, Difficulty difficulty, long seed) {
        this(stage, difficulty, seed, stage.trial() ? 15 : 0);
    }

    public Session(Stage stage, Difficulty difficulty, long seed, int mask) {
        this.game = new Game(stage, difficulty, seed, new Loadout(stage.id(), mask, stage.trial()));
    }

    public Session(Recording saved) {
        if (saved.finished()) {
            throw new IllegalArgumentException("已结束的记录只能回放");
        }
        this.game = new Playback(saved).fastForward();
        history.addAll(saved.orders());
        trialCount = TrialGoal.count(saved);
    }

    public TrialGoal trialGoal() {
        return TrialGoal.live(game, trialCount);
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
        if (TrialGoal.tracks(game, order)) trialCount++;
        return true;
    }

    /** 备战期间时钟不走。只撤销本帧末尾的布阵命令，不能退回战斗或重选遗物。 */
    public boolean canUndo() {
        if (game.phase() != Phase.READY || history.isEmpty()) return false;
        Order last = history.get(history.size() - 1);
        if (last.tick() != game.tick()) return false;
        return switch (last.op()) {
            case BUILD, UPGRADE, SPECIALIZE, TRAIN, RALLY, SELL, TARGET, SPIRIT, MOVE_SPIRIT -> true;
            case START, CHOOSE, FREEZE, NOVA, COMMAND, ACTIVATE, INVOKE -> false;
        };
    }

    /**
     * 用提交前的操作序列重建本局，因而能精确恢复已售塔、原有集结点和士兵。
     * 成功才移除最后一条操作，结算勋章和后续录像也只会看到保留的历史。
     */
    public boolean undo() {
        if (!canUndo()) return false;
        Game restored = Playback.beforeLastOrder(snapshot(), game.stage());
        Order removed = history.remove(history.size() - 1);
        if (TrialGoal.tracks(game, removed)) trialCount--;
        game = restored;
        return true;
    }

    public Recording snapshot() {
        return new Recording(game.stage().id(), game.difficulty(), game.seed(),
                game.tick(), game.phase(), game.wave(), game.lives(),
                game.coins(), game.kills(), game.score(), history, game.loadout().mask(), game.stage().trial());
    }
}
