package firefly.data;

import java.util.List;
import java.util.Objects;
import static firefly.data.TowerType.*;

/**
 * 开局时冻结可用的塔和进阶权限。掩码仅存永久解锁的四条路线，
 * 关卡限制在回放时仍然有效。位号显式指定，避免调整枚举顺序改变存档含义。
 */
public record Loadout(int map, int mask, boolean trial) {
    private static final int ALL = 0b1111;
    private static final List<TowerType> FULL_ROSTER = List.of(TowerType.values());
    private static final List<List<TowerType>> MAPS = List.of(
            FULL_ROSTER,
            List.of(BUD, MORTAR, SPARK, CAMP, PRISM),
            List.of(BUD, FROST, SPARK, CAMP, SPORE),
            List.of(BUD, FROST, MORTAR, CAMP, SPORE, PRISM),
            FULL_ROSTER, FULL_ROSTER, FULL_ROSTER);

    public Loadout(int map, int mask) {
        this(map, mask, false);
    }

    public Loadout {
        if ((mask & ~ALL) != 0 || (trial && mask != ALL)) {
            throw new IllegalArgumentException("无法识别的永久解锁标记");
        }
        towers(map);
    }

    public static List<TowerType> towers(int map) {
        if (map < 1 || map > MAPS.size()) {
            throw new IllegalArgumentException("关卡没有对应的出战配置");
        }
        return MAPS.get(map - 1);
    }

    public List<TowerType> roster() {
        return trial ? Trial.of(map).roster() : towers(map);
    }

    public boolean allows(TowerType type) {
        return type != null && roster().contains(type);
    }

    public boolean allows(Branch branch) {
        if (branch == null || !allows(branch.type())) return false;
        int need = unlockBit(branch);
        return (mask & need) == need;
    }

    public static int unlockBit(Branch branch) {
        return switch (Objects.requireNonNull(branch)) {
            case TIDE -> 1;
            case CLUSTER -> 2;
            case ECLIPSE -> 4;
            case HUNTER -> 8;
            default -> 0;
        };
    }

    /** 锁定时给出达成条件，和勋章页面复用同一份文案。 */
    public static String requirement(Branch branch) {
        return switch (branch) {
            case TIDE -> "首次守住灯屋";
            case CLUSTER -> "单局施放 Q / E 至少 5 次";
            case ECLIPSE -> "一局建过四种塔";
            case HUNTER -> "任意关卡获得三星";
            default -> "";
        };
    }
}
