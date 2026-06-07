package com.wireguard.config;

import com.wireguard.crypto.KeyPair;
import java.net.InetAddress;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

public final class Interface {
    private final Set<InetNetwork> addresses;
    private final Set<InetAddress> dnsServers;
    private final KeyPair keyPair;
    private final Optional<Integer> mtu;

    private Interface(Builder builder) {
        this.addresses = new LinkedHashSet<>(builder.addresses);
        this.dnsServers = new LinkedHashSet<>(builder.dnsServers);
        this.keyPair = builder.keyPair;
        this.mtu = builder.mtu;
    }

    public Set<InetNetwork> getAddresses() {
        return addresses;
    }

    public Set<InetAddress> getDnsServers() {
        return dnsServers;
    }

    public KeyPair getKeyPair() {
        return keyPair;
    }

    public Optional<Integer> getMtu() {
        return mtu;
    }

    public String toWgQuickString() {
        StringBuilder sb = new StringBuilder();
        if (!addresses.isEmpty()) {
            sb.append("Address = ");
            for (InetNetwork ip : addresses) {
                sb.append(ip.toString()).append(", ");
            }
            sb.setLength(sb.length() - 2);
            sb.append("\n");
        }
        if (!dnsServers.isEmpty()) {
            sb.append("DNS = ");
            for (InetAddress dns : dnsServers) {
                sb.append(dns.getHostAddress()).append(", ");
            }
            sb.setLength(sb.length() - 2);
            sb.append("\n");
        }
        if (mtu.isPresent()) {
            sb.append("MTU = ").append(mtu.get()).append("\n");
        }
        sb.append("PrivateKey = ").append(keyPair.getPrivateKey().toBase64()).append("\n");
        return sb.toString();
    }

    public static final class Builder {
        private final Set<InetNetwork> addresses = new LinkedHashSet<>();
        private final Set<InetAddress> dnsServers = new LinkedHashSet<>();
        private KeyPair keyPair;
        private Optional<Integer> mtu = Optional.empty();

        public Builder addAddress(InetNetwork address) {
            addresses.add(address);
            return this;
        }

        public Builder addAddresses(Collection<InetNetwork> addresses) {
            this.addresses.addAll(addresses);
            return this;
        }

        public Builder addDnsServer(InetAddress dnsServer) {
            dnsServers.add(dnsServer);
            return this;
        }

        public Builder addDnsServers(Collection<InetAddress> dnsServers) {
            this.dnsServers.addAll(dnsServers);
            return this;
        }

        public Builder setKeyPair(KeyPair keyPair) {
            this.keyPair = keyPair;
            return this;
        }

        public Builder setMtu(int mtu) {
            this.mtu = Optional.of(mtu);
            return this;
        }

        public Interface build() throws BadConfigException {
            if (keyPair == null) {
                throw new BadConfigException("KeyPair must be specified on Interface");
            }
            return new Interface(this);
        }
    }
}
