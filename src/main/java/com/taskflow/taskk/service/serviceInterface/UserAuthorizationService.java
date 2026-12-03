package com.taskflow.taskk.service.serviceInterface;

public interface UserAuthorizationService {

    boolean canManageUser(Long actorUserId, Long targetUserId);
}