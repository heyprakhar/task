package com.taskflow.taskk.service.impl;

import com.taskflow.taskk.entity.UserPermission;
import com.taskflow.taskk.repository.UserPermissionRepository;
import com.taskflow.taskk.service.serviceInterface.PermissionService;
import com.taskflow.taskk.service.serviceInterface.UserPermissionService;
import com.taskflow.taskk.service.serviceInterface.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserPermissionServiceImpl implements UserPermissionService {

    private final UserPermissionRepository userPermissionRepository;
    private final UserService userService;
    private final PermissionService permissionService;

    @Override
    public void grantPermission(Long userId, Long permissionId) {

        userService.validateUser(userId);
        permissionService.validatePermission(permissionId);

        UserPermission userPermission = getOrCreateUserPermission(userId, permissionId);

        userPermission.setGranted(true);
        userPermission.setActive(true);

        userPermissionRepository.save(userPermission);
    }

    @Override
    public void denyPermission(Long userId, Long permissionId) {

        userService.validateUser(userId);
        permissionService.validatePermission(permissionId);

        UserPermission userPermission = getOrCreateUserPermission(userId, permissionId);

        userPermission.setGranted(false);
        userPermission.setActive(true);

        userPermissionRepository.save(userPermission);
    }

    @Override
    public void resetPermission(Long userId, Long permissionId) {

        userService.validateUser(userId);
        permissionService.validatePermission(permissionId);

        userPermissionRepository.findByUserIdAndPermissionId(userId, permissionId)
                .ifPresent(userPermission -> {
                    userPermission.setActive(false);
                    userPermissionRepository.save(userPermission);
                });
    }

    private UserPermission getOrCreateUserPermission(Long userId, Long permissionId) {
        return userPermissionRepository.findByUserIdAndPermissionId(userId, permissionId)
                .orElseGet(() -> UserPermission.builder()
                                .userId(userId)
                                .permissionId(permissionId)
                                .granted(false)
                                .active(true)
                                .build()
                );
    }
}