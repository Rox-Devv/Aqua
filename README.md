# Aqua (v1)

A small Paper plugin: custom fishing loot, a click-timing minigame played out in a
chest GUI, and a persistent per-player fish collection backed by SQLite.

This is deliberately scoped to **only** the three features below. No XP, levels,
rods, bait, shops or quests yet - that's intentional, see the brief this was built from.

1. **Custom fishing** - intercepts vanilla fishing, picks a random fish from a
   central registry, gives the player a custom item instead of vanilla loot.
2. **Fishing minigame** - a chest GUI with a moving indicator and a target zone;
   click when they line up to build progress, miss and you lose progress.
3. **Fish collection** - `/aqua` opens a menu with a collection button; discovered
   fish show rarity + catch count, undiscovered fish show as `???`. Persisted in SQLite.

---

## 1. A correction about the Minecraft version first

The brief asked for "Minecraft 1.26.3". **That version doesn't exist.** Minecraft
dropped the `1.x` version prefix during 2025/2026 - the current numbering is just
`26.1`, `26.2`, `26.3`, etc. (a year-based scheme), and **26.3** is the current
release as of this build. I verified this against Paper's own GitHub repo and
docs site before writing any code. Everywhere this project needs a Minecraft/Paper
API version, I used **`26.3`**, not `1.26.3`:

- `build.gradle.kts`: `compileOnly("io.papermc.paper:paper-api:26.3.build.+")`
- `plugin.yml`: `api-version: '26.3'`

If you're actually targeting an older server (e.g. a 1.21.x Paper server), change
both of those to match - the Java code itself only uses long-stable Bukkit/Paper
APIs (events, inventories, PDC, Adventure text) that have been unchanged for
several major versions, so it should need little to no modification to run on
1.21+ as well. You would, however, need to lower the Java toolchain version (see
section 3) to match what your target Paper version requires.

## 2. IMPORTANT - what was actually tested, and what wasn't

I want to be upfront about this rather than claim something I couldn't verify.

**The sandbox this was built in has no network access to `repo.papermc.io`
(where the real Paper API is published) or to Maven Central (where the SQLite
driver lives), and Gradle itself isn't installed.** I confirmed this by trying
to reach both hosts directly - both failed to resolve. That means I could not
run a real `./gradlew build` against the genuine Paper API here, and **no
server-ready `.jar` was produced by me.**

What I did instead, so the code wasn't just typed and hoped for:

- I installed a plain JDK in the sandbox (`javac`) and **hand-wrote minimal stub
  classes** reproducing the exact signatures of every Bukkit/Paper/Adventure API
  element this project touches (`PlayerFishEvent`, `Inventory`, `ItemMeta`,
  `PersistentDataContainer`, `NamespacedKey`, `Component`, the scheduler, etc.).
- I compiled all 18 real source files against those stubs with `javac`. **This
  compiled cleanly with zero errors**, which confirms every class, method call,
  generic type, switch expression, record and pattern-match in the code is
  internally consistent and syntactically correct Java.
- This is **not** the same as a real build: the stubs only prove "this code is
  self-consistent Java that calls these methods with these signatures" - they
  can't catch a case where I misremembered a real method name, or where a method
  I assumed exists was renamed/removed in 26.3. I cross-checked the handful of
  API elements I was least sure about (see section 4) against Paper's current
  docs/changelog via web search, and they all check out as stable, long-standing
  API, but I can't claim 100% certainty the way a real compile would give you.

**You will need to run the real build yourself** (see section 3) on a machine
with internet access to get an actual deployable jar. I'd rather tell you that
plainly than hand you a jar I can't verify actually loads.

## 3. Building it for real

Requirements:
- JDK 25 (Paper 26.3 is built against and recommends this; see note below if
  your server needs something older).
- Gradle 8.10+ (needed for JDK 25 toolchain support). If you don't have Gradle
  installed, run `gradle wrapper --gradle-version 8.12` once inside this
  project folder using any Gradle you have handy, which will generate
  `gradlew`/`gradlew.bat` for you; after that, `./gradlew build` is enough.

```
cd Aqua
./gradlew build
```

The output jar will be at `build/libs/Aqua-1.0.0.jar` (the shadow/shaded jar,
produced by the `com.gradleup.shadow` plugin so the bundled SQLite driver
travels with it - you do not need to install SQLite separately).

Drop that jar into your Paper server's `plugins/` folder and restart.

**If your server isn't on 26.3:** edit the two version strings described in
section 1, and change `languageVersion.set(JavaLanguageVersion.of(25))` in
`build.gradle.kts` to whatever JDK your target Paper version requires (21 for
the 1.20.5-1.21.x line, for example).

## 4. API elements worth double-checking on your end

I'm confident in the overall design, but since I couldn't do a real compile,
flagging the specific calls that are most likely to bite if `26.3` ends up
differing from what I found in Paper's docs/changelog:

- `PlayerFishEvent.State` enum constants (`BITE`, `CAUGHT_FISH`, etc.) and
  `getHook()`/`getCaught()` - these have been stable Bukkit API for a very long
  time; low risk.
- `ItemMeta#displayName(Component)` / `#lore(List<Component>)` - the
  Adventure-native methods Paper added a while back; still the recommended
  non-deprecated way to set item text as of my research. If your `paper-api`
  version has since removed the older deprecated String-based equivalents,
  this code doesn't use them, so you're fine either way.
- `Bukkit.createInventory(InventoryHolder, int, Component)` - Adventure-aware
  overload; stable but double check it hasn't been superseded by a newer
  inventory-builder API in your exact build.
- Plain `BukkitScheduler` (`runTaskTimer`, etc.) - this plugin uses the
  classic scheduler, not Paper's newer region/Folia-aware schedulers (see
  Folia note below).

## 5. Known limitations / design trade-offs (read this before extending)

- **Vanilla fishing hook timing.** Minecraft's own fishing hook has an internal
  "you must reel in within a second or so of the bite" timer that isn't easily
  decoupled from player input through the public API. Rather than fight that
  timer while a multi-second GUI minigame is open, `FishingListener` removes
  the vanilla hook entity the instant `BITE` fires and the Aqua minigame takes
  over completely from there. This cleanly avoids any race between vanilla's
  timer and the minigame, but it does mean there's no "bobber splash" animation
  during the minigame itself - the GUI opens immediately on bite.
- **No Folia support.** This uses the classic `BukkitScheduler`, which assumes
  a single main thread. Folia's region-based schedulers would need
  `FishingMinigameManager`'s tick task (and any future entity-adjacent code) to
  be rewritten against `io.papermc.paper.threadedregions.scheduler`. Out of
  scope for v1.
- **Single SQLite connection, synchronous JDBC.** `DatabaseManager` opens one
  connection and does plain blocking JDBC calls; `CollectionManager` is the
  only thing allowed to call it, and always does so from an async scheduler
  task. This is simple and fine at small-to-medium player counts, but isn't a
  connection pool - if you expect heavy concurrent load, consider HikariCP.
- **In-memory cache is never evicted.** `CollectionManager` caches every
  player's data for as long as the server runs once loaded; for v1 (5 fish) this
  is a trivial amount of memory. Worth adding eviction on `PlayerQuitEvent` if
  the fish list grows a lot.
- **Minigame difficulty is fixed.** Hit/miss progress amounts, track size, and
  retarget frequency are constants at the top of `FishingMinigameManager`. No
  per-fish difficulty scaling yet (e.g. rarer fish having a smaller/faster
  target zone) - an easy, well-contained addition later.
- **No config file.** Everything (fish stats, minigame tuning, database file
  name) is currently hardcoded. Intentionally out of scope for v1 per the brief.

## 6. Architecture, for another AI (or human) to extend

```
dev.aqua
├── AquaPlugin            - onEnable/onDisable only: constructs every manager,
│                           registers listeners + the /aqua command, nothing else.
├── fish/
│   ├── Fish              - immutable data: id, display name, rarity, weight range.
│   ├── FishRarity         - enum: color + weighted-random selection chance.
│   ├── FishRegistry       - THE place to add new fish. Everything else reads
│   │                        from here; no other class needs to change to add one.
│   └── FishItemFactory    - builds the actual ItemStack given to a player,
│                            including the PDC tags.
├── fishing/
│   ├── FishingListener    - PlayerFishEvent -> on BITE, removes vanilla hook and
│   │                        starts a minigame; on CAUGHT_FISH, strips vanilla loot
│   │                        as a defensive fallback.
│   ├── FishingSession     - all mutable per-player minigame state (progress,
│   │                        indicator position, target zone, the tick task).
│   └── FishingMinigameManager
│                          - owns the Map<UUID, FishingSession>, builds/renders
│                            the minigame inventory, runs the tick loop, and is
│                            the Listener for every minigame-inventory event
│                            (click/drag/close) plus PlayerQuitEvent cleanup.
├── gui/
│   ├── GuiManager         - builds + handles clicks for the /aqua main menu and
│   │                        the collection menu (NOT the minigame - see above).
│   └── holder/            - InventoryHolder marker classes (AquaInventoryHolder
│                            base + MainMenuHolder/CollectionMenuHolder/
│                            MinigameHolder) used to recognise Aqua's own GUIs
│                            reliably instead of matching on inventory titles.
├── collection/
│   ├── CollectionEntry    - record: catches + discovered, for one (player, fish).
│   └── CollectionManager  - in-memory cache in front of DatabaseManager; always
│                            hops to an async thread for DB I/O and back to the
│                            main thread before touching players/inventories.
├── database/
│   └── DatabaseManager    - raw JDBC against SQLite (one `fish_collection` table).
│                            Only CollectionManager should call this directly.
├── command/
│   └── AquaCommand        - /aqua: opens the main menu. That's the whole command.
└── util/
    └── AquaKeys           - every PersistentDataContainer NamespacedKey, in one
                             place (fish_id, fish_weight, gui_action). Nothing in
                             this plugin should ever identify an item by name/lore.
```

To add a 6th fish: add one `register(new Fish(...))` line in `FishRegistry`'s
constructor. Nothing else needs to change - the minigame, the collection GUI,
and the database all read the registry's current list dynamically.

To add a new GUI: create a new class extending `AquaInventoryHolder`, build the
inventory in whichever manager makes sense, and add an `@EventHandler` for
`InventoryClickEvent` that checks `instanceof YourNewHolder` the same way
`GuiManager`/`FishingMinigameManager` do.

## 7. Permissions / commands

- `/aqua` - opens the main menu. No permission node yet (anyone can use it);
  add one in `plugin.yml` under a `permissions:` block if you want to restrict it.
