# JavaFX Anime Tower Defense

![Java 21](https://img.shields.io/badge/Java-21%2B-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![JavaFX 21](https://img.shields.io/badge/JavaFX-21.0.13-007396?style=flat-square)
![Gradle](https://img.shields.io/badge/Gradle-Shadow%20Fat%20JAR-02303A?style=flat-square&logo=gradle&logoColor=white)
![JUnit 5](https://img.shields.io/badge/Tests-280%2B%20JUnit%205-25A162?style=flat-square&logo=junit5&logoColor=white)

A 2D top-down tactical Anime Tower Defense game built with **Java 21** and **JavaFX 21** for the Programming Methodology course. The project is structured around strict **Separation of Concerns** between the JavaFX presentation layer and a 100% pure-Java game engine, featuring 8 campaign stages, an endless Infinite Mode, an interactive gacha system, 16 original heroes, 8 enemy species, and custom-produced art and audio assets.

---

## Report, User Manual, JavaDoc & UML Diagrams

**[Download Full Report & Offline JavaDoc Bundle (ZIP)](docs/Anime-Tower-Defense-Report-and-JavaDoc.zip)**

Extract the archive and open the PDF from the extracted folder (User Manual: pages 5–10, JavaDoc links: page 11). If your PDF reader blocks local links, open `JavaDoc/index.html` directly in your browser.

- [Standalone Project Report (PDF)](docs/Anime-Tower-Defense.pdf) — requires the extracted ZIP folder for offline JavaDoc links
- [UML Class Diagrams & Flowcharts](docs/uml) — all 7 UML diagrams are also included in Appendix pages 27–33

---

## Key Features

### Tactical Gameplay
- **8 Campaign Stages & Infinite Mode**: Multi-path stages with a dedicated Boss wave (Wave 10), plus an endless **Infinite Mode** with dynamic enemy HP and boss wave scaling.
- **Class Placement Zones (`MELEE` / `RANGED`)**: Map tiles are divided into `MELEE` zones (Swordsman, Support), `RANGED` zones (Archer, Mage, Support), and non-buildable scenery.
- **Per-Line Unit Limits**: Enforces deployment caps per unit line (Swordsman: 4, Archer: 4, Mage: 3, Support: 2).
- **5-Star Upgrades & Path Specialization**: Upgrade deployed units from ★1 to ★5, then unlock one free specialization path: **Power** (`1.5x` damage), **Speed** (`0.6x` attack cooldown), or **Range** (`1.3x` attack range).
- **Combat Controls**: Target priority cycling (`FIRST`, `STRONGEST`, `CLOSEST`), `1X / 2X` simulation speed, wave skip, and pause/resume overlay.

### Hero Roster, Enemies & Gacha
- **16 Original Heroes (4 Lines x 4 Rarities)**:
  - **Swordsman**: Swordsman (Common), Knight (Rare), Paladin (Legendary), Sword Saint (Mythic)
  - **Archer**: Archer (Common), Ranger (Rare), Hawkeye (Legendary), Star Archer (Mythic)
  - **Mage**: Mage (Common), Sorcerer (Rare), Archmage (Legendary), Void Sage (Mythic)
  - **Support**: Support (Common), Cleric (Rare), Oracle (Legendary), Goddess (Mythic)
- **8 Enemy Species**: Normal, Fast, Tank, Flying, Shield (absorbs hits before HP drops), Healer (heals nearby allies), Splitter (splits into smaller units on death), and Boss (stuns nearby defenders).
- **Interactive Gacha Ritual**: Draw a magic circle with the mouse to charge energy before summoning, backed by 75% / 20% / 4% / 1% rarity rates, starter free pulls, and automatic +25 Gem refunds on duplicates.

### Visuals, Audio & UI/UX
- **Custom Artwork & Sprite Animations**: 8 illustrated stage maps, dimensional spawn portal and crystal player base props, 16 manga-style hero portraits, and animated SD Chibi sprite sheets (`IDLE`, `ATTACK`, `SKILL`, `WALK`) for all heroes and enemies.
- **Combat VFX & Responsive 16:9 Viewport**: Additive `BlendMode.ADD` slash/beam/arcane effects, particle system, screen shake, diagonal shutter scene transitions, and proportional `1280x720` scaling in resizable windows and `F11` fullscreen.
- **Non-Blocking Audio Engine**: `SoundManager` runs looping BGM (`MENU`, `BATTLE`, `BOSS`) on a dedicated single-threaded daemon `ExecutorService` so audio loading never stalls the JavaFX UI thread, alongside class-specific combat SFX.

---

## System Architecture

The codebase is organized into **6 packages** with a strict architectural boundary: **`animetd.logic`, `animetd.entity`, and `animetd.data` contain zero JavaFX imports**, enforced automatically on every test run by `NoJavaFxInLogicTest`.

```mermaid
flowchart LR
    GUI["animetd.gui<br/>JavaFX Scenes, Canvas, HUD, VFX"]
    SOUND["animetd.sound<br/>Daemon Thread BGM & SFX"]
    UTIL["animetd.util<br/>Constants, ResourceLoader, SpriteAnimation"]
    LOGIC["animetd.logic<br/>GameState, GridMap, Path, WaveManager"]
    ENTITY["animetd.entity<br/>Entity, Unit, Enemy, StatusEffect"]
    DATA["animetd.data<br/>PlayerProfile, SaveManager, GachaPool, JSON"]

    GUI --> LOGIC
    GUI --> DATA
    GUI --> SOUND
    GUI --> UTIL
    LOGIC --> ENTITY
    LOGIC --> DATA
    ENTITY --> DATA
```

| Package | Core Classes | Responsibility |
| --- | --- | --- |
| `animetd` | `Launcher`, `Main` | Application entry point (`Launcher` decouples Fat JAR launch from JavaFX `Application`) |
| `animetd.gui` | `AppContext`, `SceneManager`, `BaseScene`, `GameScene`, `SummonScene`, `TeamScene`, `StageSelectScene`, `MainMenuScene` | JavaFX scenes, 16:9 responsive scaling, `AnimationTimer` game loop, layered Canvas rendering, and overlays (`PausePane`, `SettingsPane`, `ResultPane`) |
| `animetd.sound` | `SoundManager` | Asynchronous daemon-thread BGM playback and combat/UI SFX |
| `animetd.util` | `Constants`, `ResourceLoader`, `SpriteAnimation` | Map/window constants (`1280x720`, `20x9` grid of `64px` tiles), cached resource loading, and `deltaTime`-driven 4x3 sprite sheet animation |
| `animetd.logic` | `GameState`, `GameStateView`, `GridMap`, `Path`, `WaveManager`, `InfiniteWaveGenerator`, `Economy`, `DamageCalculator` | Pure-Java simulation engine with zero JavaFX dependencies |
| `animetd.entity` | `Entity`, `Unit`, `Enemy`, `Projectile`, `UnitType`, `EnemyType`, `UnitPath`, `effect.*` | 4 hero lines, 8 enemy types, projectiles, status effects (`SlowEffect`, `BurnEffect`, `StunEffect`), and enum factories |
| `animetd.data` | `PlayerProfile`, `SaveManager`, `GameSettings`, `GachaPool`, `Team`, `Inventory`, `StageLoader`, `StageData`, `ZoneData` | Atomic JSON persistence (`.tmp` / `.bak`), gacha pool, JSON stage loading, and immutable Java `record` DTOs |

---

## OOP Design Highlights

- **Inheritance**: `BaseScene` (6 concrete scenes), `Entity` -> `Unit` (4 hero lines) / `Enemy` (8 species) / `Projectile`, and `StatusEffect` (`SlowEffect`, `BurnEffect`, `StunEffect`).
- **Interfaces (7)**: `Renderable`, `Damageable`, `Attacker`, `Upgradable`, `SkillUser` (shared across unrelated hierarchies: `Unit`, `HealerEnemy`, and `BossEnemy`), `Saveable` (`PlayerProfile`, `GameSettings`), and `GameStateView` (`GameState`, `FakeGameState`).
- **Polymorphism**:
  - *Runtime (Overriding)*: `SceneManager` lifecycle dispatch via `BaseScene`, Template Method pattern in `Unit.update()`, specialized `Enemy.takeDamage()` / `onDeath()`, and `StatusEffect.onTick()`.
  - *Compile-time (Overloading)*: `SaveManager()` vs `SaveManager(Path)`, `GameState.canPlace(col, row)` vs `canPlace(UnitType, col, row)`, and `Unit` constructors.
- **Encapsulation & Access Modifiers**: `private` fields with validated mutators, `protected` subclass hooks, `protected final` locked core mechanics in `Unit` (`findTarget`, `dealDamage`, `fireProjectile`), and `final` utility classes.

---

## Getting Started

### Prerequisites
- **JDK 21** or newer (Gradle is included via the Gradle Wrapper — no separate installation required).

### Common Gradle Commands

| Windows | macOS / Linux | Description |
| --- | --- | --- |
| `.\gradlew.bat run` | `./gradlew run` | Compile and launch the game from source |
| `.\gradlew.bat test` | `./gradlew test` | Run the full JUnit 5 test suite (280+ headless tests) |
| `.\gradlew.bat build` | `./gradlew build` | Compile (`-Xlint:all`), run all tests, and build `build/libs/AnimeTowerDefense.jar` |
| `.\gradlew.bat javadoc` | `./gradlew javadoc` | Generate HTML Javadoc at `build/docs/javadoc/index.html` |

### Running the Standalone Fat JAR
Copy `build/libs/AnimeTowerDefense.jar` into any folder and double-click it, or run:

```bash
java -jar AnimeTowerDefense.jar
```

All sprites, maps, audio clips, stage JSON files, and CSS stylesheets are bundled inside the JAR.

- **Quick Smoke Test**:
  ```bash
  java -jar AnimeTowerDefense.jar --smoke-test
  ```
  Opens the game window for 3 seconds and prints `SMOKE OK ...` to verify the bundled JavaFX runtime.

- **Cross-Platform Fat JAR** (bundles JavaFX natives for multiple operating systems):
  ```bash
  ./gradlew build -PjavafxPlatforms=win,mac,mac-aarch64,linux
  ```

---

## Controls & Shortcuts

| Input | Action |
| --- | --- |
| `Left Click` | Deploy selected hero on a valid zone tile / inspect deployed hero (Upgrade, Path, Target, Sell) |
| `1` - `4` | Quick-select hero cards in the deployment dock |
| `Space` | Start next wave immediately (skip wave break) |
| `Esc` | Toggle Pause menu or cancel active deployment |
| `F11` | Toggle Fullscreen (`16:9` aspect-ratio auto-scaling) |

---

## Testing (JUnit 5)

The test suite includes **280+ automated tests** organized into 5 categories:
1. **Architecture Guard**: `NoJavaFxInLogicTest` ensures zero JavaFX imports in `logic`, `entity`, `data`, and `gui.fake`.
2. **Stage & Zone Validation**: `StageIdTest`, `StageLoaderTest`, `ZoneDesignTest`, `ZonePlacementTest`, and `FullStageTest` (bot simulation clearing Waves 1–10 across all 8 stages).
3. **Combat & Upgrade Rules**: `UnitTest`, `PlayerActionsTest`, `UnitLimitTest`, `MultiPathTest`, and `InfiniteWaveGeneratorTest`.
4. **Gacha & Persistence**: `GachaPoolTest` (10,000-pull seeded rate verification + deterministic `FixedRandom`), `PlayerProfileTest`, `SaveManagerTest` (corrupted-file `.bak` recovery & backward compatibility), `GameSettingsTest`, and `TeamTest`.
5. **Assets & Animation**: `AssetCompletenessTest`, `ResourceLoaderTest`, `SpriteAnimationTest`, and `ConstantsTest`.

---

## Save Data & Configuration

- **Player Save**: `~/.animetd/save.json` (written atomically via `.tmp`; corrupted files are automatically backed up to `save.json.bak`).
- **Audio & Display Settings**: `~/.animetd/settings.json`.

---

## Assets & Documentation
- All visual and audio assets under `src/main/resources/assets/` are original works created for this project.
- Full API documentation can be generated locally with `.\gradlew.bat javadoc` (`build/docs/javadoc/index.html`), or browsed offline via the [Report & JavaDoc ZIP bundle](docs/Anime-Tower-Defense-Report-and-JavaDoc.zip).
