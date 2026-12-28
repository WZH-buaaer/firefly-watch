package firefly.data;

import java.util.Objects;

/** 地图只保存机关种类和作用圆心，各机关的冷却与持续效果由当局独立计时。 */
public record Mechanism(Kind kind, Point center) {
    public Mechanism {
        Objects.requireNonNull(kind);
        Objects.requireNonNull(center);
    }

    public enum Kind {
        SLUICE("水闸", "3秒内击退地面敌人并减速55%", 185, 20, 3),
        VOLCANO("熔岩喷口", "持续3秒，灼伤空地敌人7次，每次32点", 175, 26, 3),
        BALLISTA("弩炮", "重击最接近终点的4名敌人，破盾并造成200点伤害", 230, 24, 0);

        private final String title;
        private final String description;
        private final int radius;
        private final int cooldown;
        private final int duration;

        Kind(String title, String description, int radius, int cooldown, int duration) {
            this.title = title;
            this.description = description;
            this.radius = radius;
            // 与出怪时间表相同，1 秒为 30 个逻辑帧。
            this.cooldown = cooldown * 30;
            this.duration = duration * 30;
        }

        public String title() { return title; }
        public String description() { return description; }
        public int radius() { return radius; }
        public int cooldown() { return cooldown; }
        public int duration() { return duration; }
    }
}
