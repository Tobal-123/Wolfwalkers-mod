package com.example.wolfwalkers.village;

import com.example.wolfwalkers.entity.WolfwalkerNpc;
import net.minecraft.world.entity.npc.AbstractVillager;
import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.christmas.ChristmasContent;
import com.example.wolfwalkers.network.QuestListPacket;
import com.example.wolfwalkers.registry.ModEffects;
import com.example.wolfwalkers.util.Lang;
import com.example.wolfwalkers.village.VillagerOpinions.Preacher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Small favours for the villagers ("Can I help you?" in the conversation screen), and what they do to what the village
 * thinks of you.
 *
 * TWO THINGS DECIDE EVERYTHING
 *  - the villager's own opinion of wolfwalkers (-2 hostile ... +2 devoted, see {@link VillagerOpinions}), and
 *  - your standing in its village (-100..100, see {@link VillageStanding}): what you have done to its people before.
 *
 * ASKING. Whether a villager asks you for anything is a dice roll: 10% for a hostile one, 35% wary, 60% doubtful, 80%
 * friendly and 92% devoted, moved by your standing (+-30% at the extremes) and by the trust you have already earned with
 * that villager. Hostile villagers never go above 40%. An outcast gets nothing from the hostile, the wary or the doubtful.
 * A villager that says no (or has just given you something to do) does not ask again for a while: 7 minutes if it is
 * hostile, 1.5 if it is devoted. A wolf-form player is half as likely to be asked by a hostile or wary villager (hostile
 * villagers will not even open the conversation, see VillagerTalk).
 *
 * THE ERRANDS (they last two days of game time, and you can carry four at once):
 *  - bring items: things that suit the villager's trade (a farmer wants wheat, a fletcher feathers...);
 *  - hunt: kill a few zombies, skeletons, spiders or creepers near the village (counted while you do it);
 *  - message: walk to a neighbour's side (right-click to talk to them) and come back.
 * They are all handed in to the villager that gave them, by pressing the same button again.
 *
 * WHAT YOU GET. Standing in the village (+4 per point of effort), a little trust with that villager, a few emeralds
 * (none from the hostile) and a discount in its trades (a gossip, like in vanilla). A good standing also makes the word
 * spread: some neighbours speak better of wolfwalkers (never hostile ones: they must be won over one by one).
 *
 * TRUST AND OPINION. Every favour adds trust points to the villager. When they reach a threshold its opinion rises one step:
 * 10 points to turn a hostile one wary, 7 wary to doubtful, 5 doubtful to friendly, 6 friendly to devoted. The hostile and
 * the wary also need a minimum standing, and they forget: a hostile villager loses a point a day, a wary one every two,
 * so winning them over takes effort that does not let up. The preachers never change their minds.
 *
 * WHAT YOU LOSE. Hurting a villager costs standing (-3, once every five seconds), killing one -15, killing a village's
 * golem -10, and leaving an errand to expire -2. The victim forgets its trust in you. A wolf-form player who attacks
 * villagers also gives wolfwalkers a bad name: villagers who see it may think worse of them.
 *
 * Everything runs when a player presses a button, or when something dies or is hurt (and returns on the first test if it
 * is not a villager, a golem or a monster killed by a player). Nothing ticks here; the only periodic work is the light
 * scan of {@link FavorMarkers} (every two seconds), which asks {@link #marker} which villagers to mark with a "!" or a "?".
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class VillagerFavors {
    /** What the villager says, and the sound it makes. */
    public record Reply(Component line, SoundEvent sound) { }

    private static final int FETCH = 0, HUNT = 1, MESSAGE = 2;

    // keys on the player: the list of errands in progress
    private static final String TASKS = "WwFavors";
    // keys on the villager
    private static final String NEXT_ASK = "WwFavorNext";
    private static final String TRUST = "WwTrust";
    private static final String TRUST_TIME = "WwTrustTime";
    private static final String OFFENDED = "WwOffended";

    private static final int MAX_TASKS = 4;
    private static final long TASK_TIME = 48000L;                 // two days
    private static final long TASK_GRACE = 24000L;                // an expired errand is dropped for good a day later
    // monsters do not spawn in the village itself: they count anywhere within this many blocks of the villager that asked
    private static final double HUNT_RADIUS = 160.0D;
    private static final long OFFENCE_GAP = 100L;                 // one standing penalty per victim per five seconds
    /** The dice of "will it ask me for something?" are thrown once per window (five minutes), see {@link #offerRoll}. */
    private static final long OFFER_WINDOW = 6000L;

    /** What {@link #marker} says about a villager: nothing, "has a favour to ask you" (!), "you can hand in its errand" (?). */
    public static final int MARK_NONE = 0, MARK_OFFER = 1, MARK_READY = 2, MARK_MESSAGE = 3;

    /** By opinion -2..+2. */
    private static final float[] BASE_CHANCE = {0.10F, 0.35F, 0.60F, 0.80F, 0.92F};
    private static final int[] TRUST_NEEDED = {10, 7, 5, 6, 0};
    private static final int[] TRUST_MIN_STANDING = {10, 0, -100, -100, -100};
    private static final long[] DECLINED_COOLDOWN = {9000L, 6000L, 3600L, 2400L, 1800L};
    private static final long[] DONE_COOLDOWN = {6000L, 3600L, 2400L, 1800L, 1200L};

    // lines per group (see lang_villagefavors.py: keep both in step)
    private static final int INTRO_LINES = 2, FETCH_ASK_LINES = 3, HUNT_ASK_LINES = 3, MESSAGE_ASK_LINES = 3,
            FETCH_REMIND_LINES = 2, HUNT_REMIND_LINES = 2, THANKS_LINES = 2, DECLINE_LINES = 2, LATER_LINES = 3,
            OUTCAST_LINES = 2, EXPIRED_LINES = 2, MESSAGE_REPLY_LINES = 3;

    private VillagerFavors() { }

    // ---------------------------------------------------------------- what villagers ask for
    private record Want(Item item, int min, int max, int value) { }

    private static Map<String, List<Want>> table;
    private static List<Want> common;

    private static Want w(Item item, int min, int max, int value) {
        return new Want(item, min, max, value);
    }

    /** Built the first time it is needed, not when the class loads (the item registry may not be ready yet). */
    private static synchronized List<Want> wantsOf(String job) {
        if (table == null) {
            Map<String, List<Want>> map = new HashMap<>();
            map.put("farmer", List.of(w(Items.WHEAT, 8, 16, 1), w(Items.CARROT, 6, 12, 1), w(Items.POTATO, 6, 12, 1),
                    w(Items.BONE_MEAL, 6, 12, 1), w(Items.PUMPKIN, 2, 4, 1)));
            map.put("butcher", List.of(w(Items.PORKCHOP, 4, 8, 1), w(Items.BEEF, 4, 8, 1), w(Items.CHICKEN, 4, 8, 1),
                    w(Items.COAL, 6, 12, 1)));
            map.put("fisherman", List.of(w(Items.COD, 4, 8, 1), w(Items.SALMON, 3, 6, 1), w(Items.STRING, 6, 10, 1),
                    w(Items.STICK, 6, 10, 1)));
            map.put("shepherd", List.of(w(Items.WHITE_WOOL, 4, 8, 1), w(Items.WHEAT, 8, 12, 1), w(Items.STRING, 4, 8, 1)));
            map.put("fletcher", List.of(w(Items.FEATHER, 6, 12, 1), w(Items.FLINT, 4, 8, 1), w(Items.STICK, 8, 16, 1),
                    w(Items.STRING, 4, 8, 1)));
            map.put("armorer", List.of(w(Items.IRON_INGOT, 3, 6, 2), w(Items.COAL, 6, 10, 1), w(Items.CHARCOAL, 6, 10, 1)));
            map.put("weaponsmith", List.of(w(Items.IRON_INGOT, 3, 6, 2), w(Items.COAL, 6, 10, 1), w(Items.STICK, 6, 10, 1)));
            map.put("toolsmith", List.of(w(Items.IRON_INGOT, 3, 6, 2), w(Items.COAL, 6, 10, 1), w(Items.STICK, 8, 12, 1),
                    w(Items.FLINT, 4, 8, 1)));
            map.put("cartographer", List.of(w(Items.PAPER, 6, 12, 1), w(Items.INK_SAC, 2, 5, 1), w(Items.SUGAR_CANE, 6, 12, 1)));
            map.put("cleric", List.of(w(Items.REDSTONE, 6, 12, 1), w(Items.SPIDER_EYE, 2, 4, 1),
                    w(Items.ROTTEN_FLESH, 4, 8, 1), w(Items.SUGAR, 4, 8, 1)));
            map.put("librarian", List.of(w(Items.PAPER, 6, 12, 1), w(Items.LEATHER, 3, 5, 1), w(Items.INK_SAC, 2, 5, 1)));
            map.put("leatherworker", List.of(w(Items.LEATHER, 4, 8, 1), w(Items.STRING, 4, 8, 1)));
            map.put("mason", List.of(w(Items.COBBLESTONE, 16, 32, 1), w(Items.CLAY_BALL, 8, 16, 1), w(Items.STONE, 8, 16, 1),
                    w(Items.BRICK, 6, 12, 1)));
            common = List.of(w(Items.BREAD, 2, 4, 1), w(Items.APPLE, 3, 6, 1), w(Items.TORCH, 8, 16, 1),
                    w(Items.STICK, 8, 16, 1), w(Items.COAL, 5, 10, 1), w(Items.WHEAT, 6, 12, 1));
            map.put("ww_baker", List.of(w(Items.WHEAT, 8, 16, 1), w(Items.SUGAR, 4, 8, 1), w(Items.EGG, 3, 6, 1)));
            map.put("ww_hunter", List.of(w(Items.FEATHER, 6, 12, 1), w(Items.LEATHER, 3, 6, 1), w(Items.STRING, 4, 8, 1)));
            map.put("ww_shepherd", List.of(w(Items.WHITE_WOOL, 4, 8, 1), w(Items.BONE, 4, 8, 1), w(Items.WHEAT, 8, 12, 1)));
            map.put("ww_shaman", List.of(w(Items.BONE, 4, 8, 1), w(Items.BROWN_MUSHROOM, 4, 8, 1), w(Items.HONEY_BOTTLE, 1, 3, 2)));
            map.put("ww_woodsman", List.of(w(Items.OAK_LOG, 8, 16, 1), w(Items.STICK, 8, 16, 1), w(Items.APPLE, 3, 6, 1)));
            map.put("ww_guard", List.of(w(Items.IRON_INGOT, 3, 6, 2), w(Items.LEATHER, 3, 6, 1), w(Items.COAL, 6, 10, 1)));
            table = map;
        }
        return table.getOrDefault(job, common);
    }

    private static List<Want> christmasWants() {
        return List.of(w(ChristmasContent.HOLLY.get().asItem(), 3, 6, 1), w(ChristmasContent.IVY.get().asItem(), 3, 6, 1),
                w(ChristmasContent.CANDLE.get().asItem(), 2, 4, 2), w(ChristmasContent.STRAW_CROSS.get().asItem(), 1, 3, 1),
                w(ChristmasContent.OAT_BREAD.get(), 2, 4, 1), w(ChristmasContent.HAZELNUT.get(), 4, 8, 1),
                w(ChristmasContent.YULE_LOG.get().asItem(), 1, 1, 2));
    }

    private static synchronized List<Want> commonWants() {
        wantsOf("none");
        return common;
    }

    // ---------------------------------------------------------------- the errands of a player
    private static ListTag tasks(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(TASKS, Tag.TAG_LIST)) data.put(TASKS, new ListTag());
        return data.getList(TASKS, Tag.TAG_COMPOUND);
    }

    @Nullable
    private static CompoundTag findTask(ServerPlayer player, AbstractVillager villager) {
        ListTag list = tasks(player);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag task = list.getCompound(i);
            if (task.hasUUID("V") && task.getUUID("V").equals(villager.getUUID())) return task;
        }
        return null;
    }

    private static void removeTask(ServerPlayer player, CompoundTag task) {
        ListTag list = tasks(player);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) == task) {
                list.remove(i);
                return;
            }
        }
    }

    /** Errands whose villager never saw you again are dropped a day after they expire (the villager may be dead). */
    private static void prune(ServerPlayer player, long now) {
        ListTag list = tasks(player);
        for (int i = list.size() - 1; i >= 0; i--) {
            if (now > list.getCompound(i).getLong("E") + TASK_GRACE) list.remove(i);
        }
    }

    /** Is the player carrying an errand from this villager? (The conversation screen then offers to report back.) */
    public static boolean hasTask(ServerPlayer player, AbstractVillager villager) {
        return findTask(player, villager) != null;
    }

    /** The player's standing in the village of this villager (-100..100). */
    public static int standing(ServerLevel level, ServerPlayer player, AbstractVillager villager) {
        return VillageStanding.of(level, player.getUUID(), villager.blockPosition());
    }

    // ---------------------------------------------------------------- the errand list ("My errands")
    /** One line of the errand list the player sees: who gave it (the villager's UUID), what it is, and the details. */
    public record Quest(UUID villager, Component title, Component detail) { }

    /** Everything the player has accepted and not handed in yet, for the "My errands" panel of the conversation screen. */
    public static List<Quest> journal(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        prune(player, now);
        List<Quest> out = new ArrayList<>();
        ListTag list = tasks(player);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag task = list.getCompound(i);
            if (!task.hasUUID("V")) continue;
            out.add(new Quest(task.getUUID("V"), questTitle(player, task), questDetail(player, task, now)));
        }
        return out;
    }

    private static Component questTitle(ServerPlayer player, CompoundTag task) {
        switch (task.getInt("K")) {
            case FETCH -> {
                Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(task.getString("I")));
                int need = task.getInt("N");
                int have = item == null || item == Items.AIR ? 0 : Math.min(need, countItems(player, item));
                return Lang.tr("quest.wolfwalkers.fetch", need, itemName(task), have);
            }
            case HUNT -> {
                return Lang.tr("quest.wolfwalkers.hunt", preyName(task),
                        Math.min(task.getInt("P"), task.getInt("N")), task.getInt("N"));
            }
            default -> {
                if (task.getBoolean("Done")) return Lang.tr("quest.wolfwalkers.message.done", jobName(task));
                BlockPos target = messageTarget(player, task);
                if (target == null || !sameDimension(player, task)) {
                    return Lang.tr("quest.wolfwalkers.message", jobName(task), direction(task), task.getInt("DIST"));
                }
                return Lang.tr("quest.wolfwalkers.message.where", jobName(task), distanceOf(player, target),
                        compassOf(player, target), target.getX(), target.getY(), target.getZ());
            }
        }
    }

    private static Component questDetail(ServerPlayer player, CompoundTag task, long now) {
        String job = task.contains("VJ") ? task.getString("VJ") : "none";
        Component jobName = VillagerTalk.jobName(job);
        long left = task.getLong("E") - now;
        Component time = left <= 0L ? Lang.tr("quest.wolfwalkers.expired")
                : Lang.tr("quest.wolfwalkers.time", Math.max(1L, left / 1200L));
        if (!sameDimension(player, task)) {
            return Lang.tr("quest.wolfwalkers.detail.otherdim", jobName, task.getString("D"), time);
        }
        BlockPos giver = giverPos(player, task);
        return Lang.tr("quest.wolfwalkers.detail.where", jobName, distanceOf(player, giver), compassOf(player, giver),
                giver.getX(), giver.getY(), giver.getZ(), time);
    }

    private static boolean sameDimension(ServerPlayer player, CompoundTag task) {
        return !task.contains("D") || task.getString("D").equals(player.level().dimension().location().toString());
    }

    /** Where the villager that gave the errand is: its live position if it is loaded, else where it was when it asked. */
    private static BlockPos giverPos(ServerPlayer player, CompoundTag task) {
        if (task.hasUUID("V") && player.serverLevel().getEntity(task.getUUID("V")) instanceof AbstractVillager live && live.isAlive()) {
            return live.blockPosition();
        }
        return new BlockPos(task.getInt("AX"), task.getInt("AY"), task.getInt("AZ"));
    }

    /** Where the neighbour of a message errand is (live if loaded, else where it was), or null for errands made before 1.10.1. */
    @Nullable
    private static BlockPos messageTarget(ServerPlayer player, CompoundTag task) {
        if (task.hasUUID("X") && player.serverLevel().getEntity(task.getUUID("X")) instanceof AbstractVillager live && live.isAlive()) {
            return live.blockPosition();
        }
        return task.contains("TX") ? new BlockPos(task.getInt("TX"), task.getInt("TY"), task.getInt("TZ")) : null;
    }

    private static int distanceOf(ServerPlayer player, BlockPos pos) {
        double dx = pos.getX() - player.getX(), dz = pos.getZ() - player.getZ();
        return (int) Math.round(Math.sqrt(dx * dx + dz * dz));
    }

    /** "north", "southeast"... from the player to a place (same words as the totem and the staff). */
    private static Component compassOf(ServerPlayer player, BlockPos pos) {
        String[] dirs = {"e", "se", "s", "sw", "w", "nw", "n", "ne"};
        double dx = pos.getX() - player.getX(), dz = pos.getZ() - player.getZ();
        int idx = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dz, dx)) / 45.0D), 8);
        return Lang.tr("direction.wolfwalkers." + dirs[idx]);
    }

    /**
     * The player gives up an errand: it is removed, the village thinks a little less of them (-2, like letting it expire)
     * and the villager will not ask for anything again for a while. Returns false if there was no such errand.
     */
    public static boolean abandon(ServerPlayer player, UUID villagerId) {
        ListTag list = tasks(player);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag task = list.getCompound(i);
            if (!task.hasUUID("V") || !task.getUUID("V").equals(villagerId)) continue;
            list.remove(i);
            ServerLevel level = player.serverLevel();
            long now = level.getGameTime();
            ServerLevel home = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(task.getString("D"))));
            if (home == null) home = level;
            VillageStanding.change(home, player.getUUID(), new BlockPos(task.getInt("AX"), task.getInt("AY"), task.getInt("AZ")), -2);
            if (level.getEntity(villagerId) instanceof AbstractVillager villager) {
                setNext(villager, now + DECLINED_COOLDOWN[VillagerOpinions.opinionOf(villager) - VillagerOpinions.MIN]);
            }
            player.displayClientMessage(Lang.tr("favor.wolfwalkers.abandoned", "-2"), true);
            FavorMarkers.refresh(player);
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- the giver dies: the errand dies with it
    /**
     * Removes every errand that this villager gave, from every player that carries one. Nothing is held against the player
     * (no standing penalty: it is not their doing) and the other errands are left alone. Returns how many were removed.
     */
    private static int cancelGivenBy(ServerPlayer player, UUID giver) {
        ListTag list = tasks(player);
        int removed = 0;
        for (int i = list.size() - 1; i >= 0; i--) {
            CompoundTag task = list.getCompound(i);
            if (task.hasUUID("V") && task.getUUID("V").equals(giver)) {
                list.remove(i);
                removed++;
            }
        }
        if (removed > 0) {
            player.displayClientMessage(Lang.tr("favor.wolfwalkers.giver_died"), true);
            FavorMarkers.refresh(player);          // the "?" / "!" over its head is gone with it
            QuestListPacket.send(player);          // and the "My errands" list the client may have open is brought up to date
        }
        return removed;
    }

    /**
     * Any death of a villager or wolfwalker (a raid, a monster, a fall, the player...) cancels the errands it gave. Runs last, so a
     * death some other mod cancels does not count. The death is also written down, so a player who was offline loses the errand
     * the next time they log in.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGiverDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof AbstractVillager villager) || !(villager.level() instanceof ServerLevel level)) return;
        if (villager instanceof Villager human && WolfwalkerRaid.isRaider(human)) return;     // raiders never give errands
        UUID id = villager.getUUID();
        VillageKeeperData.get(level.getServer().overworld()).addFallenGiver(id);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) cancelGivenBy(player, id);
    }

    /** A player who was away when the giver died finds the errand gone when they come back. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        VillageKeeperData data = VillageKeeperData.get(player.server.overworld());
        ListTag list = tasks(player);
        if (list.isEmpty()) return;
        List<UUID> dead = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag task = list.getCompound(i);
            if (task.hasUUID("V") && data.isFallenGiver(task.getUUID("V"))) dead.add(task.getUUID("V"));
        }
        for (UUID giver : dead) cancelGivenBy(player, giver);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        CompoundTag old = event.getOriginal().getPersistentData();
        if (old.contains(TASKS, Tag.TAG_LIST)) {
            event.getEntity().getPersistentData().put(TASKS, old.get(TASKS).copy());   // errands survive dying
        }
    }

    // ---------------------------------------------------------------- the button: "Can I help you?"
    /** What a villager answers when the player offers to help: a new errand, a reminder, a thank-you, or a no. */
    public static Reply handle(ServerPlayer player, AbstractVillager villager) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        RandomSource random = villager.getRandom();
        int opinion = VillagerOpinions.opinionOf(villager);
        int index = opinion - VillagerOpinions.MIN;
        String village = VillageStanding.villageKey(level, villager.blockPosition());
        VillageStanding book = VillageStanding.get(level);
        int standing = book.value(player.getUUID(), village, now);
        prune(player, now);

        CompoundTag task = findTask(player, villager);
        if (task != null) {
            if (now > task.getLong("E")) {
                removeTask(player, task);
                book.add(player.getUUID(), village, -2, now);
                setNext(villager, now + DECLINED_COOLDOWN[index]);
                return new Reply(Lang.tr("favor.wolfwalkers.expired." + random.nextInt(EXPIRED_LINES)), SoundEvents.VILLAGER_NO);
            }
            return report(level, player, villager, task, village, opinion);
        }

        if (now < villager.getPersistentData().getLong(NEXT_ASK)) {
            return new Reply(Lang.tr("favor.wolfwalkers.later." + random.nextInt(LATER_LINES)), SoundEvents.VILLAGER_AMBIENT);
        }
        if (tasks(player).size() >= MAX_TASKS) {
            return new Reply(Lang.tr("favor.wolfwalkers.busy"), SoundEvents.VILLAGER_AMBIENT);
        }
        if (VillageStanding.tier(standing) == 0 && opinion <= 0) {
            setNext(villager, now + DECLINED_COOLDOWN[index]);
            return new Reply(Lang.tr("favor.wolfwalkers.outcast." + random.nextInt(OUTCAST_LINES)), SoundEvents.VILLAGER_NO);
        }
        CompoundTag created = offerRoll(villager, player, now) < willingness(villager, opinion, standing, ModEffects.isWolf(player), now)
                ? createTask(level, villager, random, now) : null;
        if (created == null) {
            setNext(villager, now + DECLINED_COOLDOWN[index]);
            return new Reply(Lang.tr("favor.wolfwalkers.no." + index + "." + random.nextInt(DECLINE_LINES)),
                    opinion <= VillagerOpinions.MIN ? SoundEvents.VILLAGER_NO : SoundEvents.VILLAGER_AMBIENT);
        }
        tasks(player).add(created);
        MutableComponent line = Component.empty()
                .append(Lang.tr("favor.wolfwalkers.intro." + index + "." + random.nextInt(INTRO_LINES)))
                .append(" ")
                .append(describe(created, random));
        return new Reply(line, SoundEvents.VILLAGER_YES);
    }

    /** The chance (0..1) that this villager has something to ask of this player now. */
    private static float willingness(AbstractVillager villager, int opinion, int standing, boolean wolf, long now) {
        float chance = BASE_CHANCE[opinion - VillagerOpinions.MIN] + standing * 0.003F;
        // a village that adores you asks for your help far more often; one that despises you hardly does
        if (VillageStanding.isAdored(standing)) chance += 0.15F;
        else if (VillageStanding.isHated(standing)) chance -= 0.25F;
        chance += Math.min(0.10F, trustPoints(villager, opinion, now) * 0.02F);
        if (wolf && opinion < 0) chance *= 0.5F;
        return Math.max(0.03F, Math.min(opinion <= VillagerOpinions.MIN ? 0.40F : 0.97F, chance));
    }

    private static void setNext(AbstractVillager villager, long when) {
        villager.getPersistentData().putLong(NEXT_ASK, when);
    }

    // ---------------------------------------------------------------- the marker over the villager's head
    /**
     * The dice of "does this villager have something to ask this player?" (0..1, compared with {@link #willingness}).
     * They are not thrown when the button is pressed but worked out from the villager, the player, the current five-minute
     * window and the villager's last "not yet" time, so the marker over its head and the button always agree: a villager
     * that shows a "!" really does have a favour for you, and one that does not will say no. After a no (or a favour
     * done) the cooldown changes the seed, and the window changes it again every five minutes, so nobody is stuck on a
     * single answer. Pure arithmetic: it changes nothing.
     */
    private static float offerRoll(AbstractVillager villager, ServerPlayer player, long now) {
        UUID v = villager.getUUID(), p = player.getUUID();
        long h = v.getMostSignificantBits() * 0x9E3779B97F4A7C15L ^ v.getLeastSignificantBits()
                ^ p.getLeastSignificantBits() * 0xC2B2AE3D27D4EB4FL
                ^ (now / OFFER_WINDOW) * 0x165667B19E3779F9L
                ^ villager.getPersistentData().getLong(NEXT_ASK);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return (h >>> 40) / (float) (1L << 24);
    }

    /**
     * What the villager should show over its head for this player: {@link #MARK_READY} if an errand it gave you can be
     * handed in right now (items in your bag, prey hunted, message delivered), {@link #MARK_OFFER} if it would give you
     * a new one when asked, {@link #MARK_NONE} otherwise (children, scenery, sleepers, hostile ones that will not talk
     * to a wolf, villagers that said no or gave you something a moment ago, an errand still in progress or already
     * expired, or four errands carried already). Same rules as {@link #handle}, without doing anything.
     */
    public static int marker(ServerLevel level, ServerPlayer player, AbstractVillager villager) {
        if (!villager.isAlive() || villager.isBaby() || villager.isSleeping() || VillagerOpinions.isScenery(villager)) {
            return MARK_NONE;
        }
        long now = level.getGameTime();
        int opinion = VillagerOpinions.opinionOf(villager);
        boolean wolf = ModEffects.isWolf(player);
        if (wolf && opinion <= VillagerOpinions.MIN) return MARK_NONE;           // it will not even open the conversation
        prune(player, now);
        CompoundTag task = findTask(player, villager);
        if (task != null && readyToHandIn(player, task, now)) return MARK_READY;          // "!": hand it in
        if (pendingMessageFrom(player, villager) != null) return MARK_MESSAGE;           // envelope: a message for this villager
        if (task != null) return MARK_NONE;
        if (now < villager.getPersistentData().getLong(NEXT_ASK) || tasks(player).size() >= MAX_TASKS) return MARK_NONE;
        int standing = standing(level, player, villager);
        if (VillageStanding.tier(standing) == 0 && opinion <= 0) return MARK_NONE;
        return offerRoll(villager, player, now) < willingness(villager, opinion, standing, wolf, now) ? MARK_OFFER : MARK_NONE;
    }

    /** Can this errand be handed in now? (Not once it has expired: handing it in would only cost reputation.) */
    private static boolean readyToHandIn(ServerPlayer player, CompoundTag task, long now) {
        if (now > task.getLong("E")) return false;
        switch (task.getInt("K")) {
            case FETCH -> {
                Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(task.getString("I")));
                return item != null && item != Items.AIR && countItems(player, item) >= task.getInt("N");
            }
            case HUNT -> {
                return task.getInt("P") >= task.getInt("N");
            }
            default -> {
                return task.getBoolean("Done");
            }
        }
    }

    // ---------------------------------------------------------------- making an errand
    @Nullable
    private static CompoundTag createTask(ServerLevel level, AbstractVillager villager, RandomSource random, long now) {
        int roll = random.nextInt(10);          // 50% bring items, 30% hunt, 20% message
        if (roll >= 8) {
            CompoundTag message = messageTask(level, villager, random, now);
            if (message != null) return message;
        }
        if (roll >= 5 && level.getDifficulty() != Difficulty.PEACEFUL) return huntTask(level, villager, random, now);
        return fetchTask(level, villager, random, now);
    }

    private static CompoundTag baseTask(ServerLevel level, AbstractVillager villager, int kind, int value, long now) {
        CompoundTag task = new CompoundTag();
        task.putUUID("V", villager.getUUID());
        task.putString("VJ", VillagerTalk.jobOf(villager));      // for the errand list (the villager may be far away)
        task.putInt("K", kind);
        task.putInt("R", value);
        task.putLong("E", now + TASK_TIME);
        task.putString("D", level.dimension().location().toString());
        task.putInt("AX", villager.getBlockX());
        task.putInt("AY", villager.getBlockY());
        task.putInt("AZ", villager.getBlockZ());
        return task;
    }

    private static CompoundTag fetchTask(ServerLevel level, AbstractVillager villager, RandomSource random, long now) {
        List<Want> wants = random.nextInt(3) == 0 ? commonWants() : wantsOf(VillagerTalk.jobOf(villager));
        if (random.nextInt(4) == 0) wants = christmasWants();   // preparativos de Navidad
        Want want = wants.get(random.nextInt(wants.size()));
        CompoundTag task = baseTask(level, villager, FETCH, want.value(), now);
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(want.item());
        task.putString("I", id == null ? "minecraft:bread" : id.toString());
        task.putInt("N", want.min() + random.nextInt(want.max() - want.min() + 1));
        return task;
    }

    private static CompoundTag huntTask(ServerLevel level, AbstractVillager villager, RandomSource random, long now) {
        EntityType<?> prey;
        int count, value = 2;
        switch (random.nextInt(9)) {
            case 0 -> { prey = EntityType.ZOMBIE; count = 3 + random.nextInt(3); }
            case 1 -> { prey = EntityType.SKELETON; count = 2 + random.nextInt(3); }
            case 2 -> { prey = EntityType.SPIDER; count = 2 + random.nextInt(3); }
            case 3 -> { prey = EntityType.CREEPER; count = 1 + random.nextInt(3); value = 3; }
            case 4 -> { prey = EntityType.DROWNED; count = 2 + random.nextInt(3); }
            case 5 -> { prey = EntityType.HUSK; count = 2 + random.nextInt(3); }
            case 6 -> { prey = EntityType.STRAY; count = 2 + random.nextInt(2); }
            case 7 -> { prey = EntityType.CAVE_SPIDER; count = 2 + random.nextInt(3); }
            default -> { prey = EntityType.WITCH; count = 1 + random.nextInt(2); value = 3; }
        }
        CompoundTag task = baseTask(level, villager, HUNT, value, now);
        task.putString("I", EntityType.getKey(prey).toString());
        task.putInt("N", count);
        task.putInt("P", 0);
        return task;
    }

    /** A message for a neighbour at least ten blocks away (adult, awake or not), or null if nobody is around. */
    @Nullable
    private static CompoundTag messageTask(ServerLevel level, AbstractVillager villager, RandomSource random, long now) {
        List<AbstractVillager> neighbours = level.getEntitiesOfClass(AbstractVillager.class, villager.getBoundingBox().inflate(40.0D, 12.0D, 40.0D),
                n -> n != villager && VillagerTalk.isCommunity(n) && !n.isBaby() && !VillagerOpinions.isDecoration(n)
                        && n.distanceToSqr(villager) > 100.0D);
        if (neighbours.isEmpty()) return null;
        AbstractVillager target = neighbours.get(random.nextInt(neighbours.size()));
        double dx = target.getX() - villager.getX(), dz = target.getZ() - villager.getZ();
        CompoundTag task = baseTask(level, villager, MESSAGE, 2, now);
        task.putUUID("X", target.getUUID());
        task.putInt("TX", target.getBlockX());       // where the neighbour was (for the errand list; it may wander off)
        task.putInt("TY", target.getBlockY());
        task.putInt("TZ", target.getBlockZ());
        task.putString("J", VillagerTalk.jobOf(target));
        task.putString("DIR", Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? "east" : "west") : (dz > 0 ? "south" : "north"));
        task.putInt("DIST", (int) Math.max(10L, Math.round(Math.sqrt(dx * dx + dz * dz) / 5.0D) * 5L));
        task.putBoolean("Done", false);
        return task;
    }

    /** The villager's words for a new errand. */
    private static Component describe(CompoundTag task, RandomSource random) {
        return switch (task.getInt("K")) {
            case FETCH -> Lang.tr("favor.wolfwalkers.fetch.ask." + random.nextInt(FETCH_ASK_LINES),
                    task.getInt("N"), itemName(task));
            case HUNT -> Lang.tr("favor.wolfwalkers.hunt.ask." + random.nextInt(HUNT_ASK_LINES),
                    task.getInt("N"), preyName(task));
            default -> Lang.tr("favor.wolfwalkers.message.ask." + random.nextInt(MESSAGE_ASK_LINES),
                    jobName(task), direction(task), task.getInt("DIST"));
        };
    }

    private static Component itemName(CompoundTag task) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(task.getString("I")));
        return item == null ? Component.literal("?") : item.getDescription();
    }

    private static Component preyName(CompoundTag task) {
        return EntityType.byString(task.getString("I")).map(EntityType::getDescription).orElse(Component.literal("?"));
    }

    private static Component jobName(CompoundTag task) {
        return VillagerTalk.jobName(task.getString("J"));
    }

    private static Component direction(CompoundTag task) {
        return Lang.tr("favor.wolfwalkers.dir." + task.getString("DIR"));
    }

    // ---------------------------------------------------------------- handing in
    /** The player pressed the button again with an errand in progress: it is done, or the villager reminds them what is left. */
    private static Reply report(ServerLevel level, ServerPlayer player, AbstractVillager villager, CompoundTag task,
                                String village, int opinion) {
        RandomSource random = villager.getRandom();
        switch (task.getInt("K")) {
            case FETCH -> {
                Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(task.getString("I")));
                if (item == null || item == Items.AIR) {            // an item that no longer exists: nothing to ask for
                    removeTask(player, task);
                    return new Reply(Lang.tr("favor.wolfwalkers.later.0"), SoundEvents.VILLAGER_AMBIENT);
                }
                int need = task.getInt("N");
                int have = countItems(player, item);
                if (have < need) {
                    return new Reply(Lang.tr("favor.wolfwalkers.fetch.remind." + random.nextInt(FETCH_REMIND_LINES),
                            need, item.getDescription(), have), SoundEvents.VILLAGER_AMBIENT);
                }
                takeItems(player, item, need);
                return complete(level, player, villager, task, village, opinion);
            }
            case HUNT -> {
                int left = task.getInt("N") - task.getInt("P");
                if (left > 0) {
                    return new Reply(Lang.tr("favor.wolfwalkers.hunt.remind." + random.nextInt(HUNT_REMIND_LINES),
                            left, preyName(task)), SoundEvents.VILLAGER_AMBIENT);
                }
                return complete(level, player, villager, task, village, opinion);
            }
            default -> {
                if (task.getBoolean("Done")) return complete(level, player, villager, task, village, opinion);
                return new Reply(Lang.tr("favor.wolfwalkers.message.remind.0", jobName(task), direction(task)),
                        SoundEvents.VILLAGER_AMBIENT);
            }
        }
    }

    private static int countItems(ServerPlayer player, Item item) {
        return player.getInventory().clearOrCountMatchingItems(s -> s.is(item), 0, player.inventoryMenu.getCraftSlots());
    }

    private static void takeItems(ServerPlayer player, Item item, int count) {
        player.getInventory().clearOrCountMatchingItems(s -> s.is(item), count, player.inventoryMenu.getCraftSlots());
        player.containerMenu.broadcastChanges();
        player.inventoryMenu.slotsChanged(player.getInventory());
    }

    /** The errand is done: standing, trust, a gift, a discount, maybe a kinder opinion, maybe word getting around. */
    private static Reply complete(ServerLevel level, ServerPlayer player, AbstractVillager villager, CompoundTag task,
                                  String village, int opinion) {
        RandomSource random = villager.getRandom();
        long now = level.getGameTime();
        int index = opinion - VillagerOpinions.MIN;
        int value = Math.max(1, task.getInt("R"));
        removeTask(player, task);

        int gained = 4 * value;
        int standing = VillageStanding.get(level).add(player.getUUID(), village, gained, now);
        // only vanilla villagers change their mind about wolves (and preachers never do)
        boolean fixed = !(villager instanceof Villager human) || VillagerOpinions.preacherOf(human) != Preacher.NONE;
        int newOpinion = fixed ? opinion : addTrust(villager, opinion, value, standing, now);
        goodwill(villager, player, 10 * value);
        int emeralds = giveEmeralds(player, opinion, value, random);
        boolean spread = spreadWord(level, villager, standing, random);
        setNext(villager, now + DONE_COOLDOWN[index]);

        player.displayClientMessage(emeralds > 0
                ? Lang.tr("favor.wolfwalkers.reward", "+" + gained, emeralds)
                : Lang.tr("favor.wolfwalkers.reward.none", "+" + gained), true);
        if (spread) player.sendSystemMessage(Lang.tr("favor.wolfwalkers.spread"));

        MutableComponent line = Component.empty()
                .append(Lang.tr("favor.wolfwalkers.thanks." + index + "." + random.nextInt(THANKS_LINES)));
        SoundEvent sound = opinion <= VillagerOpinions.MIN ? SoundEvents.VILLAGER_AMBIENT : SoundEvents.VILLAGER_YES;
        if (newOpinion > opinion) {
            line.append(" ").append(Lang.tr("favor.wolfwalkers.softened." + (newOpinion - VillagerOpinions.MIN)));
            sound = SoundEvents.VILLAGER_CELEBRATE;
            level.sendParticles(ParticleTypes.HEART, villager.getX(), villager.getEyeY() + 0.4D, villager.getZ(),
                    5, 0.3D, 0.2D, 0.3D, 0.0D);
        } else {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, villager.getX(), villager.getEyeY() + 0.3D, villager.getZ(),
                    4, 0.3D, 0.2D, 0.3D, 0.0D);
        }
        return new Reply(line, sound);
    }

    /** The lasting discount of a favour: a gossip for a vanilla villager, remembered goodwill for a wolfwalker. */
    static void goodwill(AbstractVillager person, ServerPlayer player, int amount) {
        if (person instanceof Villager villager) {
            villager.getGossips().add(player.getUUID(), GossipType.MINOR_POSITIVE, amount);
        } else if (person instanceof WolfwalkerNpc npc) {
            npc.addGoodwill(player.getUUID(), amount);
        }
    }

    /** Hostile villagers give nothing, wary ones sometimes one emerald, the rest as many as the errand was worth. */
    private static int giveEmeralds(ServerPlayer player, int opinion, int value, RandomSource random) {
        int count = opinion <= VillagerOpinions.MIN ? 0 : opinion == -1 ? (random.nextBoolean() ? 1 : 0) : value;
        if (count > 0) {
            ItemStack stack = new ItemStack(Items.EMERALD, count);
            if (!player.getInventory().add(stack)) player.drop(stack, false);
        }
        return count;
    }

    // ---------------------------------------------------------------- trust and opinion
    /** Trust points of this villager (the hostile and the wary lose them with time: a point a day, or every two). */
    private static int trustPoints(AbstractVillager villager, int opinion, long now) {
        CompoundTag data = villager.getPersistentData();
        int points = data.getInt(TRUST);
        if (points > 0 && opinion <= -1) {
            long period = opinion <= VillagerOpinions.MIN ? 24000L : 48000L;
            points = (int) Math.max(0L, points - Math.max(0L, now - data.getLong(TRUST_TIME)) / period);
        }
        return points;
    }

    /**
     * Adds the trust of one errand and, if that reaches the threshold (and the standing is high enough), lifts the
     * opinion one step. Whoever stands well in the village earns trust faster, whoever stands badly slower.
     * Returns the opinion after that.
     */
    private static int addTrust(AbstractVillager villager, int opinion, int value, int standing, long now) {
        int gain = standing >= 40 ? value + (value + 1) / 2 : standing <= -10 ? Math.max(1, value / 2) : value;
        int index = opinion - VillagerOpinions.MIN;
        int points = Math.min(2 * Math.max(1, TRUST_NEEDED[index]), trustPoints(villager, opinion, now) + gain);
        int result = opinion;
        if (opinion < VillagerOpinions.MAX && points >= TRUST_NEEDED[index] && standing >= TRUST_MIN_STANDING[index]) {
            result = opinion + 1;
            VillagerOpinions.setOpinion((Villager) villager, result);   // never reached by a wolfwalker (see complete)
            points = 0;
        }
        CompoundTag data = villager.getPersistentData();
        data.putInt(TRUST, points);
        data.putLong(TRUST_TIME, now);
        return result;
    }

    /**
     * With a standing of "esteemed" or better, the neighbours hear about it: up to two of them (30% each, 50% if you are
     * beloved) think a step better of wolfwalkers. Only as far as "friendly", and never the hostile ones.
     */
    private static boolean spreadWord(ServerLevel level, AbstractVillager source, int standing, RandomSource random) {
        int tier = VillageStanding.tier(standing);
        if (tier < 4) return false;
        float chance = tier >= 5 ? 0.5F : 0.3F;
        int moved = 0;
        for (Villager neighbour : level.getEntitiesOfClass(Villager.class, source.getBoundingBox().inflate(16.0D, 6.0D, 16.0D),
                v -> v != source && v.isAlive() && !v.isBaby() && !VillagerOpinions.isDecoration(v)
                        && VillagerOpinions.preacherOf(v) == Preacher.NONE)) {
            if (moved >= 2) break;
            int theirs = VillagerOpinions.opinionOf(neighbour);
            if (theirs < -1 || theirs >= 1 || random.nextFloat() >= chance) continue;
            VillagerOpinions.setOpinion(neighbour, theirs + 1);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, neighbour.getX(), neighbour.getEyeY() + 0.3D, neighbour.getZ(),
                    3, 0.25D, 0.15D, 0.25D, 0.0D);
            moved++;
        }
        return moved > 0;
    }

    /**
     * The job of the villager that sent a message the player still has to deliver to THIS villager (a message errand,
     * not delivered, not expired), or null. The target shows an envelope over its head and a "Message from ..." button.
     */
    @Nullable
    public static String pendingMessageFrom(ServerPlayer player, AbstractVillager villager) {
        ListTag list = tasks(player);
        long now = player.serverLevel().getGameTime();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag task = list.getCompound(i);
            if (task.getInt("K") == MESSAGE && !task.getBoolean("Done") && task.hasUUID("X")
                    && task.getUUID("X").equals(villager.getUUID()) && now <= task.getLong("E")) {
                return task.contains("VJ") ? task.getString("VJ") : "none";
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- the message arrives
    /**
     * The player starts talking to a villager. If it is the neighbour of a message errand, the message is delivered: it
     * answers, the errand is marked as ready to hand in, and the player has to go back. Null when nothing happens.
     */
    @Nullable
    public static Reply onMeet(ServerPlayer player, AbstractVillager villager) {
        ListTag list = tasks(player);
        long now = player.serverLevel().getGameTime();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag task = list.getCompound(i);
            if (task.getInt("K") != MESSAGE || task.getBoolean("Done") || !task.hasUUID("X")
                    || !task.getUUID("X").equals(villager.getUUID()) || now > task.getLong("E")) continue;
            task.putBoolean("Done", true);
            FavorMarkers.refresh(player);                 // the giver shows its "!" at once
            ServerLevel level = player.serverLevel();
            VillageStanding.change(level, player.getUUID(), villager.blockPosition(), 2);
            goodwill(villager, player, 8);
            player.displayClientMessage(Lang.tr("favor.wolfwalkers.message_done"), true);
            RandomSource random = villager.getRandom();
            Component line = VillagerOpinions.opinionOf(villager) < 0
                    ? Lang.tr("favor.wolfwalkers.message.reply.cold")
                    : Lang.tr("favor.wolfwalkers.message.reply." + random.nextInt(MESSAGE_REPLY_LINES));
            return new Reply(line, SoundEvents.VILLAGER_YES);
        }
        return null;
    }

    // ---------------------------------------------------------------- hunting
    private static void huntProgress(ServerPlayer player, LivingEntity dead) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(TASKS, Tag.TAG_LIST) || data.getList(TASKS, Tag.TAG_COMPOUND).isEmpty()) return;
        ListTag list = tasks(player);
        long now = player.serverLevel().getGameTime();
        String prey = EntityType.getKey(dead.getType()).toString();
        String dimension = player.level().dimension().location().toString();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag task = list.getCompound(i);
            if (task.getInt("K") != HUNT || task.getInt("P") >= task.getInt("N") || now > task.getLong("E")
                    || !task.getString("I").equals(prey) || !task.getString("D").equals(dimension)
                    || dead.distanceToSqr(task.getInt("AX"), task.getInt("AY"), task.getInt("AZ")) > HUNT_RADIUS * HUNT_RADIUS) {
                continue;
            }
            int done = task.getInt("P") + 1;
            task.putInt("P", done);
            player.displayClientMessage(done >= task.getInt("N")
                    ? Lang.tr("favor.wolfwalkers.hunt_done")
                    : Lang.tr("favor.wolfwalkers.progress", done, task.getInt("N"), preyName(task)), true);
            if (done >= task.getInt("N")) FavorMarkers.refresh(player);       // the "!" shows up at once
        }
    }

    // ---------------------------------------------------------------- what the village thinks of what you do
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof AbstractVillager villager) || !VillagerTalk.isCommunity(villager)
                || villager.level().isClientSide) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player.isCreative()) return;
        if (VillagerOpinions.isDecoration(villager)) return;           // scenery and raiders are not "the village"
        CompoundTag data = villager.getPersistentData();
        long now = villager.level().getGameTime();
        if (now - data.getLong(OFFENDED) < OFFENCE_GAP) return;
        data.putLong(OFFENDED, now);
        offend(player, villager, -3, 0.35F);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (dead instanceof AbstractVillager villager && VillagerTalk.isCommunity(villager)) {
            if (!player.isCreative() && !VillagerOpinions.isDecoration(villager)) offend(player, villager, -15, 0.6F);
        } else if (dead instanceof IronGolem golem) {
            // a golem that was after you is self-defence; a player-built one is not "the village's"
            if (!player.isCreative() && !golem.isPlayerCreated() && golem.getTarget() != player && player.level() instanceof ServerLevel level) {
                String village = VillageStanding.villageKey(level, golem.blockPosition());
                VillageStanding.get(level).add(player.getUUID(), village, -10, level.getGameTime());
                player.displayClientMessage(Lang.tr("favor.wolfwalkers.standing.change", "-10"), true);
            }
        } else if (dead instanceof Monster) {
            huntProgress(player, dead);
        }
    }

    /**
     * Standing falls, and the victim forgets what trust it had in you. If you were in wolf form, the neighbours who saw
     * it may start thinking that wolfwalkers are violent: each has {@code badName} chance of thinking one step worse.
     */
    private static void offend(ServerPlayer player, AbstractVillager victim, int penalty, float badName) {
        if (!(victim.level() instanceof ServerLevel level)) return;
        VillageStanding.change(level, player.getUUID(), victim.blockPosition(), penalty);
        victim.getPersistentData().putInt(TRUST, 0);
        if (victim instanceof WolfwalkerNpc npc) npc.clearGoodwill(player.getUUID());
        WolfFury.provoke(player, level, victim.blockPosition());
        player.displayClientMessage(Lang.tr("favor.wolfwalkers.standing.change", String.valueOf(penalty)), true);
        if (!ModEffects.isWolf(player)) return;
        boolean any = false;
        RandomSource random = victim.getRandom();
        for (Villager witness : level.getEntitiesOfClass(Villager.class, victim.getBoundingBox().inflate(16.0D, 6.0D, 16.0D),
                v -> v != victim && v.isAlive() && !v.isBaby() && !VillagerOpinions.isDecoration(v)
                        && VillagerOpinions.preacherOf(v) == Preacher.NONE)) {
            int theirs = VillagerOpinions.opinionOf(witness);
            if (theirs <= VillagerOpinions.MIN || random.nextFloat() >= badName) continue;
            VillagerOpinions.setOpinion(witness, theirs - 1);
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, witness.getX(), witness.getEyeY() + 0.3D, witness.getZ(),
                    3, 0.25D, 0.15D, 0.25D, 0.0D);
            any = true;
        }
        if (any) player.sendSystemMessage(Lang.tr("favor.wolfwalkers.bad_name"));
    }
}
