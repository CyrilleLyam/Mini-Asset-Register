package com.seanglay.miniassetregister.model;

import java.util.Arrays;
import java.util.Optional;

public enum FileType {

    PDF("application/pdf", ".pdf", new byte[] {'%', 'P', 'D', 'F', '-'}),
    JPG("image/jpeg", ".jpg", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});

    private final String mediaType;
    private final String extension;
    private final byte[] signature;

    FileType(String mediaType, String extension, byte[] signature) {
        this.mediaType = mediaType;
        this.extension = extension;
        this.signature = signature;
    }

    public String mediaType() {
        return mediaType;
    }

    public String extension() {
        return extension;
    }

    public static Optional<FileType> of(byte[] content) {
        return Arrays.stream(values())
                .filter(type -> content.length >= type.signature.length && Arrays.equals(
                        content, 0, type.signature.length, type.signature, 0, type.signature.length))
                .findFirst();
    }
}
