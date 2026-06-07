#!/usr/bin/env bash

# ==============================================================================
# NEXORA VPN - KERNEL-LEVEL BANDWIDTH & ACCESS ENFORCEMENT ENGINE
# Target OS: Linux / Ubuntu Server
# Role: Standalone script invoked by cluster nodes or agents to configure dynamic
#       bandwidth throttling (using tc HTB QoS) and access control (using iptables)
# ==============================================================================

set -euo pipefail

# Formatting styles
GREEN='\033[0;32m'
BLUE='\033[0;36m'
RED='\033[0;31m'
NC='\033[0m'

WG_INTERFACE="wg0"

usage() {
    echo "Usage: $0 [apply|clear|init] [client_ip] [limit_down_kbps] [limit_up_kbps]"
    echo "Examples:"
    echo "  $0 init                                    - Prepare interfaces, classes, default rules"
    echo "  $0 apply 10.8.0.45 10240 5120             - Limit 10.8.0.45 to 10M DL and 5M UL"
    echo "  $0 clear 10.8.0.45                        - Clear all limits and block rules for this IP"
    exit 1
}

if [[ $# -lt 1 ]]; then
    usage
fi

ACTION=$1

if [[ "$EUID" -ne 0 ]]; then
    echo -e "${RED}Error: This script requires root permissions (sudo).${NC}" >&2
    exit 1
fi

# ==============================================================================
# SUB-ROUTE: INITIALIZE SYSTEM
# ==============================================================================
if [[ "$ACTION" == "init" ]]; then
    echo -e "${BLUE}[*] Initializing Kernel Queueing Disciplines (qdisc) for ${WG_INTERFACE}...${NC}"

    # Delete existing root qdisc if present
    tc qdisc del dev "$WG_INTERFACE" root 2>/dev/null || true

    # Add Hierarchical Token Bucket (HTB) as root
    tc qdisc add dev "$WG_INTERFACE" root handle 1: htb default 10

    # Create master class pool (max 1Gbps)
    tc class add dev "$WG_INTERFACE" parent 1: classid 1:1 htb rate 1000mbit ceil 1000mbit

    # Create Class 1:10 for unshaped or default traffic (100 Mbps)
    tc class add dev "$WG_INTERFACE" parent 1:1 classid 1:10 htb rate 100mbit ceil 100mbit
    tc qdisc add dev "$WG_INTERFACE" parent 1:10 handle 10: sfq perturb 10

    # Ensure secure forwarding baseline - DROP unidentified client packet relays by default
    iptables -F FORWARD || true
    iptables -P FORWARD DROP

    # Allow established or related connections passing through loopback or WAN interface
    iptables -A FORWARD -m conntrack --state ESTABLISHED,RELATED -j ACCEPT

    echo -e "${GREEN}[+] Initialization successful. Network default policies set to secure DROP.${NC}"
    exit 0
fi

# ==============================================================================
# SUB-ROUTE: APPLY AND SHAPE IP LIMITS
# ==============================================================================
if [[ "$ACTION" == "apply" ]]; then
    if [[ $# -lt 4 ]]; then usage; fi
    CLIENT_IP=$2
    RATE_DOWN=$3 # Downstream speed ceil (to client) e.g. 10240 for 10M
    RATE_UP=$4   # Upstream speed ceil (from client) e.g. 5120 for 5M

    # Parse last octet of client IP to resolve unique class ID inside HTB list
    CLASS_INDEX=$(echo "$CLIENT_IP" | awk -F'.' '{print $4}')
    CLASS_ID="1:${CLASS_INDEX}"
    FLOW_ID="${CLASS_INDEX}:"

    echo -e "${BLUE}[*] Enforcing QoS Class on ${CLIENT_IP} (ClassIndex: ${CLASS_INDEX})...${NC}"

    # Clear old classes/filters to avoid overlaps
    tc filter del dev "$WG_INTERFACE" parent 1: protocol ip prio 1 handle "0x${CLASS_INDEX}" u32 2>/dev/null || true
    tc class del dev "$WG_INTERFACE" parent 1:1 classid "$CLASS_ID" 2>/dev/null || true

    # Create HTB Class for specified client limit thresholds
    tc class add dev "$WG_INTERFACE" parent 1:1 classid "$CLASS_ID" htb rate "${RATE_DOWN}kbit" ceil "${RATE_DOWN}kbit"
    tc qdisc add dev "$WG_INTERFACE" parent "$CLASS_ID" handle "$FLOW_ID" sfq perturb 10

    # Attach dynamic filter matching destination IP (Download shaping)
    tc filter add dev "$WG_INTERFACE" protocol ip parent 1: prio 1 u32 match ip dst "${CLIENT_IP}/32" flowid "$CLASS_ID"

    # Attach dynamic filter matching source IP (Upload shaping)
    tc filter add dev "$WG_INTERFACE" protocol ip parent 1: prio 2 u32 match ip src "${CLIENT_IP}/32" flowid "$CLASS_ID"

    # Add IPTables forward permissions for this IP to bypass default forward drop
    iptables -D FORWARD -s "$CLIENT_IP" -j ACCEPT 2>/dev/null || true
    iptables -D FORWARD -d "$CLIENT_IP" -j ACCEPT 2>/dev/null || true
    iptables -I FORWARD -s "$CLIENT_IP" -j ACCEPT
    iptables -I FORWARD -d "$CLIENT_IP" -j ACCEPT

    echo -e "${GREEN}[+] IP limits enforced successfully. Traffic shaping active in Kernel.${NC}"
    exit 0
fi

# ==============================================================================
# SUB-ROUTE: CLEAR SPECIED IP FROM SHAPER & FIREWALLS
# ==============================================================================
if [[ "$ACTION" == "clear" ]]; then
    if [[ $# -lt 2 ]]; then usage; fi
    CLIENT_IP=$2

    CLASS_INDEX=$(echo "$CLIENT_IP" | awk -F'.' '{print $4}')
    CLASS_ID="1:${CLASS_INDEX}"

    echo -e "${BLUE}[*] Deleting QoS mappings and forwarding rules for ${CLIENT_IP}...${NC}"

    # Erase filters and classes
    tc filter del dev "$WG_INTERFACE" parent 1: protocol ip prio 1 u32 match ip dst "${CLIENT_IP}/32" 2>/dev/null || true
    tc class del dev "$WG_INTERFACE" parent 1:1 classid "$CLASS_ID" 2>/dev/null || true

    # Erase IPTables traffic forward lines (blocks client completely on default forward policy DROP)
    iptables -D FORWARD -s "$CLIENT_IP" -j ACCEPT 2>/dev/null || true
    iptables -D FORWARD -d "$CLIENT_IP" -j ACCEPT 2>/dev/null || true

    echo -e "${GREEN}[+] Cleanup successful, IP is now restricted and blocked from routing.${NC}"
    exit 0
fi

usage
