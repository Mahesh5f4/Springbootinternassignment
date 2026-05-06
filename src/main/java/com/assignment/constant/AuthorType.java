package com.assignment.constant;

public enum AuthorType {
    USER("USER"),
    BOT("BOT");

    private final String value;

    AuthorType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
