package com.example.wolfwalkers.village;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.network.ReputationPacket;
import com.example.wolfwalkers.registry.ModEffects;
import com.example.wolfwalkers.registry.ModItems;
import com.example.wolfwalkers.util.Lang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The reputation of the player in a village, made visible (the side bar of the screen) and made to matter.
 *
 * Once a second, for every player in a village (see {@link VillageKeeper#villageAt}), it works out what the village
 * thinks of them (see {@link VillageStanding}) and sends it to the client, which draws the green / red bar.
 *
 * When the bar is FULL on the red side ({@link VillageStanding#HATED_AT}):
 *  - the player gets the "Mal de Ojo" effect (see EvilEyeEffect) for as long as they stay in that village;
 *  - the villagers shake their heads, shout and refuse to trade (talking, to try to make amends, is still possible, but
 *    what is earned back counts half and is forgiven twice as slowly, see VillageStanding);
 *  - the iron golems of the village (not the ones the player built) turn on the player;
 *  - villagers are much less willing to ask for favours (see VillagerFavors).
 *
 * When it is FULL on the green side ({@link VillageStanding#ADORED_AT}):
 *  - the villagers around give a trade discount (a gossip, as the vanilla "Hero of the Village" does, only milder);
 *  - every adult villager that sells something offers one SPECIAL trade that nobody else gets;
 *  - now and then a villager that likes wolfwalkers gives a small gift (one every five minutes at most);
 *  - villagers ask for favours much more often (see VillagerFavors).
 *
 * Creative and spectator players are never harmed by any of it. The angry raids that follow a bad reputation are in
 * {@link WolfwalkerRaid}.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class ReputationEvents {
    private static final int SYNC_EVERY = 20;               // ticks between checks (per player)
    private static final int RESEND_EVERY = 200;            // the client is told again every 10 s, whatever happens
    private static final int EYE_TICKS = 240;               // 12 s: it wears off soon after leaving the village
    private static final double HATE_RANGE = 28.0D;
    private static final double GIFT_RANGE = 5.0D;
    private static final double DISCOUNT_RANGE = 14.0D;
    private static final int DISCOUNT_GOSSIP = 40;          // a MINOR_POSITIVE gossip: about 2 emeralds off a 0.05 trade
    private static final long GIFT_PLAYER_COOLDOWN = 6000L; // one gift every 5 minutes per player
    private static final long GIFT_VILLAGER_COOLDOWN = 48000L; // and every 2 days per villager
    private static final float GIFT_CHANCE = 0.05F;         // per second, with a candidate close by
    private static final String GIFT_PLAYER = "WwGiftLast";
    private static final String GIFT_VILLAGER = "WwGiftAt";
    private static final String HATE_GOLEM = "WwHateGolem";
    private static final int SPECIAL_XP = 7;                // marks the special offer (no vanilla trade gives 7 xp)
    private static final int SPECIAL_USES = 2;
    private static final int REFUSE_LINES = 3, GIFT_LINES = 4;

    private static final class Sent {
        boolean inVillage;
        int standing;
        int tick;
        int mood;           // 0 ordinary, 1 despised, 2 adored
    }

    private static final Map<UUID, Sent> SENT = new HashMap<>();

    private ReputationEvents() { }

    // ---------------------------------------------------------------- once a second
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % SYNC_EVERY != 3) return;
        ServerLevel level = player.serverLevel();
        Long village = player.isSpectator() ? null : VillageKeeper.villageAt(level, player.blockPosition());
        boolean in = village != null;
        long now = level.getGameTime();
        int standing = in ? VillageStanding.get(level).value(player.getUUID(), "v" + village, now) : 0;

        Sent sent = SENT.computeIfAbsent(player.getUUID(), id -> new Sent());
        if (sent.inVillage != in || sent.standing != standing || player.tickCount - sent.tick >= RESEND_EVERY) {
            sent.inVillage = in;
            sent.standing = standing;
            sent.tick = player.tickCount;
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ReputationPacket(in, standing));
        }

        int mood = !in ? 0 : VillageStanding.isHated(standing) ? 1 : VillageStanding.isAdored(standing) ? 2 : 0;
        if (mood != sent.mood) {
            if (sent.mood == 1) calmGolems(level, player);
            if (mood == 1) player.sendSystemMessage(Lang.tr("reputation.wolfwalkers.hated.enter").withStyle(ChatFormatting.DARK_RED));
            if (mood == 2) player.sendSystemMessage(Lang.tr("reputation.wolfwalkers.adored.enter").withStyle(ChatFormatting.GREEN));
            sent.mood = mood;
        }
        if (player.isCreative()) return;
        if (mood == 1) hatedTick(level, player);
        else if (mood == 2) adoredTick(level, player, now);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    // ---------------------------------------------------------------- red bar full
    private static void hatedTick(ServerLevel level, ServerPlayer player) {
        player.addEffect(new MobEffectInstance(ModEffects.EVIL_EYE.get(), EYE_TICKS, 0, false, true, true));
        com.example.wolfwalkers.advancement.ModTriggers.HATED_VILLAGE.trigger(player);   // advancement: red bar full + Evil Eye
        RandomSource random = level.random;
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(HATE_RANGE, 8.0D, HATE_RANGE),
                v -> v.isAlive() && !VillagerOpinions.isDecoration(v));
        for (Villager villager : villagers) {
            villager.setUnhappyCounter(40);               // they shake their heads at the sight of you
            if (random.nextInt(8) == 0) {
                level.sendParticles(ParticleTypes.ANGRY_VILLAGER, villager.getX(), villager.getEyeY() + 0.4D, villager.getZ(),
                        2, 0.25D, 0.15D, 0.25D, 0.0D);
                if (random.nextInt(3) == 0) villager.playSound(SoundEvents.VILLAGER_NO, 1.0F, 1.0F);
            }
        }
        for (IronGolem golem : level.getEntitiesOfClass(IronGolem.class, player.getBoundingBox().inflate(HATE_RANGE, 8.0D, HATE_RANGE),
                g -> g.isAlive() && !g.isPlayerCreated() && g.getTarget() == null)) {
            golem.setTarget(player);
            golem.getPersistentData().putBoolean(HATE_GOLEM, true);
        }
    }

    /** The bar is no longer full red (or the player left): the golems that were sent after them let go. */
    private static void calmGolems(ServerLevel level, ServerPlayer player) {
        for (IronGolem golem : level.getEntitiesOfClass(IronGolem.class, player.getBoundingBox().inflate(HATE_RANGE * 2.0D, 16.0D, HATE_RANGE * 2.0D),
                g -> g.getTarget() == player && g.getPersistentData().getBoolean(HATE_GOLEM))) {
            golem.setTarget(null);
            golem.getPersistentData().remove(HATE_GOLEM);
        }
    }

    // ---------------------------------------------------------------- green bar full
    private static void adoredTick(ServerLevel level, ServerPlayer player, long now) {
        UUID id = player.getUUID();
        List<Villager> around = level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(DISCOUNT_RANGE, 6.0D, DISCOUNT_RANGE),
                v -> v.isAlive() && !v.isBaby() && !VillagerOpinions.isDecoration(v));
        Villager giver = null;
        double best = GIFT_RANGE * GIFT_RANGE;
        for (Villager villager : around) {
            // a lasting discount, as a gossip: they simply think well of you
            var gossips = villager.getGossips();
            if (gossips.getReputation(id, t -> t == GossipType.MINOR_POSITIVE) < DISCOUNT_GOSSIP) {
                gossips.add(id, GossipType.MINOR_POSITIVE, 5);
            }
            double distance = villager.distanceToSqr(player);
            if (distance < best && VillagerOpinions.opinionOf(villager) >= 0 && !villager.isSleeping()
                    && now - villager.getPersistentData().getLong(GIFT_VILLAGER) >= GIFT_VILLAGER_COOLDOWN) {
                best = distance;
                giver = villager;
            }
        }
        if (giver != null && now - player.getPersistentData().getLong(GIFT_PLAYER) >= GIFT_PLAYER_COOLDOWN
                && level.random.nextFloat() < GIFT_CHANCE) {
            gift(level, player, giver, now);
        }
    }

    /** A villager that likes you gives you something small, from its trade or from its pantry. */
    private static void gift(ServerLevel level, ServerPlayer player, Villager villager, long now) {
        RandomSource random = level.random;
        ItemStack stack = giftFor(VillagerTalk.jobOf(villager), random);
        villager.getPersistentData().putLong(GIFT_VILLAGER, now);
        player.getPersistentData().putLong(GIFT_PLAYER, now);
        ItemHandlerHelper.giveItemToPlayer(player, stack.copy());
        level.sendParticles(ParticleTypes.HEART, villager.getX(), villager.getEyeY() + 0.4D, villager.getZ(), 5, 0.3D, 0.2D, 0.3D, 0.0D);
        villager.playSound(SoundEvents.VILLAGER_CELEBRATE, 1.0F, 1.0F);
        player.sendSystemMessage(Component.literal("<").append(villager.getDisplayName()).append("> ")
                .append(Lang.tr("reputation.wolfwalkers.gift.line." + random.nextInt(GIFT_LINES))));
        player.displayClientMessage(Lang.tr("reputation.wolfwalkers.gift", stack.getCount(), stack.getHoverName())
                .withStyle(ChatFormatting.GREEN), true);
    }

    private static ItemStack giftFor(String job, RandomSource random) {
        Item item;
        int count = 1;
        switch (job) {
            case "farmer" -> { item = random.nextBoolean() ? Items.BREAD : Items.BAKED_POTATO; count = 4; }
            case "butcher" -> { item = Items.COOKED_BEEF; count = 3; }
            case "fisherman" -> { item = Items.COOKED_SALMON; count = 3; }
            case "shepherd" -> { item = Items.WHITE_WOOL; count = 3; }
            case "librarian" -> { item = Items.PAPER; count = 6; }
            case "cartographer" -> { item = Items.PAPER; count = 4; }
            case "cleric" -> { item = random.nextBoolean() ? Items.REDSTONE : Items.GLOWSTONE_DUST; count = 4; }
            case "armorer", "toolsmith", "weaponsmith" -> { item = Items.IRON_INGOT; count = 2; }
            case "mason" -> { item = Items.BRICK; count = 6; }
            case "leatherworker" -> { item = Items.LEATHER; count = 3; }
            case "fletcher" -> { item = Items.ARROW; count = 8; }
            default -> {
                switch (random.nextInt(6)) {
                    case 0 -> { item = Items.APPLE; count = 2; }
                    case 1 -> { item = Items.COOKIE; count = 6; }
                    case 2 -> { item = Items.GOLDEN_CARROT; count = 2; }
                    case 3 -> { item = Items.EMERALD; count = 1 + random.nextInt(3); }
                    case 4 -> { item = ModItems.HEALING_SALVE.get(); }
                    default -> { item = ModItems.PEACE_SOUP.get(); }
                }
            }
        }
        return new ItemStack(item, count);
    }

    // ---------------------------------------------------------------- trading
    /** A plain right-click on a villager of a village that despises you: it will not trade (talking is still allowed). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || event.getLevel().isClientSide) return;
        if (!(event.getTarget() instanceof Villager villager) || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isShiftKeyDown() || villager.isBaby() || VillagerOpinions.isDecoration(villager)) return;
        ItemStack held = player.getMainHandItem();
        if (held.is(Items.NAME_TAG) || held.is(Items.LEAD) || held.getItem() instanceof net.minecraft.world.item.SpawnEggItem) return;
        if (!prepareTrade(player, villager)) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    /**
     * Called right before a trade window opens. Returns false (and the villager refuses) when the village despises the
     * player; with a beloved player the villager's special offer is made sure to be there, and anyone else loses it.
     */
    public static boolean prepareTrade(ServerPlayer player, Villager villager) {
        if (villager.isBaby() || VillagerOpinions.isDecoration(villager)) return true;
        ServerLevel level = player.serverLevel();
        int standing = VillageStanding.of(level, player.getUUID(), villager.blockPosition());
        if (VillageStanding.isHated(standing)) {
            if (!player.isCreative()) {
                refuse(player, villager);
                return false;
            }
            return true;
        }
        MerchantOffers offers = villager.getOffers();
        if (offers.isEmpty()) return true;
        boolean has = offers.stream().anyMatch(ReputationEvents::isSpecial);
        if (VillageStanding.isAdored(standing)) {
            if (!has) offers.add(0, specialOffer(villager));
        } else if (has) {
            offers.removeIf(ReputationEvents::isSpecial);     // the special offer is only for those the village adores
        }
        return true;
    }

    private static void refuse(ServerPlayer player, Villager villager) {
        villager.setUnhappyCounter(40);
        villager.playSound(SoundEvents.VILLAGER_NO, 1.0F, 1.0F);
        player.sendSystemMessage(Component.literal("<").append(villager.getDisplayName()).append("> ")
                .append(Lang.tr("reputation.wolfwalkers.refuse." + villager.getRandom().nextInt(REFUSE_LINES))));
    }

    private static boolean isSpecial(MerchantOffer offer) {
        return offer.getXp() == SPECIAL_XP && offer.getMaxUses() == SPECIAL_USES;
    }

    /** One of four special trades, fixed per villager (by its UUID): 2 uses, then it waits for the next restock. */
    private static MerchantOffer specialOffer(Villager villager) {
        return switch (Math.floorMod(villager.getUUID().hashCode(), 4)) {
            case 0 -> new MerchantOffer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.GOLDEN_APPLE), SPECIAL_USES, SPECIAL_XP, 0.05F);
            case 1 -> new MerchantOffer(new ItemStack(Items.EMERALD), new ItemStack(Items.EXPERIENCE_BOTTLE, 3), SPECIAL_USES, SPECIAL_XP, 0.05F);
            case 2 -> new MerchantOffer(new ItemStack(Items.EMERALD, 3), new ItemStack(ModItems.HEALING_SALVE.get(), 3), SPECIAL_USES, SPECIAL_XP, 0.05F);
            default -> new MerchantOffer(new ItemStack(Items.EMERALD, 8), new ItemStack(Items.DIAMOND), SPECIAL_USES, SPECIAL_XP, 0.05F);
        };
    }

    public static void clearAll() { SENT.clear(); }
}
