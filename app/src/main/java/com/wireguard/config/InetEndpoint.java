package com.wireguard.config;

import java.net.InetAddress;

public final class InetEndpoint {
    private final String host;
    private final int port;

    private InetEndpoint(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public static InetEndpoint parse(String str) throws BadConfigException {
        try {
            int colonIndex = str.lastIndexOf(':');
            if (colonIndex == -1) {
                throw new BadConfigException("Endpoint misses port: " + str);
            }
            String host = str.substring(0, colonIndex);
            int port = Integer.parseInt(str.substring(colonIndex + 1));
            return new InetEndpoint(host, port);
        } catch (Exception e) {
            throw new BadConfigException("Failed to parse InetEndpoint: " + str);
        }
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    @Override
    public String toString() {
        return host + ":" + port;
    }
}
