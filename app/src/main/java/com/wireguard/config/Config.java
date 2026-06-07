package com.wireguard.config;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

public final class Config {
    private final Interface interfaze;
    private final List<Peer> peers;

    private Config(Builder builder) {
        this.interfaze = builder.interfaze;
        this.peers = Collections.unmodifiableList(new ArrayList<>(builder.peers));
    }

    public Interface getInterface() {
        return interfaze;
    }

    public List<Peer> getPeers() {
        return peers;
    }

    public String toWgQuickString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[Interface]\n").append(interfaze.toWgQuickString());
        for (Peer peer : peers) {
            sb.append("\n[Peer]\n").append(peer.toWgQuickString());
        }
        return sb.toString();
    }

    public static final class Builder {
        private Interface interfaze;
        private final List<Peer> peers = new ArrayList<>();

        public Builder setInterface(Interface interfaze) {
            this.interfaze = interfaze;
            return this;
        }

        public Builder addPeer(Peer peer) {
            peers.add(peer);
            return this;
        }

        public Builder addPeers(Collection<Peer> peers) {
            this.peers.addAll(peers);
            return this;
        }

        public Config build() {
            if (interfaze == null) {
                throw new IllegalArgumentException("An Interface section is required to build Config");
            }
            return new Config(this);
        }
    }
}
