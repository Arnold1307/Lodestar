package de.sdlc.lodestar.intake;

import java.util.Arrays;

public enum SubmissionSource {
    FORM("formular"),
    API("api"),
    EMAIL("email"),
    PHOENIX("phoenix"),
    TIDEMARK("tidemark");

    private final String wireValue;

    SubmissionSource(String wireValue) {
        this.wireValue = wireValue;
    }

    public String wireValue() {
        return wireValue;
    }

    public static SubmissionSource parse(String value) {
        if (value == null || value.isBlank()) {
            return FORM;
        }
        return Arrays.stream(values())
                .filter(source -> source.wireValue.equals(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("source must be formular, api, email, phoenix or tidemark"));
    }
}
