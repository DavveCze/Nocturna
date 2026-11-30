package cz.wolfyr.nocturna.core.karma;

import cz.wolfyr.nocturna.core.quest.QuestService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * Server-side events that adjust player karma based on world actions.
 */
public final class KarmaEvents {

    private KarmaEvents() {}

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim instanceof Villager) {
            QuestService.adjustKarma(player, -15);
        } else if (victim instanceof IronGolem) {
            QuestService.adjustKarma(player, -10);
        } else if (victim instanceof AbstractIllager || victim instanceof Ravager) {
            QuestService.adjustKarma(player, 3);
        } else if (victim instanceof Monster) {
            QuestService.adjustKarma(player, 1);
        } else if (victim instanceof Animal) {
            QuestService.adjustKarma(player, -1);
        }
    }

    @SubscribeEvent
    public static void onBabyEntitySpawn(BabyEntitySpawnEvent event) {
        if (event.getCausedByPlayer() instanceof ServerPlayer player) {
            QuestService.adjustKarma(player, 2);
        }
    }
}
