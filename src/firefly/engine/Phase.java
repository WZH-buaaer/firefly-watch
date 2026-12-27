package firefly.engine;

/** 逻辑状态。暂停和倍速由界面控制，不改变模拟器内部的时间。 */
public enum Phase {
    READY,     // 可编辑布阵，等待玩家手动开始下一波
    ACTIVE,    // 敌人在场，时间推进
    CHOICE,    // 波次结束，先选择遗物才能继续
    WON,
    LOST
}
