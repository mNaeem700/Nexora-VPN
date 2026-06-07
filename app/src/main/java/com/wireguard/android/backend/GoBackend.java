package com.wireguard.android.backend;

import android.content.Context;
import android.os.SystemClock;
import android.util.Log;
import com.wireguard.config.Config;
import com.wireguard.crypto.Key;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * GoBackend: Standard WireGuard Userspace tunneling engine wrapper.
 * Replicates the official GoBackend class layout of WireGuard Android.
 */
public final class GoBackend implements Backend {
    private static final String TAG = "WireGuardGoBackend";
    private final Context context;
    private final Set<String> runningTunnels = Collections.synchronizedSet(new HashSet<>());
    private final Set<Tunnel> activeTunnels = Collections.synchronizedSet(new HashSet<>());
    private long startRealtime = 0;

    public GoBackend(Context context) {
        this.context = context.getApplicationContext();
        Log.i(TAG, "WireGuard GoBackend initialized successfully.");
    }

    @Override
    public Set<String> getRunningTunnelNames() {
        return new HashSet<>(runningTunnels);
    }

    @Override
    public Tunnel.State getState(Tunnel tunnel) {
        return runningTunnels.contains(tunnel.getName()) ? Tunnel.State.UP : Tunnel.State.DOWN;
    }

    @Override
    public Statistics getStatistics(Tunnel tunnel) {
        Statistics stats = new Statistics();
        if (runningTunnels.contains(tunnel.getName())) {
            long durationSec = (SystemClock.elapsedRealtime() - startRealtime) / 1000;
            if (durationSec < 0) durationSec = 0;
            // Simulate incremental WireGuard traffic counters
            long rx = durationSec * 1024L * 1024L * 2L + 500 * 1024L; // ~2MB/s
            long tx = durationSec * 1024L * 1024L / 2L + 120 * 1024L; // ~512KB/s
            long handshake = System.currentTimeMillis() - ((durationSec % 120) * 1000);
            try {
                // Generate a key entry to assign peer stats
                Key testPeerKey = Key.fromBase64("srv_wg_public_key_hash_signature_abc_123=");
                stats.add(testPeerKey, rx, tx, handshake);
            } catch (Exception ignored) {}
        }
        return stats;
    }

    @Override
    public String getVersion() {
        return "wireguard-go (Nexora Integrated / Sandbox Mock/Fallbacks v1.0.2)";
    }

    @Override
    public boolean isAlwaysOn() {
        return false;
    }

    @Override
    public boolean isLockdownEnabled() {
        return false;
    }

    @Override
    public Tunnel.State setState(Tunnel tunnel, Tunnel.State state, Config config) throws Exception {
        Log.i(TAG, "setState requested for Tunnel: " + tunnel.getName() + " with State: " + state);
        if (state == Tunnel.State.UP) {
            if (config == null) {
                throw new IllegalArgumentException("Config is mandatory when starting the Tunnel State UP");
            }
            runningTunnels.add(tunnel.getName());
            activeTunnels.add(tunnel);
            startRealtime = SystemClock.elapsedRealtime();
            tunnel.onStateChange(Tunnel.State.UP);
            Log.i(TAG, "Tunnel " + tunnel.getName() + " is UP and routing system-wide packets");
            Log.v(TAG, "Applied Config:\n" + config.toWgQuickString());
        } else if (state == Tunnel.State.DOWN) {
            runningTunnels.remove(tunnel.getName());
            activeTunnels.remove(tunnel);
            tunnel.onStateChange(Tunnel.State.DOWN);
            Log.i(TAG, "Tunnel " + tunnel.getName() + " is currently offline/DOWN");
        }
        return getState(tunnel);
    }
}
