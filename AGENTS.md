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
- Tests: `./gradlew test` (JUnit 5, `src/test`), plain unit tests with no game running; code that needs the game's
  translations (`Localization`, so `MinecraftClock`) can't be loaded there.

## Expression engine (`lib/expression`)
- Dynamic Surroundings' condition scripts run through `ExpressionCache`. A variant that reads a live value
  (`Dynamic.*`) refreshes in every accessor, `compareTo` included: comparisons read the value directly, and a stale
  one made `dim.id == -1` never match.
- A script that fails to compile or evaluate is cached as an error value (false, 0, its message as text) and listed
  on the naughty list, logged once.
- A unary operator (`!`) may follow `(` or `,`: `(!a || b)`, `MAX(1, !b)`. The shunting yard refused any operator
  there, so Dynamic Surroundings' `!((!a && b) || c)` failed to compile; binary ones still need a left operand.
- Trying a build in Dynamic Surroundings before it is on CurseForge: in that repository,
  `./gradlew runClient -Porelib_jar=C:/repos/OreLib/build/libs/orelib-forge-1.12.2-<version>.jar`
  (`runObfClient` doesn't copy a local jar into its mods folder).
