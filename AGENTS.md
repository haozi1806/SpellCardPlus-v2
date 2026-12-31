# Repository Guidelines

## Project Structure

SpellCardPlus is a NeoForge mod for Minecraft 1.21.1 that displays spells from Iron's Spells 'n Spellbooks as a stack of cards.

Java sources live under `src/main/java/com/vanilla_haozi/spellcardplus/`. Start with `SpellCardPlus.java` for registration. Keep HUD rendering and input in `client/`, animation hooks in `api/`, settings in `config/`, and mixins in `mixin/`. Register client mixins in the `client` array of `src/main/resources/spellcardplus.mixins.json`.

Keep translation keys and format placeholders aligned across `en_us.json` and `zh_cn.json` in `src/main/resources/assets/spellcardplus/lang/`. Edit mod metadata in `src/main/templates/META-INF/neoforge.mods.toml` and version properties in `gradle.properties`.

## Build and Development

Use JDK 21 and the Gradle wrapper from the repository root. On Windows, replace `sh gradlew` with `gradlew.bat`.

- `sh gradlew build` runs the same build as GitHub Actions and writes the mod JAR to `build/libs/`.
- `sh gradlew runClient` launches the development client for HUD and input checks.
- `sh gradlew runData` generates resources in `src/generated/resources/`.

## Coding Style and Naming

Use UTF-8, four spaces per Java indentation level, and opening braces on the same line. Use `PascalCase` for classes, `camelCase` for methods and fields, and `UPPER_SNAKE_CASE` for constants. Follow existing names such as `SpellCardKeyHandler` and `SpellBarOverlayMixin`. Guard client-only event registration with `Dist.CLIENT`. No formatter or linter is configured.

## Testing

There is no `src/test/` suite or coverage threshold. NeoForge GameTests use the `spellcardplus` namespace. Give new tests descriptive names such as `selectionWrapsAtLastSpell` and run them with `sh gradlew runGameTestServer`.

For HUD changes, equip multiple spells, toggle the overlay, and cycle past both ends of the stack. Verify that the highlighted card matches the selected spell and that scaling preserves text readability.

## Commits and Pull Requests

This checkout lacks Git history. Use short, imperative commit subjects such as `Fix spell selection wraparound`. In pull requests, describe the behavior change, link relevant issues, and list build and manual checks. Include before-and-after screenshots for visible HUD changes.


