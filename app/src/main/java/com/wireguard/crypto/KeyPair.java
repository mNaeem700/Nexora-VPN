package com.wireguard.crypto;

public final class KeyPair {
    private final Key privateKey;
    private final Key publicKey;

    public KeyPair(Key privateKey, Key publicKey) {
        this.privateKey = privateKey;
        this.publicKey = publicKey;
    }

    public KeyPair(Key privateKey) {
        this.privateKey = privateKey;
        this.publicKey = Key.generatePublicKey(privateKey);
    }

    public Key getPrivateKey() {
        return privateKey;
    }

    public Key getPublicKey() {
        return publicKey;
    }
}
