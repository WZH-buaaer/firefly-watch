package firefly.play;

import firefly.data.Atlas;
import firefly.data.Loadout;
import firefly.engine.Game;
import firefly.engine.Phase;

/** 顺序回放器。读档与观看录像走同一条路径，唯一的区别是是否逐帧展示。 */
public final class Playback {
    private final Recording source;
    private final Game game;
    private int cursor;

    public Playback(Recording source) {
        this.source = source;
        // 只使用当时已获得的权限，回看录像不会受本次结算后点亮的勋章影响。
        Loadout loadout = new Loadout(source.map(), source.unlockMask());
        game = new Game(Atlas.stage(source.map()), source.difficulty(), source.seed(), loadout);
        applyPending();
    }

    private void applyPending() {
        // READY 和 CHOICE 不消耗时间。在此执行完同一时刻的所有操作，才可走下一帧。
        while (cursor < source.orders().size()) {
            Order next = source.orders().get(cursor);
            if (next.tick() > game.tick()) {
                break;
            }
            if (!next.execute(game)) {
                throw new IllegalArgumentException("无法重现第 " + (cursor + 1) + " 条指令");
            }
            cursor++;
        }
        if (complete() && (cursor != source.orders().size() || !source.agreesWith(game))) {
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

    public Game fastForward() {
        while (!complete()) {
            step();
            game.drainEffects();
        }
        game.drainEffects();
        return game;
    }
}
