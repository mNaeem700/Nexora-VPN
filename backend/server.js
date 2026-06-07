const express = require("express");
const app = express();
app.use(express.json());

// Memory store for tracking peers prior to database persistence
const users = [];

app.post("/register", (req, res) => {
    const { email, publicKey } = req.body;

    if (!email || !publicKey) {
        return res.status(400).json({ error: "Missing required profile parameters (email / publicKey)" });
    }

    // Allocate client address sequentially in the default range
    const assignedIP = "10.8.0." + (users.length + 2);

    const user = {
        email,
        publicKey,
        assignedIP
    };

    users.push(user);

    console.log(`[Control Plane] Registered new tunnel entry: ${email} -> ${assignedIP}`);

    res.json({
        serverIP: "185.200.118.1", // Standard configured public gateway IP
        assignedIP,
        serverPublicKey: "srv_wg_public_key_hash_signature_abc_123="
    });
});

const PORT = process.env.PORT || 3000;
app.listen(PORT, () => console.log(`[Control Plane] Nexora backend running on port ${PORT}`));
