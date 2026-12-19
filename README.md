# Dare Mod

Server side Fabric mod for Minecraft 1.21.11. Vanilla clients can join, nobody needs to install anything.

Every 60 to 120 seconds everybody gets a random dare with a time limit and a boss bar.
Finish it and you get loot. Fail it and the game humiliates you.
Every fail in a row adds one more punishment (up to 4), so a bad streak gets really funny.

## Dares
Jump, squat, spin, stand still, say a silly phrase, run, stand on a block, stand in water,
break blocks, climb, dig down, take no damage, collect items, craft items, kill mobs.

## Punishments
Tiny Human, Giant Mode, Chicken Rain, Pig Taxi, Butterfingers, Inventory Roulette, Noodle Arms,
Gotta Go Fast, Moon Boots, Disco Fever, Bottomless Stomach, Lights Out, Balloon Ride, Lag Spike,
Wrong Neighborhood, Creeper Prank, Haunted House, Level Tax, Pumpkin of Shame, Public Apology,
Debt Collectors.

## Commands
* /dare : status
* /dare skip : chicken out (counts as a fail)
* /dare stats [player], /dare top
* Operators: /dare force, /dare toggle, /dare sync, /dare interval <min> <max>,
  /dare give <players> <type>, /dare punish <players> <penalty>

## Config
config/daremod.properties (created on first start). Stats are saved in config/daremod_stats.properties.

## Build
./gradlew build   (needs Java 21). The jar is in build/libs.
