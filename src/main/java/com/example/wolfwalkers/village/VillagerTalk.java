package com.example.wolfwalkers.village;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.network.OpenVillagerTalkPacket;
import com.example.wolfwalkers.network.VillagerReplyPacket;
import com.example.wolfwalkers.registry.ModEffects;
import com.example.wolfwalkers.util.Lang;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;

/**
 * Everyday conversation with the villagers of vanilla villages: sneak + right-click a villager and a screen opens
 * where you can ask how its day is going, whether there is any news, how work is, about the weather, what it thinks of
 * wolfwalkers, or go to trade. (A plain right-click keeps trading, as in vanilla.)
 *
 * What it answers depends on the time of day, the weather, its job, whether it is a child, who lives around it and
 * its opinion of wolfwalkers. A friendly chat also warms the villager up to you a little (a small reputation gain
 * that lowers your trade prices, at most once every two minutes per villager).
 *
 * The server picks the line and sends it (translation key + English fallback, see Lang); the screen only displays it.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class VillagerTalk {
    public static final int DAY = 0, NEWS = 1, WORK = 2, WEATHER = 3, WOLVES = 4, TRADE = 5;

    // how many lines exist per key group (see lang_villagelife.py: keep both in step)
    private static final int HELLO_LINES = 4, DAY_LINES = 3, WEATHER_LINES = 2, NEWS_LINES = 8, NEWS_SPECIAL_LINES = 2,
            WORK_LINES = 2, BABY_LINES = 4;
    private static final Set<String> JOBS = Set.of("armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman",
            "fletcher", "leatherworker", "librarian", "mason", "nitwit", "none", "shepherd", "toolsmith", "weaponsmith");
    private static final String CHATTED = "WwChatted";
    private static final long WARM_UP_COOLDOWN = 2400L;

    private VillagerTalk() { }

    /** A villager that can be talked to right now: alive, awake, not busy trading, not scenery. */
    private static boolean canChat(Villager villager) {
        return villager.isAlive() && !villager.isSleeping() && !villager.isTrading()
                && !VillagerOpinions.isDecoration(villager);
    }

    /** A wolf-form player a hostile villager refuses to deal with: the opinion code answers that one, not us. */
    private static boolean refuses(ServerPlayer player, Villager villager) {
        return ModEffects.isWolf(player) && VillagerOpinions.opinionOf(villager) <= VillagerOpinions.MIN;
    }

    // ---------------------------------------------------------------- opening
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || event.getLevel().isClientSide) return;
        if (!(event.getTarget() instanceof Villager villager) || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (!player.isShiftKeyDown() || !canChat(villager) || refuses(player, villager)) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        VillageMood.Mood mood = VillageMood.around(player.serverLevel(), villager.position());
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new OpenVillagerTalkPacket(villager.getId(), mood.voters(), mood.lovePct()));
        Component hello = villager.isBaby()
                ? Lang.tr("talk.wolfwalkers.baby." + villager.getRandom().nextInt(BABY_LINES))
                : Lang.tr("talk.wolfwalkers.hello." + villager.getRandom().nextInt(HELLO_LINES));
        reply(player, villager, hello, SoundEvents.VILLAGER_AMBIENT);
    }

    // ---------------------------------------------------------------- a topic was picked
    public static void handleTopic(ServerPlayer player, int entityId, int topic) {
        if (!(player.level().getEntity(entityId) instanceof Villager villager) || !canChat(villager)
                || player.distanceToSqr(villager) > 64.0D || refuses(player, villager)) return;
        if (topic == TRADE) {
            if (!villager.isBaby()) villager.mobInteract(player, InteractionHand.MAIN_HAND);   // exactly what a right-click does
            return;
        }
        ServerLevel level = player.serverLevel();
        RandomSource random = villager.getRandom();
        Component line;
        if (villager.isBaby()) {
            line = Lang.tr("talk.wolfwalkers.baby." + random.nextInt(BABY_LINES));
        } else {
            line = switch (topic) {
                case DAY -> dayLine(level, villager, random);
                case NEWS -> newsLine(level, villager, random);
                case WORK -> workLine(villager, random);
                case WEATHER -> weatherLine(level, villager.blockPosition(), random);
                case WOLVES -> VillagerOpinions.opinionLine(villager);
                default -> null;
            };
        }
        if (line == null) return;
        int opinion = VillagerOpinions.opinionOf(villager);
        reply(player, villager, line, opinion <= VillagerOpinions.MIN ? SoundEvents.VILLAGER_NO
                : opinion >= 1 ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_AMBIENT);
        warmUp(level, player, villager);
    }

    private static void reply(ServerPlayer player, Villager villager, Component line, SoundEvent sound) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new VillagerReplyPacket(villager.getId(), line));
        villager.playSound(sound, 1.0F, 1.0F);
    }

    /** A pleasant chat nudges the villager's feelings towards you: a small gossip gain, at most every two minutes. */
    private static void warmUp(ServerLevel level, ServerPlayer player, Villager villager) {
        CompoundTag data = villager.getPersistentData();
        long now = level.getGameTime();
        if (data.contains(CHATTED) && now - data.getLong(CHATTED) < WARM_UP_COOLDOWN) return;
        data.putLong(CHATTED, now);
        villager.getGossips().add(player.getUUID(), GossipType.MINOR_POSITIVE, 4);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, villager.getX(), villager.getEyeY() + 0.3D, villager.getZ(),
                3, 0.25D, 0.15D, 0.25D, 0.0D);
    }

    // ---------------------------------------------------------------- what is said
    /** 0 morning, 1 midday, 2 evening, 3 night (the day starts at dawn: tick 0 is 6:00). */
    private static int period(ServerLevel level) {
        long time = level.getDayTime() % 24000L;
        if (time >= 13000L && time < 23000L) return 3;
        if (time >= 9000L && time < 13000L) return 2;
        if (time >= 4000L && time < 9000L) return 1;
        return 0;
    }

    private static Component dayLine(ServerLevel level, Villager villager, RandomSource random) {
        if (level.isRaining() && random.nextInt(3) == 0) {
            return weatherLine(level, villager.blockPosition(), random);
        }
        return Lang.tr("talk.wolfwalkers.day." + period(level) + "." + random.nextInt(DAY_LINES));
    }

    private static Component weatherLine(ServerLevel level, BlockPos pos, RandomSource random) {
        var biome = level.getBiome(pos).value();
        String kind = "clear";
        if (level.isRaining() && biome.hasPrecipitation()) {
            kind = level.isThundering() ? "thunder" : biome.coldEnoughToSnow(pos) ? "snow" : "rain";
        }
        return Lang.tr("talk.wolfwalkers.weather." + kind + "." + random.nextInt(WEATHER_LINES));
    }

    private static Component newsLine(ServerLevel level, Villager villager, RandomSource random) {
        int roll = random.nextInt(4);
        if (roll == 0 && !level.getEntitiesOfClass(IronGolem.class, villager.getBoundingBox().inflate(24.0D, 8.0D, 24.0D),
                IronGolem::isAlive).isEmpty()) {
            return Lang.tr("talk.wolfwalkers.news.golem." + random.nextInt(NEWS_SPECIAL_LINES));
        }
        if (roll == 1 && level.getEntitiesOfClass(Villager.class, villager.getBoundingBox().inflate(24.0D, 8.0D, 24.0D),
                n -> n != villager && n.isAlive() && !VillagerOpinions.isDecoration(n)).size() < 2) {
            return Lang.tr("talk.wolfwalkers.news.lonely." + random.nextInt(NEWS_SPECIAL_LINES));
        }
        return Lang.tr("talk.wolfwalkers.news." + random.nextInt(NEWS_LINES));
    }

    private static Component workLine(Villager villager, RandomSource random) {
        ResourceLocation key = ForgeRegistries.VILLAGER_PROFESSIONS.getKey(villager.getVillagerData().getProfession());
        String job = key != null && key.getNamespace().equals("minecraft") ? key.getPath() : "none";
        if (!JOBS.contains(job)) job = "none";   // a profession from another mod: talk like someone without a trade
        return Lang.tr("talk.wolfwalkers.work." + job + "." + random.nextInt(WORK_LINES));
    }
}
