### OreLib-1.12.2-3.6.0.2
**Requirements**
* Forge 2779+

**Fixes**
* "Unable to parse configuration" errors on first launch: text and list options were left without their language key,
  restart flags and hidden setting until the next launch
* Script conditions comparing a game variable on the left (`dim.id == -1`, `dim.name == '...'`, `player.Y < 33`) used
  a stale value, so they matched wrongly or never (Dynamic Surroundings' Nether sounds never played)
* A script that compiles but fails when evaluated (comparing a number with text) is logged once and treated as false,
  instead of throwing every time it is checked; scripts starting with `)` or `,` give an error message, not a crash
* The daily seed (auroras, weather) changed every 24 minutes instead of once a day
* Log messages containing `%` with nothing to fill in threw instead of logging
* The debug logging option now applies at startup, not only after changing it in the config screen
* Blending is restored in full after drawing (the alpha factors were left out of step with Minecraft's cache)
* Shader programs no longer report an error when the driver writes a success message to the program log
* The clock shows midnight as 12 AM (was 0)
* Float options without a minimum can hold 0 and negative values
* Loading named languages loaded nothing
* XorShiftRandom.nextBytes left half of each 8 bytes unfilled
* EmptyList and EmptySet follow the java.util List and Set contracts (equals, hashCode, toArray, iterators)
* Item names and Translations.load no longer need client-only classes on a dedicated server; RayTrace is marked client
  only
* WeightTable keeps its total right after removals, and each thread draws with its own random generator

**Changes**
* Built with RetroFuturaGradle (was ForgeGradle 2.3)
* Jars are no longer signed, and the "Invalid fingerprint detected!" check is gone

### OreLib-1.12.2-3.6.0.1
**Requirements**
* Forge 2779+

**What's New**
* Config options to control debug tracing and version update notification in chat during log in.

**Fixes**
* Not able to find version check method on dedicated server

**Changes**
* Removed dead code and brought inline with Dynamic Surroundings/Huds.

### OreLib-1.12.2-3.6.0.0
**Requirements**
* Forge 2779+

**What's New**
* Config options to control debug tracing and version update notification in chat during log in.

**Changes**
* Removed dead code and brought inline with Dynamic Surroundings/Huds.

### OreLib-1.12.2-3.5.2.3
**Requirements**
* Forge 2768+

**Fixes**
* Client compatibility with Advanced Rocketry.  Addresses crash with Dynamic Surroundings.

### OreLib-1.12.2-3.5.2.2
**Requirements**
* Forge 2768+

Release!

### OreLib-1.12.2-3.5.2.1
**Requirements**
* Made changes to make it compatible with older versions of Forge.  2768+ Required.

### OreLib-1.12.2-3.5.2.0
**Requirements**
* Forge 2779+

### OreLib-1.12.2-3.5.1.3
**Fixes**
* Some translation keys were incorrect

### OreLib-1.12.2-3.5.1.2
**Fixes**
* Allow client to connect with a different version of OreLib

### OreLib-1.12.2-3.5.1.1
**Fixes**
* Defensive code for unregistered blocks when looking in registries

### OreLib-1.12.2-3.5.1.0
**Changes**
* Handle type conversion of configuration property values (example: changing an integer parameter to a double)
* Clamp numeric properties to the appropriate range before saving the configuration.

### OreLib-1.12.2-3.5.0.0
Initial release.