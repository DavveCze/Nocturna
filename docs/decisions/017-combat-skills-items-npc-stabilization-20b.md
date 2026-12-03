# 017 — Stabilizace boje, skillů, itemů a NPC (20B)

## Kontext
Po dokončení stabilizace questové linky (20A / 20A.1) byly provedeny cílené opravy bojové pipeline, blokování zbraní, offhand dýk, regenerace, pasivky Beastless, životnosti buffů smečky a Carnage, nabíjení a spotřeby Moon Pendantu, ochrany archetypů při infekci, načítání zdraví WildWerewolfEntity a sítě (`ActivateAbilityPayload`).

## Rozhodnutí

1. **Návazné opravy 20A.1**:
   - `I_NEED_MORE_FOOD`: postup a dokončení se počítají výhradně z průniku uložených `bred_livestock_types` s tagem `nocturna:livestock_quest_targets`. Zastaralé počítadlo neukončeného questu se srovná i při přihlášení (`reconcileUniqueBredLivestockProgress`), aniž by se odebíraly již splněné questy nebo odměny.
   - `THERE_IS_NO_SAFE_PLACE`: zachován AABB filtr + přidána kontrola skutečné vzdálenosti `hunter.distanceToSqr(player) <= 256.0D` (16 bloků).

2. **Bojová pipeline, blokování a offhand dýka**:
   - `CombatEventHandler.onLivingDamagePre` aplikuje weapon multiplier na aktuální `event.getNewDamage()` (nikoliv `getOriginalDamage()`), čímž zachovává redukce z předchozích fází (stříbro, brnění, lektvary).
   - Blokování zbraní vyžaduje frontální původ (`WeaponRules.isFrontalAttack` přes `DamageSource.getSourcePosition()`), respektuje `DamageTypeTags.BYPASSES_SHIELD`, `DamageTypeTags.BYPASSES_INVULNERABILITY` a piercing šípy, ignoruje environmentální damage bez pozice/směru a čistí blokovací relaci při ukončení používání, změně výbavy, smrti a odhlášení.
   - On-hit efekty v `onLivingDamagePost` běží až při `event.getInflictedDamage() > 0.0F`.
   - `CombatAttackContext` (`ThreadLocal<Deque<Entry>>`) nese kontext syntetických zásahů (`OFFHAND_DAGGER`, `CLEAVE`), takže offhand dýka i sekundární cleave nepřebírají vlastnosti ani multiplikátory mainhand zbraně a stříbrná slabost se neaplikuje dvakrát.
   - `DaggerItem.findOffhandTarget` provádí nejdříve block raycast (`ClipContext.Block.COLLIDER`) a respektuje PvP/spectator pravidla.

3. **Regenerace, Beastless, buffy smečky a Carnage**:
   - Odstraněno zdvojení pasivní regenerace přes `MobEffects.REGENERATION`; zůstává jediná serverová cesta (`player.heal`) každých 40 ticků (`1.0F` / `1.5F` / `2.0F` HP podle úrovně a Dire formy), bez zásahu do legitimních vanilla `REGENERATION` efektů.
   - `Beastless` v lidské formě werewolfa používá vlastní stabilní ID modifikátorů (`+1.5` Attack Damage, `+3.0` Armor, `+10 %` Movement Speed přes `ADD_MULTIPLIED_BASE`) a léčí `+0.5F` HP každých 60 serverových ticků.
   - `BORN_LEADER` (TTL aura 80 ticků) a `ALPHA_STRIKE` (expirace dle `gameTime`) se rekonciliují přímo na entitě vlka (`EntityJoinLevelEvent` a `EntityTickEvent.Post`), bez skenování všech entit světa.
   - `Carnage` stacky a modifikátory se čistí okamžitě při ztrátě podmínky (werewolf + Dire + Carnage), smrti a odhlášení, včetně bezpečného omezení HP na nové maximum.

4. **Moon Pendant, infekce, WildWerewolfEntity a síť**:
   - `MoonPendantItem` spotřebovává náboj až po úspěšné skutečné transformaci a před uložením znovu načte aktuální `PlayerProgression`.
   - Dobíjení Moon Pendantu (`MoonPendantRechargeTracker`) vyžaduje 200 po sobě jdoucích serverových ticků při splnění všech podmínek včetně přítomnosti odpovídajícího svázaného pendantu v hlavním inventáři/hotbaru nebo offhandu.
   - Infekce (`ElixirDeLycanisItem`, `WildWerewolfEntity`, `WerewolfInfectionRules`) je povolena pouze hráčům bez jakéhokoli archetypu; odmítnutý elixír se nespotřebuje. Oba zdroje sdílí výchozí délku `168000` ticků s cíleným prodloužením při okrajovém načasování do prvního způsobilého úplňku.
   - `WildWerewolfEntity.readAdditionalSaveData` zachovává uložené aktuální zdraví a pouze jej omezí na výsledné maximum (`applyLevelStats(false)`).
   - `ActivateAbilityPayload` již neposílá nepoužívané `abilityId` (`StreamCodec.unit(INSTANCE)`), protože server autoritativně aktivuje vybranou schopnost; síťový protokol `ModNetwork` zvýšen z `1.0.0` na `1.0.1`.

## Zpětná kompatibilita dat
- Stávající hráčské savy (`PlayerTransformation`, `PlayerProgression`, `PlayerQuests`) i entity (`WildWerewolfEntity`) zůstávají plně kompatibilní bez nutnosti resetu dat.
