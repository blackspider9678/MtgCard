Run the counter color persistence and pixel recoloring checks with:

```powershell
.\gradlew.bat counterColorChecks -I tests/counters/checks.init.gradle
```

These checks use Minecraft NBT classes without launching the game.

Check the color popup render path (including duplicate-blur protection) without launching the game:

```powershell
python tests/counters/popup_render_check.py
```

Check shared color spectrum rendering and color selection:

```powershell
python tests/counters/spectrum_check.py
```

Check the hollow item-slot outline and render an enlarged preview:

```powershell
python tests/counters/outline_check.py
```

Stress the icon texture owner across queued frames, GPU fences, eviction and reconnects:

```powershell
python tests/counters/texture_lifetime_check.py
```
