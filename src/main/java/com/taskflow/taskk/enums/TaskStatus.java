package com.taskflow.taskk.enums;

import java.util.Set;

public enum TaskStatus {

    PENDING,
    IN_PROGRESS,
    DONE,
    OVERDUE;

    public boolean canTransitionTo(TaskStatus target) {
        if (this == target) return true;
        return getAllowedTransitions().contains(target);
    }

    private Set<TaskStatus> getAllowedTransitions() {
        return switch (this) {
            case PENDING      -> Set.of(PENDING, IN_PROGRESS, DONE);
            case IN_PROGRESS  -> Set.of(IN_PROGRESS, DONE, PENDING);
            case DONE         -> Set.of(DONE, IN_PROGRESS);
            case OVERDUE      -> Set.of(OVERDUE, IN_PROGRESS, DONE);
        };
    }

    public boolean isReopening(TaskStatus target) {
        return this == DONE && target == IN_PROGRESS;
    }
    }