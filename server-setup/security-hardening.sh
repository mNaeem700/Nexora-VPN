#!/usr/bin/env bash

# ==============================================================================
# NEXORA VPN - SYSTEM SECURITY HARDENING & PIPELINES OPTIMIZATIONS
# Target OS: Ubuntu 20.04 LTS / 22.04 LTS / 24.04 LTS
# Role: Automates full kernel system hardening, VPN sysctl overrides, fail2ban
# ==============================================================================

set -euo pipefail

# Style Variables
GREEN='\033[0;32m'
BLUE='\033[0;36m'
NC='\033[0m'

echo -e "${BLUE}======================================================================${NC}"
echo -e "${BLUE}         NEXORA SECURITY ENFORCEMENT & HARDENING SUITE                ${NC}"
echo -e "${BLUE}======================================================================${NC}"

if [[ "$EUID" -ne 0 ]]; then
    echo -e "Error: This execution script must be run as root (sudo)." >&2
    exit 1
fi

# ==============================================================================
# 1. KERNEL LEVEL NETWORK HARDENING & OPTIMIZATIONS (sysctl)
# ==============================================================================
echo -e "\n[*] Applying kernel sysctl security parameters and performance presets..."

SYSCTL_CONF="/etc/sysctl.d/99-nexora-vpn-hardened.conf"

cat <<EOF > "$SYSCTL_CONF"
# --- IP Routing Packet Forwarding Mechanisms ---
net.ipv4.ip_forward = 1
net.ipv6.conf.all.forwarding = 1

# --- Security: IP Spoofing & Reverse Path Filtering ---
net.ipv4.conf.all.rp_filter = 1
net.ipv4.conf.default.rp_filter = 1

# --- Security: Synthesized ICMP Redirects Dropping ---
net.ipv4.conf.all.accept_redirects = 0
net.ipv4.conf.all.send_redirects = 0
net.ipv6.conf.all.accept_redirects = 0

# --- Security: SYN Flood Attack Abatements ---
net.ipv4.tcp_syncookies = 1
net.ipv4.tcp_syn_retries = 5
net.ipv4.tcp_synack_retries = 2
net.ipv4.tcp_max_syn_backlog = 4096

# --- Bandwidth Optimizations: High Performance TCP/UDP Window Buffers ---
# Core sizing values tailored specifically to handle continuous active multiplex vpn streams
net.core.rmem_max = 16777216
net.core.wmem_max = 16777216
net.ipv4.tcp_rmem = 4096 87380 16777216
net.ipv4.tcp_wmem = 4096 65536 16777216
net.core.netdev_max_backlog = 10000

# --- Advanced Congestion Control (Google BBR) ---
net.core.default_qdisc = fq
net.ipv4.tcp_congestion_control = bbr
EOF

# Load the custom configuration settings dynamically into kernel runtime
sysctl -p "$SYSCTL_CONF" || true

# ==============================================================================
# 2. FAIL2BAN HOST PROTECTION INTRUSION ACTIONS
# ==============================================================================
echo -e "\n[*] Configuring secure fail2ban services..."
export DEBIAN_FRONTEND=noninteractive
apt-get install -y fail2ban

# Formulate custom fail2ban jail local settings overrides
cat <<EOF > /etc/fail2ban/jail.local
[DEFAULT]
bantime = 1d
findtime = 10m
maxretry = 5

[sshd]
enabled = true
port = ssh
filter = sshd
logpath = /var/log/auth.log
maxretry = 3
EOF

systemctl restart fail2ban
systemctl enable fail2ban

# ==============================================================================
# 3. SECURE SSH CONFIGURATION REFINEMENTS
# ==============================================================================
echo -e "\n[*] Applying secure OpenSSH hardening configurations..."

SSH_CONFIG="/etc/ssh/sshd_config.d/99-nexora-hardened.conf"
mkdir -p /etc/ssh/sshd_config.d

# Append isolated parameter limits
cat <<EOF > "$SSH_CONFIG"
# Disable insecure password and null-password entry methods
PasswordAuthentication no
PermitEmptyPasswords no
X11Forwarding no
MaxAuthTries 3
ClientAliveInterval 300
ClientAliveCountMax 2
EOF

# Restart Service unit safely to apply changes without disrupting active tunnels
systemctl reload sshd || systemctl restart sshd

# ==============================================================================
# 4. HARDEN FIREWALL SYSTEM INTEGRATIONS (UFW)
# ==============================================================================
echo -e "\n[*] Deploying UFW packet forwarding permissions and rule bases..."

# Ensure loopback interface traffic is accepted without constraints
ufw allow in on lo
ufw allow out on lo

# Rate limit connection rate to SSH port to mitigate automated port scanning routines
ufw limit ssh

echo -e "\n${GREEN}======================================================================${NC}"
echo -e "${GREEN}      NEXORA SECURE INFRASTRUCTURE HARDENING SUCCESSFUL               ${NC}"
echo -e "${GREEN}======================================================================${NC}"
echo -e "  - Custom Sysctl Loaded      : ${SYSCTL_CONF}"
echo -e "  - BBR Congestion Status     : $(sysctl net.ipv4.tcp_congestion_control | awk '{print $3}')"
echo -e "  - Bruteforce Defense Active : Fail2ban SSH jail restarted"
echo -e "  - SSH Policies Applied      : PasswordAuthentication deactivated"
echo -e "======================================================================"
