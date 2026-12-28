package firefly.data;

/** 基础属性。血量由波次和难度修正，速度以每秒逻辑像素计，护甲按次抵伤。 */
public enum EnemyType {
    SLIME("紫果冻", "成群结队，适合用范围攻击清理", 42, 65, 0, 7, 1),
    BAT("疾风蝠", "飞行迅速，越过地面拦截", 32, 108, 0, 8, 1),
    SHELL("甲壳虫", "护甲抵消八点塔伤，怕重击", 84, 51, 8, 12, 2),
    MOTH("月光蛾", "飞行，护盾抵挡首次伤害", 49, 76, 0, 9, 1),
    SHAMAN("菌灵医师", "定期治愈周围的普通怪物", 74, 58, 0, 15, 2),
    BOSS("暮影兽王", "受伤召唤影灵，无法拦截", 720, 47, 4, 60, 8),
    DRUM("战鼓兽", "周围友军移速提高25%", 91, 66, 2, 16, 2),
    HEX("咒藤巫", "附近塔攻击间隔增加50%", 87, 56, 0, 16, 2),
    WISP("影灵", "兽王召唤，击退无金币", 27, 96, 0, 0, 1),
    RAM("苔甲犀", "重甲冲锋，可由兵营或冻结截停", 130, 53, 12, 18, 2),
    WICK("灯芯灵", "为附近同伴加盾，惧怕沉默", 82, 60, 0, 16, 2),
    REGENT("蚀日蛾皇", "蓄力时用冻结或沉默打断", 900, 45, 5, 90, 10);

    private final String title;
    private final String description;
    private final double hp;
    private final double speed;
    private final double armor;
    private final int reward;
    private final int leak;

    EnemyType(String title, String description, double hp, double speed,
              double armor, int reward, int leak) {
        this.title = title;
        this.description = description;
        this.hp = hp;
        this.speed = speed;
        this.armor = armor;
        this.reward = reward;
        this.leak = leak;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    public double hp() {
        return hp;
    }

    public double speed() {
        return speed;
    }

    public double armor() {
        return armor;
    }

    public int reward() {
        return reward;
    }

    public boolean flying() {
        return this == BAT || this == MOTH || this == REGENT;
    }

    public boolean boss() {
        return this == BOSS || this == REGENT;
    }

    public boolean blockable() {
        return !flying() && !boss();
    }

    /** 抗性在计算完平减护甲后生效。数值与图鉴共用。 */
    public int resistPercent(boolean magic) {
        if (magic && this == MOTH) return 45;
        if (!magic && this == HEX) return 35;
        return 0;
    }

    public String resistance() {
        int magic = resistPercent(true);
        int physical = resistPercent(false);
        if (magic > 0) return "魔抗 " + magic + "%";
        if (physical > 0) return "物抗 " + physical + "%";
        return "";
    }

    /** 漏过一只怪物会扣除的灯屋生命。 */
    public int leak() {
        return leak;
    }
}
