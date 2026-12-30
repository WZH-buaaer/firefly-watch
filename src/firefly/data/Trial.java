package firefly.data;

import java.util.List;

import static firefly.data.TowerType.*;

/**
 * 星灯试炼沿用地图编号，独立指定首发资源、临时出战阵容、遗物和随机种子。
 * 每次只构造一份只读关卡，侦察、实战、撤销和回放都复用同一份配置。
 */
public enum Trial {
    HONEY(1, "蜜雨围城", 300, 10, Relic.SUN,
            "日曜石使塔伤害提高 20%，果冻成群涌来",
            "让守卫在拐角拦住敌群，再用南瓜炮轰击。",
            BUD, MORTAR, CAMP),
    SKY(2, "追风夜航", 390, 9, Relic.LENS,
            "月露镜增加 18% 射程，全程空袭",
            "把守护灵派到溪谷中央，两路飞群在此合流。",
            BUD, SPARK, PRISM),
    HOOF(3, "铁蹄踏雪", 490, 8, Relic.GEAR,
            "黄铜齿轮缩短 18% 攻击间隔，重甲突阵",
            "在双桥路口布置兵营，迎战时按 C 冲锋。",
            FROST, CAMP, SPORE),
    VAULT(4, "雾中金库", 1400, 8, null,
            "击杀不掉金币，只发清波奖励",
            "用环道内侧的塔覆盖两条路线，留好结余。",
            BUD, FROST, MORTAR, CAMP, SPORE, PRISM),
    ECLIPSE(5, "双月蚀日", 650, 8, Relic.HOURGLASS,
            "流沙瓶缩短 30% 法术冷却，末波双蛾皇",
            "若想封存法术，用霜羽鸮或极寒雪莲打断蓄力。",
            BUD, FROST, SPORE, PRISM),
    FLOOD(6, "怒潮三线", 600, 8, null,
            "两座水闸与弩炮的冷却时间减半",
            "西闸先聚怪，东闸拖延追兵，弩炮负责补漏。",
            TowerType.values()),
    BEACONS(7, "四面烽火", 850, 6, Relic.WINTER,
            "冬青枝让塔命中后减速，末波四路首领",
            "尽早升级铁桥两侧的塔，留足金币学习专长。",
            TowerType.values());

    private final Stage stage;
    private final List<TowerType> roster;
    private final Relic relic;
    private final String tip;

    Trial(int map, String title, int coins, int lives, Relic relic, String rule,
          String tip, TowerType... roster) {
        Stage base = Atlas.stage(map);
        stage = new Stage(map, title, rule, base.routes(), base.slots(), 5, coins, lives,
                base.width(), base.height(), base.mechanisms(), true);
        this.roster = List.of(roster);
        this.relic = relic;
        this.tip = tip;
    }

    public int map() { return stage.id(); }
    public String title() { return stage.name(); }
    public String rule() { return stage.description(); }
    public String tip() { return tip; }
    public Stage stage() { return stage; }
    public long seed() { return 250000L + map(); }
    public List<TowerType> roster() { return roster; }
    public Relic relic() { return relic; }

    public static Trial of(int map) {
        return switch (map) {
            case 1 -> HONEY;
            case 2 -> SKY;
            case 3 -> HOOF;
            case 4 -> VAULT;
            case 5 -> ECLIPSE;
            case 6 -> FLOOD;
            case 7 -> BEACONS;
            default -> throw new IllegalArgumentException("未知试炼地图 " + map);
        };
    }
}
