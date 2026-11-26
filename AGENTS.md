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
- Trying a build in Dynamic Surroundings before it is on CurseForge: in that repository,
  `./gradlew runClient -Porelib_jar=C:/repos/OreLib/build/libs/orelib-forge-1.12.2-<version>.jar`
  (`runObfClient` doesn't copy a local jar into its mods folder).
