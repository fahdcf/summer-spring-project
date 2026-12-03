package com.b2bvista.backend.domain.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Arrays;

public enum PreferredLocale {
    FR("fr"),
    AR("ar"),
    EN("en");

    private final String code;

    PreferredLocale(String code) {
        this.code = code;
    }

    @JsonValue
    public String code() {
        return code;
    }

    @JsonCreator
    public static PreferredLocale fromCode(String code) {
        return Arrays.stream(values())
                .filter(locale -> locale.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported locale: " + code));
    }
}
