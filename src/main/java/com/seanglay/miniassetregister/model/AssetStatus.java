package com.seanglay.miniassetregister.model;

public enum AssetStatus {

    IN_USE,
    IDLE,
    UNDER_REPAIR,
    SOLD,
    WRITTEN_OFF,
    DONATED;

    public boolean isDisposed() {
        return this == SOLD || this == WRITTEN_OFF || this == DONATED;
    }
}
