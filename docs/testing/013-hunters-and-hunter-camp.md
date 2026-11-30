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
4. **Hunter Camp**:
   - Pomocí `/locate structure nocturna:hunter_camp` najdi tábor, ověř truhlu se stříbrným lootem a splnění questu `find_and_kill`.
