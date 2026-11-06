# 26.4 Snapshot 7

This checkout targets Minecraft `26.4-snapshot-7` on Fabric, using Loom
`1.19-SNAPSHOT` (validated with 1.19.3), Gradle 9.8.0, Java 25, Fabric Loader
0.20.1, and Fabric API 0.165.4+26.4. Gradle's daemon JVM criteria select Java 25.
Fabric Loader normalizes the Minecraft version to `26.4-alpha.7`; the mod's
dependency metadata deliberately uses that normalized version.

NeoForge is excluded from this snapshot build because no matching 26.4 loader
is available. Its sources and configuration remain for a future port; use the
26.3 branch for the existing NeoForge target. JEI integration still compiles
against its 26.2 API and has not been tested with JEI installed on this snapshot.

## Build and launch

```powershell
.\gradlew.bat clean build
.\gradlew.bat :fabric:runClient
```

The distributable is `fabric/build/libs/MtgCard-fabric-1.7.2-26.4-snapshot-7.jar`.

## Validation performed

- Client initialization and a separate creative test world loaded on OpenGL
  and Vulkan.
- Custom import opened through `/mtg custom import` and rendered its controls.
- Deckbox inventory opened; a stack of cards moved from the hotbar into storage.
- Card database opened and rendered its inventory and controls.
- Card store searched for Black Lotus and displayed 21 results with downloaded
  artwork, a large preview, and prices.
- After a restart, card store inventory widgets appeared in their intended
  position, including after resizing the window.
- Loaded artwork survives the native-image upload cleanup; disconnect and client
  shutdown release GPU textures on the client thread.
- Existing display geometry regression checks passed for complete quads,
  winding, bounds, and separated depth layers.

These are smoke checks, not an exhaustive multiplayer or optional-mod test.
