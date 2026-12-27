package firefly.store;

import firefly.data.Difficulty;
import firefly.data.Atlas;
import firefly.engine.Phase;
import firefly.play.Recording;
import java.util.EnumSet;
import java.util.Set;

/** 玩家档案。最高分和星级分别取最大值，所以一次低分三星不会抹掉旧的高分。 */
public final class Logbook {
    private static final int MAPS = Atlas.size();
    private final Best[][] records = new Best[MAPS][Difficulty.values().length];
    private final EnumSet<Badge> badges = EnumSet.noneOf(Badge.class);
    private Recording current;
    private Recording last;
    private int rounds;
    private int victories;
    private int kills;
    private boolean sound = true;
    private boolean music = true;

    public record Best(int score, int stars) {
        public Best {
            if (score < 0 || stars < 0 || stars > 3) {
                throw new IllegalArgumentException("异常的关卡纪录");
            }
        }
    }

    public Logbook() {
        for (Best[] row : records) {
            java.util.Arrays.fill(row, new Best(0, 0));
        }
    }

    public Best best(int map, Difficulty difficulty) {
        return records[map - 1][difficulty.ordinal()];
    }

    public int rounds() { return rounds; }
    public int victories() { return victories; }
    public int kills() { return kills; }
    public Recording current() { return current; }
    public Recording last() { return last; }
    public Set<Badge> badges() { return Set.copyOf(badges); }
    public boolean sound() { return sound; }
    public void sound(boolean value) { sound = value; }
    public boolean music() { return music; }
    public void music(boolean value) { music = value; }

    /** 勋章是永久进度的唯一来源。开局把权限数值复制到战局，之后不再随档案变化。 */
    public int unlockMask() {
        int mask = 0;
        for (Badge badge : badges) mask |= badge.unlockBit();
        return mask;
    }

    public void checkpoint(Recording recording) {
        if (recording.finished()) {
            throw new IllegalArgumentException("结算后的战局不能用作断点");
        }
        current = recording;
    }

    /** 返回本局首次点亮的勋章，便于在结算页提示。 */
    public Set<Badge> finish(Recording recording) {
        if (!recording.finished()) {
            throw new IllegalArgumentException("战斗尚未结束");
        }
        last = recording;
        current = null;
        rounds++;
        kills += last.kills();
        if (last.phase() == Phase.WON) {
            victories++;
        }
        Best old = best(last.map(), last.difficulty());
        setBest(last.map(), last.difficulty(), new Best(
                Math.max(old.score(), last.score()), Math.max(old.stars(), last.stars())));
        Set<Badge> unlocked = EnumSet.noneOf(Badge.class);
        for (Badge badge : Badge.values()) {
            if (badge.earned(last) && badges.add(badge)) {
                unlocked.add(badge);
            }
        }
        return unlocked;
    }

    void setBest(int map, Difficulty difficulty, Best value) {
        records[map - 1][difficulty.ordinal()] = value;
    }

    void restore(int rounds, int victories, int kills, Recording last, Set<Badge> awards) {
        if (rounds < 0 || victories < 0 || victories > rounds || kills < 0
                || (last != null && !last.finished())) {
            throw new IllegalArgumentException("累计纪录异常");
        }
        this.rounds = rounds;
        this.victories = victories;
        this.kills = kills;
        this.last = last;
        this.badges.addAll(awards);
    }
}
