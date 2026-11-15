# Deck-box movement regression checks (Minecraft 26.3 / Fabric)

From the repository root:

```powershell
python tests/deckbox/prepare_deck.py "L:/1- Game Recordings/minecraft/Jaz SMP/toph_landfall.txt"
./gradlew.bat -I tests/deckbox/checks.init.gradle :fabric:runServer --console=plain
```

The fixture uses all 105 printings / 111 cards in the supplied Toph export, including tokens. It is fetched from Scryfall once and cached under ignored `run/`; it is split into batches of 102 and 3 stacks to fit the box. The checks use the production card parser and stack builder, actual ServerPlayerGameMode mining, loaded loot tables, dropped item entities, compressed item NBT on disk, and BlockItem placement. Every registered base deck-box variant is moved twice in Survival and Creative. All 102 slots (including side slots), quantities, card components, UUID, dye color and external storage records are compared. Boxes initially have no storage ID to cover migration when first broken.

The server uses a disposable world under `tests/deckbox/run/` and stops when finished. Results are written to `run/result.txt`. The init script adds a test-only entrypoint to build output; do not distribute an artifact built with it. Run a normal clean build afterward to remove the injected entrypoint and test class.

Before the fix, Survival drops had no custom data because 26.3 ignored the old `functions` / `function` loot fields. Creative preserved cards but lost dye color during placement. The relevant storage / loot code is unchanged between the 1.7.0 release and this checkout before the fix.

## Empty-box drop coverage

The harness also checks empty boxes in Survival and Creative, with bare hands for small/empty batches. `-PdeckboxQuickChecks` limits movement checks to the base variant while retaining the 1.21.1 legacy migration cases. The full 26.3 run covers all 13 built-in variants. Deck-box dyeing is intentionally unsupported; obsolete guidebook dye instructions have been removed.
