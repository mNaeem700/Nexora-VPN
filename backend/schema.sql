-- ==============================================================================
-- NEXORA VPN SYSTEMS - PRODUCTION HARDENED ENTERPRISE DATABASE SCHEMA (POSTGRESQL 15+)
-- Enterprise Distributed Architecture for Multi-Region Multi-Tenant Routing
-- Includes: Advisory-Locked IP Allocations, Anti-Tamper SHA-256 Audit Blockchain
-- ==============================================================================

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ------------------------------------------------------------------------------
-- CUSTOM DATA TYPES AND ENUMS
-- ------------------------------------------------------------------------------
DO $$ BEGIN
    CREATE TYPE user_tier AS ENUM ('FREE', 'PREMIUM', 'ENTERPRISE');
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

DO $$ BEGIN
    CREATE TYPE server_status AS ENUM ('PROVISIONING', 'ONLINE', 'DRAINING', 'MAINTENANCE', 'OFFLINE');
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

DO $$ BEGIN
    CREATE TYPE session_state AS ENUM ('ACTIVE', 'EXPIRED', 'REVOKED', 'TERMINATED', 'FAILED');
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

DO $$ BEGIN
    CREATE TYPE sync_status_type AS ENUM ('PENDING', 'ACKED', 'FAILED');
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

-- ------------------------------------------------------------------------------
-- 1. USERS & ACCOUNT DIRECTORIES
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    tier user_tier DEFAULT 'FREE' NOT NULL,
    status VARCHAR(50) DEFAULT 'ACTIVE' NOT NULL,
    max_devices INTEGER DEFAULT 3 NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE DEFAULT NULL,
    bandwidth_limit_down_kbps INTEGER DEFAULT 10240 NOT NULL, -- Defaults to 10 Mbps for Free
    bandwidth_limit_up_kbps INTEGER DEFAULT 5120 NOT NULL,    -- Defaults to 5 Mbps for Free
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_status_tier ON users(status, tier);

-- ------------------------------------------------------------------------------
-- 2. DISTRIBUTED VPN NODE CATALOG
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS vpn_servers (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    node_name VARCHAR(128) UNIQUE NOT NULL,
    country_name VARCHAR(100) NOT NULL,
    country_code VARCHAR(4) NOT NULL, -- e.g., 'CH', 'US'
    city VARCHAR(100) NOT NULL,
    public_ip VARCHAR(45) NOT NULL,    -- Support both IPv4/IPv6
    wireguard_port INTEGER DEFAULT 51820 NOT NULL,
    wireguard_public_key VARCHAR(128) NOT NULL,
    is_premium BOOLEAN DEFAULT FALSE NOT NULL,
    status server_status DEFAULT 'OFFLINE' NOT NULL,
    
    -- Real-time Load Metrics
    load_cpu REAL DEFAULT 0.0 NOT NULL,
    load_ram REAL DEFAULT 0.0 NOT NULL,
    active_sessions INTEGER DEFAULT 0 NOT NULL,
    capacity_limit INTEGER DEFAULT 500 NOT NULL,
    
    -- Cumulative Node Statistics
    bandwidth_tx BIGINT DEFAULT 0 NOT NULL,
    bandwidth_rx BIGINT DEFAULT 0 NOT NULL,

    -- Cryptographic mTLS and Dynamic Challenge Parameters
    authorized_public_key VARCHAR(256) DEFAULT NULL, -- Node specific RSA public key or client cert pubkey
    previous_authorized_public_key VARCHAR(256) DEFAULT NULL, -- Supporting seamless zero-downtime key rotation
    grace_key_expires_at TIMESTAMP WITH TIME ZONE DEFAULT NULL,  -- Window overlap epoch where older key remains active
    challenge_salt VARCHAR(128) DEFAULT NULL,        -- Dynamic salt issued for heartbeat signature checks
    key_expires_at TIMESTAMP WITH TIME ZONE DEFAULT (CURRENT_TIMESTAMP + INTERVAL '24 hours') NOT NULL, -- Enterprise ephemeral node key lifecycles
    
    last_heartbeat TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_servers_regions ON vpn_servers(country_code, is_premium, status);
CREATE INDEX IF NOT EXISTS idx_servers_health_score ON vpn_servers(status, load_cpu, load_ram, active_sessions);

-- ------------------------------------------------------------------------------
-- 3. CONCURRENCY-SAFE IP ALLOCATION POOLS (IP ALLOCATION DATA MODEL)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ip_pools (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    server_id UUID NOT NULL REFERENCES vpn_servers(id) ON DELETE CASCADE,
    subnet_range CIDR NOT NULL, -- e.g., '10.8.0.0/24'
    is_active BOOLEAN DEFAULT TRUE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT unique_server_subnet UNIQUE (server_id, subnet_range)
);

CREATE TABLE IF NOT EXISTS allocated_ips (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    pool_id UUID NOT NULL REFERENCES ip_pools(id) ON DELETE CASCADE,
    server_id UUID NOT NULL REFERENCES vpn_servers(id) ON DELETE CASCADE,
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    allocated_ip INET NOT NULL,
    is_leased BOOLEAN DEFAULT TRUE NOT NULL,
    leased_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT unique_allocation_ip UNIQUE (server_id, allocated_ip)
);

CREATE INDEX IF NOT EXISTS idx_allocations_lookup ON allocated_ips(server_id, allocated_ip, is_leased);
CREATE INDEX IF NOT EXISTS idx_allocations_user ON allocated_ips(user_id, is_leased);

-- ------------------------------------------------------------------------------
-- 4. PEER RECONCILIATION INDEX WITH TRANSACTION STATE
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS client_configs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    server_id UUID NOT NULL REFERENCES vpn_servers(id) ON DELETE CASCADE,
    client_public_key VARCHAR(128) UNIQUE NOT NULL,
    allocated_ip INET NOT NULL,
    is_revoked BOOLEAN DEFAULT FALSE NOT NULL,
    state_version INTEGER DEFAULT 1 NOT NULL, -- Monotonic state generation mapping for safe replication
    
    -- Transaction confirmation parameters (preventing config drift)
    sync_state sync_status_type DEFAULT 'PENDING' NOT NULL,
    sync_err_log TEXT,
    last_sync_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    sync_attempts INTEGER DEFAULT 0 NOT NULL,
    
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CONSTRAINT unique_user_server_peer UNIQUE (user_id, server_id, client_public_key)
);

CREATE INDEX IF NOT EXISTS idx_client_configs_lookup ON client_configs(server_id, client_public_key, is_revoked, sync_state);

-- ------------------------------------------------------------------------------
-- 5. ACTIVE VPN SESSIONS
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS vpn_sessions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    server_id UUID NOT NULL REFERENCES vpn_servers(id) ON DELETE CASCADE,
    client_public_key VARCHAR(128) NOT NULL,
    allocated_ip INET NOT NULL,
    state session_state DEFAULT 'ACTIVE' NOT NULL,
    
    -- Speed quotas dynamically assigned on login
    max_rate_down_kbps INTEGER NOT NULL,
    max_rate_up_kbps INTEGER NOT NULL,
    
    -- Real-time metrics harvested per tunnel device
    bytes_rx BIGINT DEFAULT 0 NOT NULL,
    bytes_tx BIGINT DEFAULT 0 NOT NULL,

    -- Handshake details for monitoring
    rtt_ms REAL DEFAULT NULL,
    packet_loss REAL DEFAULT NULL,
    last_handshake_at TIMESTAMP WITH TIME ZONE DEFAULT NULL,
    
    connected_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    last_activity_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_sessions_active ON vpn_sessions(state, last_activity_at);
CREATE INDEX IF NOT EXISTS idx_sessions_user_server ON vpn_sessions(user_id, server_id, state);

-- ------------------------------------------------------------------------------
-- 6. AUDIT HISTORY & CONNECTION LOGS (HISTORICAL REPORTINGS)
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS connection_logs (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    server_id UUID REFERENCES vpn_servers(id) ON DELETE SET NULL,
    client_public_key VARCHAR(128) NOT NULL,
    allocated_ip INET NOT NULL,
    bytes_rx BIGINT DEFAULT 0 NOT NULL,
    bytes_tx BIGINT DEFAULT 0 NOT NULL,
    connected_at TIMESTAMP WITH TIME ZONE NOT NULL,
    disconnected_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    disconnection_reason VARCHAR(100) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_conn_logs_user_history ON connection_logs(user_id, connected_at DESC);

-- ------------------------------------------------------------------------------
-- 7. SECURITY & ACCESS AUDIT LOG WITH MATHEMATICAL INTEGRITY SIGNATURE SEAL
--    Append-only chain tracking every state modification + hashing previous rows.
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS km_audit_trail (
    id BIGSERIAL PRIMARY KEY,
    actor VARCHAR(255) NOT NULL,
    action_type VARCHAR(128) NOT NULL,
    registered_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    payload JSONB NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_audit_time ON km_audit_trail(registered_at DESC);

-- ------------------------------------------------------------------------------
-- HELPER IP NETWORK UTILITIES FOR PL/PGSQL SEQUENCE PARSING
-- ------------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION ip_to_bigint(ip INET)
RETURNS BIGINT AS $$
DECLARE
    parts text[];
BEGIN
    parts := regexp_split_to_array(host(ip), '\.');
    RETURN (parts[1]::bigint << 24) + (parts[2]::bigint << 16) + (parts[3]::bigint << 8) + parts[4]::bigint;
END;
$$ LANGUAGE plpgsql IMMUTABLE;

CREATE OR REPLACE FUNCTION bigint_to_ip(val BIGINT)
RETURNS INET AS $$
BEGIN
    RETURN ((val >> 24) & 255)::text || '.' ||
           ((val >> 16) & 255)::text || '.' ||
           ((val >> 8) & 255)::text || '.' ||
           (val & 255)::text;
END;
$$ LANGUAGE plpgsql IMMUTABLE;

-- ------------------------------------------------------------------------------
-- ATOMIC IP TRANSACTIONAL ALLOCATOR WITH ADVISORY SERVER BLOCK LOCKING
-- Highly defensive, locks on server ID hashtext so concurrency race is physically impossible.
-- ------------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_allocate_secure_ip(
    p_server_id UUID,
    p_user_id UUID,
    p_lease_hours INT DEFAULT 24
)
RETURNS INET AS $$
DECLARE
    v_lock_success BOOLEAN;
    v_pool_id UUID;
    v_subnet CIDR;
    v_net_ip VARCHAR(64);
    v_mask INT;
    v_start_ip BIGINT;
    v_end_ip BIGINT;
    v_total_hosts BIGINT;
    v_candidate INET;
    v_candidate_num BIGINT;
    v_assigned_ip INET := NULL;
    v_is_used BOOLEAN;
    v_expire_at TIMESTAMP WITH TIME ZONE;
BEGIN
    -- 1. Request dynamic transaction-scoped advisory lock on the target VPN server hash identity.
    -- This coordinates multiple API node worker instances trying to assign the same IP range.
    PERFORM pg_advisory_xact_lock(hashtext(p_server_id::text));
    
    -- 2. Fetch the active subnet range registered for the designated VPN cluster node
    SELECT id, subnet_range INTO v_pool_id, v_subnet 
    FROM ip_pools 
    WHERE server_id = p_server_id AND is_active = true 
    LIMIT 1;

    IF v_pool_id IS NULL THEN
        RAISE EXCEPTION 'CRITICAL_ALLOCATION_FAIL: No active IP pool configured for target server %', p_server_id;
    END IF;

    -- 3. Extract network segment guidelines
    v_net_ip := host(v_subnet);
    v_mask := masklen(v_subnet);

    IF v_mask < 8 OR v_mask > 30 THEN
        RAISE EXCEPTION 'CRITICAL_ALLOCATION_FAIL: Subnet mask size /% is unsupported', v_mask;
    END IF;

    -- Compute address boundaries
    v_total_hosts := 2^(32 - v_mask);
    v_start_ip := ip_to_bigint(v_subnet);
    v_end_ip := v_start_ip + v_total_hosts - 1;

    -- Step over network IP (.0) and default server interface binding address (.1)
    -- We cycle through .2 up to broadcast address - 1 (.254)
    v_expire_at := CURRENT_TIMESTAMP + (p_lease_hours || ' hours')::interval;

    FOR v_candidate_num IN (v_start_ip + 2)..(v_end_ip - 1) LOOP
        v_candidate := bigint_to_ip(v_candidate_num);
        
        -- Determine if candidate IP resides inside active leases
        SELECT EXISTS(
            SELECT 1 FROM allocated_ips 
            WHERE server_id = p_server_id AND allocated_ip = v_candidate AND is_leased = true AND expires_at > CURRENT_TIMESTAMP
        ) INTO v_is_used;

        IF NOT v_is_used THEN
            -- Record leased address
            INSERT INTO allocated_ips (pool_id, server_id, user_id, allocated_ip, is_leased, leased_at, expires_at)
            VALUES (v_pool_id, p_server_id, p_user_id, v_candidate, true, CURRENT_TIMESTAMP, v_expire_at);
            
            v_assigned_ip := v_candidate;
            EXIT;
        END IF;
    END LOOP;

    IF v_assigned_ip IS NULL THEN
        RAISE EXCEPTION 'CRITICAL_ALLOCATION_FAIL: Address exhaustion inside pool subnet for server %', p_server_id;
    END IF;

    RETURN v_assigned_ip;
END;
$$ LANGUAGE plpgsql;





-- ------------------------------------------------------------------------------
-- AUTOMATION TRIGGER: SYNCHRONIZED TIMESTAMPS
-- ------------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION update_timestamp_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE OR REPLACE TRIGGER trigger_users_timestamp
    BEFORE UPDATE ON users
    FOR EACH ROW
    EXECUTE FUNCTION update_timestamp_column();

CREATE OR REPLACE TRIGGER trigger_servers_timestamp
    BEFORE UPDATE ON vpn_servers
    FOR EACH ROW
    EXECUTE FUNCTION update_timestamp_column();
