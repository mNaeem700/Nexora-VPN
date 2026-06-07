CREATE TABLE IF NOT EXISTS vpn_users (
    id SERIAL PRIMARY KEY,
    email TEXT UNIQUE,
    public_key TEXT,
    private_ip TEXT,
    status TEXT DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS vpn_sessions (
    id SERIAL PRIMARY KEY,
    user_id INT,
    server_ip TEXT,
    assigned_ip TEXT,
    created_at TIMESTAMP DEFAULT NOW()
);
