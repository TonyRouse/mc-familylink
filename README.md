# FamilyLink

**Real parental controls for Minecraft.** Teleport your kids, track their location, and never lose them in the Nether again.

[![Paper](https://img.shields.io/badge/Paper-1.21+-blue)](https://papermc.io)
[![License](https://img.shields.io/badge/License-MIT-green)](LICENSE)

---

## What is FamilyLink?

FamilyLink is a Minecraft plugin designed for **real parents playing with their real kids**. Unlike roleplay "family" plugins, FamilyLink solves actual problems:

- Your kid died 10,000 blocks away and doesn't know how to get back
- Your child is lost in the Nether and crying
- You need to round everyone up for dinner
- You want to know where your kids are in the world

**This plugin gives parents control.**

---

## Features

### Teleport Your Kids (No Accept Required)
```
/tpkid <child>        - Teleport child to you
/tpkid all            - Teleport ALL your children to you
/tpkid goto <child>   - Teleport TO your child (rescue mode)
```
Aliases: `/tpk`

### SOS Panic Button
Kids can type `/sos` when they're lost, scared, or in danger. Parents receive:
- Loud alert sound
- Actionbar notification
- Clickable message to teleport to child
- Exact coordinates and world name

### Death Respawn Near Parent
When enabled, children respawn near their parent instead of at spawn or their bed.
```
/family deathspawn <child> on
/family deathspawn <child> off
/family deathspawn <child> 15   (set radius)
```

### Death Notifications
When your child dies, you receive:
- Death cause and location
- Clickable link to teleport to death spot
- World name (helpful for multi-world servers)

### Location Tracking
```
/family locate <child>
```
Shows exact coordinates, world, and distance.

### Family Home
Shared home that all family members can teleport to:
```
/family sethome       - Set the family home (parent)
/family home          - Teleport to family home (anyone)
/family home <child>  - Send child to family home (parent)
```

### Family Chat
Private chat only your family can see:
```
/fc <message>
```

### Proximity Alerts
Get notified if your child wanders too far from home:
```
/family proximity <child> on
/family proximity <child> 500   (set distance)
```

### Login/Logout Notifications
Parents are notified when their children join or leave the server.

---

## Commands

### Parent Commands
| Command | Description |
|---------|-------------|
| `/tpkid <child>` | Teleport child to you |
| `/tpk goto <child>` | Teleport to child |
| `/tpk all` | Teleport all children to you |
| `/family invite <player>` | Invite player to family |
| `/family kick <child>` | Remove child from family |
| `/family sethome` | Set family home |
| `/family home <child>` | Send child to home |
| `/family locate <child>` | Find child's location |
| `/family deathspawn <child> on/off` | Toggle respawn near parent |
| `/family proximity <child> on/off` | Toggle distance alerts |

### Child Commands
| Command | Description |
|---------|-------------|
| `/sos` | Send emergency alert to parent |
| `/family accept` | Accept family invitation |
| `/family deny` | Deny invitation |
| `/family leave` | Leave family |
| `/family home` | Teleport to family home |
| `/family list` | List family members |
| `/fc <message>` | Family chat |

---

## Permissions

| Permission | Description | Default |
|------------|-------------|---------|
| `familylink.parent` | Parent-level controls | false |
| `familylink.use` | Basic family commands | true |
| `familylink.sos` | Use /sos | true |
| `familylink.chat` | Use family chat | true |
| `familylink.admin` | Admin commands | op |
| `familylink.bypass.cooldown` | Bypass cooldowns | op |

**To make someone a parent:**
```
/lp user <username> permission set familylink.parent true
```

---

## Installation

1. Download `FamilyLink-x.x.x.jar`
2. Place in your server's `plugins/` folder
3. Restart the server
4. Configure `plugins/FamilyLink/config.yml` as needed
5. Grant `familylink.parent` permission to parent players

---

## Configuration

The plugin creates a `config.yml` with all options. Key settings:

```yaml
teleport:
  cooldown: 30          # Seconds between teleports
  cross-world: true     # Allow cross-world teleport

sos:
  cooldown: 60          # Seconds between /sos uses
  sound: BLOCK_NOTE_BLOCK_PLING

death-respawn:
  default-radius: 10    # Blocks around parent
  max-radius: 50

proximity:
  default-distance: 1000
  check-interval: 60    # Seconds

notifications:
  login-logout: true
  death: true
  death-clickable: true
```

All messages are customizable with MiniMessage formatting.

---

## Database

FamilyLink uses SQLite by default (no setup required). MySQL is also supported:

```yaml
database:
  type: mysql
  mysql:
    host: localhost
    port: 3306
    database: familylink
    username: root
    password: ""
```

---

## Requirements

- Paper 1.21+ (or fork like Purpur)
- Java 17+

---

## Building from Source

```bash
git clone https://github.com/yourusername/FamilyLink.git
cd FamilyLink
mvn clean package
```

The JAR will be in `target/FamilyLink-x.x.x.jar`

---

## Support

- **Issues:** [GitHub Issues](https://github.com/yourusername/FamilyLink/issues)
- **Discord:** [Join our Discord](https://discord.gg/yourserver)

---

## License

MIT License - see [LICENSE](LICENSE)

---

## Credits

Created by [SteadfastSMP](https://steadfastsmp.com) - a family-friendly Minecraft server.

*Built by parents, for parents.*
