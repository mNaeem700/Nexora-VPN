package com.wireguard.config;

import com.wireguard.crypto.Key;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

public final class Peer {
    private final Key publicKey;
    private final Set<InetNetwork> allowedIps;
    private final Optional<InetEndpoint> endpoint;
    private final Optional<Integer> persistentKeepalive;

    private Peer(Builder builder) {
        this.publicKey = builder.publicKey;
        this.allowedIps = new LinkedHashSet<>(builder.allowedIps);
        this.endpoint = builder.endpoint;
        this.persistentKeepalive = builder.persistentKeepalive;
    }

    public Key getPublicKey() {
        return publicKey;
    }

    public Set<InetNetwork> getAllowedIps() {
        return allowedIps;
    }

    public Optional<InetEndpoint> getEndpoint() {
        return endpoint;
    }

    public Optional<Integer> getPersistentKeepalive() {
        return persistentKeepalive;
    }

    public String toWgQuickString() {
        StringBuilder sb = new StringBuilder();
        sb.append("PublicKey = ").append(publicKey.toBase64()).append("\n");
        if (!allowedIps.isEmpty()) {
            sb.append("AllowedIPs = ");
            for (InetNetwork ip : allowedIps) {
                sb.append(ip.toString()).append(", ");
            }
            sb.setLength(sb.length() - 2);
            sb.append("\n");
        }
        if (endpoint.isPresent()) {
            sb.append("Endpoint = ").append(endpoint.get().toString()).append("\n");
        }
        if (persistentKeepalive.isPresent()) {
            sb.append("PersistentKeepalive = ").append(persistentKeepalive.get()).append("\n");
        }
        return sb.toString();
    }

    public static final class Builder {
        private Key publicKey;
        private final Set<InetNetwork> allowedIps = new LinkedHashSet<>();
        private Optional<InetEndpoint> endpoint = Optional.empty();
        private Optional<Integer> persistentKeepalive = Optional.empty();

        public Builder setPublicKey(Key publicKey) {
            this.publicKey = publicKey;
            return this;
        }

        public Builder addAllowedIp(InetNetwork ip) {
            allowedIps.add(ip);
            return this;
        }

        public Builder addAllowedIps(Collection<InetNetwork> ips) {
            allowedIps.addAll(ips);
            return this;
        }

        public Builder setEndpoint(InetEndpoint endpoint) {
            this.endpoint = Optional.of(endpoint);
            return this;
        }

        public Builder setPersistentKeepalive(int seconds) {
            this.persistentKeepalive = Optional.of(seconds);
            return this;
        }

        public Peer build() throws BadConfigException {
            if (publicKey == null) {
                throw new BadConfigException("PublicKey must be specified on Peer");
            }
            return new Peer(this);
        }
    }
}
