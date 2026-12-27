package firefly.engine;

/** 范围以地图像素计，冷却以逻辑帧计。半径为零表示全场生效。 */
public enum Skill {
    NOVA("流星雨", "范围内造成165点伤害", 21, 125),
    FREEZE("霜之息", "冻结全场敌人3秒", 28, 0);

    static final double NOVA_DAMAGE = 165;
    static final int FREEZE_TIME = 3 * Game.TICKS_PER_SECOND;

    private final String title;
    private final String description;
    private final int cooldown;
    private final double radius;

    Skill(String title, String description, int seconds, double radius) {
        this.title = title;
        this.description = description;
        this.cooldown = seconds * Game.TICKS_PER_SECOND;
        this.radius = radius;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    public int cooldown() {
        return cooldown;
    }

    public double radius() {
        return radius;
    }
}
