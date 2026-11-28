# ADR 002: Architektura per-player dat a model schopností (NeoForge 26.1.2)

- **Datum**: 2026-11-28
- **Stav**: Schváleno (Approved)
- **Kořenový balíček**: `cz.wolfyr.nocturna` (mod_id: `nocturna`)
- **Kontext**: Nahrazení chybného statického ukládání stavu hráče z legacy verze (Forge 1.15.2) moderním, serverem autoritativním a robustním per-player mechanismem na NeoForge 26.1.2 (Java 25).

---

## 1. Technický mechanismus NeoForge 26.1.2 (Doložená fakta z API)

Ve verzi NeoForge 26.1.2 (artifact `net.neoforged:neoforge:26.1.2.130`) je jediným oficiálním a doporučeným mechanismem pro data entit **Data Attachments** (`net.neoforged.neoforge.attachment.*`). Staré Forge Capabilities pro entity a static pole jsou striktně zakázány.

### Klíčové třídy a metody v NeoForge 26.1.2:
1. **Registrace typu attachmentu**:
   - Třída: `net.neoforged.neoforge.attachment.AttachmentType<T>`
   - Registr: `net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.ATTACHMENT_TYPES`
   - Zápis přes `DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Nocturna.MOD_ID)`
2. **Serializace a persistence (Disk)**:
   - Metoda builderu: `AttachmentType.builder(...).serialize(Codec<T> codec)`
   - Využívá Mojang `Codec` (`com.mojang.serialization.Codec`).
   - NeoForge automaticky serializuje attachment do NBT/TagValue dat při ukládání hráče.
3. **Přežití smrti a respawn (Copy on Death)**:
   - Metoda builderu: `AttachmentType.builder(...).copyOnDeath()` a `copyHandler(...)`
   - Zdroj v kódu: `net.neoforged.neoforge.common.extensions.IEntityExtension#copyAttachmentsFrom(Entity other, boolean isDeath)`.
   - NeoForge při klonování hráče po smrti automaticky zkopíruje všechny attachmenty označené `copyOnDeath()`. U veřejného attachmentu resetujeme aktivní formu na `nocturna:human`.
4. **Síťová synchronizace (Server ➔ Client)**:
   - Metoda builderu: `AttachmentType.builder(...).sync(BiPredicate<IAttachmentHolder, ServerPlayer> sendToPlayer, StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec)`
   - NeoForge 26.1.2 má zabudovaný kanál `SyncAttachmentsPayload` (`net.neoforged.neoforge.network.payload.SyncAttachmentsPayload`).
   - Při volání `player.setData(TYPE, data)` nebo `player.syncData(TYPE)` se data automaticky odešlou klientům podle definovaného predikátu:
     - **Veřejný attachment (`nocturna:player_transformation`)**: synchronizuje se všem hráčům v tracking range (`(holder, to) -> true`).
     - **Soukromý attachment (`nocturna:player_progression`)**: synchronizuje se výhradně danému hráči (`(holder, to) -> holder == to`).
5. **Síťové požadavky (Client ➔ Server)**:
   - Požadavky hráče (odemčení skillu v GUI, stisk klávesy pro použití schopnosti) se posílají přes `CustomPacketPayload`.
   - Registrace v události `RegisterPayloadHandlersEvent` přes `event.registrar(MOD_ID).playToServer(...)`.

---

## 2. Návrh datového modelu

Model striktně odděluje **neměnné sdílené definice** (existují jednou v paměti pro celou hru) a **dynamický stav jednoho hráče** (per-player instance).

```mermaid
classDiagram
    class PlayerTransformationData {
        +ResourceLocation archetypeId
        +ResourceLocation activeFormId
        +int level
        +int experience
        +int skillPoints
        +Set~ResourceLocation~ unlockedAbilities
        +Map~ResourceLocation, Integer~ cooldowns
        +ResourceLocation moralPath
    }

    class ArchetypeDefinition {
        <<Immutable>>
        +ResourceLocation id
        +Component displayName
        +int levelCap
        +int[] xpThresholds
        +List~AbilityDefinition~ abilities
        +List~FormDefinition~ forms
    }

    class AbilityDefinition {
        <<Immutable>>
        +ResourceLocation id
        +Component name
        +AbilityBranch branch
        +int cost
        +List~ResourceLocation~ parents
        +AbilityType type
        +int cooldownTicks
    }

    class FormDefinition {
        <<Immutable>>
        +ResourceLocation id
        +Component name
        +float eyeHeight
        +float hitboxWidth
        +float hitboxHeight
        +ResourceLocation modelId
    }

    PlayerTransformationData --> ArchetypeDefinition : odkazuje přes ID
    PlayerTransformationData --> FormDefinition : odkazuje přes ID
    PlayerTransformationData --> AbilityDefinition : odkazuje přes ID
```

### A. Sdílené neměnné definice (Immutable Shared Registry)
Definice jsou načteny při startu hry, jsou neměnné (`final`, thread-safe) a sdílené:
1. `ArchetypeDefinition`:
   - ID: např. `nocturna:werewolf`
   - Maximální úroveň: `10`
   - Křivka XP prahů: `[150, 400, 750, 1150, 1700, 2400, 3600, 5700, 8500]`
2. `FormDefinition`:
   - `nocturna:human`: výška 1.8m, eye 1.62m, vanilkový model.
   - `nocturna:werewolf/wolf_form`: výška 0.85m, eye 0.8m, model `Werewolf_wolf` (čtyřnohý vlk).
   - `nocturna:werewolf/dire_form`: výška 2.4m, eye 2.2m, bipedální model vlkodlaka.
3. `AbilityDefinition`:
   - Větev: `ATTACK`, `DEFENSE`, `SUPPORT`
   - Cena: počet bodů (`cost`)
   - Závislosti: seznam ID rodičů (`parents`)
   - Typ: `PASSIVE` (aplikuje statické modifikátory/listenery), `ACTIVE` (spouští se akcí/klávesou).

### B. Stav jednoho hráče (`PlayerTransformationData`)
Uloženo v Data Attachmentu konkrétního hráče:
- `ResourceLocation archetypeId`: např. `nocturna:werewolf` (nebo null u obyčejného člověka).
- `ResourceLocation activeFormId`: např. `nocturna:werewolf/human`, `nocturna:werewolf/wolf_form`, `nocturna:werewolf/dire_form`.
- `int level`: 1 až 10.
- `int experience`: aktuální XP v dané úrovni.
- `int skillPoints`: volné body k utracení.
- `Set<ResourceLocation> unlockedAbilities`: množina textových ID odemčených schopností.
- `Map<ResourceLocation, Integer> cooldowns`: zbývající ticky cooldownu pro aktivní skilly.
- `ResourceLocation moralPath`: `nocturna:feral` (Divoká cesta) nebo `nocturna:noble` (Kontrolovaná cesta).

---

## 3. Stabilní textová ID (Namespaced IDs)

Namísto křehkých číselných indexů (kde změna pořadí rozbije uložená data na disku) používáme výhradně stabilní `ResourceLocation`:

| Větev | Stabilní ID schopnosti | Cena | Předchůdci (rodiče) | Typ |
| :--- | :--- | :---: | :--- | :---: |
| **Základ** | `nocturna:werewolf/wolf_form` | 0 | žádný (základní transformace) | Aktivní |
| | `nocturna:werewolf/regeneration` | 0 | žádný | Pasivní |
| | `nocturna:werewolf/poison_reduction_1` | 0 | žádný | Pasivní |
| **Attack** | `nocturna:werewolf/strength_1` | 1 | žádný | Pasivní |
| | `nocturna:werewolf/dire_form` | 2 | `nocturna:werewolf/strength_1` | Aktivní |
| | `nocturna:werewolf/strength_2` | 2 | `nocturna:werewolf/dire_form` | Pasivní |
| | `nocturna:werewolf/strength_3` | 3 | `nocturna:werewolf/strength_2` | Pasivní |
| | `nocturna:werewolf/rending_slashes` | 3 | `nocturna:werewolf/strength_2` | Pasivní |
| | `nocturna:werewolf/bleeding` | 3 | `nocturna:werewolf/strength_3` | Pasivní |
| | `nocturna:werewolf/bloodlust` | 3 | `nocturna:werewolf/rending_slashes` | Pasivní |
| | `nocturna:werewolf/bestial_rage` | 5 | `nocturna:werewolf/bloodlust`, `.../bleeding` | Aktivní |
| **Defense** | `nocturna:werewolf/survival_instinct` | 2 | `nocturna:werewolf/faster_regeneration` | Pasivní/Reaktivní |
| | `nocturna:werewolf/armor_1` | 2 | `nocturna:werewolf/survival_instinct` | Pasivní |
| | `nocturna:werewolf/armor_2` | 3 | `nocturna:werewolf/armor_1` | Pasivní |
| | `nocturna:werewolf/armor_3` | 3 | `nocturna:werewolf/armor_2` | Pasivní |
| | `nocturna:werewolf/hyper_armor` | 5 | `nocturna:werewolf/armor_3`, `.../wither_reduction`| Aktivní |
| **Support** | `nocturna:werewolf/faster_regeneration` | 1 | `nocturna:werewolf/regeneration` | Pasivní |
| | `nocturna:werewolf/poison_reduction_2` | 3 | `nocturna:werewolf/armor_1` | Pasivní |
| | `nocturna:werewolf/wither_reduction` | 3 | `nocturna:werewolf/poison_reduction_2` | Pasivní |

---

## 4. Životní cyklus dat (Ukládání, smrt, synchronizace)

1. **Ukládání (Persistence)**:
   - Data se ukládají na disku do hráčova datového souboru (NBT) při standardním uložení světa / odpojení hráče přes `PlayerTransformationData.CODEC`.
2. **Kopírování při smrti (Death / Respawn)**:
   - Zajištěno automaticky přes `builder.copyOnDeath()`.
   - XP, level, body i odemčené perky **zůstávají zachovány**.
   - Stav přeměny (`activeFormId`) se při smrti resetuje na lidskou podobu (`nocturna:human`), aby hráč nerespawnoval v zaseknuté formě bestie.
3. **Synchronizace na klienta (Client Sync)**:
   - **Při přihlášení a změně dimenze**: NeoForge automaticky odešle paket `SyncAttachmentsPayload`.
   - **Při změně na serveru**: Server zavolá `player.syncData(ATTACHMENT_TYPE)`, což okamžitě aktualizuje klienta.
   - **Tracking ostatních hráčů**: Ostatní hráči na serveru dostávají synchronizovaný `activeFormId`, aby viděli vlkodlačí model místo lidského skinu.

---

## 5. Návrh balíčků pro 1. iteraci (Package Structure)

Žádné prázdné moduly pro upíry ani lovce. Čistá, rozšiřitelná struktura pro jádro a vlkodlaka:

```
nocturna/
 ├── cz.david.nocturna.Nocturna.java           # Hlavní mod třída (@Mod)
 ├── cz.david.nocturna.core/
 │    ├── attachment/
 │    │    ├── PlayerTransformationData.java   # Data attachment stavu hráče
 │    │    └── ModAttachments.java            # Registrace AttachmentType
 │    ├── definition/
 │    │    ├── ArchetypeDefinition.java       # Společné rozhraní pro archetyp
 │    │    ├── AbilityDefinition.java         # Definice schopnosti (cost, parent)
 │    │    └── FormDefinition.java            # Definice formy (model, hitbox)
 │    ├── network/
 │    │    ├── ModNetwork.java                # Registrace CustomPacketPayload
 │    │    ├── c2s/
 │    │    │    ├── ServerboundUnlockSkillPacket.java # Požadavek na odemčení z GUI
 │    │    │    └── ServerboundUseSkillPacket.java    # Požadavek na aktivaci schopnosti
 │    │    └── s2c/
 │    └── event/
 │         └── CommonEvents.java              # Základní listenery (tick, damage)
 └── cz.david.nocturna.werewolves/
      ├── WerewolfArchetype.java              # Registrace vlkodlačích dat a stromu
      ├── abilities/                          # Logika konkrétních 19 schopností
      └── client/
           ├── model/                         # Werewolf_wolf a Dire beast modely
           └── render/                        # Layer pro RenderPlayerEvent
```
