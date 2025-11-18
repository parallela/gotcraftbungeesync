# GotCraft BungeeSync

A powerful cross-server synchronization plugin for BungeeCord and Paper servers using Redis.

## 🔥 Features

### ✅ Real-time Server Information Sync
- Online player counts
- Maximum player slots
- Server MOTD
- TPS (Ticks Per Second) - Paper only
- MSPT (Milliseconds Per Tick) - Paper only
- Automatic server status detection (online/offline)

### ✅ Player Tracking
- Track which server each player is on
- Automatic cleanup on disconnect
- Network-wide player count

### ✅ PlaceholderAPI Integration (Paper)
Use these placeholders in any plugin that supports PlaceholderAPI:

**Server-Specific Placeholders:**
- `%gcb_<server>_online%` - Online players on a specific server
- `%gcb_<server>_max%` - Max players on a specific server
- `%gcb_<server>_status%` - Server status (online/offline)
- `%gcb_<server>_motd%` - Server MOTD
- `%gcb_<server>_tps%` - Server TPS (formatted to 2 decimals)
- `%gcb_<server>_mspt%` - Server MSPT (formatted to 2 decimals)

**Network Placeholders:**
- `%gcb_network_online%` - Total players online across all servers

**Examples:**
- `%gcb_hub_online%` - Players on the "hub" server
- `%gcb_survival_status%` - Status of the "survival" server
- `%gcb_kitpvp_tps%` - TPS of the "kitpvp" server

### ✅ BungeeCord Placeholder API
Other BungeeCord plugins can use the `BungeePlaceholderProvider` to get server information:

```java
BungeeGCBPlugin plugin = (BungeeGCBPlugin) ProxyServer.getInstance().getPluginManager().getPlugin("GotCraftBungeeSync");
BungeePlaceholderProvider provider = plugin.getPlaceholderProvider();
String text = provider.replacePlaceholders("Players on hub: {gcb_hub_online}");
```

## 🧩 Architecture

```
        (Redis)
     ┌──────────┐
     │  REDIS   │
     │  GCB_*   │
     └────┬─────┘
          │
  ┌───────┼────────────────┐
  │       │                │
  ▼       ▼                ▼
Bungee  Paper: Hub    Paper: Survival
Plugin   Plugin         Plugin
```

## 🧠 Redis Data Structure

### Server Information
**Key:** `gcb:server:<server_name>`  
**Type:** Hash  
**Fields:**
- `online` - Online player count
- `max` - Maximum players
- `motd` - Server MOTD
- `tps` - Server TPS (20.0 for Bungee)
- `mspt` - Server MSPT (0.0 for Bungee)
- `updated` - Unix timestamp of last update

**Expiration:** 15 seconds (auto-renewed by plugin)

### Player Tracking
**Key:** `gcb:player:<uuid>`  
**Type:** String  
**Value:** Server name where player is currently connected

**Expiration:** 30 seconds (auto-renewed by plugin)

### Active Servers List
**Key:** `gcb:servers`  
**Type:** Set  
**Members:** Names of all active servers

## 📦 Installation

### Prerequisites
1. **Redis Server** - Running on default port 6379 (or configured)
2. **BungeeCord** - For proxy functionality
3. **Paper/Spigot** - 1.21+ for backend servers
4. **PlaceholderAPI** - (Optional) For Paper placeholder support

### Building
```bash
mvn clean package
```

This will create `GotCraftBungeeSync-1.0-SNAPSHOT.jar` in the `target/` folder.

### Installation Steps

#### For BungeeCord:
1. Copy the JAR to `plugins/` folder
2. Start the proxy to generate `config.yml`
3. Edit `plugins/GotCraftBungeeSync/config.yml`
4. Restart the proxy

#### For Paper Servers:
1. Copy the JAR to `plugins/` folder
2. Install PlaceholderAPI (optional but recommended)
3. Start the server to generate `config.yml`
4. Edit `plugins/GotCraftBungeeSync/config.yml`
5. **Important:** Set a unique `serverName` for each Paper server (e.g., "hub", "survival", "kitpvp")
6. Restart the server

## ⚙️ Configuration

```yaml
# GotCraft BungeeSync Configuration

# Redis Configuration
redis.host: 127.0.0.1
redis.port: 6379
redis.password: 
redis.keyPrefix: gcb

# Update Intervals (in seconds)
intervals.update: 3      # How often to update server info
intervals.expire: 15     # Redis key expiration time

# Server Name (used as identifier in Redis)
# For Paper: use unique names like "hub", "survival", "kitpvp"
# For BungeeCord: use "bungee" or "proxy"
serverName: server
```

### Important Configuration Notes:

1. **Redis Connection**: All servers (BungeeCord + Paper) must connect to the same Redis instance
2. **Server Names**: Each Paper server must have a **unique** `serverName`
3. **Key Prefix**: Use the same `redis.keyPrefix` across all servers
4. **Update Interval**: 3 seconds is recommended. Lower values increase Redis load.
5. **Expiration**: Must be longer than update interval. 15 seconds is recommended.

## 🔧 Usage Examples

### Example 1: Server Selector GUI
Use placeholders in item lore to show server status:

```yaml
hub:
  material: DIAMOND
  lore:
    - "Players: %gcb_hub_online%/%gcb_hub_max%"
    - "Status: %gcb_hub_status%"
    - "TPS: %gcb_hub_tps%"
```

### Example 2: Scoreboard
Show network stats on a scoreboard:

```yaml
lines:
  - "&6&lGotCraft Network"
  - ""
  - "&eHub: &f%gcb_hub_online%"
  - "&eSurvival: &f%gcb_survival_online%"
  - "&eKitPvP: &f%gcb_kitpvp_online%"
  - ""
  - "&7Total: &f%gcb_network_online%"
```

### Example 3: BungeeCord MOTD
Use the placeholder provider in a custom MOTD plugin:

```java
String motd = provider.replacePlaceholders("&6GotCraft &7| &fPlayers: {gcb_network_online}");
```

## ⏱ How It Works

### Update Cycle
1. **Paper Server**: Every 3 seconds (configurable)
   - Counts online players
   - Measures TPS and MSPT
   - Sends data to Redis
   - Sets 15-second expiration

2. **BungeeCord**: Every 3 seconds (configurable)
   - Counts network players
   - Sends proxy data to Redis

3. **Player Events**:
   - Join/quit triggers immediate update
   - Server switch updates player location

### Offline Detection
A server is considered offline if:
- Redis key has expired (no update for 15+ seconds)
- Last update timestamp is older than 10 seconds

## 🛠 Technical Details

### Dependencies
- **Paper API** 1.21.8 (provided)
- **BungeeCord API** 1.21 (provided)
- **PlaceholderAPI** 2.11.6 (provided)
- **Jedis** 5.1.0 (shaded)
- **SLF4J** 2.0.9 (shaded)

### Java Version
- Java 21+

### Thread Safety
- All Redis operations are async
- No blocking operations on main thread
- Cached placeholder values (2-second cache)

## 🐛 Troubleshooting

### "Failed to connect to Redis"
- Check Redis is running: `redis-cli ping`
- Verify `redis.host` and `redis.port` in config
- Check firewall rules
- Test password if using authentication

### Placeholders show "0" or "offline"
- Verify server is actually running
- Check `serverName` matches exactly (case-sensitive)
- Confirm Redis key exists: `redis-cli KEYS gcb:*`
- Check update interval hasn't expired

### High Redis Load
- Increase `intervals.update` (e.g., 5 seconds)
- Use Redis caching/persistence
- Check network latency to Redis

## 💡 Future Features (Roadmap)

- [ ] Pub/Sub for instant synchronization
- [ ] Player server switching history
- [ ] Server ping/latency tracking
- [ ] Redis Cluster support
- [ ] Signed packets for anti-spoofing
- [ ] Web API endpoint
- [ ] Grafana/Prometheus metrics

## 📝 License

MIT License - See LICENSE file for details

## 🤝 Contributing

Pull requests are welcome! For major changes, please open an issue first.

## 📧 Support

For issues and questions, please use the GitHub issue tracker.

---

**Made with ❤️ by GotCraft**

