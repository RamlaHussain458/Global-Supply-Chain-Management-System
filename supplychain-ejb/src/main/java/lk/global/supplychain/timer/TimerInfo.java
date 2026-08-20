package lk.global.supplychain.timer;

import java.io.Serializable;

public class TimerInfo implements Serializable {

    private final String taskType;
    private final Long entityId;

    public TimerInfo(String taskType, Long entityId) {
        this.taskType = taskType;
        this.entityId = entityId;
    }

    public String getTaskType() {
        return taskType;
    }

    public Long getEntityId() {
        return entityId;
    }
}
