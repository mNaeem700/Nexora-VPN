package com.wireguard.config;

import java.net.InetAddress;

public final class InetNetwork {
    private final InetAddress address;
    private final int mask;

    private InetNetwork(InetAddress address, int mask) {
        this.address = address;
        this.mask = mask;
    }

    public static InetNetwork parse(String str) throws BadConfigException {
        try {
            String[] parts = str.trim().split("/");
            InetAddress addr = InetAddress.getByName(parts[0]);
            int mask = parts.length > 1 ? Integer.parseInt(parts[1]) : 32;
            return new InetNetwork(addr, mask);
        } catch (Exception e) {
            throw new BadConfigException("Failed to parse InetNetwork: " + str);
        }
    }

    public InetAddress getAddress() {
        return address;
    }

    public int getMask() {
        return mask;
    }

    @Override
    public String toString() {
        return address.getHostAddress() + "/" + mask;
    }
}
