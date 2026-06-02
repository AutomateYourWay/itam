package com.itam.itam.audit;

/** Supported audit action names from the product audit specification. */
public enum AuditAction {
    CREATE, UPDATE, DELETE, RESTORE, ASSIGN, UNASSIGN, CHECKOUT, CHECKIN, RESERVE, CANCEL_RESERVATION, LOGIN, LOGOUT, GENERATE_TOKEN, REVOKE_TOKEN, RUN_COMMAND, POLICY_CHANGE
}
