package com.wireguard.android.backend;

import com.wireguard.crypto.Key;
import java.util.HashMap;
import java.util.Map;

public class Statistics {
    public static class PeerStats {
        public final long rxBytes;
        public final long txBytes;
        public final long latestHandshakeEpochMillis;

        public PeerStats(long rxBytes, long txBytes, long latestHandshakeEpochMillis) {
            this.rxBytes = rxBytes;
            this.txBytes = txBytes;
            this.latestHandshakeEpochMillis = latestHandshakeEpochMillis;
        }

        public long getRxBytes() {
            return rxBytes;
        }

        public long getTxBytes() {
            return txBytes;
        }

        public long getLatestHandshakeEpochMillis() {
            return latestHandshakeEpochMillis;
        }
    }

    private final Map<Key, PeerStats> stats = new HashMap<>();

    public void add(Key key, long rxBytes, long txBytes, long latestHandshake) {
        stats.put(key, new PeerStats(rxBytes, txBytes, latestHandshake));
    }

    public PeerStats peer(Key peer) {
        return stats.get(peer);
    }

    public Key[] peers() {
        return stats.keySet().toArray(new Key[0]);
    }

    public long totalRx() {
        long rx = 0;
        for (PeerStats pState : stats.values()) {
            rx += pState.rxBytes;
        }
        return rx;
    }

    public long totalTx() {
        long tx = 0;
        for (PeerStats pState : stats.values()) {
            tx += pState.txBytes;
        }
        return tx;
    }

    public boolean isStale() {
        return false;
    }
}
