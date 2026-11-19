Nexora VPN

Nexora is a distributed VPN system consisting of an Android client, a backend orchestration layer, and a multi-node WireGuard-based server infrastructure. It is designed around a control-plane/data-plane separation model where Android handles routing and UI, while Linux servers execute actual encrypted traffic forwarding using WireGuard.

⚠️ Important Reality Statement

This system is only a real VPN if and only if the WireGuard tunnel is correctly configured with:

valid key exchange (Curve25519)
working Noise_IK handshake
proper AllowedIPs routing
NAT (iptables/nftables) on server
active peer handshake confirmed via wg show

Without this, the app is just a VPN controller with a virtual interface — not a functioning VPN.

Architecture Overview
1. Android Client (Control + TUN Interface)

Built with Kotlin + Jetpack Compose.

Responsibilities:

Requests Android VPN permission (VpnService)
Creates TUN interface (full-tunnel routing: 0.0.0.0/0)
Handles:
authentication session
server selection
UI state management
local session persistence (Room DB)

Key module:

app/src/main/java/com/example/

Core components:

VpnService implementation
VpnViewModel
UI screens (Auth, Dashboard, Server Selection)
2. Backend Orchestrator

Node.js + Express-based control plane.

Responsibilities:

User authentication and session validation
VPN configuration allocation
Server assignment logic
Peer lifecycle management
Redis-based synchronization layer
PostgreSQL state persistence

Key modules:

backend/

Core files:

distributed_server.js → API orchestration layer
server.js → core backend service
schema.sql → database schema (clients, sessions, peers)
3. VPN Node Infrastructure (Linux Servers)

Deployed via server-setup/.

Based on:

WireGuard (wg0)
systemd services
iptables/nftables NAT
Redis sync agent

Key scripts:

server-setup/

Core components:

multi-node-vpn.sh → node bootstrap
redis-sync-agent.js → state sync daemon
vpn-diagnostics.sh → health validation
kernel-enforcement.sh → routing enforcement
🔐 Real VPN Requirements (Critical Section)

For Nexora to function as a REAL VPN, the following MUST be true:

1. WireGuard handshake must succeed

On server:

wg show wg0

Expected:

latest handshake updates every few seconds
transfer rx/tx increasing during traffic

If handshake = "never" → system is NOT a VPN

2. Server must route traffic

Linux server must have:

sysctl net.ipv4.ip_forward=1
iptables -t nat -A POSTROUTING -o eth0 -j MASQUERADE

Without NAT → packets will die at server.

3. Android must use real WireGuard backend

If Android only uses:

VpnService
manual packet reading (FileInputStream)

Then it is NOT a VPN.

You must integrate:

WireGuard userspace backend (GoBackend or kernel module)
real cryptographic tunnel engine
4. Client must pass real-world tests

On connected device:

curl ifconfig.me

Must return VPN server IP.

Also test:

DNS leak tests (ipleak.net)
reconnect stability
airplane mode switching
app kill recovery
Data Flow
Correct VPN Flow:
Android Apps
   ↓
TUN Interface (VpnService)
   ↓
WireGuard Engine (userspace/kernel)
   ↓
Encrypted UDP Tunnel (51820)
   ↓
VPN Node (wg0 interface)
   ↓
NAT (iptables)
   ↓
Internet
Incorrect (Fake VPN):
Android Apps
   ↓
TUN Interface
   ↓
Kotlin loop / simulated packets
   ↓
No real encryption / no real tunnel
   ❌ NOT A VPN
Deployment Steps
Backend
cd backend
npm install
node distributed_server.js
VPN Node
cd server-setup
chmod +x multi-node-vpn.sh
sudo ./multi-node-vpn.sh
Android App
Open in Android Studio
Sync Gradle
Add WireGuard backend dependency
Build and install on device
System Requirements
Android
Android 8+
VPN permission support
background service allowed
Server
Ubuntu 20+
WireGuard installed
Redis running
PostgreSQL configured
IP forwarding enabled
Security Model
Control plane uses API authentication (JWT/session tokens)
Node identity verified via registered keys
WireGuard provides encryption layer (ChaCha20-Poly1305)
No traffic inspection at backend layer (design goal)
Known Weak Points (Important)

Be clear about these:

If WireGuard backend is not properly integrated on Android → VPN is non-functional
If server NAT is misconfigured → traffic dies silently
If Redis sync fails → state desync causes ghost peers
If AllowedIPs is wrong → traffic leaks or breaks routing
Android OEM battery policies may kill service
Definition of “Done”

Nexora is only production VPN when ALL are true:

wg show shows live handshake
IP changes on client
DNS leaks = 0
traffic persists across reconnect
server logs show active peer traffic
Android survives background + reboot scenarios
Final Statement (No sugarcoating)

Right now this system is best described as:

A complete VPN control platform with backend + UI + infrastructure automation, but not yet a fully verified cryptographic tunnel implementation unless WireGuard engine is properly integrated and tested end-to-end.

If you want this to be real, there is no architecture work left — only strict protocol correctness + real-world testing discipline.
Read more about my projects on https://neemii.dev/projects/

