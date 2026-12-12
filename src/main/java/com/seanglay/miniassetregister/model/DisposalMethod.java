package com.seanglay.miniassetregister.model;

public enum DisposalMethod {

    SALE,
    WRITE_OFF,
    DONATION;

    public AssetStatus resultingStatus() {
        return switch (this) {
            case SALE -> AssetStatus.SOLD;
            case WRITE_OFF -> AssetStatus.WRITTEN_OFF;
            case DONATION -> AssetStatus.DONATED;
        };
    }
}
