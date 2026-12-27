package firefly.data;

/** 基础属性。血量由波次和难度修正，速度以每秒逻辑像素计，护甲按次抵伤。 */
public enum EnemyType {
    SLIME("紫果冻", "成群结队，适合用范围攻击清理", 42, 65, 0, 7, 1),
    BAT("疾风蝠", "速度极快，小心它溜过防线", 32, 108, 0, 8, 1),
    SHELL("甲壳虫", "护甲抵消八点塔伤，怕重击", 84, 51, 8, 12, 2),
    MOTH("月光蛾", "护盾抵挡首次伤害", 49, 76, 0, 9, 1),
    SHAMAN("菌灵医师", "定期治愈周围的普通怪物", 74, 58, 0, 15, 2),
    BOSS("暮影兽王", "控制时间缩短，突破会重创灯屋", 720, 47, 4, 60, 8);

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

    /** 漏过一只怪物会扣除的灯屋生命。 */
    public int leak() {
        return leak;
    }
}
