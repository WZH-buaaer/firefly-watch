package firefly.data;

/** 守护灵共享的出战配置。半径以地图像素计，攻击间隔与冷却以逻辑帧计。 */
public enum SpiritType {
    EMBER("赤焰狐", "燎原", "火花溅射两名近邻，造成半伤", 144, 156, 22, 28, 10, 17, 24),
    FROST("霜羽鸮", "霜寂", "远程命中减速 20%，持续 1 秒", 205, 166, 24, 24, 8, 13, 18),
    GROVE("森角鹿", "林歌", "命中后为一名伤兵回复 5% 生命", 175, 195, 23, 27, 9, 15, 21);

    public static final int MAX_LEVEL = 3;
    public static final int SPLASH_RADIUS = 68;
    public static final int BLESSING_PERCENT = 30;
    private final String title;
    private final String skill;
    private final String description;
    private final int range;
    private final int radius;
    private final int cooldown;
    private final int interval;
    private final int[] damage;

    SpiritType(String title, String skill, String description, int range, int radius,
               int seconds, int interval, int first, int second, int third) {
        this.title = title;
        this.skill = skill;
        this.description = description;
        this.range = range;
        this.radius = radius;
        this.cooldown = seconds * 30;
        this.interval = interval;
        this.damage = new int[]{first, second, third};
    }

    public String title() { return title; }
    public String skill() { return skill; }
    public String description() { return description; }
    public int range() { return range; }
    public int radius() { return radius; }
    public int cooldown() { return cooldown; }
    public int interval() { return interval; }

    private static void checkLevel(int level) {
        if (level < 1 || level > MAX_LEVEL) throw new IllegalArgumentException("守护灵等级无效");
    }

    public int damage(int level) {
        checkLevel(level);
        return damage[level - 1];
    }

    /** 燎原为伤害，霜寂为冻结秒数，林歌为增益秒数。 */
    public int power(int level) {
        checkLevel(level);
        return switch (this) {
            case EMBER -> 70 + 40 * (level - 1);
            case FROST -> level;
            case GROVE -> 4 + level;
        };
    }

    public String skillDescription() {
        return skillDescription(1);
    }

    public String skillDescription(int level) {
        int value = power(level);
        return switch (this) {
            case EMBER -> "造成 " + value + " 点伤害，冻结或被拦截的敌人多受 50%";
            case FROST -> "冻结 " + value + " 秒并沉默 " + (value + 2) + " 秒，可打断蓄力";
            case GROVE -> "守卫回血 50%，塔与兵营增伤 " + BLESSING_PERCENT + "% 持续 " + value + " 秒";
        };
    }
}
