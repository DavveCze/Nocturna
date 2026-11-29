# 006 — Manuální test: Měsíční cykly, kontrola přeměny, výbava, jídelníček a Moon Pendant

## 1. Měsíční cyklus a kontrola přeměny
1. Nastav hráče jako vlkodlaka na úrovni 1 v Survival módu.
2. Stiskni `J` ve dne -> akce je zamčená, na action baru se zobrazí hláška.
3. Přepni do Creative módu (`/gamemode creative`) a stiskni `J` -> přeměna do `Wolf_form` proběhne okamžitě i ve dne.
4. Vrať se do Survival módu, nastav čas na den úplňku (`11000` ticků) -> zobrazí se varování *"Měsíc sílí..."* a přehraje se jemný zvuk.
5. Posuň čas na noc úplňku (`13000` ticků) -> hráč se vynuceně promění do `Wolf_form`.
6. Odemkni `moon_servant` a otestuj v lidské formě za úplňku -> přeměna není vynucená, hráč dostává `Weakness I` a `Hunger I`.
7. Zabij nepřátelského moba v proměněné formě během noci úplňku -> vlkodlačí XP jsou zvýšeny o +50 %.

## 2. Shazování výbavy a vlkodlačí jídelníček
1. V Survival módu nasaď železné brnění a drž meč + štít.
2. Přeměň se do `Wolf_form` -> brnění se strhne (~5 % poškození durability), přesune se do inventáře (při plném inventáři spadne na zem), offhand se sundá.
3. Pokus se znovu nasadit brnění v `Wolf_form` -> brnění se ihned vrátí do inventáře / na zem.
4. Přeměň se do `Dire_form` -> nepovolené předměty (zbraně/nástroje) se sundají; v ruce smí zůstat jen jídlo.
5. Sněz syrové hovězí bez `human_metabolism` -> doplní hlad/saturaci jako pečené maso; sněz syrové kuře -> bez efektu Hunger.
6. Sněz pečené hovězí bez `human_metabolism` -> doplní jen slabý hlad/saturaci.

## 3. Tří-stavový Moon Pendant
1. Vezmi nový `Moon Pendant` -> stav `UNBOUND`, bez glintu.
2. Pravé kliknutí vlkodlakem -> naváže se (`BOUND`), získá glint, tooltip zobrazí `1/1` nabití.
3. Pravé kliknutí ve dne -> spotřebuje nabití a umožní 1 dobrovolnou přeměnu.
4. Pravé kliknutí za noci úplňku -> spotřebuje nabití a potlačí úplněk na danou noc.
5. Stůj v noci venku pod nebem -> nabití se obnoví na `1/1`.
6. Navaž druhý `Moon Pendant` -> první přívěsek přejde do stavu `EXHAUSTED`, ztratí glint a nelze ho znovu navázat.

## 4. Držený předmět v tlamě a psí brnění (`Wolf_form`)
1. V `Wolf_form` vezmi do hlavní ruky maso, meč nebo `Moon Pendant` -> v 3rd-person pohledu (F5) se předmět vykresluje v tlamě vlka a sleduje pohyb hlavy; při prázdné ruce se nic nevykresluje.
2. V `Wolf_form` klikni pravým tlačítkem s `minecraft:wolf_armor` (případně obarveným) -> brnění se nasadí, vykreslí se na vlčím modelu (včetně barvy a případných prasklin) a přidá hráči ochranu (`+11` armor).
3. Zkus v `Wolf_form` nasadit běžné lidské brnění -> nadále se vrátí do inventáře / na zem.
4. Přepni z `Wolf_form` do `Human` nebo `Dire_form` -> `wolf_armor` se automaticky sundá do inventáře (nebo spadne na zem při plném inventáři) bez penalizace durability.

## 5. Lunární a denní modifikátory atributů
1. V Overworldu za noci úplňku se proměň do `Wolf_form` nebo `Dire_form` -> hráč získá `+30 %` `ATTACK_DAMAGE`, `+15 %` `MOVEMENT_SPEED`, `+20 %` `MAX_HEALTH` a každých ~20 ticků kolem něj létají jemné měsíční částice (`END_ROD`).
2. Přepni čas na den (`6000` ticků) v Survival módu -> bonusy zmizí (HP se ořízne na nové maximum) a aplikuje se oslabení `-20 %` `ATTACK_DAMAGE` a `-15 %` `MOVEMENT_SPEED`.
3. Přepni do Creative módu (`/gamemode creative`) nebo přejdi do Netheru / Endu či do `Human` formy -> všechny lunární/denní modifikátory se okamžitě odstraní (`NEUTRAL`).
