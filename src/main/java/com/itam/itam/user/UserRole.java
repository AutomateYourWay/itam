package com.itam.itam.user;

import java.util.EnumSet;
import java.util.Set;

/** Application role assigned to a user. */
public enum UserRole {
    OWNER(EnumSet.allOf(UserPermission.class)), ADMIN(EnumSet.of(
            UserPermission.VIEW_ASSETS,
            UserPermission.EDIT_ASSETS,
            UserPermission.DELETE_ASSETS,
            UserPermission.VIEW_AGENTS,
            UserPermission.MANAGE_AGENTS,
            UserPermission.RUN_AGENT_COMMANDS,
            UserPermission.MANAGE_LICENSES,
            UserPermission.VIEW_SOFTWARE_INVENTORY,
            UserPermission.MANAGE_VENDORS,
            UserPermission.MANAGE_TAGS,
            UserPermission.MANAGE_POLICIES,
            UserPermission.VIEW_AUDIT_LOGS,
            UserPermission.MANAGE_USERS,
            UserPermission.MANAGE_LOCATIONS,
            UserPermission.MANAGE_TENANT
    )), TECHNICIAN(
            EnumSet.of(
                    UserPermission.VIEW_ASSETS,
                    UserPermission.EDIT_ASSETS,
                    UserPermission.RUN_AGENT_COMMANDS,
                    UserPermission.VIEW_SOFTWARE_INVENTORY
            )), AUDITOR(
                    EnumSet.of(
                            UserPermission.VIEW_ASSETS,
                            UserPermission.VIEW_AGENTS,
                            UserPermission.VIEW_SOFTWARE_INVENTORY,
                            UserPermission.VIEW_AUDIT_LOGS
                    )), EMPLOYEE(
                            EnumSet.of(
                                    UserPermission.VIEW_ASSIGNED_ASSETS,
                                    UserPermission.MANAGE_RESERVATIONS
                            ));

    private final Set<UserPermission> permissions;

    UserRole(final Set<UserPermission> permissions) {
        this.permissions = Set.copyOf(permissions);
    }

    public Set<UserPermission> permissions() {
        return permissions;
    }

    public boolean hasPermission(final UserPermission permission) {
        return permissions.contains(permission);
    }
}
