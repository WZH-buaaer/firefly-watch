package firefly.data;

/**
 * 植物图鉴。一条成长记录描述一级属性，价格为升到该级所需的增量花费。
 * attackTicks 是两次攻击的间隔。power 的含义由塔种决定，详见各项说明。
 */
public enum TowerType {
    BUD("豆荚射手", "连续射击，适合单体输出",
            new Rank(70, 168, 10, 16, 0),
            new Rank(80, 182, 19, 14, 0),
            new Rank(145, 196, 34, 12, 0)),

    // power 表示减速比例。例如 0.38 表示以原速度的 62% 移动。
    FROST("冰晶花", "冰霜命中后减速两秒",
            new Rank(84, 160, 12, 27, 0.38),
            new Rank(85, 178, 22, 24, 0.49),
            new Rank(150, 196, 37, 20, 0.60)),

    // power 表示爆炸半径。
    MORTAR("南瓜炮", "重炮轰击，造成范围伤害",
            new Rank(115, 190, 29, 52, 72),
            new Rank(125, 205, 54, 47, 82),
            new Rank(220, 222, 94, 42, 95)),

    // power 表示单次攻击最多命中的敌人数，含首个目标。
    SPARK("雷光菇", "闪电能跳向邻近的敌人",
            new Rank(135, 171, 14, 25, 3),
            new Rank(145, 184, 24, 22, 4),
            new Rank(250, 200, 38, 19, 5)),

    // 兵营的射程表示可部署距离。伤害和间隔按每名士兵计算，power 是单兵生命值。
    CAMP("巡林兵营", "派兵拦路，可调整集结点",
            new Rank(100, 188, 11, 30, 68),
            new Rank(105, 204, 18, 26, 90),
            new Rank(185, 220, 26, 22, 124)),

    // power 表示每层毒素每半秒的伤害，最多叠加三层。
    SPORE("毒孢菇", "叠毒三层，持续伤害三秒",
            new Rank(90, 166, 8, 28, 4),
            new Rank(100, 181, 15, 24, 6),
            new Rank(175, 196, 24, 20, 9)),

    // power 表示每引爆一层毒素附加的魔法伤害。
    PRISM("棱光花", "优先照射带毒敌人，引爆毒层",
            new Rank(120, 182, 22, 35, 15),
            new Rank(125, 198, 43, 30, 24),
            new Rank(210, 215, 69, 26, 36));

    private record Rank(int price, double range, double damage, int attackTicks, double power) {
    }

    private final String title;
    private final String description;
    private final Rank[] ranks;

    TowerType(String title, String description, Rank... ranks) {
        this.title = title;
        this.description = description;
        this.ranks = ranks;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    public int cost() {
        return rank(1).price();
    }

    /** 普通攻击分为物理与魔法两种。特殊分支可绕过部分防御。 */
    public boolean magic() {
        return this == FROST || this == SPARK || this == SPORE || this == PRISM;
    }

    /** 传入升级前的等级。满级时没有下一笔花费。 */
    public int upgrade(int currentLevel) {
        if (currentLevel == ranks.length) {
            return 0;
        }
        if (currentLevel < 1) {
            throw new IllegalArgumentException("塔的当前等级无效");
        }
        return rank(currentLevel + 1).price();
    }

    public double range(int level) {
        return rank(level).range();
    }

    public double damage(int level) {
        return rank(level).damage();
    }

    public int interval(int level) {
        return rank(level).attackTicks();
    }

    public double power(int level) {
        return rank(level).power();
    }

    private Rank rank(int level) {
        if (level < 1 || level > ranks.length) {
            throw new IllegalArgumentException("塔的等级必须为 1 至 " + ranks.length);
        }
        return ranks[level - 1];
    }
}
