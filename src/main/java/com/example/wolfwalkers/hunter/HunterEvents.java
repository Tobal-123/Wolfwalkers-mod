package com.example.wolfwalkers.hunter;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WolfHunter;
import com.example.wolfwalkers.util.Lang;
import com.example.wolfwalkers.village.VillageStanding;
import com.example.wolfwalkers.village.VillagerOpinions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * How the villagers and the reputation system react to the wolf hunters.
 *
 * <ul>
 *   <li>When a hunter starts after a wolf-form player, a neighbouring villager who sides with the wolves warns them, and one who sides
 *       with the hunters shouts the player's position (and the hunter hears it). Not every villager thinks the same: each one speaks
 *       from its own opinion ({@link VillagerOpinions}).</li>
 *   <li>Killing a hunter moves the player's standing in that village according to what its neighbours think of wolves: the ones who
 *       supported the hunters resent it, the ones who feared them are glad. A village where nobody has an opinion does not react.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class HunterEvents {
    private static final long REACT_COOLDOWN = 600L;           // 30 s per player
    private static final double REACT_RADIUS = 20.0D;
    private static final int WARN_LINES = 3;
    private static final int SHOUT_LINES = 3;

    private static final Map<UUID, Long> LAST_REACT = new HashMap<>();

    private HunterEvents() { }

    /** A hunter has just picked this player as its prey. Throttled per player so a long chase does not flood the chat. */
    public static void villagersReact(ServerLevel level, WolfHunter hunter, ServerPlayer player) {
        long now = level.getGameTime();
        Long last = LAST_REACT.get(player.getUUID());
        if (last != null && now - last < REACT_COOLDOWN) return;
        LAST_REACT.put(player.getUUID(), now);

        List<Villager> friends = new ArrayList<>();
        List<Villager> foes = new ArrayList<>();
        for (Villager v : HunterSentiment.villagersAround(level, player.blockPosition(), REACT_RADIUS)) {
            if (!v.isSleeping() && v.hasLineOfSight(player)) {
                int opinion = VillagerOpinions.opinionOf(v);
                if (opinion >= 1) friends.add(v);
                else if (opinion <= -1) foes.add(v);
            }
        }
        if (!friends.isEmpty()) {
            Villager speaker = friends.get(level.random.nextInt(friends.size()));
            say(player, speaker, Lang.tr("hunter.wolfwalkers.warn." + level.random.nextInt(WARN_LINES)), ChatFormatting.GREEN);
        }
        if (!foes.isEmpty()) {
            Villager speaker = foes.get(level.random.nextInt(foes.size()));
            say(player, speaker, Lang.tr("hunter.wolfwalkers.shout." + level.random.nextInt(SHOUT_LINES)), ChatFormatting.RED);
            // the hunters hear the shout: the wolf-form player is no longer hard to find
            hunter.setTarget(player);
        }
    }

    private static void say(ServerPlayer player, Villager villager, Component line, ChatFormatting colour) {
        player.sendSystemMessage(Component.literal("<").append(villager.getDisplayName()).append("> ")
                .append(line.copy().withStyle(colour)));
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof WolfHunter hunter) || !(hunter.level() instanceof ServerLevel level)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        float sentiment = HunterSentiment.around(level, hunter.blockPosition());
        int delta = HunterSentiment.killStanding(sentiment);
        if (delta == 0) return;
        VillageStanding.change(level, killer.getUUID(), hunter.blockPosition(), delta);
        killer.sendSystemMessage(Lang.tr(delta > 0 ? "hunter.wolfwalkers.rep.up" : "hunter.wolfwalkers.rep.down")
                .withStyle(delta > 0 ? ChatFormatting.GREEN : ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_REACT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LAST_REACT.clear();
    }
}
