package cz.wolfyr.nocturna.core.karma;

import cz.wolfyr.nocturna.core.quest.QuestService;
import cz.wolfyr.nocturna.hunters.entity.CampLeaderEntity;
import cz.wolfyr.nocturna.hunters.entity.HunterEntity;
import cz.wolfyr.nocturna.hunters.entity.MasterHunterEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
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
        int delta = resolveKillKarmaDelta(victim);
        if (delta != 0) {
            QuestService.adjustKarma(player, delta);
        }
    }

    static int resolveKillKarmaDelta(LivingEntity victim) {
        if (victim instanceof Villager || victim instanceof WanderingTrader) {
            return -15;
        } else if (victim instanceof CampLeaderEntity || victim instanceof MasterHunterEntity || victim instanceof HunterEntity) {
            return -15;
        } else if (victim instanceof IronGolem) {
            return -10;
        } else if (victim instanceof TamableAnimal tamable && tamable.isTame()) {
            return -5;
        } else if (victim instanceof AbstractIllager || victim instanceof Ravager) {
            return 3;
        } else if (victim instanceof Monster) {
            return 1;
        }
        return 0;
    }

    @SubscribeEvent
    public static void onBabyEntitySpawn(BabyEntitySpawnEvent event) {
        if (event.getCausedByPlayer() instanceof ServerPlayer player) {
            QuestService.adjustKarma(player, 2);
        }
    }
}
