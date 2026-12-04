package cz.wolfyr.nocturna.core.transformation;

import com.mojang.serialization.DataResult;
import cz.wolfyr.nocturna.client.renderer.DireFormAnimatable;
import cz.wolfyr.nocturna.client.renderer.DireFormModel;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.network.ToggleFormPayload;
import cz.wolfyr.nocturna.core.skill.AbilityBranch;
import cz.wolfyr.nocturna.core.skill.AbilityDefinition;
import cz.wolfyr.nocturna.core.skill.WerewolfSkills;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import net.minecraft.resources.Identifier;
import java.io.FileReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class DireFormTransformationTest {

    @Test
    @DisplayName("PlayerTransformation supports Dire Form and death reset")
    void testDireFormTransformationState() {
        PlayerTransformation dire = PlayerTransformation.DEFAULT
                .withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)
                .withForm(NocturnaConstants.FORM_WEREWOLF_DIRE);

        assertTrue(dire.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE));
        assertFalse(dire.isHuman());
        assertFalse(dire.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF));

        PlayerTransformation onDeath = dire.resetFormOnDeath();
        assertTrue(onDeath.isHuman());
        assertEquals(NocturnaConstants.FORM_HUMAN, onDeath.getActiveFormId());
        assertTrue(onDeath.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF));
    }

    @Test
    @DisplayName("PlayerTransformation with Dire Form persists via NBT Codec")
    void testDireFormCodecRoundtrip() {
        PlayerTransformation original = new PlayerTransformation(
                Optional.of(NocturnaConstants.ARCHETYPE_WEREWOLF),
                NocturnaConstants.FORM_WEREWOLF_DIRE
        );

        DataResult<Tag> encodedResult = PlayerTransformation.CODEC.encodeStart(NbtOps.INSTANCE, original);
        assertTrue(encodedResult.result().isPresent(), "Encoding Dire Form to NBT should succeed");
        Tag tag = encodedResult.result().get();

        DataResult<PlayerTransformation> decodedResult = PlayerTransformation.CODEC.parse(NbtOps.INSTANCE, tag);
        assertTrue(decodedResult.result().isPresent(), "Decoding Dire Form from NBT should succeed");
        PlayerTransformation decoded = decodedResult.result().get();

        assertEquals(original, decoded);
    }

    @Test
    @DisplayName("NocturnaConstants defines correct Dire Form modifier values and IDs")
    void testDireFormConstants() {
        assertEquals(24.0, NocturnaConstants.DIRE_FORM_HEALTH_BONUS);
        assertEquals(11.0, NocturnaConstants.DIRE_FORM_ARMOR_BONUS);
        assertEquals(8.0, NocturnaConstants.DIRE_FORM_DAMAGE_BONUS);
        assertEquals(0.20, NocturnaConstants.DIRE_FORM_SPEED_BONUS);
        assertEquals(0.30, NocturnaConstants.DIRE_FORM_KNOCKBACK_BONUS);
        assertEquals(-0.10, NocturnaConstants.DIRE_CROUCH_RANGE_PENALTY);

        assertNotNull(NocturnaConstants.MODIFIER_DIRE_HEALTH);
        assertNotNull(NocturnaConstants.MODIFIER_DIRE_ARMOR);
        assertNotNull(NocturnaConstants.MODIFIER_DIRE_DAMAGE);
        assertNotNull(NocturnaConstants.MODIFIER_DIRE_SPEED);
        assertNotNull(NocturnaConstants.MODIFIER_DIRE_KNOCKBACK);
        assertNotNull(NocturnaConstants.MODIFIER_DIRE_CROUCH_RANGE);
    }

    @Test
    @DisplayName("WerewolfSkills contains DIRE_FORM in Attack branch with required parent")
    void testDireFormSkillDefinition() {
        Optional<AbilityDefinition> direDefOpt = WerewolfSkills.get(WerewolfSkills.DIRE_FORM);
        assertTrue(direDefOpt.isPresent(), "DIRE_FORM skill must be registered");

        AbilityDefinition direDef = direDefOpt.get();
        assertEquals(AbilityBranch.ATTACK, direDef.branch());
        assertEquals(2, direDef.cost());
        assertTrue(direDef.parents().contains(WerewolfSkills.STRENGTH_1), "DIRE_FORM must require STRENGTH_1");
    }

    @Test
    @DisplayName("ToggleFormPayload carries targetForm and provides default constructor")
    void testToggleFormPayload() {
        ToggleFormPayload defaultPayload = new ToggleFormPayload();
        assertEquals(NocturnaConstants.FORM_WEREWOLF_WOLF, defaultPayload.targetForm());

        ToggleFormPayload direPayload = new ToggleFormPayload(NocturnaConstants.FORM_WEREWOLF_DIRE);
        assertEquals(NocturnaConstants.FORM_WEREWOLF_DIRE, direPayload.targetForm());
        assertEquals("nocturna:toggle_form", direPayload.type().id().toString());
    }

    @Test
    @DisplayName("DireFormModel and Animatable instantiate properly")
    void testDireFormClientClasses() {
        DireFormModel model = new DireFormModel();
        assertEquals("nocturna:werewolf_beast", model.getModelResource(null).toString());
        assertEquals("nocturna:textures/entity/werewolf/werewolf_beast_base.png", model.getTextureResource(null).toString());
        assertEquals("nocturna:werewolf_beast", model.getAnimationResource(DireFormAnimatable.INSTANCE).toString());

        assertNotNull(DireFormAnimatable.INSTANCE.getAnimatableInstanceCache());
    }

    @Test
    @DisplayName("HowlAnimationPayload carries entityId and has valid type")
    void testHowlAnimationPayload() {
        cz.wolfyr.nocturna.core.network.HowlAnimationPayload payload = new cz.wolfyr.nocturna.core.network.HowlAnimationPayload(42);
        assertEquals(42, payload.entityId());
        assertEquals("nocturna:howl_animation", payload.type().id().toString());
    }

    @Test
    @DisplayName("DireFormRenderer tickActiveHowls and tickActiveAware decrement and remove entries safely without UnsupportedOperationException")
    void testRendererActiveTimers() {
        cz.wolfyr.nocturna.client.renderer.DireFormRenderer.triggerHowl(100, 2);
        cz.wolfyr.nocturna.client.renderer.DireFormRenderer.triggerAware(100, 2);

        // Tick 1: should decrement from 2 to 1 without exception
        assertDoesNotThrow(() -> {
            cz.wolfyr.nocturna.client.renderer.DireFormRenderer.tickActiveHowls();
            cz.wolfyr.nocturna.client.renderer.DireFormRenderer.tickActiveAware();
        });

        // Tick 2: should decrement from 1 to 0 and remove entry safely
        assertDoesNotThrow(() -> {
            cz.wolfyr.nocturna.client.renderer.DireFormRenderer.tickActiveHowls();
            cz.wolfyr.nocturna.client.renderer.DireFormRenderer.tickActiveAware();
        });
    }

    @Test
    @DisplayName("GeckoLibGsonLoader successfully bakes werewolf_beast.animation.json without syntax exceptions")
    void testGeckoLibAnimationJsonBaking() throws Exception {
        Path animPath = Path.of("src/main/resources/assets/nocturna/geckolib/animations/werewolf_beast.animation.json");
        assertTrue(Files.exists(animPath), "Animation file must exist");

        JsonObject json = JsonParser.parseReader(new FileReader(animPath.toFile())).getAsJsonObject();
        GeckoLibGsonLoader loader = new GeckoLibGsonLoader();
        BakedAnimations bakedAnimations = loader.bakeGeckoLibAnimationsFile(
                Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf_beast"),
                json,
                MathParser.create()
        );

        assertNotNull(bakedAnimations, "Baked animations must not be null");
        assertNotNull(bakedAnimations.getAnimation("animation.werewolf_beast.idle"), "idle animation must be present");
        assertNotNull(bakedAnimations.getAnimation("animation.werewolf_beast.walk"), "walk animation must be present");
        assertNotNull(bakedAnimations.getAnimation("animation.werewolf_beast.run"), "run sprint animation must be present");
        assertNotNull(bakedAnimations.getAnimation("animation.werewolf_beast.sneak"), "sneak animation must be present");
        assertNotNull(bakedAnimations.getAnimation("animation.werewolf_beast.sneak_walk"), "sneak_walk animation must be present");
        assertNotNull(bakedAnimations.getAnimation("animation.werewolf_beast.aware"), "aware animation must be present");
        assertNotNull(bakedAnimations.getAnimation("animation.werewolf_beast.howl"), "howl animation must be present");
        assertNotNull(bakedAnimations.getAnimation("animation.werewolf_beast.attack_paw"), "attack_paw animation must be present");
        assertNotNull(bakedAnimations.getAnimation("animation.werewolf_beast.attack_bite"), "attack_bite animation must be present");
    }

    @Test
    @DisplayName("sounds.json contains dire_howl definition; dire_step uses vanilla wolf sound (no custom OGG)")
    void testSoundsJsonDefinitions() throws Exception {
        Path soundsJsonPath = Path.of("src/main/resources/assets/nocturna/sounds.json");
        assertTrue(Files.exists(soundsJsonPath), "sounds.json must exist");

        JsonObject json = JsonParser.parseReader(new FileReader(soundsJsonPath.toFile())).getAsJsonObject();
        assertTrue(json.has("entity.werewolf.dire_howl"), "entity.werewolf.dire_howl sound event must be declared");
        // dire_step deliberately omitted — Dire Form footsteps reuse vanilla SoundEvents.WOLF_STEP
        // with pitch 0.75 applied via PlaySoundEvent interceptor; no custom OGG files needed.
        assertFalse(json.has("entity.werewolf.dire_step"), "entity.werewolf.dire_step must NOT be in sounds.json (vanilla wolf step used instead)");

        Path direHowlOgg = Path.of("src/main/resources/assets/nocturna/sounds/entity/werewolf/dire_howl.ogg");
        assertTrue(Files.exists(direHowlOgg), "dire_howl.ogg audio file must exist");
        assertTrue(Files.size(direHowlOgg) > 1024, "dire_howl.ogg must be a valid non-empty audio file");
    }
}
