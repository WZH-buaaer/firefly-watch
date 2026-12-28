package firefly.data;

import static firefly.data.TowerType.*;

/**
 * 三级进阶在同一种塔上互斥。等级决定基础面板，路线改变命中方式、范围、持续效果或编制。
 * 枚举顺序同时供存档、快捷键、图鉴使用，已有值不得重新排序。
 */
public enum Branch {
    RANGER(BUD, "破甲游侠", "无视护甲和抗性，专克重甲"),
    THORN(BUD, "荆棘弩手", "额外射击两个目标，各半伤"),
    GLACIER(FROST, "极寒雪莲", "每四发冻结目标1.6秒"),
    TIDE(FROST, "潮汐花", "近邻受半伤并减速"),
    VOLCANO(MORTAR, "熔岩火炮", "附加持续3秒的灼烧"),
    CLUSTER(MORTAR, "蜂巢重炮", "扩大爆域，外圈受六成伤害"),
    STORM(SPARK, "风暴之心", "闪电连锁不再衰减"),
    ECLIPSE(SPARK, "蚀月法师", "沉默2秒，首领只受0.8秒"),
    SHIELD(CAMP, "橡盾卫队", "三名守卫，生命增加50%"),
    HUNTER(CAMP, "逐风猎手", "可远射空中和地面敌人"),
    MIASMA(SPORE, "瘴云菇", "向周围敌人传播一层毒素"),
    BLIGHT(SPORE, "噬心蕈", "对减速或冻结目标叠加双层毒"),
    SUNLANCE(PRISM, "破晓光矛", "穿透护盾，对带毒目标增伤"),
    AURORA(PRISM, "极光莲", "折射至近邻并减速目标");

    private final TowerType type;
    private final String title;
    private final String description;

    Branch(TowerType type, String title, String description) {
        this.type = type;
        this.title = title;
        this.description = description;
    }

    public TowerType type() {
        return type;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }
}
