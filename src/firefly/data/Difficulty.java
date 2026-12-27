package firefly.data;

/** 调整同一组敌人的血量和移动速度，保留两种难度下相同的出怪次序。 */
public enum Difficulty {
    NORMAL("普通", 1.0, 1.0),
    HARD("困难", 1.25, 1.12);

    private final String title;
    private final double healthFactor;
    private final double speedFactor;

    Difficulty(String title, double healthFactor, double speedFactor) {
        this.title = title;
        this.healthFactor = healthFactor;
        this.speedFactor = speedFactor;
    }

    public String title() {
        return title;
    }

    public double healthFactor() {
        return healthFactor;
    }

    public double speedFactor() {
        return speedFactor;
    }
}
