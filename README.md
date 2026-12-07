# Ability Discs (Fabric, Minecraft 1.21.11)

Five server-authoritative ability items: **Thunder, Effect, Cage, Healing, Wind**.
Right-click to use. Only the mod is needed on the server (no plugins); clients need it too (custom items/textures).

## STATUS - READ THIS FIRST
This is **complete source, NOT a built or tested mod.**
The authoring environment had no network access (no Gradle, Minecraft jars, Yarn mappings or Fabric API),
so **no JAR was compiled and nothing was run**: none of the section-9 tests (single-player, dedicated server,
disconnects, restart-with-cage, spam) have been performed. Only a Java *syntax* parse was done.

Expect a few compile errors to fix on first build. The likeliest spots (1.21.9-1.21.11 renamed several APIs):
- `DiscCommands`: `CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK)` (new permission system)
- `AbilityDiscsClient`: `KeyBinding.Category.create(...)` and the 4-arg `KeyBinding` constructor
- `Entity#getEntityWorld()` (was `getWorld()`), `PlayerEntity#canModifyAt(ServerWorld, BlockPos)`
- `ItemCooldownManager#set(ItemStack, int)`, `Screen#render` background handling, `DrawContext` text/item calls
- Fabric Loom/Gradle pairing (see below)

## Build
Requires **JDK 21**. Versions in `gradle.properties` (MC 1.21.11, Yarn 1.21.11+build.4, Loader 0.18.4,
Loom 1.14-SNAPSHOT, Fabric API 0.141.1+1.21.11) come from public references and were not verified offline;
check https://fabricmc.net/develop/ and adjust if Gradle complains. The Gradle wrapper jar could not be
generated offline, so run once with a locally installed Gradle (9.x for recent Loom):

    gradle wrapper --gradle-version 9.2.0
    ./gradlew build           # jar: build/libs/ability-discs-1.0.0.jar

Optionally regenerate textures: `python3 tools/make_textures.py` (Pillow).

## Install
Put the jar and Fabric API in `mods/` on the server **and** on every client (Fabric Loader 0.18.4+, Java 21).

## Use
- Right-click a disc. Thunder/Cage target whatever you look at (player or block for Thunder; player for Cage).
- Keybind **J** (rebindable in Controls) opens the info menu; it shows the server's configured cooldowns.
- Commands (permission level 2 / console): `/discs give <player> <disc> [amount]`, `/discs giveall <player>`,
  `/discs cooldown <player> <disc|all> reset`, `/discs reload`.
- Config: `config/abilitydiscs.json` (cooldowns, durations, cage size, wind range/strength, affectOtherPlayers,
  respectProtectedRegions). `/discs reload` applies changes and re-syncs clients.

## Implemented in code (untested)
- 5 registered items with own model JSON, 16x16 texture, name, lore, glint; vanilla sounds + particles per ability.
- Server-side cooldown check-and-set in one call (spam-safe), plus vanilla cooldown overlay and action-bar feedback.
- Thunder: 4 s (configurable), strike cap, never within 5 blocks of the user, follows a targeted player.
- Cage: stores original blocks, shared ownership for overlapping cages, persisted to `<world>/abilitydiscs_cages.json`,
  restored on expiry, on server stop, and on next start after a crash. Refuses if it would enclose the user.
- Wind: radial launch (user excluded), animated particle shockwave. Effect/Healing as specified.
- Disconnect handling: thunder cancelled; cages still expire on their timer.

## Known limitations / not done
- "Protected regions" only means vanilla `canModifyAt` (spawn protection); WorldGuard-style mods are not queried.
- Sounds are vanilla ones; no custom sound assets were registered.
- Effect duration uses vanilla's effect HUD; no custom HUD overlay.
- Cooldowns are in memory: they reset on server restart.
- Cage skips block entities (chests etc.) and unbreakable blocks, so a cage touching those has gaps there.
- GUI is an information screen (disc list + cooldowns); it has no give/activate buttons.
- English only.
