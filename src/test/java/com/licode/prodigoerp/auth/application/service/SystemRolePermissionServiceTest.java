package com.licode.prodigoerp.auth.application.service;

import com.licode.prodigoerp.auth.application.helpers.RolePermissionLinker;
import com.licode.prodigoerp.auth.application.port.input.command.AssignSysPermissionsRoleCommand;
import com.licode.prodigoerp.auth.application.port.output.PermissionPersistencePort;
import com.licode.prodigoerp.auth.application.port.output.RolePersistencePort;
import com.licode.prodigoerp.auth.domain.model.Permission;
import com.licode.prodigoerp.auth.domain.model.Role;
import com.licode.prodigoerp.common.exception.NotFoundException;
import com.licode.prodigoerp.common.shared.application.output.CurrentUserPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SystemRolePermissionServiceTest {

    @Mock private RolePersistencePort rolePort;
    @Mock private PermissionPersistencePort permissionPort;
    @Mock private RolePermissionLinker linker;
    @Mock private CurrentUserPort currentUser;

    private SystemRolePermissionService systemRolePermissionService;
    /*
    UUID.fromString("7f3a9c21-8b4e-4d62-a1f5-9c8e2b7d3f10"),
    UUID.fromString("2d8e6f41-a3c9-4b75-9e12-6f0a8c3d5b21"),
    UUID.fromString("9a1c5e73-2f8b-46d0-b4c7-3e9f1a6d8b52"),
    UUID.fromString("4c7b2a91-e5d3-48f6-8a0c-1b9e7d4f2a63"),
    UUID.fromString("6e2f8a34-1c5d-47b9-a3e6-5f0d2c8b9147"),
    UUID.fromString("1b9d4f62-7a3e-45c8-9f01-2d6b8e5a3c74"),
    UUID.fromString("8c3e1a57-6d2f-49b0-b5c8-7e4a1d9f6230"),
    UUID.fromString("3a6f9d12-c8e4-41b7-8d25-5f1a3c9e6b40"),
    UUID.fromString("5d2a8c61-9f3b-47e5-a1d6-8c0b2f7e9341"),
    UUID.fromString("e4b7c219-3a6d-4f82-9c15-7b1e5d8a2f63")
    * */

    private static final UUID roleId = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private AssignSysPermissionsRoleCommand assignSysPermissionsRoleCmd;
    private Set<UUID> requestedPermissionsIds;
    private List<Permission> currentPermissions;
    private Set<UUID> currentPermissionIds;
    private List<Permission> permissionsToAssign;

    private Set<UUID> toAssignIds;
    private Set<UUID> toRevokeIds;

    private Permission permission1;
    private Permission permission2;
    private Permission permission3;
    private Permission permission4;
    private Permission permission5;
    private Permission permission6;

    private static final String author = "PRODIGO_ERP_API";

    @BeforeEach
    void setUp() {

        systemRolePermissionService = new SystemRolePermissionService(rolePort, permissionPort, linker, currentUser);

        permission1 = new Permission();
        permission1.setId(UUID.fromString("7f3a9c21-8b4e-4d62-a1f5-9c8e2b7d3f10"));
        permission2 = new Permission();
        permission2.setId(UUID.fromString("2d8e6f41-a3c9-4b75-9e12-6f0a8c3d5b21"));
        permission3 = new Permission();
        permission3.setId(UUID.fromString("9a1c5e73-2f8b-46d0-b4c7-3e9f1a6d8b52"));
        permission4 = new Permission();
        permission4.setId(UUID.fromString("4c7b2a91-e5d3-48f6-8a0c-1b9e7d4f2a63"));
        permission5 = new Permission();
        permission5.setId(UUID.fromString("6e2f8a34-1c5d-47b9-a3e6-5f0d2c8b9147"));
        permission6 = new Permission();
        permission6.setId(UUID.fromString("1b9d4f62-7a3e-45c8-9f01-2d6b8e5a3c74"));

        requestedPermissionsIds = new HashSet<>(List.of(
                permission1.getId(),
                permission2.getId(),
                permission3.getId(),
                permission4.getId(),
                permission5.getId()
        ));

        assignSysPermissionsRoleCmd = new AssignSysPermissionsRoleCommand(
                List.of(permission1.getId(),
                        permission2.getId(),
                        permission3.getId(),
                        permission4.getId(),
                        permission5.getId())
        );

        currentPermissions = new ArrayList<>(List.of(permission1, permission2, permission3, permission6));
        currentPermissionIds = new HashSet<>(List.of(permission1.getId(), permission2.getId(), permission3.getId(), permission6.getId()));

        toAssignIds = new LinkedHashSet<>(requestedPermissionsIds); // [p1, p2, p3, p4, p5]
        toAssignIds.removeAll(currentPermissionIds); //[p4, p5]

        toRevokeIds = new LinkedHashSet<>(currentPermissionIds); // [p1, p2, p3, p6]
        toRevokeIds.removeAll(requestedPermissionsIds); // [p6]
        //  [ p1 p2 p3 p6 ] - [p1, p2, p3, p4, p5] = [p6]

        permissionsToAssign = new ArrayList<>(List.of(permission4, permission5));
    }


    @Nested
    @DisplayName("Testing the sync function in the service")
    class SyncTests {

        @Test
        void shouldSuccessfullySyncRolePermissions() {
            when(currentUser.usernameOrSystem()).thenReturn(author);
            when(rolePort.findPermissionsByRoleId(roleId)).thenReturn(currentPermissions);
            when(rolePort.findSystemRole(roleId)).thenReturn(Optional.of(new Role()));
//            when(permissionPort.findById(UUID.randomUUID())).thenReturn(Optional.of(new Permission()));
            when(permissionPort.findAllByIds(toAssignIds)).thenReturn(permissionsToAssign);

            String actual = systemRolePermissionService.sync(roleId, assignSysPermissionsRoleCmd);

            List<Permission> expectedPermissions = rolePort.findPermissionsByRoleId(roleId); // 4
            Set<UUID> permissionIds = expectedPermissions.stream().map(
                    Permission::getId // p -> p.getId()
            ).collect(Collectors.toSet());
            permissionIds.removeAll(assignSysPermissionsRoleCmd.permissionIds());

            assertEquals(4, expectedPermissions.size());
            assertEquals(2, permissionPort.findAllByIds(toAssignIds).size()); // toAssign
            assertEquals(1, permissionIds.size()); // toRevoke
            assertNotNull(actual);
            assertFalse(expectedPermissions.isEmpty());
            assertFalse(permissionIds.isEmpty());
        }

        @Test
        void shouldThrowExceptionWhenRoleNotFound() {
            when(rolePort.findSystemRole(roleId)).thenReturn(Optional.empty());

            NotFoundException ex = assertThrows(NotFoundException.class,
                    () -> systemRolePermissionService.sync(roleId, assignSysPermissionsRoleCmd));

            assertEquals("Role not found with id: " + roleId, ex.getMessage());
        }

        @Test
        void shouldThrowExceptionWhenPermissionNotFound() {
            when(rolePort.findSystemRole(roleId)).thenReturn(Optional.of(new Role()));
//            when(permissionPort.findById(UUID.randomUUID())).thenReturn(Optional.empty());

            NotFoundException ex = assertThrows(NotFoundException.class,
                    () -> systemRolePermissionService.sync(roleId, assignSysPermissionsRoleCmd));

            assertEquals("Permissions not found: " + requestedPermissionsIds, ex.getMessage());
        }
    }
}