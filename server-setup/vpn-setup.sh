#!/bin/bash

# Prevent interaction block states during server updates
export DEBIAN_FRONTEND=noninteractive

echo "[Nexora Core] Updating package registries and securing WireGuard + IPTables binaries..."
apt update -y
apt install wireguard iptables -y

echo "[Nexora Core] Turning on kernel IP forwarding packets loop..."
sysctl -w net.ipv4.ip_forward=1
echo "net.ipv4.ip_forward=1" >> /etc/sysctl.conf

echo "[Nexora Core] Enabling and starting WireGuard automated quick-tunnel..."
systemctl enable wg-quick@wg0
systemctl start wg-quick@wg0

echo "[Nexora Core] WireGuard initialization complete. Current Status:"
wg show
