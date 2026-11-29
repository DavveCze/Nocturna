package cz.wolfyr.nocturna.core.sound;

import cz.wolfyr.nocturna.Nocturna;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, Nocturna.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> WEREWOLF_DIRE_HOWL =
            SOUND_EVENTS.register("entity.werewolf.dire_howl",
                    () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(Nocturna.MODID, "entity.werewolf.dire_howl")));

    // Note: Dire Form footsteps reuse the vanilla wolf step sound (SoundEvents.WOLF_STEP)
    // with pitch 0.75 applied at the PlaySoundEvent intercept in ClientForgeEvents.
    // No custom dire_step SoundEvent or OGG files are needed.

    private ModSounds() {}
}
