package firefly.play;

import firefly.data.Loadout;
import firefly.data.Stage;
import firefly.engine.Game;
import firefly.engine.Phase;

/** 顺序回放器。读档与观看录像走同一条路径，唯一的区别是是否逐帧展示。 */
public final class Playback {
    private final Recording source;
    private final Game game;
    private final int orderCount;
    private int cursor;
    private int trialCount;

    public Playback(Recording source) {
        this(source, source.stage(), source.orders().size());
    }

    private Playback(Recording source, Stage stage, int orderCount) {
        this.source = source;
        this.orderCount = orderCount;
        // 只使用当时已获得的权限，回看录像不会受本次结算后点亮的勋章影响。
        Loadout loadout = new Loadout(source.map(), source.unlockMask(), source.trial());
        game = new Game(stage, source.difficulty(), source.seed(), loadout);
        applyPending();
    }

    /** 与正常快进共用操作顺序，只截断最后一次布阵。撤销可能改变金币，不能沿用末帧的余额。 */
    static Game beforeLastOrder(Recording source, Stage stage) {
        Game restored = new Playback(source, stage, source.orders().size() - 1).fastForward();
        if (restored.phase() != Phase.READY || restored.wave() != source.wave()
                || restored.lives() != source.lives() || restored.kills() != source.kills()
                || restored.score() != source.score()) {
            throw new IllegalStateException("撤销不能改变已结算的战斗");
        }
        return restored;
    }

    private void applyPending() {
        // READY 和 CHOICE 不消耗时间。在此执行完同一时刻的所有操作，才可走下一帧。
        while (cursor < orderCount) {
            Order next = source.orders().get(cursor);
            if (next.tick() > game.tick()) {
                break;
            }
            if (!next.execute(game)) {
                throw new IllegalArgumentException("无法重现第 " + (cursor + 1) + " 条指令");
            }
            if (TrialGoal.tracks(game, next)) trialCount++;
            cursor++;
        }
        if (complete() && (cursor != orderCount ||
                (orderCount == source.orders().size() && !source.agreesWith(game)))) {
            throw new IllegalArgumentException("复演结果与记录不一致");
        }
        if (!complete() && game.phase() != Phase.ACTIVE) {
            throw new IllegalArgumentException("缺少开波或祝福指令");
        }
    }

    public void step() {
        if (!complete()) {
            game.step();
            applyPending();
        }
    }

    public boolean complete() {
        return game.tick() == source.tick();
    }

    public Game game() {
        return game;
    }

    public TrialGoal trialGoal() {
        return TrialGoal.live(game, trialCount);
    }

    public Game fastForward() {
        while (!complete()) {
            step();
            game.drainEffects();
        }
        game.drainEffects();
        return game;
    }
}
