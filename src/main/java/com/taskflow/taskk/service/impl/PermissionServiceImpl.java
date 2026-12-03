package com.taskflow.taskk.service.impl;

import com.taskflow.taskk.entity.Permission;
import com.taskflow.taskk.entity.RolePermission;
import com.taskflow.taskk.entity.User;
import com.taskflow.taskk.entity.UserPermission;
import com.taskflow.taskk.exceptions.BusinessException;
import com.taskflow.taskk.exceptions.ErrorCode;
import com.taskflow.taskk.repository.PermissionRepository;
import com.taskflow.taskk.repository.RolePermissionRepository;
import com.taskflow.taskk.repository.UserPermissionRepository;
import com.taskflow.taskk.service.serviceInterface.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PermissionServiceImpl implements PermissionService {

    private final RolePermissionRepository rolePermissionRepository;
    private final UserPermissionRepository userPermissionRepository;
    private final PermissionRepository permissionRepository;

    @Override
    public Collection<? extends GrantedAuthority> getEffectiveAuthorities(User user) {


        // avoid N+1 -
        List<Permission> allPermissions = permissionRepository.findByActiveTrue();

        if (allPermissions.isEmpty()) {
            return List.of();
        }

        Map<Long, Permission> permissionMap = allPermissions.stream().collect(Collectors.toMap(Permission::getId, permission -> permission));

        // Build parent -> children relationship. (between atomic and parent permissions)
        Map<Long, List<Long>> childrenMap = new HashMap<>();

        for (Permission permission : allPermissions) {
            if (permission.getParent() == null) {
                continue;
            }

            childrenMap.computeIfAbsent(permission.getParent().getId(), key -> new ArrayList<>())
                    .add(permission.getId());
        }

        Map<Long, Boolean> effectivePermissions = new HashMap<>();


        // fetch role permissions for fallback -
        List<RolePermission> rolePermissions = rolePermissionRepository.findByRoleIdAndActiveTrue(user.getRoleId());

        for (RolePermission rolePermission : rolePermissions) {

            expandPermission(
                    rolePermission.getPermissionId(),
                    true,
                    effectivePermissions,
                    permissionMap,
                    childrenMap,
                    new HashSet<>()
            );
        }

        // fetch user permissions for override -
        List<UserPermission> userPermissions = userPermissionRepository.findByUserIdAndActiveTrue(user.getId());

        userPermissions.stream()
                .sorted(Comparator.comparingInt(userPermission -> getPermissionDepth(userPermission.getPermissionId(), permissionMap)))
                .forEach(userPermission ->
                        expandPermission(
                                userPermission.getPermissionId(),
                                userPermission.isGranted(),
                                effectivePermissions,
                                permissionMap,
                                childrenMap,
                                new HashSet<>()
                        )
                );

        // build granted permissions -
        return effectivePermissions.entrySet()
                .stream()
                .filter(Map.Entry::getValue)
                .map(Map.Entry::getKey)
                .map(permissionMap::get)
                .filter(Objects::nonNull)
                .map(permission -> (GrantedAuthority) new SimpleGrantedAuthority(permission.getName()))
                .toList();
    }

    @Override
    public boolean hasAnyPermission(String... permissions) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        if (permissions == null || permissions.length == 0) {
            return false;
        }

        Set<String> requiredPermissions = Set.of(permissions);

        return authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(requiredPermissions::contains);
    }

    private void expandPermission(
            Long permissionId,
            boolean granted,
            Map<Long, Boolean> effectivePermissions,
            Map<Long, Permission> permissionMap,
            Map<Long, List<Long>> childrenMap,
            Set<Long> visited
    ) {

        if (permissionId == null) {
            return;
        }

        if (!permissionMap.containsKey(permissionId)) {
            return;
        }

        // Protection against accidental circular permission hierarchy.
        if (!visited.add(permissionId)) {
            return;
        }

        // Apply permission to itself.
        effectivePermissions.put(permissionId, granted);

        // Apply the same decision to all children.
        List<Long> children = childrenMap.getOrDefault(permissionId, Collections.emptyList());

        for (Long childId : children) {
            expandPermission(
                    childId,
                    granted,
                    effectivePermissions,
                    permissionMap,
                    childrenMap,
                    visited
            );
        }
    }

    private int getPermissionDepth(Long permissionId, Map<Long, Permission> permissionMap) {

        int depth = 0;

        Permission permission = permissionMap.get(permissionId);
        Set<Long> visited = new HashSet<>();

        while (permission != null && permission.getParent() != null) {
            if (!visited.add(permission.getId())) {
                break;
            }

            depth++;

            permission = permissionMap.get(permission.getParent().getId());
        }
        return depth;
    }

    @Override
    public void validatePermission(Long permissionId) {
        permissionRepository.findByIdAndActiveTrue(permissionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Permission not found or inactive: " + permissionId));

    }
}