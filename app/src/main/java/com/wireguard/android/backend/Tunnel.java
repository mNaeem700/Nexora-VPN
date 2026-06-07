package com.wireguard.android.backend;

public interface Tunnel {
    int NAME_MAX_LENGTH = 15;

    String getName();

    void onStateChange(State newState);

    enum State {
        DOWN,
        TOGGLE,
        UP;

        public static State of(boolean running) {
            return running ? UP : DOWN;
        }
    }
}
