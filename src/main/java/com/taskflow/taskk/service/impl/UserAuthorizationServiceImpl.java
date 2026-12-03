package com.taskflow.taskk.service.impl;

import com.taskflow.taskk.dto.RoleDTO;
import com.taskflow.taskk.dto.UserDTO;
import com.taskflow.taskk.service.serviceInterface.RoleService;
import com.taskflow.taskk.service.serviceInterface.UserAuthorizationService;
import com.taskflow.taskk.service.serviceInterface.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserAuthorizationServiceImpl implements UserAuthorizationService {

    private final UserService userService;
    private final RoleService roleService;

    @Override
    public boolean canManageUser(Long actorUserId, Long targetUserId) {

        UserDTO actor = userService.getUserByIdInternal(actorUserId);
        UserDTO target = userService.getUserByIdInternal(targetUserId);

        RoleDTO actorRole = roleService.getRoleByIdInternal(actor.getRoleId());
        RoleDTO targetRole = roleService.getRoleByIdInternal(target.getRoleId());

        return actorRole.getHierarchyLevel() > targetRole.getHierarchyLevel();
    }
}