package cz.wolfyr.nocturna.core.appearance;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Shared immutable definitions, validation, and Wolf/Dire asset mappings
 * for player werewolf cosmetic appearance.
 *
 * <p>All options are strictly cosmetic and map 1:1 to existing Wolf Form and
 * Dire Form textures and tint palettes. NPC biome variants ({@code WildWerewolfRules})
 * remain separate and unaffected.
 */
public final class WerewolfAppearanceOptions {

    public static final String DEFAULT_FUR = "gray";
    public static final String DEFAULT_FUR_TINT = "neutral";
    public static final String DEFAULT_PATTERN = "none";
    public static final String DEFAULT_PATTERN_TINT = "neutral";
    public static final String DEFAULT_EYE = "yellow";

    public record FurOption(String id, Identifier wolfTexture, Identifier direTexture, int argb) {}

    public record PatternOption(String id, @Nullable Identifier wolfTexture, @Nullable Identifier direTexture) {}

    public record EyeOption(String id, Identifier wolfTexture, Identifier direTexture, int argb) {}

    public record TintOption(String id, int argb) {}

    private static final Identifier WOLF_BASE_FUR = tex("wolf_form_base");
    private static final Identifier DIRE_BASE_FUR = tex("werewolf_beast_base");
    private static final Identifier WOLF_BASE_EYES = tex("wolf_form_eyes_base");
    private static final Identifier DIRE_BASE_EYES = tex("werewolf_beast_eyes_base");

    public static final List<FurOption> FUR_OPTIONS = List.of(
            new FurOption("snowy", WOLF_BASE_FUR, DIRE_BASE_FUR, 0xFFFFFFFF),
            new FurOption("cream", WOLF_BASE_FUR, DIRE_BASE_FUR, 0xFFF2E6CF),
            new FurOption("gray", WOLF_BASE_FUR, DIRE_BASE_FUR, 0xFFB8B8B8),
            new FurOption("slate", WOLF_BASE_FUR, DIRE_BASE_FUR, 0xFF8A93A0),
            new FurOption("sand", WOLF_BASE_FUR, DIRE_BASE_FUR, 0xFFC9A66B),
            new FurOption("brown", WOLF_BASE_FUR, DIRE_BASE_FUR, 0xFF8B5A2B),
            new FurOption("chestnut", WOLF_BASE_FUR, DIRE_BASE_FUR, 0xFF7A4A2E),
            new FurOption("rusty", WOLF_BASE_FUR, DIRE_BASE_FUR, 0xFFB8683A),
            new FurOption("red", WOLF_BASE_FUR, DIRE_BASE_FUR, 0xFFC2502D),
            new FurOption("golden", WOLF_BASE_FUR, DIRE_BASE_FUR, 0xFFD9A441),
            new FurOption("charcoal", WOLF_BASE_FUR, DIRE_BASE_FUR, 0xFF3A3836),
            new FurOption("black", WOLF_BASE_FUR, DIRE_BASE_FUR, 0xFF232120)
    );

    public static final List<TintOption> FUR_TINT_OPTIONS = List.of(
            new TintOption("neutral", 0xFFFFFFFF),
            new TintOption("warm_ivory", 0xFFFDF8F2),
            new TintOption("cream", 0xFFF5ECE0),
            new TintOption("sand", 0xFFEFE6DC),
            new TintOption("frost", 0xFFF2F5FA),
            new TintOption("silver_mist", 0xFFE8EEF5),
            new TintOption("ash_gray", 0xFFEDEBE8),
            new TintOption("umber_warm", 0xFFF8EFE6),
            new TintOption("slate_cool", 0xFFE4E9F0)
    );

    public static final List<PatternOption> PATTERN_OPTIONS = List.of(
            new PatternOption("none", null, null),
            new PatternOption("underbelly", tex("wolf_form_pattern_underbelly"), tex("werewolf_beast_pattern_underbelly")),
            new PatternOption("dorsal_stripe", tex("wolf_form_pattern_dorsal_stripe"), tex("werewolf_beast_pattern_dorsal_stripe")),
            new PatternOption("socks", tex("wolf_form_pattern_socks"), tex("werewolf_beast_pattern_socks")),
            new PatternOption("brindle", tex("wolf_form_pattern_brindle"), tex("werewolf_beast_pattern_brindle")),
            new PatternOption("dappled", tex("wolf_form_pattern_dappled"), tex("werewolf_beast_pattern_dappled")),
            new PatternOption("mask", tex("wolf_form_pattern_mask"), tex("werewolf_beast_pattern_mask"))
    );

    public static final List<TintOption> PATTERN_TINT_OPTIONS = List.of(
            new TintOption("neutral", 0xFFFFFFFF),
            new TintOption("white", 0xFFF4F4F4),
            new TintOption("cream", 0xFFF2E6CF),
            new TintOption("silver", 0xFFD4DCE4),
            new TintOption("gray", 0xFF9E9E9E),
            new TintOption("rusty", 0xFFB8683A),
            new TintOption("brown", 0xFF7A4B2A),
            new TintOption("charcoal", 0xFF343230)
    );

    public static final List<EyeOption> EYE_OPTIONS = List.of(
            new EyeOption("yellow", WOLF_BASE_EYES, DIRE_BASE_EYES, 0xFFFFD83B),
            new EyeOption("blue", WOLF_BASE_EYES, DIRE_BASE_EYES, 0xFF4FB3FF),
            new EyeOption("green", WOLF_BASE_EYES, DIRE_BASE_EYES, 0xFF5CE66E),
            new EyeOption("red", WOLF_BASE_EYES, DIRE_BASE_EYES, 0xFFFF3838),
            new EyeOption("orange", WOLF_BASE_EYES, DIRE_BASE_EYES, 0xFFFF8C24),
            new EyeOption("violet", WOLF_BASE_EYES, DIRE_BASE_EYES, 0xFFB85CFF),
            new EyeOption("white", WOLF_BASE_EYES, DIRE_BASE_EYES, 0xFFFFFFFF)
    );

    private static final Map<String, FurOption> FUR_BY_ID = indexById(FUR_OPTIONS, FurOption::id);
    private static final Map<String, TintOption> FUR_TINT_BY_ID = indexById(FUR_TINT_OPTIONS, TintOption::id);
    private static final Map<String, PatternOption> PATTERN_BY_ID = indexById(PATTERN_OPTIONS, PatternOption::id);
    private static final Map<String, TintOption> PATTERN_TINT_BY_ID = indexById(PATTERN_TINT_OPTIONS, TintOption::id);
    private static final Map<String, EyeOption> EYE_BY_ID = indexById(EYE_OPTIONS, EyeOption::id);

    private static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "textures/entity/werewolf/" + name + ".png");
    }

    private static <T> Map<String, T> indexById(List<T> items, java.util.function.Function<T, String> idFn) {
        Map<String, T> map = new LinkedHashMap<>();
        for (T item : items) {
            map.put(idFn.apply(item), item);
        }
        return Map.copyOf(map);
    }

    public static boolean isValidFur(@Nullable String id) {
        return id != null && FUR_BY_ID.containsKey(id);
    }

    public static boolean isValidFurTint(@Nullable String id) {
        return id != null && FUR_TINT_BY_ID.containsKey(id);
    }

    public static boolean isValidPattern(@Nullable String id) {
        return id != null && PATTERN_BY_ID.containsKey(id);
    }

    public static boolean isValidPatternTint(@Nullable String id) {
        return id != null && PATTERN_TINT_BY_ID.containsKey(id);
    }

    public static boolean isValidEye(@Nullable String id) {
        return id != null && EYE_BY_ID.containsKey(id);
    }

    /**
     * Strict validation for C2S save requests: all five fields must match allowed options.
     */
    public static boolean isValidCombination(
            @Nullable String furId,
            @Nullable String furTintId,
            @Nullable String patternId,
            @Nullable String patternTintId,
            @Nullable String eyeId
    ) {
        return isValidFur(furId)
                && isValidFurTint(furTintId)
                && isValidPattern(patternId)
                && isValidPatternTint(patternTintId)
                && isValidEye(eyeId);
    }

    public static String sanitizeFur(@Nullable String id) {
        return isValidFur(id) ? id : DEFAULT_FUR;
    }

    public static String sanitizeFurTint(@Nullable String id) {
        return isValidFurTint(id) ? id : DEFAULT_FUR_TINT;
    }

    public static String sanitizePattern(@Nullable String id) {
        return isValidPattern(id) ? id : DEFAULT_PATTERN;
    }

    public static String sanitizePatternTint(@Nullable String id) {
        return isValidPatternTint(id) ? id : DEFAULT_PATTERN_TINT;
    }

    public static String sanitizeEye(@Nullable String id) {
        return isValidEye(id) ? id : DEFAULT_EYE;
    }

    public static Identifier wolfFurTexture(@Nullable String furId) {
        return FUR_BY_ID.getOrDefault(furId, FUR_BY_ID.get(DEFAULT_FUR)).wolfTexture();
    }

    public static Identifier direFurTexture(@Nullable String furId) {
        return FUR_BY_ID.getOrDefault(furId, FUR_BY_ID.get(DEFAULT_FUR)).direTexture();
    }

    public static @Nullable Identifier wolfPatternTexture(@Nullable String patternId) {
        return PATTERN_BY_ID.getOrDefault(patternId, PATTERN_BY_ID.get(DEFAULT_PATTERN)).wolfTexture();
    }

    public static @Nullable Identifier direPatternTexture(@Nullable String patternId) {
        return PATTERN_BY_ID.getOrDefault(patternId, PATTERN_BY_ID.get(DEFAULT_PATTERN)).direTexture();
    }

    public static Identifier wolfEyeTexture(@Nullable String eyeId) {
        return EYE_BY_ID.getOrDefault(eyeId, EYE_BY_ID.get(DEFAULT_EYE)).wolfTexture();
    }

    public static Identifier direEyeTexture(@Nullable String eyeId) {
        return EYE_BY_ID.getOrDefault(eyeId, EYE_BY_ID.get(DEFAULT_EYE)).direTexture();
    }

    public static int furColorArgb(@Nullable String furId) {
        return FUR_BY_ID.getOrDefault(furId, FUR_BY_ID.get(DEFAULT_FUR)).argb();
    }

    public static int furTintArgb(@Nullable String furTintId) {
        return FUR_TINT_BY_ID.getOrDefault(furTintId, FUR_TINT_BY_ID.get(DEFAULT_FUR_TINT)).argb();
    }

    /**
     * Multiplies RGB channels of {@code baseArgb} and {@code nuanceArgb} with opaque alpha (255).
     */
    public static int combineTintArgb(int baseArgb, int nuanceArgb) {
        int r = (((baseArgb >>> 16) & 0xFF) * ((nuanceArgb >>> 16) & 0xFF) + 127) / 255;
        int g = (((baseArgb >>> 8) & 0xFF) * ((nuanceArgb >>> 8) & 0xFF) + 127) / 255;
        int b = ((baseArgb & 0xFF) * (nuanceArgb & 0xFF) + 127) / 255;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public static int patternTintArgb(@Nullable String patternTintId) {
        return PATTERN_TINT_BY_ID.getOrDefault(patternTintId, PATTERN_TINT_BY_ID.get(DEFAULT_PATTERN_TINT)).argb();
    }

    public static int eyeTintArgb(@Nullable String eyeId) {
        return EYE_BY_ID.getOrDefault(eyeId, EYE_BY_ID.get(DEFAULT_EYE)).argb();
    }

    public static String cycleFur(String currentId, int delta) {
        return cycleOption(FUR_OPTIONS, FurOption::id, currentId, delta);
    }

    public static String cycleFurTint(String currentId, int delta) {
        return cycleOption(FUR_TINT_OPTIONS, TintOption::id, currentId, delta);
    }

    public static String cyclePattern(String currentId, int delta) {
        return cycleOption(PATTERN_OPTIONS, PatternOption::id, currentId, delta);
    }

    public static String cyclePatternTint(String currentId, int delta) {
        return cycleOption(PATTERN_TINT_OPTIONS, TintOption::id, currentId, delta);
    }

    public static String cycleEye(String currentId, int delta) {
        return cycleOption(EYE_OPTIONS, EyeOption::id, currentId, delta);
    }

    private static <T> String cycleOption(List<T> options, java.util.function.Function<T, String> idFn, String currentId, int delta) {
        int currentIndex = 0;
        for (int i = 0; i < options.size(); i++) {
            if (idFn.apply(options.get(i)).equals(currentId)) {
                currentIndex = i;
                break;
            }
        }
        int nextIndex = Math.floorMod(currentIndex + delta, options.size());
        return idFn.apply(options.get(nextIndex));
    }

    public static String randomFur(Random random) {
        return FUR_OPTIONS.get(random.nextInt(FUR_OPTIONS.size())).id();
    }

    public static String randomFurTint(Random random) {
        return FUR_TINT_OPTIONS.get(random.nextInt(FUR_TINT_OPTIONS.size())).id();
    }

    public static String randomPattern(Random random) {
        return PATTERN_OPTIONS.get(random.nextInt(PATTERN_OPTIONS.size())).id();
    }

    public static String randomPatternTint(Random random) {
        return PATTERN_TINT_OPTIONS.get(random.nextInt(PATTERN_TINT_OPTIONS.size())).id();
    }

    public static String randomEye(Random random) {
        return EYE_OPTIONS.get(random.nextInt(EYE_OPTIONS.size())).id();
    }

    public static String translationKey(String category, String id) {
        return "appearance.nocturna." + category + "." + id;
    }

    private WerewolfAppearanceOptions() {}
}
