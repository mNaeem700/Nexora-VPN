package com.wireguard.android.backend;

import com.wireguard.config.Config;
import java.util.Set;

public interface Backend {
    Set<String> getRunningTunnelNames();

    Tunnel.State getState(Tunnel tunnel) throws Exception;

    Statistics getStatistics(Tunnel tunnel) throws Exception;

    String getVersion() throws Exception;

    boolean isAlwaysOn() throws Exception;

    boolean isLockdownEnabled() throws Exception;

    Tunnel.State setState(Tunnel tunnel, Tunnel.State state, Config config) throws Exception;
}
