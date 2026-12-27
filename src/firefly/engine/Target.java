package firefly.engine;

/** 各策略都选取“优先值”最小的敌人。距离相同时保留先出生的敌人。 */
public enum Target {
    FIRST("最前") {
        @Override
        double priority(Enemy enemy, double distanceSquared) {
            return enemy.remainingDistance();
        }
    },
    STRONG("最强") {
        @Override
        double priority(Enemy enemy, double distanceSquared) {
            return -enemy.hp();
        }
    },
    NEAR("最近") {
        @Override
        double priority(Enemy enemy, double distanceSquared) {
            return distanceSquared;
        }
    },
    LAST("最后") {
        @Override
        double priority(Enemy enemy, double distanceSquared) {
            return -enemy.remainingDistance();
        }
    };

    private final String title;

    Target(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }

    abstract double priority(Enemy enemy, double distanceSquared);
}
