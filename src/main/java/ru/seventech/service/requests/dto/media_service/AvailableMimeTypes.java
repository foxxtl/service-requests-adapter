package ru.seventech.service.requests.dto.media_service;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public enum AvailableMimeTypes {

    DETACHED_SIGN("application/pkcs7-signature"),
    VIDEO("video/"),
    IMAGES("image/"),
    AUDIO("audio/");

    private final String value;

    AvailableMimeTypes(String value) {
        this.value = value;
    }

    public static boolean containsValue(String mimeType) {
        return Arrays.stream(values())
                .anyMatch(type -> mimeType.startsWith(type.value));
    }
    public static String getAllTypes() {
        return Arrays.stream(values())
                .map(type -> type.value)
                .collect(Collectors.joining(" ,"));
    }


}
