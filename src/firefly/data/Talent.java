package firefly.data;

import java.util.Objects;

/**
 * 三级塔的两项专长可分别升级。每项记录未加点的基础值、每级增量和各级实际价格。
 * 控制时长以逻辑帧存储，百分比用整数存储。面板读到的数值和战斗使用同一数据源。
 */
public enum Talent {
    HUNT("猎甲箭", "对有护甲的敌人增伤", 0, 20, 100, 125, 150),
    FINISH("追猎", "对生命不高于35%的目标增伤", 0, 25, 105, 145),
    VOLLEY("繁枝", "增加可同时命中的目标", 3, 1, 130, 175),
    BARB("倒刺", "提高副箭威力", 50, 10, 120, 160),

    DEEP_FREEZE("长冬", "延长每第四发的冻结时间", 48, 6, 90, 120, 155),
    SHATTER("碎霜", "命中已减速的目标时增伤", 0, 20, 105, 145),
    SURGE("涌潮", "扩大溅射减速范围", 74, 18, 125, 165),
    SPRAY("冰浪", "提高溅射伤害", 50, 15, 120, 160),

    EMBER("炽芯", "提高每次灼烧伤害", 7, 3, 115, 155),
    KINDLE("复燃", "炮弹命中燃烧目标时增伤", 0, 20, 110, 150),
    SCATTER("散弹", "扩大外圈爆炸范围", 150, 18, 150, 195),
    SHRAPNEL("锋片", "提高外圈爆炸威力", 60, 15, 135, 175),

    FORK("雷网", "增加连锁目标上限", 5, 1, 130, 165),
    ARC("长弧", "延长闪电跳跃距离", 124, 26, 120, 155),
    HUSH("静夜", "延长沉默，首领时长减六成", 60, 15, 110, 140),
    CONDUCT("月引", "降低连锁伤害衰减", 78, 6, 140, 180),

    RECRUIT("卫队扩编", "每级增派一名橡盾守卫", 3, 1, 150, 180),
    OAK("橡木守护", "存活守卫定期回血并减伤", 0, 20, 220),
    SKY("猎空", "对飞行目标增伤", 0, 30, 95, 125, 150),
    SNARE("绊索箭", "命中附带一秒减速", 0, 20, 120, 170),

    BLOOM("孢子风", "扩大孢云的传播范围", 78, 18, 125, 165),
    MIST("腐雾", "提高传给近邻的每层毒伤", 5, 2, 105, 150),
    VENOM("寒毒", "提高对受控者施加的毒伤", 9, 3, 110, 150),
    FRACTURE("霜裂", "命中减速或冻结目标时增伤", 0, 35, 95, 130),

    FOCUS("聚芒", "提高单层毒素的引爆威力", 48, 14, 110, 155),
    SUNDER("碎盾", "穿盾命中时追加魔法伤害", 0, 50, 95, 145),
    MIRROR("万花镜", "增加光束折射目标", 1, 1, 135, 175),
    CHILL_RAY("寒光", "增强一秒内的减速效果", 20, 10, 115, 160);

    private final String title;
    private final String description;
    private final int base;
    private final int step;
    private final int[] prices;

    Talent(String title, String description, int base, int step, int... prices) {
        this.title = title;
        this.description = description;
        this.base = base;
        this.step = step;
        this.prices = prices;
    }

    /** 存档仅需记录专长槽 0 或 1，由三级分支确定实际效果。 */
    public static Talent of(Branch branch, int index) {
        Objects.checkIndex(index, 2);
        return switch (Objects.requireNonNull(branch)) {
            case RANGER -> index == 0 ? HUNT : FINISH;
            case THORN -> index == 0 ? VOLLEY : BARB;
            case GLACIER -> index == 0 ? DEEP_FREEZE : SHATTER;
            case TIDE -> index == 0 ? SURGE : SPRAY;
            case VOLCANO -> index == 0 ? EMBER : KINDLE;
            case CLUSTER -> index == 0 ? SCATTER : SHRAPNEL;
            case STORM -> index == 0 ? FORK : ARC;
            case ECLIPSE -> index == 0 ? HUSH : CONDUCT;
            case SHIELD -> index == 0 ? RECRUIT : OAK;
            case HUNTER -> index == 0 ? SKY : SNARE;
            case MIASMA -> index == 0 ? BLOOM : MIST;
            case BLIGHT -> index == 0 ? VENOM : FRACTURE;
            case SUNLANCE -> index == 0 ? FOCUS : SUNDER;
            case AURORA -> index == 0 ? MIRROR : CHILL_RAY;
        };
    }

    public String title() { return title; }
    public String description() { return description; }
    public int maxRank() { return prices.length; }

    /** 从当前级升至下一级所需金币，满级时为零。 */
    public int cost(int currentRank) {
        Objects.checkIndex(currentRank, maxRank() + 1);
        return currentRank == maxRank() ? 0 : prices[currentRank];
    }

    public int value(int rank) {
        return base + step * Objects.checkIndex(rank, maxRank() + 1);
    }

    public double ratio(int rank) {
        return value(rank) / 100.0;
    }

    public String effect(int rank) {
        int n = value(rank);
        return switch (this) {
            case HUNT -> "对护甲目标 +" + n + "%";
            case FINISH -> "对残血目标 +" + n + "%";
            case VOLLEY -> "一轮最多射击 " + n + " 个目标";
            case BARB -> "副箭威力 " + n + "%";
            case DEEP_FREEZE -> "冻结 " + (n / 30.0) + " 秒";
            case SHATTER -> "对减速目标 +" + n + "%";
            case SURGE -> "溅射半径 " + n;
            case SPRAY -> "溅射威力 " + n + "%";
            case EMBER -> "每半秒灼烧 " + n + " 点";
            case KINDLE -> "对燃烧目标 +" + n + "%";
            case SCATTER -> "外圈半径 " + n;
            case SHRAPNEL -> "外圈威力 " + n + "%";
            case FORK -> "连锁最多命中 " + n + " 个目标";
            case ARC -> "跳跃距离 " + n;
            case HUSH -> "沉默 " + (n / 30.0) + " 秒";
            case CONDUCT -> "每跳保留 " + n + "% 伤害";
            case RECRUIT -> "每营 " + n + " 名橡盾守卫";
            case OAK -> rank == 0 ? "无自动回复和物抗" : "每2秒回血" + n + "%，物抗10%";
            case SKY -> "对飞行目标 +" + n + "%";
            case SNARE -> "命中减速 " + n + "%";
            case BLOOM -> "传毒半径 " + n;
            case MIST -> "近邻每层毒伤 " + n + " 点";
            case VENOM -> "受控每层毒伤 " + n + " 点";
            case FRACTURE -> "对受控目标 +" + n + "%";
            case FOCUS -> "每层引爆 " + n + " 点";
            case SUNDER -> "穿盾追加 " + n + " 点";
            case MIRROR -> "折射至 " + n + " 个近邻";
            case CHILL_RAY -> "光束减速 " + n + "%";
        };
    }
}
