package cz.wolfyr.nocturna;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import cz.wolfyr.nocturna.client.renderer.DireFormRenderer;
import cz.wolfyr.nocturna.core.entity.WildWerewolfRules;
import cz.wolfyr.nocturna.core.weapon.WeaponAccess;
import cz.wolfyr.nocturna.core.weapon.WeaponRequirement;
import cz.wolfyr.nocturna.core.weapon.WeaponRules;
import cz.wolfyr.nocturna.core.weapon.WeaponStyle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.FileReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Phase21AWerewolfPolishTest {

    @Test
    @DisplayName("Every WildWerewolf variant maps to an existing Dire Form texture file")
    void testWildWerewolfVariantTexturesExist() {
        for (WildWerewolfRules.WerewolfVariant variant : WildWerewolfRules.WerewolfVariant.values()) {
            Identifier tex = DireFormRenderer.furTextureForVariant(variant);
            assertNotNull(tex);
            Path path = Path.of("src/main/resources/assets", tex.getNamespace(), tex.getPath());
            assertTrue(Files.exists(path), "Missing texture for variant " + variant + ": " + path);
        }
    }

    @Test
    @DisplayName("Two-handed weapon tooltip includes offhand penalty line while light/heavy do not")
    void testTwoHandedWeaponTooltipPenaltyLine() {
        WeaponRequirement twoHanded = WeaponRequirement.universal(WeaponStyle.TWO_HANDED, false);
        List<Component> twoHandedLines = WeaponRules.buildTooltipLines(twoHanded);
        assertTrue(hasTranslationKey(twoHandedLines, "tooltip.nocturna.weapon.two_handed_penalty"));

        WeaponRequirement light = WeaponRequirement.universal(WeaponStyle.LIGHT, true);
        List<Component> lightLines = WeaponRules.buildTooltipLines(light);
        assertFalse(hasTranslationKey(lightLines, "tooltip.nocturna.weapon.two_handed_penalty"));
    }

    @Test
    @DisplayName("en_us and cs_cz lang files are valid JSON and contain Phase 21A tooltip keys")
    void testLangFilesValidAndContainPolishKeys() throws Exception {
        String[] requiredKeys = {
                "passive.nocturna.beastless.desc",
                "tooltip.nocturna.pendant.unbound",
                "tooltip.nocturna.pendant.bound",
                "tooltip.nocturna.pendant.charges",
                "tooltip.nocturna.pendant.recharge_hint",
                "tooltip.nocturna.pendant.exhausted",
                "tooltip.nocturna.pendant.foreign",
                "message.nocturna.pendant.exhausted",
                "tooltip.nocturna.elixir.eligibility",
                "tooltip.nocturna.elixir.risk",
                "tooltip.nocturna.weapon.access.hunter_exclusive",
                "tooltip.nocturna.weapon.two_handed_penalty"
        };

        for (String lang : List.of("en_us", "cs_cz")) {
            Path path = Path.of("src/main/resources/assets/nocturna/lang", lang + ".json");
            JsonObject json = JsonParser.parseReader(new FileReader(path.toFile())).getAsJsonObject();
            for (String key : requiredKeys) {
                assertTrue(json.has(key), lang + ".json missing key: " + key);
                assertFalse(json.get(key).getAsString().isBlank(), lang + ".json blank key: " + key);
            }
            String hunterText = json.get("tooltip.nocturna.weapon.access.hunter_exclusive").getAsString();
            assertEquals(-1, hunterText.indexOf("Only"), "en_us hunter_exclusive must not claim total exclusivity");
        }
    }

    @Test
    @DisplayName("DireFormRenderer furTint and patternTint produce valid opaque ARGB with independent per-entity variation")
    void testDireFormFurAndPatternTints() {
        Set<Integer> furTints = new HashSet<>();
        Set<Integer> patternTints = new HashSet<>();
        int differCount = 0;

        for (int entityId = 1; entityId <= 64; entityId++) {
            int fur = DireFormRenderer.furTint(entityId);
            int pattern = DireFormRenderer.patternTint(entityId);

            assertEquals(0xFF000000, fur & 0xFF000000, "furTint must have full alpha 0xFF");
            assertEquals(0xFF000000, pattern & 0xFF000000, "patternTint must have full alpha 0xFF");
            assertEquals(fur, DireFormRenderer.furTint(entityId), "furTint must be deterministic");
            assertEquals(pattern, DireFormRenderer.patternTint(entityId), "patternTint must be deterministic");

            furTints.add(fur);
            patternTints.add(pattern);
            if (fur != pattern) {
                differCount++;
            }
        }

        assertTrue(furTints.size() > 1, "furTint must vary across entity IDs");
        assertTrue(patternTints.size() > 1, "patternTint must vary across entity IDs");
        assertTrue(differCount > 0, "furTint and patternTint must be independent");
    }

    @Test
    @DisplayName("WildWerewolf variant tintRgb distinguishes RUSTY vs CHESTNUT and SNOWY vs PALE")
    void testWildWerewolfVariantFurTintDistinction() {
        for (int entityId = 1; entityId <= 16; entityId++) {
            int rusty = DireFormRenderer.furTint(entityId, WildWerewolfRules.WerewolfVariant.RUSTY);
            int chestnut = DireFormRenderer.furTint(entityId, WildWerewolfRules.WerewolfVariant.CHESTNUT);
            int snowy = DireFormRenderer.furTint(entityId, WildWerewolfRules.WerewolfVariant.SNOWY);
            int pale = DireFormRenderer.furTint(entityId, WildWerewolfRules.WerewolfVariant.PALE);

            assertEquals(0xFF000000, rusty & 0xFF000000);
            assertEquals(0xFF000000, chestnut & 0xFF000000);
            assertEquals(0xFF000000, snowy & 0xFF000000);
            assertEquals(0xFF000000, pale & 0xFF000000);

            assertNotEquals(chestnut, rusty, "RUSTY must visually differ from CHESTNUT");
            assertNotEquals(pale, snowy, "SNOWY must visually differ from PALE");
        }
    }

    @Test
    @DisplayName("PALE and specific biomes both have 20% chance for pale-toned cross-variants")
    void testSelectSpawnVariantInPaleAndNonPaleBiomes() {
        // Specific biomes return their biome variant with paleToned = false when roll >= 0.20
        WildWerewolfRules.SpawnVariantSelection taiga = WildWerewolfRules.selectSpawnVariant("taiga", 0.20D, 0.5D);
        assertEquals(WildWerewolfRules.WerewolfVariant.CHESTNUT, taiga.variant());
        assertFalse(taiga.paleToned());

        WildWerewolfRules.SpawnVariantSelection forest = WildWerewolfRules.selectSpawnVariant("dark_forest", 0.50D, 0.0D);
        assertEquals(WildWerewolfRules.WerewolfVariant.WOODS, forest.variant());
        assertFalse(forest.paleToned());

        // Specific biomes with roll < 0.20 spawn as PALE-textured werewolf mildly toned to that biome's variant
        WildWerewolfRules.SpawnVariantSelection taigaPale = WildWerewolfRules.selectSpawnVariant("taiga", 0.05D, 0.5D);
        assertEquals(WildWerewolfRules.WerewolfVariant.CHESTNUT, taigaPale.variant());
        assertTrue(taigaPale.paleToned());

        WildWerewolfRules.SpawnVariantSelection forestPale = WildWerewolfRules.selectSpawnVariant("dark_forest", 0.0D, 0.0D);
        assertEquals(WildWerewolfRules.WerewolfVariant.WOODS, forestPale.variant());
        assertTrue(forestPale.paleToned());

        // PALE biome with roll >= 0.20 stays PALE and not paleToned
        WildWerewolfRules.SpawnVariantSelection plainsPale = WildWerewolfRules.selectSpawnVariant("plains", 0.20D, 0.5D);
        assertEquals(WildWerewolfRules.WerewolfVariant.PALE, plainsPale.variant());
        assertFalse(plainsPale.paleToned());

        // PALE biome with roll < 0.20 picks a non-PALE/non-SNOWY variant with paleToned = true
        for (int i = 0; i < 5; i++) {
            double pickRoll = (i + 0.5D) / 5.0D;
            WildWerewolfRules.SpawnVariantSelection alt = WildWerewolfRules.selectSpawnVariant("plains", 0.10D, pickRoll);
            assertNotEquals(WildWerewolfRules.WerewolfVariant.PALE, alt.variant());
            assertNotEquals(WildWerewolfRules.WerewolfVariant.SNOWY, alt.variant());
            assertTrue(alt.paleToned());
        }
    }

    @Test
    @DisplayName("Pale-toned variants use the pale base fur texture and produce distinct opaque tints")
    void testPaleTonedFurTextureAndTint() {
        Identifier paleTex = DireFormRenderer.furTextureForVariant(WildWerewolfRules.WerewolfVariant.PALE);
        for (WildWerewolfRules.WerewolfVariant variant : WildWerewolfRules.WerewolfVariant.values()) {
            assertEquals(paleTex, DireFormRenderer.furTextureForVariant(variant, true));
        }

        int paleTint = DireFormRenderer.furTint(7, WildWerewolfRules.WerewolfVariant.PALE, false);
        int paleRusty = DireFormRenderer.furTint(7, WildWerewolfRules.WerewolfVariant.RUSTY, true);
        int paleBlack = DireFormRenderer.furTint(7, WildWerewolfRules.WerewolfVariant.BLACK, true);
        int fullBlack = DireFormRenderer.furTint(7, WildWerewolfRules.WerewolfVariant.BLACK, false);

        assertEquals(0xFF000000, paleRusty & 0xFF000000);
        assertEquals(0xFF000000, paleBlack & 0xFF000000);
        assertNotEquals(paleTint, paleRusty, "Pale-toned RUSTY must differ from plain PALE");
        assertNotEquals(paleTint, paleBlack, "Pale-toned BLACK must differ from plain PALE");
        // Pale-toned BLACK should be lighter (higher luminance) than full BLACK tint
        assertTrue((paleBlack & 0xFF) > (fullBlack & 0xFF), "Pale-toned BLACK tint should be lighter than regular BLACK");
    }

    private static boolean hasTranslationKey(List<Component> lines, String key) {
        return lines.stream().anyMatch(c ->
                c.getContents() instanceof TranslatableContents tc && key.equals(tc.getKey()));
    }
}
