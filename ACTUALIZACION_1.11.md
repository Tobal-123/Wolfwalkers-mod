# Wolfwalkers: Spirit of the Wolfwood — 1.11.0 release notes

`mod_version` = **1.11.0** · Forge 1.20.1 · network protocol **13** (update client and server together).

## Highlights
- **Chess of the Two Cultures:** a placeable board with saved games, a 3D interface, player vs player, three AI levels and villager challenges with prizes.
- **Check sounds:** a wolf howl when the Wolfwalkers give check, a goat horn when the villagers do.
- **Opponents sit down to play** and get up when the game ends.
- **Wandering traders:** a villager trader visits wolfwalker villages and a wolfwalker trader visits vanilla ones.

## Travelers, tents and camps
Traders walk to a village (at most 3 Minecraft days), stay one day and leave. They are rare: one per village, 2 days between visits, 3 per world.
At night on the road, and beside the village, each pitches a small A-frame tent with a stall (or sleeps at a tavern within about 80 blocks).
The villager tent has red and white stripes, barrels and lanterns; the wolfwalker camp uses pelt colours, a spruce ridge, moss, stumps and a campfire.
Tents are built by code, only into air or plants, and are removed when the trader leaves. The villager trader sells the chess board.

## Taverns
Two rare structures (villager and Wolfwalker) away from villages, with a counter, a hearth or campfire, tables, a free chess board,
a board where the AI plays itself and five residents. They give travelers a place to spend the night and players somewhere to play.

## Also in this release
Wolfwalker children and breeding, one conversation screen for villagers and wolfwalkers, the Wolf Fury effect, a watchtower ladder fix
and village spacing rules (`exclusion_zone`). Full list in `CHANGELOG.md`.

## Where earlier AI work is recorded
These are **not** new in 1.11.0 and stay under their own versions in `CHANGELOG.md`:
- Wolf hunters and their tracking AI, and villager reactions to them: **1.10** (developed on a branch once labelled "1.11.0").
- Wolfwalker door handling and strolling: **1.9.2**.

In 1.11.0 the behaviour changes are the traveler journey AI, wolfwalker breeding and food pickup, and chess seating.

## Not verified
The check sounds and seating code were written without access to Forge: only Java syntax was checked. The changelog also records that
earlier 1.11 work (board block, interface, traders, taverns) was not compiled against Forge. Run `gradle clean build` (or the
"Build mod" GitHub workflow) and `runClient` before publishing.

## In-game checklist
1. Give check as each culture (swap the cultures on the board); one sound per move, none when reopening the board.
2. Challenge a villager, a wolfwalker (day and night), both traders and a tavern resident; check the seat, pose and height.
3. Finish by checkmate, resignation and "End the challenge"; each time the opponent gets up and resumes its routine.
4. During a game: hit the opponent, bring a zombie, break the board, log out, restart the server, walk away for a minute.
5. Two players: a second player sees the opponent seated and cannot challenge it mid-game.
