# OreLib — working notes

OreCruncher's support library for his 1.12.2 Forge mods (Dynamic Surroundings requires it). MIT (`LICENSE.md`).
Branch `OreCruncher/1.12.2-3.6.0.2`: the build moved from ForgeGradle 2.3 to RetroFuturaGradle, and the first-launch
config fix.

## Build
- RetroFuturaGradle 2.0.3 on Gradle 9.7 (from CleanroomMC's TemplateDevEnv, MIT; its notice is at the top of
  `build.gradle` and `settings.gradle`). RFG is compiled for Java 25, so **Gradle runs on JDK 25**; the mod compiles
  and runs on a Java 8 toolchain, which Gradle finds or downloads (foojay).
  Git Bash: `JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.4.101-hotspot" ./gradlew build`
- Jar: `build/libs/orelib-forge-1.12.2-<version>.jar`. MCP mappings `stable` `39`.
- `LibInfo.VERSION` and `UPDATE_URL` come from the generated `org.orecruncher.Tags` (`injectTags`, from
  `gradle.properties`), which replaced FG2's `@VERSION@`/`@UPDATEURL@` tokens.
- Jars aren't signed: the certificate fingerprint check was dropped in 3.6.0.2.
- `version.json` is Forge's update file (`update_url`, and written out in `mcmod.info`: `master`'s copy, raw from
  GitHub). A release adds its version under `1.12.2` and moves the promos; `VersionJsonTests` fails a build whose
  version isn't listed, or that Forge's Gson can't read. 3.6.0.1 was released from the `1.12.2` branch, with only
  this file's update on `master`, so a branch from `1.12.2` carries those two commits into its pull request.
- `VersionChecker.doCheck` (OreLib's own update line, and Dynamic Surroundings' and its HUDs') tells only the player who
  runs the server (`runsTheServer`: the host in single player or LAN, an operator on a dedicated server); Forge checks
  for updates on a dedicated server too, and every player joining was told.
- Tests: `./gradlew test` (JUnit 5, `src/test`), plain unit tests with no game running; code that needs the game's
  translations (`Localization`, so `MinecraftClock`) can't be loaded there.

## Config processor (`lib/ConfigProcessor`)
- Builds a Forge `Configuration` from a class of annotated static fields (`@Category` classes nested for categories
  and subcategories, `@Option` fields). Types: boolean, int, float, String, String[], and enums (3.7.0).
- A float is saved as a float's text (`0.3`): Forge's `Property` has no float `setValue`, and through the double one
  0.3F was written `0.30000001192092896` (since 2018), which the slider rows took for a change. A file written so
  reads back the same and is saved short.
- An enum is saved as text: the constant's name in lower case, read ignoring case, with the names as the property's
  valid values (Forge's config screen cycles through them). `@DefaultValue` names the default (or gives its ordinal),
  else the field's value as first processed (`ENUM_DEFAULTS`: read again on a reload, the field held the player's
  choice, which became the default). A number saved by an int option of ordinals is read as the ordinal and rewritten as the
  name, so an option can go from int to enum without losing players' choices; a value naming no constant gives the
  default.
- `@MovedFrom` (3.7.0): on an option, its old name (`value`) and category path (`category`), either left out where
  unchanged; on a category class, the category's old path, for its options under the same names (an option's own
  is looked at first). The old value is taken where the new place has none, then the old option is removed, and
  its category once empty (unless it is still a processed category). Several options can move from one old option
  (Dynamic Surroundings' Special Effect Range became two), and an option can name several old places (repeated,
  tried in order: one moved twice). Removals wait until every option is processed.
- An option whose type changed (in place, or moved with `@MovedFrom`: int to float, 0/1 to boolean) keeps its value,
  converted (`retyped`: a float rounds to an int, a number to a boolean by being nonzero); one that isn't a number
  gets the default. A type change replaced the value with the default.
- Each category keeps its options in the order the class declares them (3.7.0, `setPropertyOrder`): Forge's config
  screen and the file follow it, where Forge sorted them by name. It relies on the JVM giving fields in declaration
  order (HotSpot does; the language doesn't promise it). A property only the file has comes after them, kept in the file but off the config screen (`showInGui` false), as is every property of a subcategory only the file has (`hideUndeclared`): a version since dropped them, and they showed as rows of their own. Subcategories too: javac writes nested classes
  last declared first, as the JVM hands them back, so they are taken in reverse (tested, should a compiler differ).
- `ConfigProcessorTests` covers these, on a `Configuration` made without a file.
- `@Slider` (3.7.0, `decimals` for a fraction): `process` notes each such option's language key (`sliderOf`), so
  the config screen shows it as a slider row. Needs a `LangKey` and both ends of a range.

## Config screen (`lib/gui/config`, 3.7.0)
- Dynamic Surroundings 1.12.2's fold-out config screen, moved here 2026-12-14 so Dynamic Surroundings: HUDs has the
  same one; screen changes are made here. A mod's screen extends `GuiTreeConfig`, adds its categories with
  `addCategory` in the order to list them (rows of its own may go between), and returns a `ConfigTooltip.Decorator`
  for anything of its own on the labels and tooltips (Dynamic Surroundings' conflict marker and lines).
- `TreeConfigEntries`: the categories as sections that fold open in place (open sections remembered for the game's
  run, by the screen's mod and config and the section's path: by path alone, Dynamic Surroundings' and HUDs' sections
  with the same path opened and closed together), laid out flat so Forge makes every option's row; saving, undo and defaults go through every row, folded or
  not. Forge's label and tooltip are turned off on each row by reflection (`ListEntryBase`'s `drawLabel`,
  `isValidValue`, `toolTip`) and drawn by the list in the 26.x line's colors; if Forge's fields can't be reached,
  its own stay (logged once).
- `ConfigTooltip`: an option's description, default, range and restart, each in its color (`orelib.cfg.tooltip.*`,
  `en_us` only); `draw` serves a mod's other screens. `NoDefault` marks a toggle with no default to show. The range
  line (`range`, `ConfigTooltipRangeTests`) leaves out an end that isn't set: "Range", "Minimum", "Maximum" or none,
  as 26.x's; a float option's unset end is a float's limit, not Double's (it showed as +-3.4028234663852886E38).
- `ConfigSliderEntry`: Forge's slider row, showing and saving a fraction to `decimals` (Forge's shows one and saves
  the unrounded value). Its text is the value it saves, rounded (`SliderValues`; Forge's cut the digits off, so half
  the positions saved a step above what showed), and changed and default compare rounded values: a value with more
  places than it shows (0.333 by hand) isn't a change until the slider moves, and a drag onto the default is it. `TooltipDelay` holds a tooltip until the mouse rests (Dynamic Surroundings' copy follows its
  26.x line's; this one is copied from it).

## Script engine (`lib/scripting`)
- Dynamic Surroundings' 26.x line's engine (lexer, reverse Polish, a tree folding constants, typed functions, `def.`
  definitions swapped in whole), ported with its tests (`lib/scripting/**`). Built with Jabel (as Dynamic
  Surroundings is): newer syntax at `--release 8`, but records, record patterns and `.formatted` were rewritten.
  `lib/expression` stays as it was, for older Dynamic Surroundings versions on a newer OreLib; drop it once no
  released one uses it.
- Two dialects (`engine/ScriptDialect`): `MODERN`, the 26.x line's as it is (its tests), and `CLASSIC`, OreLib's
  older language with the 26.x line's additions no older script could have used (`?:`, a minus before a name, double
  quotes, `def.`). `CLASSIC` is held to `compatibility.cases` by `ScriptCompatibilityTests`, as the older engine is
  by `ExpressionCompatibilityTests` (an `error` case may compile; an `evalerror` one may fail compiling instead:
  either reads false and 0). What it changes: the lexer (`=`, `<>`, `%`, exponents), `!` as strong as `+`
  (`RpnConverter.precedence`; a prefix `!` or minus closes no operator before it, so `2 * !b` is `2 * (!b)`: the
  older engine closed the `*` first, refusing `2 * !b` and reading `c == a * !b` as `(c * a) == !b`, the one place
  the two engines give a compiling script different answers), values combined by the left side's kind at a float's precision (`ClassicValues`,
  `Binary.from(..., dialect)`; a prefix minus or `!` too, `Unary.from(..., dialect)`: a boolean negates as 1 or 0,
  `-!FALSE` is -1, where 26.x's conversions refused it, and a minus is `0 - x`, never -0, which a float's compare put
  below 0), names read with or without empty parentheses (`Compiler.classicNames`: 26.x's
  names are functions with no arguments, the older ones variables), and the older functions beside 26.x's
  (`ClassicFunctions`; `SIN` in degrees from OreLib's table, `math.sin` in radians). Game values reach scripts as
  floats: compared at a double's precision, 0.6 from the game wasn't 0.6 in a script.
- An unknown name's error suggests the nearest known one, both dialects (`engine/NameSuggestions`, from the older
  engine's `Compiler.suggestion`: within a quarter of the name's length in edits, ignoring case, of every name in
  code and the config files' `def.` names): "Unable to locate variable 'diurnal.isDayy' (did you mean
  'diurnal.isDay'?)", and for a call `RpnConverter` names the function ("Unexpected '(': Unable to locate function
  'math.sqr' (did you mean 'math.sqrt'?)"). The 26.x line took it too (its 2af11906, 5.4.0).
- `ExecutionContext(name, log, ScriptDialect.CLASSIC)` is what Dynamic Surroundings uses: a blank script is true,
  any result reads as a condition (`ClassicValues.asBoolean`), `compileProblem(script)` compiles one as a config loads
  (reported there, naming where), `failingScripts()` lists those that failed compiling or evaluating (the diagnostics'
  "BAD SCRIPT" lines), `evalAsString` gives a diagnostics line, `names()` every name defined in code. A failed
  evaluation is tried again the next time, and logged once until the definitions change (`ClassicContextTests`).
- `ExecutionContext`'s caches of compiled scripts (and their problems, the failing list) are one object a change of
  definitions replaces whole, once the engine has them (`Compiled`); a compile keeps its result in the caches it took
  as it began. Clearing shared maps instead, a compile on another thread across a reload left its old result or
  problem in them until the next one (`ExecutionContextReloadTests`; 26.x had the same).
- A `def.` function is read in its engine's dialect for the names it uses (`ScriptEngine.definitionsUsed(script,
  dialect)`): read as the modern one, a classic function with `=` or `%` was an error and left out. A classic function
  given text that isn't a number (`ABS('q')`) fails naming itself and the argument, at the call.

## Expression engine (`lib/expression`)
- Dynamic Surroundings' condition scripts run through `ExpressionCache`. A variant that reads a live value
  (`Dynamic.*`) refreshes in every accessor, `compareTo` included: comparisons read the value directly, and a stale
  one made `dim.id == -1` never match.
- `ExpressionCache.compile(text)` gives a `Script` to keep and evaluate (`check()`, `eval()`), skipping the lookup:
  about 15 ns for a typical condition, against 25 ns for `check(text)` (by the text in a hash map; interning every
  script to look it up by identity was 220 ns). `check`/`eval` by text stay, so an older Dynamic Surroundings runs.
- A script that fails to compile is an error value for good (false, 0, its message as text); one that throws while
  evaluating gives the error value for that evaluation only and is tried again next time (a variable may throw while
  the world loads). Either is listed on the naughty list and logged once.
- A number compared with text that isn't a number is compared as text (`dim.id == 'nether'` is false), rather than
  throwing.
- An unknown name is reported as an unknown variable or function, with the nearest known name if one is close
  (`Unknown variable 'diurnal.isDayy' ... (did you mean 'diurnal.isDay'?)`); it was "unknown operator", a number
  format error inside a function's arguments, or (starting with `_`) dropped without a word.
- `LazyFunction.validate(params)` checks a call as the script compiles (no-op by default); `MATCH` uses it to compile
  a literal regular expression then, so a bad one fails the script at once. `MATCH`'s patterns are compiled once
  (`Patterns`, bounded at 256), not on every evaluation.
- `ExpressionCache.add` warns of a variable defined twice (names are matched ignoring case).
- The language as packs use it is held by `ExpressionCompatibilityTests`, every case in
  `src/test/resources/org/orecruncher/lib/expression/compatibility.cases` (answer, then script; quirks marked): an
  engine that replaces this one must give the same answers (an `error` case only says today's engine refuses it).
  Empty parentheses after a name are passed over (`weather.isRaining()` reads), `!` is as strong as `+` and weaker
  than `*`, text on the left of a comparison compares as text (`'5.0' == 5` is false, `5 == '5.0'` true).
- A script that is only a live variable gave the variable itself, read by the caller after `Script.eval` returned:
  one that threw (while the world loads) threw at the caller. `Script.eval` reads it inside its catch (`settled`).
- A unary operator (`!`) may follow `(` or `,`: `(!a || b)`, `MAX(1, !b)`. The shunting yard refused any operator
  there, so Dynamic Surroundings' `!((!a && b) || c)` failed to compile; binary ones still need a left operand.
- Trying a build in Dynamic Surroundings before it is on CurseForge: in that repository,
  `./gradlew runClient -Porelib_jar=C:/repos/OreLib/build/libs/orelib-forge-1.12.2-<version>.jar`
  (`runObfClient` doesn't copy a local jar into its mods folder).

## Reflection (`ReflectedField`, `ReflectedMethod`)
- `ReflectedMethod.invokeOr(fallback, ...)` gives the fallback where the method isn't there, throws or returns
  `null`, logging the first failure only (Dynamic Surroundings' Random Things rain shield, called for each column
  each frame, unboxed the `null` a throw gave). `invoke` is `invokeOr(null, ...)`.
- `MinecraftClock` looks its words up as it shows them: read once as the class loaded, a language chosen in game
  wasn't used. `JsonUtils.load` reads UTF-8 (it took the platform's charset, Cp1252 on Windows).

## Generated textures (`lib/gfx/GeneratedTexture`)
- `tryUpdateTexture()` draws the texture and says whether it was drawn: a throw from `render()`, the framebuffer or
  the read back is logged and returns false, the texture left as it was (it was printed and the texture taken as
  drawn, blank: Dynamic Surroundings: HUDs' light labels were invisible, never falling back to the font).
  `updateTexture()` stays, for callers of before, calling it. The framebuffer is bound with its viewport (it was
  passed `useDepth()` for that flag), and only the viewport and matrix mode are pushed (`GL_MATRIX_MODE`, an enum,
  was in the mask and pushed fog and depth too, restored past `GlStateManager`'s cache).

## Shaders (`lib/gfx/shaders`)
- `ShaderProgram` looks each uniform's location up once and keeps it (it asked the driver at every set, every frame),
  and sets vectors from their values (a direct buffer was made for each). A uniform the shaders declare but the driver
  left out (unused: drivers decide differently) is -1 and its sets do nothing, as GL does; a name the source doesn't
  declare (`ShaderSources.declaresUniform`, comments ignored) is still "Unknown uniform", so a typo shows. Checked
  2026-12-20 with Dynamic Surroundings' shader benches: no errors, every effect drawn.
- Initialize deletes what it made when compiling or linking fails, and the shader objects once linked; `isValid()` is
  false until it succeeds. `set(name, ResourceLocation)` points the sampler named at its unit (it never did), leaving
  the unit active as before.
- `FrameBufferShader.render` pops what it pushed and binds the game's framebuffer and program again in a `finally`
  (a shader that threw left them), and pushes only the viewport and matrix mode, as `GeneratedTexture` does.

## Small fixes (3.7.0)
- `Color.ImmutableColor` refuses every method that changes it (`add`, `blend`, the three-factor `scale` and `mix`
  changed the shared constants, `Color.RED`, for every caller after); work on a copy, `new Color(Color.RED)`.
- `Translations.format` answers "Format error: <text>" for a translation `String.format` can't take (a stray `%`),
  as vanilla's `I18n` does, instead of throwing (on a server, where it is the lookup).
- `Translations.lookup` is shadowed and assigned by RLCraft's RLMixins (its required "Chat Bubble Config
  (DSurroundings)" mixin, `@Shadow private Map<String, String> lookup`): keep its name and type, an instance field,
  not final, or RLCraft crashes at load (`TranslationsContractTests`).
- `Scheduler.schedule(Side.CLIENT, ...)` on a dedicated server returns `null`, as its javadoc says, instead of
  throwing for the missing `Minecraft` class (named in a nested class, loaded on the client only).
- `EventMonitor` (nothing of ours uses it) works: its listener was protected, which Forge's bus doesn't look at.
  Public, it hears every event (its `T` erases to `Event`) and hands on only its type's, from the subclass's
  `EventMonitor<RenderTickEvent>` or the `Class` constructor; one naming neither is refused (`EventMonitorTests`).
- `XpUtil` (EnderIO's; nothing of ours uses it): a total past its table is the table's last level, 21863, the
  highest whose total an int holds (it answered one past, and a bar went negative), found by binary search; a
  player's total and an addition are worked out in long, so they no longer wrap negative (an addition near the top
  was clamped to 0, taking it all away), with the bar's points rounded (`XpUtilTests`).
- The older engine's `Tokenizer` strips whitespace as `Character.isWhitespace` has it: `String.trim` left an em
  space (U+2003) at the end of a script, and it read past the end (`TokenizerTests`).
- `XorShiftRandom` takes `nextInt`, `nextFloat` and `next(bits)` (so `nextInt(n)`, `nextBoolean`) from the
  generator's high bits, as `nextDouble` does: xoroshiro128+'s low bits are its weakest, and they took the low 32.
  Its Gaussians use `Math.log`; `MathStuff.log`, an approximation off by a few percent, skewed their tails. A seeded
  generator gives other numbers than before 3.7.0 (Dynamic Surroundings' noise textures: the same noise, not the
  same pattern).

## Client chunk cache (`lib/chunk`)
- `ClientChunkCache` keeps a vanilla `ChunkCache` around the player (`PassThroughChunkCache`), built again when the
  player leaves its area, the world changes, or a chunk inside it loads or unloads (`ChunkEvent`): respawning nearby
  reloads the chunks around the player as new ones, and the old ones kept DS's footsteps on blocks long gone
  (DynamicSurroundings #780). A position that is not a number or past 1e9 is skipped: its area overflowed (#614).
