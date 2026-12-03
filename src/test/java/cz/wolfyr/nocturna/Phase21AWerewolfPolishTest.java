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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    private static boolean hasTranslationKey(List<Component> lines, String key) {
        return lines.stream().anyMatch(c ->
                c.getContents() instanceof TranslatableContents tc && key.equals(tc.getKey()));
    }
}
