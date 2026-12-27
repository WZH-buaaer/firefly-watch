package firefly.data;

/** 关卡内生效的遗物。名称与展示顺序同时用于选择面板和存档重放。 */
public enum Relic {
    SUN("日曜石", "所有塔伤害提高 20%"),
    LENS("月露镜", "所有塔射程增加 18%"),
    GEAR("黄铜齿轮", "所有塔攻击间隔缩短 18%"),
    COIN("松果钱袋", "每次击杀多得 2 枚金币"),
    HEART("长青之心", "生命上限增加 4，立即恢复 4"),
    HOURGLASS("流沙瓶", "技能冷却时间缩短 30%"),
    WINTER("冬青枝", "所有塔命中后短暂减速 20%"),
    LUCK("四叶草", "塔攻击有 15% 概率伤害翻倍");

    private final String title;
    private final String description;

    Relic(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }
}
