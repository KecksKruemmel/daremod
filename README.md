<p align="center">
  <img src="docs/banner.webp" width="100%" alt="Dare Mod in liquid purple and orange chrome">
</p>

<h1 align="center">Dare Mod</h1>

<p align="center">
  <b>Random dares. Real loot. Brutal punishments.</b><br>
  Finish the dare and get rewards. Fail it and the whole server watches you suffer.
</p>

<p align="center">
  <img alt="Minecraft" src="https://img.shields.io/badge/Minecraft-1.21.11-a04bff?style=flat-square&labelColor=0c0b10&logoColor=white">
  <img alt="Loader" src="https://img.shields.io/badge/Loader-Fabric-a04bff?style=flat-square&labelColor=0c0b10&logoColor=white">
  <img alt="Side" src="https://img.shields.io/badge/Side-Server-a04bff?style=flat-square&labelColor=0c0b10&logoColor=white">
  <img alt="Java" src="https://img.shields.io/badge/Java-21-a04bff?style=flat-square&labelColor=0c0b10&logoColor=white">
  <img alt="License" src="https://img.shields.io/badge/License-MIT-a04bff?style=flat-square&labelColor=0c0b10&logoColor=white">
</p>

<p align="center">
  <a href="https://github.com/KecksKruemmel/daremod/releases/latest"><img src="docs/brand/dl_purple.webp" height="46" alt="Download"></a>
  <a href="https://discord.gg/bPB3p9ranD"><img src="docs/brand/discord.webp" height="46" alt="Discord"></a>
</p>

---

## ✨ What is this?

Every minute or two, everybody on the server gets a random dare with a time limit and a boss bar.
Finish it in time and you win loot and XP. Fail it and you get insulted in chat, gain a **Shame Level**
and receive a punishment. Fail again and you get two. Then three. Then four.

It runs on the server only. Players join with a plain vanilla client and install nothing.
By default everybody gets the **same dare at the same time**, and the first one to finish gets a bonus.
That makes it perfect for videos, duels and streams.

## 🔄 How a round works

```mermaid
flowchart LR
    A["Countdown boss bar"] --> B["Dare starts"]
    B --> C{"Finished in time?"}
    C -- yes --> D["Loot, XP and streak"]
    C -- no --> E["Insult in chat and Shame Level"]
    E --> F["1 to 4 punishments"]
    D --> A
    F --> A
```

## 🎯 Dares

| Dare | Details | Time limit | Tier |
| --- | --- | --- | --- |
| Jump | 15 to 40 jumps | 20 s plus 1 s per jump | 1 |
| Squat | Sneak 10 to 25 times | 25 s plus 1 s per squat | 1 |
| Spin | 3 to 6 full circles | 25 s | 1 |
| Say it | Type a silly phrase in chat | 30 s | 1 |
| Run | 80 to 200 blocks | 20 s plus 1 s per 3 blocks | 1 |
| Stand on a block | Sand, gravel, stone, dirt or grass for 4 s | 60 s | 1 |
| Stand in water | 5 seconds in water | 60 s | 1 |
| Freeze | Do not move for 10 to 20 s | the freeze time plus 3 s | 2 |
| Break | Break 12 to 30 blocks | 45 s | 2 |
| Climb | Get 8 to 14 blocks higher | 60 s | 2 |
| Dig | Dig down 8 to 12 blocks | 75 s | 2 |
| No damage | Take no damage for 30 to 60 s | the time plus 3 s | 2 |
| Collect | Get items like logs, cobblestone, sand or coal | 90 s | 2 |
| Craft | Craft a crafting table, pickaxe, sticks, torches or a chest | 90 s | 3 |
| Kill | Kill 1 to 3 mobs (animals count, you monster) | 60 s plus 30 s per mob | 3 |

## 🏆 Rewards

The tier of the dare decides how many items you get and how many XP levels.

| Tier | Items | Possible loot |
| --- | --- | --- |
| 1 | 1 item, 1 level | Cookies, bread, steak, iron, golden carrots, arrows |
| 2 | 2 items, 2 levels | Gold, golden carrots, diamond, emeralds, ender pearls, steak, iron |
| 3 | 3 items, 3 levels | Diamonds, golden apple, ender pearls, emeralds, gold, netherite scrap |

Bonuses on top:

* **Streak of 3 or more:** an extra diamond
* **Every 5th dare in a row:** a Totem of Undying
* **First place** (needs 2 or more players): 3 emeralds and 1 extra level
* **Tier 2 and 3:** a small chance for a **Get Out Of Shame Free** card that cancels your next punishment

## 💀 Punishments

Every fail in a row (your Shame Level) adds one more punishment, up to `max_penalties`.

| Fails in a row | Shame Level | Punishments |
| --- | --- | --- |
| 1 | Rookie Loser | 1 |
| 2 | Certified Disappointment | 2 |
| 3 | Professional Clown | 3 |
| 4 or more | Legend of Failure | 4 |

A completed dare resets the streak. A punishment is picked at random from the ones you have unlocked.

| Punishment | What happens | Unlocked at |
| --- | --- | --- |
| Tiny Human | You shrink to the size of a potato for 60 s | 1 fail |
| Giant Mode | You grow 4 times bigger for 40 s | 2 fails |
| Chicken Rain | 25 chickens fall from the sky | 1 fail |
| Pig Taxi | A pig picks you up and carries you around for 30 s | 1 fail |
| Butterfingers | You drop your whole hotbar | 2 fails |
| Inventory Roulette | Your inventory gets shuffled | 1 fail |
| Noodle Arms | Weakness and mining fatigue for 60 s | 1 fail |
| Gotta Go Fast | Absurd speed you cannot steer, 25 s | 1 fail |
| Moon Boots | Huge jumps with slow falling, 30 s | 1 fail |
| Disco Fever | Dizzy and glowing so everybody sees you | 1 fail |
| Bottomless Stomach | Hunger drains super fast for 25 s | 1 fail |
| Lights Out | Darkness for 25 s and blindness for 5 s | 1 fail |
| Balloon Ride | You float up, then drift down slowly | 1 fail |
| Lag Spike | You get rubberbanded back about 5 s and slowed down | 1 fail |
| Wrong Neighborhood | Random teleport about 25 to 65 blocks away (Overworld only) | 1 fail |
| Creeper Prank | Hissing right behind you, but no creeper | 1 fail |
| Haunted House | Spooky sounds all around you for 15 s | 1 fail |
| Level Tax | The server takes up to 5 levels | 2 fails |
| Pumpkin of Shame | A carved pumpkin on your head for 90 s (needs an empty helmet slot) | 1 fail |
| Public Apology | The server posts apologies in chat in your name | 1 fail |
| Debt Collectors | Three angry baby zombies hunt you for 45 s | 3 fails |

All effects are temporary and are cleaned up when the player disconnects.

## 💬 Commands

| Command | Who | What it does |
| --- | --- | --- |
| `/dare` | everyone | Shows your current dare and the time to the next one |
| `/dare skip` | everyone | Chicken out of the current dare. Counts as a fail |
| `/dare stats [player]` | everyone | Completed, failed, streak and best streak |
| `/dare top` | everyone | Leaderboard of the top 5 |
| `/dare force` | operators | Start a dare round right now |
| `/dare give <players> <type>` | operators | Give a specific dare |
| `/dare punish <players> <punishment>` | operators | Apply one punishment |
| `/dare toggle` | operators | Turn the mod on or off |
| `/dare sync` | operators | Same dare for everyone on or off |
| `/dare interval <min> <max>` | operators | Seconds between dares |

Dare types for `give`: `jump` `squat` `spin` `freeze` `chat` `walk` `standon` `water` `break` `climb` `dig` `nodamage` `collect` `kill` `craft`

Punishment ids for `punish`: `tiny` `giant` `chickens` `pigtaxi` `butterfingers` `shuffle` `noodle` `sonic` `moonboots` `disco` `hunger` `lights` `balloon` `lag` `neighborhood` `creeper` `haunted` `tax` `pumpkin` `apology` `collectors`

## ⚙️ Config

The file `config/daremod.properties` is created on the first start.

| Option | Default | Meaning |
| --- | --- | --- |
| `enabled` | `true` | Turns the mod on or off |
| `sync_dares` | `true` | Everybody gets the same dare at the same time (race mode) |
| `include_creative` | `false` | Also give dares to players in creative mode |
| `first_delay_seconds` | `30` | Wait before the first dare after the server starts |
| `min_interval_seconds` | `60` | Shortest wait between dares |
| `max_interval_seconds` | `120` | Longest wait between dares |
| `max_penalties` | `4` | Most punishments stacked on one fail (1 to 8) |
| `time_multiplier` | `1.0` | Makes all time limits longer or shorter |

Stats are saved in `config/daremod_stats.properties`.

## 📦 Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api) for Minecraft 1.21.11.
2. Put `daremod-1.0.0.jar` into the `mods` folder of the **server**.
3. Start the server. Players can join with a vanilla client.

In singleplayer, put the jar into your own `mods` folder, because the game runs a built in server.

## 🔧 Build from source

```bash
git clone https://github.com/KecksKruemmel/daremod.git
cd daremod
./gradlew build
```

You need Java 21. The finished jar is in `build/libs`.

## 📄 License

MIT. See [LICENSE](LICENSE). Made by Kecks_Krümmel.
