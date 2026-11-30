# Manuální test 013 — Lovci, najímání žoldáků a Hunter Camp

1. **Agrese a CAMOUFLAGE**:
   - Jako vlkodlak v `Wolf_form` se přibliž k `HunterEntity` → lovec zaútočí.
   - Přepni do `HUMAN` formy s aktivní pasivkou `CAMOUFLAGE` → lovec nezaútočí.
2. **Najímání žoldáka**:
   - Pravý klik na `HunterEntity` s alespoň 5 smaragdy → zobrazí se hláška o najmutí, lovec tě následuje a útočí na tvé cíle.
   - Pravý klik prázdnou rukou přepíná režim Následovat / Hlídka na místě.
3. **MasterHunterEntity & CampLeaderEntity**:
   - `MasterHunterEntity` v boji periodicky vrhá stříbrnou dýku.
   - `CampLeaderEntity` při boji svolává blízké `HunterEntity`.
4. **Hunter Camp (`nocturna:hunter_camp`)**:
   - Pomocí `/locate structure nocturna:hunter_camp` najdi malý hlídkový tábor, ověř, že podlaha sedí na povrchu (ne pod zemí), a že se v něm spawnuje 1× `MasterHunterEntity` + 2× `HunterEntity`.
5. **Hunter Village (`nocturna:hunter_village`)**:
   - Pomocí `/locate structure nocturna:hunter_village` najdi velkou opevněnou vesnici Lovců, ověř palisádu, 4 strážní věže, náměstí, kovárnu, kasárna, hlavní síň velitele (`CampLeaderEntity`) a splnění questu `find_and_kill`.
6. **Vizuál a brnění Lovců**:
   - Ověř detailní obličej a renderování vybaveného brnění (`HumanoidArmorLayer`) u `HunterEntity`, `MasterHunterEntity` i `CampLeaderEntity`.
