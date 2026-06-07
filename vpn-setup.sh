#!/usr/bin/env bash

# ==============================================================================
# NEXORA VPN - SYSTEM INFRASTRUCTURE PROVISIONING & HARDENING SCRIPT
# Target OS: Ubuntu 20.04 LTS / 22.04 LTS / 24.04 LTS
# Protocol: WireGuard Kernel Module
# Role: Real Deployable VPN Gateway with Automated Client Profile Generation
# ==============================================================================

set -euo pipefail

# --- ANSI Styling ---
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[0;33m'
BLUE='\033[0;36m'
NC='\033[0m' # No Color

echo -e "${BLUE}======================================================================${NC}"
echo -e "${BLUE}             NEXORA VPN - GATEWAY PROVISIONING ENGINE                 ${NC}"
echo -e "${BLUE}======================================================================${NC}"

# --- Check Root Permissions ---
if [[ "$EUID" -ne 0 ]]; then
    echo -e "${RED}Error: This script must be executed with root permissions (sudo).${NC}" >&2
    exit 1
fi

# ==============================================================================
# 1. PARAMETERS DEFINITION & INTEGRITY TARGETS
# ==============================================================================
WG_PORT=51820
WG_INTERFACE="wg0"
WG_SUBNET_IP="10.8.0.1"
WG_SUBNET_CIDR="10.8.0.0/24"
DNS_RESOLVERS="1.1.1.1, 1.0.0.1"

# Automatically resolve the host public IPv4 address
PUBLIC_IP=$(curl -s https://api.ipify.org || curl -s https://ifconfig.me || true)
if [[ -z "$PUBLIC_IP" ]]; then
    echo -e "${YELLOW}Warning: Public IP auto-detection failed. Defaulting to 127.0.0.1.${NC}"
    PUBLIC_IP="127.0.0.1"
fi

# Automatically resolve active WAN interface device names
WAN_INTERFACE=$(ip -4 route show to default | head -n 1 | awk '{print $5}' || true)
if [[ -z "$WAN_INTERFACE" ]]; then
    echo -e "${RED}Error: Public internet-facing network interface could not be detected.${NC}" >&2
    exit 1
fi

echo -e "Detected Gateway WAN Interface : ${GREEN}${WAN_INTERFACE}${NC}"
echo -e "Detected Gateway Public IP      : ${GREEN}${PUBLIC_IP}${NC}"
echo -e "Configured WireGuard Port       : ${GREEN}${WG_PORT}${NC}"
echo -e "WireGuard Internal CIDR         : ${GREEN}${WG_SUBNET_CIDR}${NC}"

# ==============================================================================
# 2. SYSTEM DEPENDENCIES & SECURITY REPOSITORIES
# ==============================================================================
echo -e "\n${BLUE}[*] Updating system repositories and installing dependencies...${NC}"
export DEBIAN_FRONTEND=noninteractive
apt-get update -y
apt-get install -y wireguard qrencode iptables ufw curl systemd

# ==============================================================================
# 3. KERNEL DYNAMIC IP FORWARDING CONFIGURATION
# ==============================================================================
echo -e "\n${BLUE}[*] Activating dynamic IP traffic forwarding in kernel...${NC}"
# Enable IPv4 packet forwarding in running network stack
sysctl -w net.ipv4.ip_forward=1

# Persist settings between host machine reboots
if ! grep -q "^net.ipv4.ip_forward=1" /etc/sysctl.conf; then
    # Remove commented versions if they exist
    sed -i 's/#net.ipv4.ip_forward=1/net.ipv4.ip_forward=1/g' /etc/sysctl.conf
    # Append if completely missing
    if ! grep -q "^net.ipv4.ip_forward=1" /etc/sysctl.conf; then
        echo "net.ipv4.ip_forward=1" >> /etc/sysctl.conf
    fi
fi

# Enable IPv6 routing (optional placeholder config for advanced tunnels)
sysctl -w net.ipv6.conf.all.forwarding=1 || true
if ! grep -q "^net.ipv6.conf.all.forwarding=1" /etc/sysctl.conf; then
    echo "net.ipv6.conf.all.forwarding=1" >> /etc/sysctl.conf || true
fi

# ==============================================================================
# 4. PATHS CREATION & SECURE WIREGUARD KEYPAIR GENERATION
# ==============================================================================
echo -e "\n${BLUE}[*] Provisioning cryptography assets and WireGuard directory...${NC}"
mkdir -p /etc/wireguard
chmod 700 /etc/wireguard

cd /etc/wireguard

# Generate Server Private & Public key pairs securely
umask 077
wg genkey | tee server_private.key | wg pubkey > server_public.key

SERVER_PRIV_KEY=$(cat server_private.key)
SERVER_PUB_KEY=$(cat server_public.key)

# ==============================================================================
# 5. GENERATE SERVER CONFIG SYSTEM VIA TUNNEL DEVS
# ==============================================================================
echo -e "\n${BLUE}[*] Constructing /etc/wireguard/${WG_INTERFACE}.conf configuration...${NC}"

# Define dynamic iptables rules for secure forwarding and NAT masquerading
POST_UP_IPTABLES="iptables -A FORWARD -i %i -j ACCEPT; iptables -A FORWARD -o %i -j ACCEPT; iptables -t nat -A POSTROUTING -o ${WAN_INTERFACE} -j MASQUERADE"
POST_DOWN_IPTABLES="iptables -D FORWARD -i %i -j ACCEPT; iptables -D FORWARD -o %i -j ACCEPT; iptables -t nat -D POSTROUTING -o ${WAN_INTERFACE} -j MASQUERADE"

cat <<EOF > /etc/wireguard/${WG_INTERFACE}.conf
[Interface]
Address = ${WG_SUBNET_IP}/24
ListenPort = ${WG_PORT}
PrivateKey = ${SERVER_PRIV_KEY}

# Firewall and NAT routing mechanisms managed dynamically
PostUp = ${POST_UP_IPTABLES}
PostDown = ${POST_DOWN_IPTABLES}

# --- Client Tunnel allocations start here (Added dynamically) ---
EOF

# ==============================================================================
# 6. SECURE FIREWALL DEPLOYMENT via UFW
# ==============================================================================
echo -e "\n${BLUE}[*] Hardening system firewall configurations...${NC}"

# Allow OpenSSH port to prevent getting locked out of VPS
UFW_SSH_PORT=22
ufw allow ${UFW_SSH_PORT}/tcp comment 'SSH Secure Access Port'

# Open WireGuard UDP traffic port
ufw allow ${WG_PORT}/udp comment 'WireGuard Secure Tunnel Traffic'

# Configure UFW to allow packet forwarding (critical for routing client traffic)
if [ -f /etc/default/ufw ]; then
    sed -i 's/DEFAULT_FORWARD_POLICY="DROP"/DEFAULT_FORWARD_POLICY="ACCEPT"/g' /etc/default/ufw
fi

# Enable UFW securely without prompt blockage
ufw --force enable

# ==============================================================================
# 7. CLIENT GENERATION HELPER FUNCTION
# ==============================================================================
# Builds a fresh client tunnel access file (.conf) with standard routes
generate_client_config() {
    local client_id=$1
    local client_ip=$2

    echo -e "\n${BLUE}[*] Creating Client Config Pair for: [${client_id}] on IP: [${client_ip}]...${NC}"

    local client_dir="/etc/wireguard/clients/${client_id}"
    mkdir -p "${client_dir}"
    chmod 700 "${client_dir}"

    # Generate isolated client cryptography keypairs
    local client_private_key
    local client_public_key
    client_private_key=$(wg genkey)
    client_public_key=$(echo "${client_private_key}" | wg pubkey)

    # Save keys locally for audit tracking
    echo "${client_private_key}" > "${client_dir}/private.key"
    echo "${client_public_key}" > "${client_dir}/public.key"

    # Construct complete client-side WireGuard profile configuration
    cat <<EOF > "${client_dir}/${client_id}.conf"
[Interface]
PrivateKey = ${client_private_key}
Address = ${client_ip}/32
DNS = ${DNS_RESOLVERS}
MTU = 1420

[Peer]
PublicKey = ${SERVER_PUB_KEY}
Endpoint = ${PUBLIC_IP}:${WG_PORT}
AllowedIPs = 0.0.0.0/0
PersistentKeepalive = 25
EOF

    # Register client configuration payload inside server hosts mapping config
    cat <<EOF >> /etc/wireguard/${WG_INTERFACE}.conf

# User peer node config: ${client_id}
[Peer]
PublicKey = ${client_public_key}
AllowedIPs = ${client_ip}/32
EOF

    echo -e "${GREEN}Client [${client_id}] configurations mapped successfully!${NC}"
    echo -e "Saved inside: ${YELLOW}${client_dir}/${client_id}.conf${NC}"
}

# Ensure Client configuration directory tree is structured
mkdir -p /etc/wireguard/clients

# Provision standard default client configurations for testing
generate_client_config "nexora-client-01" "10.8.0.2"
generate_client_config "nexora-client-02" "10.8.0.3"

# ==============================================================================
# 8. ENABLE & BOOTSTRAP WIREGUARD SYSTEMD CORE ENGINE
# ==============================================================================
echo -e "\n${BLUE}[*] Activating WireGuard daemon service unit...${NC}"
systemctl enable wg-quick@${WG_INTERFACE}.service
systemctl restart wg-quick@${WG_INTERFACE}.service

# Output complete system verification reports to verify operational readiness
echo -e "\n${GREEN}======================================================================${NC}"
echo -e "${GREEN}             NEXORA WIREGUARD SERVER PROVISIONED SUCCESS             ${NC}"
echo -e "${GREEN}======================================================================${NC}"
echo -e "Global WireGuard Server Tunnel active!"
echo -e "Operational Command Logs:"
echo -e "  - View Active Sockets : ${YELLOW}wg show${NC}"
echo -e "  - View Service Status : ${YELLOW}systemctl status wg-quick@${WG_INTERFACE}${NC}"
echo -e "  - Stop Server Engine  : ${YELLOW}systemctl stop wg-quick@${WG_INTERFACE}${NC}"
echo -e "  - Restart Gateway     : ${YELLOW}systemctl restart wg-quick@${WG_INTERFACE}${NC}"
echo -e "  - Main Configuration  : ${YELLOW}/etc/wireguard/${WG_INTERFACE}.conf${NC}"
echo -e "----------------------------------------------------------------------"
echo -e "Available Client configuration files mapped here:"
echo -e "  - Client 1 Config     : /etc/wireguard/clients/nexora-client-01/nexora-client-01.conf"
echo -e "  - Client 2 Config     : /etc/wireguard/clients/nexora-client-02/nexora-client-02.conf"
echo -e "======================================================================"
