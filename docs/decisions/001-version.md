# ADR 001: Technický stack a verze prostředí pro Nocturna

- **Datum**: 2026-11-28
- **Stav**: Schváleno / Ověřeno (Verified)
- **Kontext**: Ověření technického základu nového projektu založeného na oficiální NeoForge MDK šabloně.

---

## 1. Ověřené verze v reálném buildu

Všechny uvedené verze byly ověřeny spuštěním `./gradlew --version`, `./gradlew build` a inspekcí konfiguračních souborů:

| Komponenta | Skutečně použitá verze | Zdroj v projektu | Poznámka |
| :--- | :--- | :--- | :--- |
| **Minecraft** | `26.1.2` | `gradle.properties` (`minecraft_version=26.1.2`) | Stabilní verze Minecraftu. |
| **NeoForge** | `26.1.2.130` | `gradle.properties` (`neo_version=26.1.2.130`) | Oficiální NeoForge release pro 26.1.2. |
| **Java** | `25` (`Eclipse Adoptium 25.0.5.1+2-LTS`) | `build.gradle` (`JavaLanguageVersion.of(25)`) | Běhové i kompilované JVM pro projekt. |
| **Gradle** | `9.2.1` | `gradle/wrapper/gradle-wrapper.properties` | Oficiální Gradle wrapper v MDK. |
| **NeoForged ModDev Plugin** | `2.0.148` | `build.gradle` (`id 'net.neoforged.moddev'`) | Gradle plugin pro správu závislostí a deobfuskaci. |

---

## 2. Stav buildu a spuštění klienta
- **Kompilace (`./gradlew build`)**: `BUILD SUCCESSFUL` – proběhla bez chyb.
- **Příprava spuštění klienta (`./gradlew runClient --dry-run`)**: Úlohy `:prepareClientRun` a `:runClient` jsou správně nakonfigurovány a připraveny.
- **Konfigurace běhu**: Běhové úlohy (`runs`) jsou definovány v `build.gradle` pro `client`, `server`, `gameTestServer` a `data` (datagen).
