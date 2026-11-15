# Deck-box storage regression checks

These checks use the supplied Toph deck export: 105 printings / 111 cards including tokens, split into batches of 102 and 3 stacks. They exercise actual server mining, loot tables, dropped entities, item NBT written to disk, placement, all 102 inventory slots, complete card components and quantities, storage UUIDs, external record files and dye colors. Each box is moved twice in Survival and Creative. A disposable world is used under ignored `run/`.

Prepare the cached fixture once:

```powershell
python tests/deckbox/prepare_deck.py "L:/1- Game Recordings/minecraft/Jaz SMP/toph_landfall.txt"
```

Fabric:

```powershell
./gradlew.bat -I tests/deckbox/checks.init.gradle :fabric:runServer --console=plain
```

NeoForge:

```powershell
./gradlew.bat -I tests/deckbox/neoforge.init.gradle :neoforge:runServer --console=plain
```

Do not run both loaders against the same disposable world simultaneously. The result is in `tests/deckbox/run/result.txt`; a failure also fails the Gradle task. NeoForge checks live in a named package so FML discovers their event subscriber. The harness waits for chunk/entity loading before querying drops.

The init scripts inject test code into build output. After checking, use a normal clean build to remove the test entrypoint/classes from release artifacts. Existing unrelated workspace changes are included in any normal build.

Minecraft 26.2 still requires `functions` / `function`; these fields must not be changed to the 26.3+ schema. The fixes restore UUID-backed item tint and make the optional wood loot tables carry the external storage ID too.

## Empty-box drop coverage

The harness also checks empty boxes in Survival and Creative, with bare hands for small/empty batches. `-PdeckboxQuickChecks` limits movement checks to the base variant while retaining the 1.21.1 legacy migration cases. The full 26.3 run covers all 13 built-in variants. Deck-box dyeing is intentionally unsupported; obsolete guidebook dye instructions have been removed.
