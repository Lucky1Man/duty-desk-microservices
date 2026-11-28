package com.dutydesk.identity.account;

public enum Role {
    ADMIN,
    PARTICIPANT,
    /** Read-only, sees names, emails and descriptions masked. */
    GUEST
}
