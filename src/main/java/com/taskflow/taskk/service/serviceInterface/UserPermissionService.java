package com.taskflow.taskk.service.serviceInterface;

public interface UserPermissionService {

    void grantPermission(Long userId, Long permissionId);
    void denyPermission(Long userId, Long permissionId);
    void resetPermission(Long userId, Long permissionId);

}