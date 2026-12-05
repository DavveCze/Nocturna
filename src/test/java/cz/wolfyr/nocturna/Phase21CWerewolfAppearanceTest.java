package cz.wolfyr.nocturna;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import cz.wolfyr.nocturna.client.gui.WerewolfAppearanceSaveState;
import cz.wolfyr.nocturna.client.gui.WerewolfAppearanceScreen;
import cz.wolfyr.nocturna.core.appearance.WerewolfAppearanceOptions;
import cz.wolfyr.nocturna.core.attachment.PlayerWerewolfAppearance;
import cz.wolfyr.nocturna.core.entity.WildWerewolfRules;
import cz.wolfyr.nocturna.core.network.SaveWerewolfAppearancePayload;
import cz.wolfyr.nocturna.core.network.SaveWerewolfAppearanceResultPayload;
import cz.wolfyr.nocturna.client.renderer.DireFormRenderer;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.FileReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class Phase21CWerewolfAppearanceTest {

    @Test
    @DisplayName("Default appearance has valid canonical identifiers and is immutable under draft edits")
    void testDefaultsAndDraftImmutability() {
        PlayerWerewolfAppearance original = PlayerWerewolfAppearance.DEFAULT;
        assertEquals("pale", original.furId());
        assertEquals("neutral", original.furTintId());
        assertEquals("none", original.patternId());
        assertEquals("neutral", original.patternTintId());
        assertEquals("yellow", original.eyeId());
        assertTrue(WerewolfAppearanceOptions.isValidCombination(
                original.furId(), original.furTintId(), original.patternId(), original.patternTintId(), original.eyeId()
        ));

        PlayerWerewolfAppearance draft = original
                .withFur("woods")
                .withFurTint("warm_ivory")
                .withPattern("brindle")
                .withPatternTint("charcoal")
                .withEye("blue");

        assertEquals("pale", original.furId());
        assertEquals("neutral", original.furTintId());
        assertEquals("none", original.patternId());
        assertEquals("neutral", original.patternTintId());
        assertEquals("yellow", original.eyeId());

        assertEquals("woods", draft.furId());
        assertEquals("warm_ivory", draft.furTintId());
        assertEquals("brindle", draft.patternId());
        assertEquals("charcoal", draft.patternTintId());
        assertEquals("blue", draft.eyeId());
    }

    @Test
    @DisplayName("NBT persistence round-trip preserves valid appearance and tolerates missing or unknown fields")
    void testPersistenceRoundTripAndTolerantFallback() {
        PlayerWerewolfAppearance custom = PlayerWerewolfAppearance.tryCreateStrict(
                "chestnut", "cream", "dorsal_stripe", "silver", "violet"
        ).orElseThrow();

        DataResult<Tag> encoded = PlayerWerewolfAppearance.CODEC.encodeStart(NbtOps.INSTANCE, custom);
        assertTrue(encoded.result().isPresent(), "Encoding appearance to NBT should succeed");

        DataResult<PlayerWerewolfAppearance> decoded = PlayerWerewolfAppearance.CODEC.parse(NbtOps.INSTANCE, encoded.result().get());
        assertTrue(decoded.result().isPresent(), "Decoding appearance from NBT should succeed");
        assertEquals(custom, decoded.result().get());

        // Missing optional fields fall back to canonical defaults
        CompoundTag partialTag = new CompoundTag();
        partialTag.putString("fur", "black");
        PlayerWerewolfAppearance partialDecoded = PlayerWerewolfAppearance.CODEC.parse(NbtOps.INSTANCE, partialTag)
                .result().orElseThrow();
        assertEquals("black", partialDecoded.furId());
        assertEquals(PlayerWerewolfAppearance.DEFAULT.furTintId(), partialDecoded.furTintId());
        assertEquals(PlayerWerewolfAppearance.DEFAULT.patternId(), partialDecoded.patternId());
        assertEquals(PlayerWerewolfAppearance.DEFAULT.patternTintId(), partialDecoded.patternTintId());
        assertEquals(PlayerWerewolfAppearance.DEFAULT.eyeId(), partialDecoded.eyeId());

        // Unknown / removed identifiers (including legacy v1/v2 fur/pattern_tint IDs) fall back safely without throwing
        CompoundTag legacyTag = new CompoundTag();
        legacyTag.putString("fur", "golden");
        legacyTag.putString("fur_tint", "invalid_rgb");
        legacyTag.putString("pattern", "nonexistent_pattern");
        legacyTag.putString("pattern_tint", "brown");
        legacyTag.putString("eyes", "rainbow");
        PlayerWerewolfAppearance legacyDecoded = PlayerWerewolfAppearance.CODEC.parse(NbtOps.INSTANCE, legacyTag)
                .result().orElseThrow();
        assertEquals(PlayerWerewolfAppearance.DEFAULT, legacyDecoded);
    }

    @Test
    @DisplayName("Network StreamCodec round-trips attachment, C2S save request, and S2C result payloads")
    void testNetworkStreamCodecRoundTrip() {
        PlayerWerewolfAppearance original = PlayerWerewolfAppearance.tryCreateStrict(
                "ashen", "frost", "mask", "rusty", "red"
        ).orElseThrow();

        ByteBuf attachmentBuf = Unpooled.buffer();
        PlayerWerewolfAppearance.STREAM_CODEC.encode(attachmentBuf, original);
        PlayerWerewolfAppearance decodedAttachment = PlayerWerewolfAppearance.STREAM_CODEC.decode(attachmentBuf);
        assertEquals(original, decodedAttachment);

        SaveWerewolfAppearancePayload savePayload = new SaveWerewolfAppearancePayload(42L, original);
        ByteBuf saveBuf = Unpooled.buffer();
        SaveWerewolfAppearancePayload.STREAM_CODEC.encode(saveBuf, savePayload);
        SaveWerewolfAppearancePayload decodedSave = SaveWerewolfAppearancePayload.STREAM_CODEC.decode(saveBuf);
        assertEquals(savePayload, decodedSave);

        SaveWerewolfAppearanceResultPayload resultPayload = new SaveWerewolfAppearanceResultPayload(
                42L, false, SaveWerewolfAppearancePayload.REASON_INVALID
        );
        ByteBuf resultBuf = Unpooled.buffer();
        SaveWerewolfAppearanceResultPayload.STREAM_CODEC.encode(resultBuf, resultPayload);
        SaveWerewolfAppearanceResultPayload decodedResult = SaveWerewolfAppearanceResultPayload.STREAM_CODEC.decode(resultBuf);
        assertEquals(resultPayload, decodedResult);
    }

    @Test
    @DisplayName("Strict server validation rejects non-werewolves, rate-limited requests, and invalid identifiers")
    void testStrictServerValidation() {
        // Non-werewolf rejected
        var nonWerewolf = SaveWerewolfAppearancePayload.evaluateSaveRequest(
                false, 10_000L, null, "black", "neutral", "none", "neutral", "yellow"
        );
        assertFalse(nonWerewolf.accepted());
        assertEquals(SaveWerewolfAppearancePayload.REASON_NOT_WEREWOLF, nonWerewolf.reasonCode());
        assertNull(nonWerewolf.validatedAppearance());

        // Rate-limited rejected
        var rateLimited = SaveWerewolfAppearancePayload.evaluateSaveRequest(
                true, 10_200L, 10_000L, "black", "neutral", "none", "neutral", "yellow"
        );
        assertFalse(rateLimited.accepted());
        assertEquals(SaveWerewolfAppearancePayload.REASON_RATE_LIMITED, rateLimited.reasonCode());
        assertNull(rateLimited.validatedAppearance());

        // Invalid field rejected completely (no partial fallback)
        var invalidFur = SaveWerewolfAppearancePayload.evaluateSaveRequest(
                true, 10_600L, 10_000L, "../hack", "neutral", "socks", "cream", "green"
        );
        assertFalse(invalidFur.accepted());
        assertEquals(SaveWerewolfAppearancePayload.REASON_INVALID, invalidFur.reasonCode());
        assertNull(invalidFur.validatedAppearance());

        // Valid request accepted after cooldown
        var accepted = SaveWerewolfAppearancePayload.evaluateSaveRequest(
                true, 10_600L, 10_000L, "rusty", "silver_mist", "socks", "cream", "green"
        );
        assertTrue(accepted.accepted());
        assertEquals(SaveWerewolfAppearancePayload.REASON_SAVED, accepted.reasonCode());
        assertNotNull(accepted.validatedAppearance());
        assertEquals("rusty", accepted.validatedAppearance().furId());
        assertEquals("socks", accepted.validatedAppearance().patternId());
    }

    @Test
    @DisplayName("Every exposed fur, pattern, and eye option maps to existing Wolf and Dire base/pattern texture files")
    void testWolfAndDireTextureCompatibility() {
        assertEquals(10, WerewolfAppearanceOptions.FUR_OPTIONS.size());
        for (WerewolfAppearanceOptions.FurOption fur : WerewolfAppearanceOptions.FUR_OPTIONS) {
            Identifier wolfTex = WerewolfAppearanceOptions.wolfFurTexture(fur.id());
            Identifier direTex = WerewolfAppearanceOptions.direFurTexture(fur.id());
            assertTrue(wolfTex.getPath().endsWith("wolf_form_base.png"), "Fur should use wolf_form_base.png: " + wolfTex);
            assertTrue(direTex.getPath().endsWith("werewolf_beast_base.png"), "Fur should use werewolf_beast_base.png: " + direTex);
            assertTrue(Files.exists(assetPath(wolfTex)), "Missing Wolf fur base texture: " + wolfTex);
            assertTrue(Files.exists(assetPath(direTex)), "Missing Dire fur base texture: " + direTex);
        }

        for (WerewolfAppearanceOptions.PatternOption pattern : WerewolfAppearanceOptions.PATTERN_OPTIONS) {
            Identifier wolfTex = WerewolfAppearanceOptions.wolfPatternTexture(pattern.id());
            Identifier direTex = WerewolfAppearanceOptions.direPatternTexture(pattern.id());
            if ("none".equals(pattern.id())) {
                assertNull(wolfTex);
                assertNull(direTex);
            } else {
                assertNotNull(wolfTex);
                assertNotNull(direTex);
                assertTrue(Files.exists(assetPath(wolfTex)), "Missing Wolf pattern texture: " + wolfTex);
                assertTrue(Files.exists(assetPath(direTex)), "Missing Dire pattern texture: " + direTex);
            }
        }

        for (WerewolfAppearanceOptions.EyeOption eye : WerewolfAppearanceOptions.EYE_OPTIONS) {
            Identifier wolfTex = WerewolfAppearanceOptions.wolfEyeTexture(eye.id());
            Identifier direTex = WerewolfAppearanceOptions.direEyeTexture(eye.id());
            assertTrue(wolfTex.getPath().endsWith("wolf_form_eyes_base.png"), "Eyes should use wolf_form_eyes_base.png: " + wolfTex);
            assertTrue(direTex.getPath().endsWith("werewolf_beast_eyes_base.png"), "Eyes should use werewolf_beast_eyes_base.png: " + direTex);
            assertTrue(Files.exists(assetPath(wolfTex)), "Missing Wolf eye base texture: " + wolfTex);
            assertTrue(Files.exists(assetPath(direTex)), "Missing Dire eye base texture: " + direTex);
        }
    }

    @Test
    @DisplayName("Fur tinting, combineTintArgb, eyeTintArgb, pattern tint, and random generator stay valid")
    void testTintsAndRandomGenerator() {
        int neutralFur = WerewolfAppearanceOptions.furTintArgb("neutral");
        int neutralPattern = WerewolfAppearanceOptions.patternTintArgb("neutral");
        assertEquals(0xFFFFFFFF, neutralFur);
        assertEquals(0xFFFFFFFF, neutralPattern);

        assertEquals(0xFFFFFFFF, WerewolfAppearanceOptions.furColorArgb("snowy"));
        assertEquals(0xFFEBE8E8, WerewolfAppearanceOptions.furColorArgb("pale"));
        assertEquals(0xFF3C3941, WerewolfAppearanceOptions.furColorArgb("black"));

        // combineTintArgb preserves identity with 0xFFFFFFFF and multiplies RGB channels with A=255
        assertEquals(0xFFC2502D, WerewolfAppearanceOptions.combineTintArgb(0xFFC2502D, 0xFFFFFFFF));
        assertEquals(0xFFF5ECE0, WerewolfAppearanceOptions.combineTintArgb(0xFFFFFFFF, 0xFFF5ECE0));
        int multiplied = WerewolfAppearanceOptions.combineTintArgb(0xFF804020, 0xFF808080);
        assertEquals(0xFF000000, multiplied & 0xFF000000);
        assertEquals(0x40, (multiplied >>> 16) & 0xFF, 1);
        assertEquals(0x20, (multiplied >>> 8) & 0xFF, 1);
        assertEquals(0x10, multiplied & 0xFF, 1);

        // eyeTintArgb returns distinct opaque colors and falls back to yellow for unknown IDs
        assertEquals(0xFFFFD83B, WerewolfAppearanceOptions.eyeTintArgb("yellow"));
        assertEquals(0xFF4FB3FF, WerewolfAppearanceOptions.eyeTintArgb("blue"));
        assertEquals(0xFFFFFFFF, WerewolfAppearanceOptions.eyeTintArgb("white"));
        assertEquals(0xFFFFD83B, WerewolfAppearanceOptions.eyeTintArgb("unknown_eye"));
        assertNotEquals(
                WerewolfAppearanceOptions.eyeTintArgb("red"),
                WerewolfAppearanceOptions.eyeTintArgb("violet")
        );

        assertNotEquals(
                WerewolfAppearanceOptions.patternTintArgb("white"),
                WerewolfAppearanceOptions.patternTintArgb("charcoal")
        );

        // NPC tinting remains untouched
        int npcTint = DireFormRenderer.furTint(42, WildWerewolfRules.WerewolfVariant.RUSTY, false);
        assertEquals(0xFF000000, npcTint & 0xFF000000);

        Random random = new Random(12345L);
        for (int i = 0; i < 32; i++) {
            PlayerWerewolfAppearance rolled = PlayerWerewolfAppearance.random(random);
            assertTrue(WerewolfAppearanceOptions.isValidCombination(
                    rolled.furId(), rolled.furTintId(), rolled.patternId(), rolled.patternTintId(), rolled.eyeId()
            ));
        }
    }

    @Test
    @DisplayName("en_us and cs_cz lang files contain all appearance editor keys")
    void testAppearanceLangKeys() throws Exception {
        List<String> requiredKeys = List.of(
                "key.nocturna.appearance_editor",
                "screen.nocturna.codex.appearance",
                "screen.nocturna.appearance.title",
                "screen.nocturna.appearance.form.wolf",
                "screen.nocturna.appearance.form.dire",
                "screen.nocturna.appearance.drag_hint",
                "screen.nocturna.appearance.fur",
                "screen.nocturna.appearance.fur_tint",
                "screen.nocturna.appearance.pattern",
                "screen.nocturna.appearance.pattern_tint",
                "screen.nocturna.appearance.eyes",
                "screen.nocturna.appearance.random",
                "screen.nocturna.appearance.save",
                "screen.nocturna.appearance.status.unsaved",
                "screen.nocturna.appearance.status.saving",
                "screen.nocturna.appearance.status.saved",
                "screen.nocturna.appearance.status.rejected.not_werewolf",
                "screen.nocturna.appearance.status.rejected.rate_limited",
                "screen.nocturna.appearance.status.rejected.invalid",
                "screen.nocturna.appearance.status.rejected.timeout"
        );

        for (String lang : List.of("en_us", "cs_cz")) {
            Path path = Path.of("src/main/resources/assets/nocturna/lang", lang + ".json");
            JsonObject json = JsonParser.parseReader(new FileReader(path.toFile())).getAsJsonObject();
            for (String key : requiredKeys) {
                assertTrue(json.has(key), lang + ".json missing key: " + key);
                assertFalse(json.get(key).getAsString().isBlank(), lang + ".json blank key: " + key);
            }
            for (var fur : WerewolfAppearanceOptions.FUR_OPTIONS) {
                String k = WerewolfAppearanceOptions.translationKey("fur", fur.id());
                assertTrue(json.has(k), lang + ".json missing key: " + k);
            }
            for (var tint : WerewolfAppearanceOptions.FUR_TINT_OPTIONS) {
                String k = WerewolfAppearanceOptions.translationKey("fur_tint", tint.id());
                assertTrue(json.has(k), lang + ".json missing key: " + k);
            }
            for (var pattern : WerewolfAppearanceOptions.PATTERN_OPTIONS) {
                String k = WerewolfAppearanceOptions.translationKey("pattern", pattern.id());
                assertTrue(json.has(k), lang + ".json missing key: " + k);
            }
            for (var tint : WerewolfAppearanceOptions.PATTERN_TINT_OPTIONS) {
                String k = WerewolfAppearanceOptions.translationKey("pattern_tint", tint.id());
                assertTrue(json.has(k), lang + ".json missing key: " + k);
            }
            for (var eye : WerewolfAppearanceOptions.EYE_OPTIONS) {
                String k = WerewolfAppearanceOptions.translationKey("eyes", eye.id());
                assertTrue(json.has(k), lang + ".json missing key: " + k);
            }
        }
    }

    @Test
    @DisplayName("Save lifecycle binds responses to sent snapshot and requestId across timeouts and reopened screens")
    void testSaveLifecycleStateMachine() {
        PlayerWerewolfAppearance initial = PlayerWerewolfAppearance.DEFAULT;
        PlayerWerewolfAppearance sentProfile = initial.withFur("ashen").withEye("red");
        PlayerWerewolfAppearance laterDraft = sentProfile.withPattern("mask");

        WerewolfAppearanceSaveState state = new WerewolfAppearanceSaveState(initial);
        state.setDraft(sentProfile);
        var req1 = state.beginSave().orElseThrow();
        assertEquals(sentProfile, req1.appearance());
        assertTrue(state.isSaving());
        assertTrue(state.beginSave().isEmpty());

        // Even if draft were mutated while saving, an accepted response only confirms sentProfile
        // and does not mark the newer unsent draft as SAVED.
        state.setDraft(laterDraft);
        assertTrue(state.onSaveResult(req1.requestId(), true, SaveWerewolfAppearancePayload.REASON_SAVED));
        assertEquals(sentProfile, state.confirmedAppearance());
        assertEquals(laterDraft, state.draftAppearance());
        assertEquals(WerewolfAppearanceSaveState.SaveStatus.IDLE, state.saveStatus());
        assertTrue(state.hasUnsavedChanges());

        // Timeout clears pending request and ignores delayed response for timed-out requestId
        var req2 = state.beginSave().orElseThrow();
        assertTrue(req2.requestId() > req1.requestId());
        for (int i = 0; i < WerewolfAppearanceSaveState.SAVE_TIMEOUT_TICKS; i++) {
            state.tick();
        }
        assertEquals(WerewolfAppearanceSaveState.SaveStatus.REJECTED, state.saveStatus());
        assertEquals(WerewolfAppearanceSaveState.REASON_TIMEOUT, state.statusReasonCode());
        assertFalse(state.onSaveResult(req2.requestId(), true, SaveWerewolfAppearancePayload.REASON_SAVED));
        assertEquals(sentProfile, state.confirmedAppearance());
        assertEquals(WerewolfAppearanceSaveState.SaveStatus.REJECTED, state.saveStatus());

        // Reopened screen (new state instance) ignores delayed response from previous screen's requestId
        WerewolfAppearanceSaveState reopenedIdle = new WerewolfAppearanceSaveState(sentProfile);
        assertFalse(reopenedIdle.onSaveResult(req2.requestId(), true, SaveWerewolfAppearancePayload.REASON_SAVED));
        assertEquals(WerewolfAppearanceSaveState.SaveStatus.IDLE, reopenedIdle.saveStatus());

        reopenedIdle.setDraft(laterDraft);
        var req3 = reopenedIdle.beginSave().orElseThrow();
        assertTrue(req3.requestId() > req2.requestId());
        assertFalse(reopenedIdle.onSaveResult(req2.requestId(), true, SaveWerewolfAppearancePayload.REASON_SAVED));
        assertTrue(reopenedIdle.isSaving());
        assertTrue(reopenedIdle.onSaveResult(req3.requestId(), true, SaveWerewolfAppearancePayload.REASON_SAVED));
        assertEquals(laterDraft, reopenedIdle.confirmedAppearance());
        assertEquals(WerewolfAppearanceSaveState.SaveStatus.SAVED, reopenedIdle.saveStatus());
        assertFalse(reopenedIdle.hasUnsavedChanges());
    }

    @Test
    @DisplayName("Compact and full vertical layouts keep option rows, status line, and action buttons non-overlapping")
    void testVerticalLayoutNoOverlap() {
        for (int panelHeight : new int[]{204, 224, 248}) {
            int panelTop = 10;
            WerewolfAppearanceScreen.VerticalLayout layout =
                    WerewolfAppearanceScreen.computeVerticalLayout(panelTop, panelHeight);

            int eyesRowY = layout.firstRowY() + layout.rowSpacing() * 4;
            int eyesButtonBottom = eyesRowY + 8 + 16;
            int eyesValueBottom = eyesRowY + 12 + 9;
            int statusTop = layout.statusY();
            int statusBottom = statusTop + 9;
            int actionTop = layout.actionY();
            int actionBottom = actionTop + 20;

            assertTrue(layout.rowSpacing() >= 24, "Rows must not overlap each other at panelHeight=" + panelHeight);
            assertTrue(eyesButtonBottom < statusTop, "Eyes buttons overlap status at panelHeight=" + panelHeight);
            assertTrue(eyesValueBottom < statusTop, "Eyes value overlaps status at panelHeight=" + panelHeight);
            assertTrue(statusBottom < actionTop, "Status overlaps action buttons at panelHeight=" + panelHeight);
            assertTrue(actionBottom <= panelTop + panelHeight - 8, "Action buttons exceed panel bottom at panelHeight=" + panelHeight);
        }
    }

    private static Path assetPath(Identifier id) {
        return Path.of("src/main/resources/assets", id.getNamespace(), id.getPath());
    }
}
