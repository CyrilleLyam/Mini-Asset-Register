package com.seanglay.miniassetregister.model;

public enum Role {

    ADMIN,
    APPROVER,
    INSTITUTION_OFFICER,
    VIEWER;

    public boolean belongsToInstitution() {
        return this == INSTITUTION_OFFICER;
    }
}
