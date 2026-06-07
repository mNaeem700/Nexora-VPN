#!/usr/bin/env bash

# ==============================================================================
# NEXORA VPN - GATEWAY TELEMETRY AGENT
# Role: Continuous monitoring agent reporting CPU, RAM, and bandwidth metrics to API
# Target: Runs as a systemd background worker on remote Ubuntu WireGuard Gateways
# ==============================================================================

set -euo pipefail

# Config targets
NODE_NAME=$(hostname)
BACKEND_HEARTBEAT_URL="${NEXORA_BACKEND_URL:-http://localhost:4000}/api/servers/heartbeat"
NODE_SECRET="nexora_gateway_secure_key_9942"
INTERVAL_SECONDS=30
INTERFACE="wg0"

echo -e "Starting Nexora Telemetry Agent for node: [${NODE_NAME}]..."
echo -e "Publishing states periodically to: ${BACKEND_HEARTBEAT_URL}"

while true; do
    # 1. Retrieve CPU Usage using mpstat/top structures
    CPU_USAGE=$(top -bn1 | grep "Cpu(s)" | sed "s/.*, *\([0-9.]*\)%* id.*/\1/" | awk '{print 100 - $1}')
    if [[ -z "$CPU_USAGE" ]]; then
        CPU_USAGE=0.0
    fi

    # 2. Retrieve System RAM statistics
    RAM_TOTAL=$(free -m | awk '/^Mem:/{print $2}')
    if [[ -n "$RAM_TOTAL" ]]; then
        RAM_USED=$(free -m | awk '/^Mem:/{print $3}')
        RAM_USAGE=$(awk "BEGIN {print ($RAM_USED/$RAM_TOTAL)*100}")
    else
        RAM_USAGE=0.0
    fi

    # 3. Retrieve Active WireGuard VPN peers
    ACTIVE_PEERS=0
    if command -v wg &> /dev/null && wg show "$INTERFACE" &> /dev/null; then
        # Parse number of active endpoints communicating in past 3 minutes
        ACTIVE_PEERS=$(wg show "$INTERFACE" dump | awk -F'\t' '{print $5}' | grep -v '0' | wc -l || echo 0)
    fi

    # 4. Extract tunnel interface network statistics
    RX_BYTES=0
    TX_BYTES=0
    if [ -d "/sys/class/net/${INTERFACE}" ]; then
        RX_BYTES=$(cat "/sys/class/net/${INTERFACE}/statistics/rx_bytes" || echo 0)
        TX_BYTES=$(cat "/sys/class/net/${INTERFACE}/statistics/tx_bytes" || echo 0)
    fi

    # 5. Formulate API payload JSON
    PAYLOAD=$(cat <<EOF
{
  "node_name": "${NODE_NAME}",
  "load_cpu": ${CPU_USAGE},
  "load_ram": ${RAM_USAGE},
  "active_sessions": ${ACTIVE_PEERS},
  "bandwidth_rx": ${RX_BYTES},
  "bandwidth_tx": ${TX_BYTES}
}
EOF
)

    # 6. Post state report securely to the backend Controller
    echo -e "Sending telemetry ping - CPU: ${CPU_USAGE}%, RAM: ${RAM_USAGE}%, Active Peers: ${ACTIVE_PEERS}"
    
    curl -s -X POST \
        -H "Content-Type: application/json" \
        -H "x-node-token: ${NODE_SECRET}" \
        -d "$PAYLOAD" \
        "$BACKEND_HEARTBEAT_URL" > /dev/null || echo "Warning: Heartbeat collection delivery failed"

    # Sleep until next statistics window
    sleep "$INTERVAL_SECONDS"
done
