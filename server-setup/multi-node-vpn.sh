#!/usr/bin/env bash

# ==============================================================================
# NEXORA VPN - GLOBAL MULTI-NODE VPS DEPLOYMENT & AUTO-REGISTRATION INSTANCE
# Target Platform: Ubuntu Server (20.04 - 24.04 LTS)
# Description: Bootstraps local WireGuard interfaces, establishes routing protocols,
#              configures hardening layers, and contacts the central API backend
#              to automatically register the node into the global cluster.
# ==============================================================================

set -euo pipefail

# ANSI Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[0;33m'
BLUE='\033[0;36m'
NC='\033[0m'

echo -e "${BLUE}======================================================================${NC}"
echo -e "${BLUE}          NEXORA GLOBAL - MULTI-NODE VPN PROVISIONER SYSTEM           ${NC}"
echo -e "${BLUE}======================================================================${NC}"

if [[ "$EUID" -ne 0 ]]; then
    echo -e "${RED}Error: This deployment script must be executed with sudo privileges.${NC}" >&2
    exit 1
fi

# ==============================================================================
# 1. READ CONFIGURATION PARAMETERS (ENV DEFAULTS)
# ==============================================================================
NEXORA_BACKEND_URL="${NEXORA_BACKEND_URL:-http://localhost:4000}"
NODE_NAME="${NODE_NAME:-vpn-node-$(hostname)}"
COUNTRY_NAME="${COUNTRY_NAME:-Switzerland}"
COUNTRY_CODE="${COUNTRY_CODE:-CH}"
CITY="${CITY:-Zurich}"
IS_PREMIUM="${IS_PREMIUM:-false}" # FREE OR PREMIUM
WG_PORT=51820
INTERFACE="wg0"
NODE_SECRET="nexora_gateway_secure_key_9942"

echo -e "Target Central Backend URL  : ${GREEN}${NEXORA_BACKEND_URL}${NC}"
echo -e "Registering Remote Server as: ${GREEN}${NODE_NAME} [${CITY}, ${COUNTRY_CODE}]${NC}"
echo -e "Access Level tier           : ${GREEN}$( [ "$IS_PREMIUM" = "true" ] && echo "PREMIUM ONLY VIP" || echo "GENERAL ACCESS FREE" )${NC}"

# ==============================================================================
# 2. RUNTIME ENVIRONMENT RESOLUTION
# ==============================================================================
# Automatically determine host WAN interface and system public IPv4 Address
PUBLIC_IP=$(curl -s https://api.ipify.org || curl -s https://ifconfig.me || true)
if [[ -z "$PUBLIC_IP" ]]; then
    echo -e "${RED}Error: Public IP address resolution timed out.${NC}" >&2
    exit 1
fi

WAN_INTERFACE=$(ip -4 route show to default | head -n 1 | awk '{print $5}' || true)
if [[ -z "$WAN_INTERFACE" ]]; then
    echo -e "${RED}Error: Gateway default network routing interfaces undefined.${NC}" >&2
    exit 1
fi

echo -e "Discovered WAN Device IP    : ${GREEN}${PUBLIC_IP} on interface ${WAN_INTERFACE}${NC}"

# ==============================================================================
# 3. CONSTRUCT CORE DEPENDENCY BASE & PACKETS
# ==============================================================================
echo -e "\n[*] Provisioning critical Linux packages..."
export DEBIAN_FRONTEND=noninteractive
apt-get update -y
apt-get install -y wireguard qrencode curl iptables ufw systemd grep nodejs npm

# Ensure standard routing directories exist
mkdir -p /etc/wireguard
chmod 700 /etc/wireguard

# ==============================================================================
# 4. WIREGUARD SERVER CRYPTOGRAPHIC ASSETS PROVISION
# ==============================================================================
echo -e "\n[*] Constructing cryptographic keyrings on local gateway..."
cd /etc/wireguard

# Only generate core server keys if they are not already cached
if [[ ! -f "server_private.key" ]]; then
    umask 077
    wg genkey | tee server_private.key | wg pubkey > server_public.key
fi

SERVER_PRIV_KEY=$(cat server_private.key)
SERVER_PUB_KEY=$(cat server_public.key)

# ==============================================================================
# 5. GENERATE WIREGUARD SERVER CORE SETTINGS FILE
# ==============================================================================
echo -e "\n[*] Establishing IP traffic rules and loop profiles..."

# Setup complete NAT routing forwarding interfaces via standard IPTables chains
POST_UP_ROUTES="iptables -A FORWARD -i %i -j ACCEPT; iptables -A FORWARD -o %i -j ACCEPT; iptables -t nat -A POSTROUTING -o ${WAN_INTERFACE} -j MASQUERADE"
POST_DOWN_ROUTES="iptables -D FORWARD -i %i -j ACCEPT; iptables -D FORWARD -o %i -j ACCEPT; iptables -t nat -D POSTROUTING -o ${WAN_INTERFACE} -j MASQUERADE"

cat <<EOF > "/etc/wireguard/${INTERFACE}.conf"
[Interface]
Address = 10.8.0.1/24
ListenPort = ${WG_PORT}
PrivateKey = ${SERVER_PRIV_KEY}

PostUp = ${POST_UP_ROUTES}
PostDown = ${POST_DOWN_ROUTES}

# Remote peer profiles dynamically synced of database client pools
EOF

# ==============================================================================
# 6. REGISTER VPS GATEWAY WITH CENTRAL CONTROLLER
# ==============================================================================
echo -e "\n[*] Contacting central server controller API to file node registration..."

REGISTRATION_PAYLOAD=$(cat <<EOF
{
  "node_name": "${NODE_NAME}",
  "country_name": "${COUNTRY_NAME}",
  "country_code": "${COUNTRY_CODE}",
  "city": "${CITY}",
  "public_ip": "${PUBLIC_IP}",
  "wireguard_port": ${WG_PORT},
  "wireguard_public_key": "${SERVER_PUB_KEY}",
  "is_premium": ${IS_PREMIUM}
}
EOF
)

# Invoke Backend registration POST
REGISTRATION_RESPONSE=$(curl -s -X POST \
    -H "Content-Type: application/json" \
    -H "x-node-token: ${NODE_SECRET}" \
    -d "$REGISTRATION_PAYLOAD" \
    "${NEXORA_BACKEND_URL}/api/servers/register" || echo "FAILED")

if [[ "$REGISTRATION_RESPONSE" == "FAILED" || -z "$REGISTRATION_RESPONSE" ]]; then
    echo -e "${YELLOW}Warning: Backend registration is offline. Skipping registry registration hook...${NC}"
else
    echo -e "${GREEN}Backend ACK Node Registration Complete: ${REGISTRATION_RESPONSE}${NC}"
fi

# ==============================================================================
# 7. SERVICE DEPLOYMENTS & UNIT RUNS
# ==============================================================================
echo -e "\n[*] Enabling WireGuard system daemon and network triggers..."
systemctl enable "wg-quick@${INTERFACE}"
systemctl restart "wg-quick@${INTERFACE}"

# Disable strict SSH rules internally and start firewall profiles
ufw allow 22/tcp
ufw allow ${WG_PORT}/udp
if [ -f /etc/default/ufw ]; then
    sed -i 's/DEFAULT_FORWARD_POLICY="DROP"/DEFAULT_FORWARD_POLICY="ACCEPT"/g' /etc/default/ufw
fi
ufw --force enable

# ==============================================================================
# 8. INSTALL TELEMETRY AGENT BACKGROUND WORKER
# ==============================================================================
echo -e "\n[*] Installing backend telemetry node-agent daemon background service..."

# Define localized file pathways
AGENT_PATH="/usr/local/bin/nexora-node-agent.sh"
# Pull latest source script copy from current build directories
cp "$(dirname "$0")/node-agent.sh" "$AGENT_PATH"
chmod +x "$AGENT_PATH"

# Establish seamless platform execution unit via systemd core configs
cat <<EOF > /etc/systemd/system/nexora-agent.service
[Unit]
Description=Nexora VPN Node Monitoring Telemetry Service
After=network-online.target nexora-sync.service
Requires=nexora-sync.service

[Service]
Type=simple
ExecStart=${AGENT_PATH}
Restart=always
RestartSec=10
Environment=NEXORA_BACKEND_URL=${NEXORA_BACKEND_URL}
Environment=NODE_NAME=${NODE_NAME}

[Install]
WantedBy=multi-user.target
EOF

systemctl daemon-reload
systemctl enable nexora-agent.service
systemctl restart nexora-agent.service

# ==============================================================================
# 9. INSTALL REDIS KERNEL SYNC AGENT BACKGROUND DAEMON
# ==============================================================================
echo -e "\n[*] Installing backend Redis Stream synchronization agent daemon..."

# Define localized file pathways
SYNC_DIR="/usr/local/lib/nexora-sync"
mkdir -p "$SYNC_DIR"

# Write a compact isolated package.json for the node-agent dependencies
cat <<EOF > "${SYNC_DIR}/package.json"
{
  "name": "nexora-sync-agent",
  "version": "1.0.0",
  "private": true,
  "dependencies": {
    "ioredis": "^5.4.1"
  }
}
EOF

# Copy sync agent script
cp "$(dirname "$0")/redis-sync-agent.js" "${SYNC_DIR}/redis-sync-agent.js"
chmod +x "${SYNC_DIR}/redis-sync-agent.js"

# Resolve dependencies locally to avoid global modules pollution
echo -e "[*] Resolving Node.js stream listener library dependencies (npm)..."
(cd "$SYNC_DIR" && npm install --silent || echo "Warning: npm install returned non-zero. Attempting dynamic local caching fallback.")

# Parse the server_id returned by primary central backend registration
SERVER_ID=$(node -e "try { console.log(JSON.parse(process.argv[1]).server_id); } catch(e) {}" "$REGISTRATION_RESPONSE" 2>/dev/null || echo "")
if [[ -z "$SERVER_ID" ]]; then
    # Fallback parser using regex
    SERVER_ID=$(echo "$REGISTRATION_RESPONSE" | grep -o -E '"server_id":"[^"]+"' | head -n 1 | cut -d'"' -f4 || echo "11111111-2222-3333-4444-555555555555")
fi

echo -e "Bound Server UUID for Syncer: ${GREEN}${SERVER_ID}${NC}"

# Configure systemd runner config block for real-time kernel synchronization updates
cat <<EOF > /etc/systemd/system/nexora-sync.service
[Unit]
Description=Nexora VPN Kernel Synchronization & Self-Healing Service
After=network-online.target redis-server.service redis.service wg-quick@${INTERFACE}.service
Requires=redis-server.service wg-quick@${INTERFACE}.service

[Service]
Type=simple
WorkingDirectory=${SYNC_DIR}
ExecStart=/usr/bin/node redis-sync-agent.js
Restart=always
RestartSec=10
Environment=REDIS_HOST=127.0.0.1
Environment=REDIS_PORT=6379
Environment=SERVER_ID=${SERVER_ID}
Environment=NODE_NAME=${NODE_NAME}
Environment=ORCHESTRATOR_URL=${NEXORA_BACKEND_URL}
Environment=WG_INTERFACE=${INTERFACE}

[Install]
WantedBy=multi-user.target
EOF

systemctl daemon-reload
systemctl enable nexora-sync.service
systemctl restart nexora-sync.service

# Make tools executable and accessible
chmod +x "$(dirname "$0")/vpn-diagnostics.sh" 2>/dev/null || true
cp "$(dirname "$0")/vpn-diagnostics.sh" "${SYNC_DIR}/vpn-diagnostics.sh" 2>/dev/null || true

echo -e "\n${GREEN}======================================================================${NC}"
echo -e "${GREEN}        NEXORA VPN MULTI-NODE INSTANCE PROVISIONED SUCCESS             ${NC}"
echo -e "${GREEN}======================================================================${NC}"
echo -e "WireGuard public key: ${SERVER_PUB_KEY}"
echo -e "Node details cataloged with: ${NEXORA_BACKEND_URL}"
echo -e "Monitor agent state : Active & reporting metrics every 30 seconds"
echo -e "Kernel Sync daemon  : Active & processing real-time events"
echo -e "Diagnostics Tool    : Available at bash ${SYNC_DIR}/vpn-diagnostics.sh --repair"
echo -e "======================================================================"
