package com.wireguard.config;

public class BadConfigException extends Exception {
    public BadConfigException(String message) {
        super(message);
    }
}
