package com.dutydesk.auth.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.security.core.GrantedAuthority;

@JsonFormat(shape = JsonFormat.Shape.OBJECT)
public enum Role implements GrantedAuthority {
    ADMIN, PARTICIPANT, GUEST;

    public String getName() {
        return name();
    }

    @Override
    public String getAuthority() {
        return "ROLE_" + name();
    }
}
