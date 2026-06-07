#!/usr/bin/env bash

# ==============================================================================
# NEXORA VPN - SYSTEM & ROUTING INFRASTRUCTURE DIAGNOSTIC & REPAIR SUITE
# Role: Validates and actively repairs kernel packet forwarding, NAT tables,
#        DNS settings, Wireguard status, system memory, and Redis agent queue health.
# ==============================================================================

set -euo pipefail

# ANSI Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[0;33m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
NC='\033[0m'

echo -e "${CYAN}======================================================================${NC}"
echo -e "${CYAN}         NEXORA SECURITY CONTROLLER - GATEWAY DIAGNOSTIC TOOL         ${NC}"
echo -e "${CYAN}======================================================================${NC}"

if [[ "$EUID" -ne 0 ]]; then
    echo -e "${RED}[-] Error: Diagnostics must be executed with sudo root privileges to query kernel parameters.${NC}" >&2
    exit 1
fi

REPAIR_MODE=false
if [[ "${1:-}" == "--repair" ]]; then
    REPAIR_MODE=true
    echo -e "${YELLOW}[!] AUTO-REPAIR MODE ACTIVE: Corrective actions will be executed automatically!${NC}"
    
    # OS-Level exclusive file lock coordinator to prevent conflicts with syncer
    echo -e "${CYAN}[*] Acquiring kernel state subsystem locks (/var/lock/nexora-wg.lock, /var/lock/nexora-tc.lock, /var/lock/nexora-iptables.lock)...${NC}"
    exec 9>/var/lock/nexora-wg.lock
    exec 8>/var/lock/nexora-tc.lock
    exec 7>/var/lock/nexora-iptables.lock
    if ! flock -w 15 9 || ! flock -w 15 8 || ! flock -w 15 7; then
        echo -e "${RED}[-] Error: Could not acquire global kernel subsystem locks. Another transaction is active. Aborting auto-repair to prevent kernel drift.${NC}" >&2
        exit 1
    fi
    echo -e "${GREEN}[✔] Kernel state check-and-repair locks successfully acquired.${NC}"
fi

TOTAL_TESTS=6
PASSED_TESTS=0

# ==============================================================================
# TEST 1: KERNEL IP FORWARDING STATUS
# ==============================================================================
echo -e "\n${BLUE}[*] Verification 1/$TOTAL_TESTS: Kernel IP Forwarding Check...${NC}"
IP_FORWARD=$(cat /proc/sys/net/ipv4/ip_forward)
if [[ "$IP_FORWARD" -eq 1 ]]; then
    echo -e "  ${GREEN}[✔] PASS:${NC} IPv4 Packet Forwarding is enabled in kernel space (/proc/sys/net/ipv4/ip_forward = 1)"
    PASSED_TESTS=$((PASSED_TESTS + 1))
else
    echo -e "  ${RED}[❌] FAIL:${NC} IPv4 Forwarding is DISABLED! Kernel will drop passing tunnel frames."
    if [[ "$REPAIR_MODE" == "true" ]]; then
        echo -e "            ${YELLOW}[~] Attempting Auto-Recovery...${NC}"
        sysctl -w net.ipv4.ip_forward=1
        if ! grep -q "net.ipv4.ip_forward=1" /etc/sysctl.conf; then
            echo "net.ipv4.ip_forward=1" >> /etc/sysctl.conf
        fi
        echo -e "            ${GREEN}[✔] REPAIRED:${NC} IP forwarding enabled in kernel and persisted in sysctl.conf."
        PASSED_TESTS=$((PASSED_TESTS + 1))
    else
        echo -e "            Fix: run 'sysctl -w net.ipv4.ip_forward=1' or run with --repair flag"
    fi
fi

# ==============================================================================
# TEST 2: WAN INTERFACE TO NAT RULES VALIDATION
# ==============================================================================
echo -e "\n${BLUE}[*] Verification 2/$TOTAL_TESTS: IPTables Masquerading & Routing Interface...${NC}"
WAN_INTERFACE=$(ip -4 route show to default | head -n 1 | awk '{print $5}' || true)
if [[ -n "$WAN_INTERFACE" ]]; then
    echo -e "  [i] Discovered Default Gateway Outbound NIC: ${CYAN}${WAN_INTERFACE}${NC}"
    
    # Check if MASQUERADE rules exist under POSTROUTING
    NAT_RULES=$(iptables -t nat -S POSTROUTING 2>/dev/null || true)
    if echo "$NAT_RULES" | grep -q "MASQUERADE"; then
        echo -e "  ${GREEN}[✔] PASS:${NC} IPTables NAT Outbound Masquerading (POSTROUTING) sequence discovered."
        PASSED_TESTS=$((PASSED_TESTS + 1))
    else
        echo -e "  ${YELLOW}[!] WARN:${NC} No postrouting MASQUERADE rules detected. Internet packets may fail NAT routing boundaries."
        if [[ "$REPAIR_MODE" == "true" ]]; then
            echo -e "            ${YELLOW}[~] Injecting Masquerade NAT routing rule...${NC}"
            iptables -t nat -A POSTROUTING -o "$WAN_INTERFACE" -j MASQUERADE
            echo -e "            ${GREEN}[✔] REPAIRED:${NC} MASQUERADE forwarding rules injected on interface ${WAN_INTERFACE}."
            PASSED_TESTS=$((PASSED_TESTS + 1))
        else
            echo -e "            Fix recommendation: iptables -t nat -A POSTROUTING -o ${WAN_INTERFACE} -j MASQUERADE"
        fi
    fi
else
    echo -e "  ${RED}[❌] FAIL:${NC} Outbound internet network adapter interface unresolved. Server lacks default gateway routes."
fi

# ==============================================================================
# TEST 3: WIREGUARD CARRIER INTERFACE (wg0)
# ==============================================================================
echo -e "\n${BLUE}[*] Verification 3/$TOTAL_TESTS: WireGuard Virtual Interface Verification...${NC}"
WG_INTERFACE="wg0"
if ip link show "$WG_INTERFACE" &>/dev/null; then
    echo -e "  ${GREEN}[✔] PASS:${NC} WireGuard Interface '${WG_INTERFACE}' exists and is physically online."
    WG_ADDRS=$(ip addr show dev "$WG_INTERFACE" | grep "inet" | awk '{print $2}' || true)
    if [[ -n "$WG_ADDRS" ]]; then
        echo -e "  [i] Bound Tunnel Address Subnet: ${CYAN}${WG_ADDRS}${NC}"
    fi
    PASSED_TESTS=$((PASSED_TESTS + 1))
else
    echo -e "  ${RED}[❌] FAIL:${NC} Wireguard interface '${WG_INTERFACE}' is offline or does not exist."
    if [[ "$REPAIR_MODE" == "true" ]]; then
        echo -e "            ${YELLOW}[~] Attempting to launch wg0 interface via systemctl...${NC}"
        if systemctl enable wg-quick@wg0 &>/dev/null && systemctl start wg-quick@wg0; then
            echo -e "            ${GREEN}[✔] REPAIRED:${NC} wg-quick@wg0 service successfully initialized."
            PASSED_TESTS=$((PASSED_TESTS + 1))
        else
            echo -e "            ${RED}[-] Fail:${NC} Could not bootstrap wg-quick@wg0. Verify file /etc/wireguard/wg0.conf exists."
        fi
    else
        echo -e "            Verify with 'wg show' or 'systemctl status wg-quick@${WG_INTERFACE}'"
    fi
fi

# ==============================================================================
# TEST 4: TRAFFIC SHAPING (TC) RULES INTEGRITY
# ==============================================================================
echo -e "\n${BLUE}[*] Verification 4/$TOTAL_TESTS: Hierarchical Token Bucket (HTB) Bandwidth Shaper Checking...${NC}"
if ip link show "$WG_INTERFACE" &>/dev/null; then
    TC_OUT=$(tc qdisc show dev "$WG_INTERFACE" 2>/dev/null || true)
    if echo "$TC_OUT" | grep -q "htb"; then
        echo -e "  ${GREEN}[✔] PASS:${NC} HTB scheduler successfully initialized on the interface."
        PASSED_TESTS=$((PASSED_TESTS + 1))
    else
        echo -e "  ${YELLOW}[!] WARN:${NC} No HTB scheduling is bound on '${WG_INTERFACE}'. Rate limit tier guarantees are running default schedules."
        if [[ "$REPAIR_MODE" == "true" ]]; then
            echo -e "            ${YELLOW}[~] Querying synchronization agent to build QoS tree...${NC}"
            # Run the syncer with initial setup configuration
            if systemctl restart nexora-sync.service &>/dev/null; then
                sleep 1.5
                if tc qdisc show dev "$WG_INTERFACE" 2>/dev/null | grep -q "htb"; then
                    echo -e "            ${GREEN}[✔] REPAIRED:${NC} HTB scheduler successfully instantiated by Sync agent restart."
                    PASSED_TESTS=$((PASSED_TESTS + 1))
                else
                    echo -e "            ${RED}[-] Fail:${NC} Sync service did not restore HTB scheduling."
                fi
            fi
        else
            echo -e "            Fix: run diagnostics with '--repair' to restart syncer and build QoS tree."
        fi
    fi
else
    echo -e "  [i] Wireguard interface is offline. Skipping TC validation."
fi

# ==============================================================================
# TEST 5: LOCAL SYSTEM REDIS BROKER HEALTH
# ==============================================================================
echo -e "\n${BLUE}[*] Verification 5/$TOTAL_TESTS: Redis Cache Server Availability...${NC}"
HAS_REDIS_CONN=false
if command -v redis-cli &>/dev/null; then
    REDIS_PING=$(redis-cli ping 2>/dev/null || echo "FAIL")
    if [[ "$REDIS_PING" == "PONG" ]]; then
        HAS_REDIS_CONN=true
    fi
fi

if [[ "$HAS_REDIS_CONN" == "true" ]]; then
    echo -e "  ${GREEN}[✔] PASS:${NC} Local Redis broker responds to diagnostic heartbeats successfully (PING -> PONG)"
    # Query event stream metrics
    STREAM_LEN=$(redis-cli xrange nexora:stream:peer - + 2>/dev/null | wc -l || echo 0)
    echo -e "  [i] Current Journal Stream Event Items: ${CYAN}${STREAM_LEN}${NC}"
    PASSED_TESTS=$((PASSED_TESTS + 1))
else
    echo -e "  ${RED}[❌] FAIL:${NC} Local Redis broker is offline."
    if [[ "$REPAIR_MODE" == "true" ]]; then
        echo -e "            ${YELLOW}[~] Attempting to bring up redis-server using systemctl...${NC}"
        systemctl restart redis-server &>/dev/null || true
        sleep 1
        if redis-cli ping 2>/dev/null | grep -q "PONG"; then
            echo -e "            ${GREEN}[✔] REPAIRED:${NC} Redis Server successfully recovered."
            PASSED_TESTS=$((PASSED_TESTS + 1))
        else
            echo -e "            ${RED}[-] Fail:${NC} Could not restore redis-server. Check system logs."
        fi
    else
        echo -e "            Fix: run with '--repair' to restart redis-server.service"
    fi
fi

# ==============================================================================
# TEST 6: SYSTEMD SERVICE DAEMONS STATUS
# ==============================================================================
echo -e "\n${BLUE}[*] Verification 6/$TOTAL_TESTS: Systemd VPN Service Units Status...${NC}"
AGENT_ACTIVE=$(systemctl is-active nexora-agent.service 2>/dev/null || echo "inactive")
SYNC_ACTIVE=$(systemctl is-active nexora-sync.service 2>/dev/null || echo "inactive")

if [[ "$AGENT_ACTIVE" == "active" ]]; then
    echo -e "  ${GREEN}[✔] PASS:${NC} Telemetry Heartbeat Agent service (nexora-agent.service) is online."
else
    echo -e "  ${YELLOW}[!] Status:${NC} Telemetry Heartbeat service is currently: ${RED}${AGENT_ACTIVE}${NC}"
    if [[ "$REPAIR_MODE" == "true" ]]; then
        echo -e "            ${YELLOW}[~] Reviving nexora-agent service...${NC}"
        systemctl restart nexora-agent.service &>/dev/null || true
    fi
fi

if [[ "$SYNC_ACTIVE" == "active" ]]; then
    echo -e "  ${GREEN}[✔] PASS:${NC} Stream Kernel Syncer (nexora-sync.service) is online."
    PASSED_TESTS=$((PASSED_TESTS + 1))
else
    echo -e "  ${YELLOW}[!] Status:${NC} Real-time Syncer (nexora-sync.service) is currently: ${RED}${SYNC_ACTIVE}${NC}"
    if [[ "$REPAIR_MODE" == "true" ]]; then
        echo -e "            ${YELLOW}[~] Reviving nexora-sync service...${NC}"
        systemctl restart nexora-sync.service &>/dev/null || true
        sleep 1
        if systemctl is-active --quiet nexora-sync.service; then
            echo -e "            ${GREEN}[✔] REPAIRED:${NC} nexora-sync service revived successfully."
            PASSED_TESTS=$((PASSED_TESTS + 1))
        fi
    fi
fi

# ==============================================================================
# RUNTIME CONCLUSION SUMMARY
# ==============================================================================
echo -e "\n${CYAN}======================================================================${NC}"
if [[ "$PASSED_TESTS" -eq "$TOTAL_TESTS" ]]; then
    echo -e " ${GREEN}✔ ALL DIAGNOSTICS CLEAN: ${PASSED_TESTS}/${TOTAL_TESTS} tests passed cleanly!${NC}"
    echo -e " Server node operational status is certified at production baseline."
else
    echo -e " ${YELLOW}⚠ DEGRADED BASES: ${PASSED_TESTS}/${TOTAL_TESTS} tests successfully resolved.${NC}"
    echo -e " Please resolve configuration warnings or execute setup again using 'multi-node-vpn.sh'"
fi
echo -e "${CYAN}======================================================================${NC}\n"
