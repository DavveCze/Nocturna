# 012: Manuální test — Karma & Questline Engine

1. **Úvod a Codex:** Vyrob `Codex Lycanis` a otevři jej na 4. stránce („Cesta vlkodlaka“). Ověř zobrazení Karmy (`0 (Neutrální)`) a splnění `Vyrob Codex Lycanis` + viditelnost pouze dalšího kroku (`Pokousán bestií` / `Dobrovolné probuzení`).
2. **Obchod s WildWerewolfEntity:** Po `Pod úplňkem` klikni pravým tlačítkem s `Codex Lycanis` nebo smaragdem na `WildWerewolfEntity` ve dne — ověř zprávu o vyobchodování stránky a splnění `Najdi vesnického vlkodlaka`.
3. **Karma & SUSPENDED:** Zabíjením villagerů sniž karmu pod `-30` (Evil) nebo množením zvířat/zabíjením monster zvedni nad `+30` (Good). Po vstupu do větve změň karmu do jiného pásma a ověř stav `[!]` (`SUSPENDED`) a tlačítko „Přijmout novou cestu“.
4. **Skryté pasivky:** Po dokončení Good/Evil větve vyber jednu ze 2 nabízených skrytých pasivek v `CodexScreen` a ověř její efekt (`BEASTLESS`, `CAMOUFLAGE`, `CARNAGE`, `BLOODPACT`).
