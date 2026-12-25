package com.example.wolfwalkers.christmas;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.chess.ChessSeats;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.trader.Traveler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.List;

/** La vida de las fiestas (solo servidor): reuniones, villancicos, campanas, teatro, relatos y regalos. */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class ChristmasEvents {
    private static final String GIFT_DAY = "WwYuleGift";
    private static final String PLAY_DAY = "WwYulePlay";
    private static final int MUMMING_LINES = 6, WREN_LINES = 3;

    private ChristmasEvents() { }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 20 != 0) return;
        MinecraftServer server = event.getServer();
        ChristmasVillages data = ChristmasVillages.get(server);
        ServerLevel level = server.overworld();
        int second = server.getTickCount() / 20;
        List<Long> done = new ArrayList<>();                     // dos jugadores en la misma aldea: una sola vez
        for (ServerPlayer player : level.players()) {
            Long village = data.villages.isEmpty() ? null : ChristmasDecorator.knownVillage(data, player.blockPosition());
            if (village == null) {
                if (second % 5 != 0) continue;                   // buscar campanas es lo único caro
                BlockPos found = findVillage(level, player.blockPosition());
                if (found == null) continue;
                village = ChristmasDecorator.knownVillage(data, found);
                if (village == null) {
                    ChristmasDecorator.decorate(level, data, found);
                    continue;
                }
            }
            if (done.contains(village)) continue;
            done.add(village);
            celebrate(level, player, data, village, second);
        }
    }

    /** La campana de la aldea; las aldeas Wolfwalker sin campana cuentan si hay al menos tres habitantes. */
    private static BlockPos findVillage(ServerLevel level, BlockPos around) {
        BlockPos bell = level.getPoiManager().findClosest(h -> h.is(PoiTypes.MEETING), around, 48,
                PoiManager.Occupancy.ANY).orElse(null);
        if (bell != null) return bell;
        List<WolfwalkerNpc> pack = level.getEntitiesOfClass(WolfwalkerNpc.class, new AABB(around).inflate(24, 8, 24),
                n -> !n.isNoAi() && !(n instanceof Traveler));
        return pack.size() >= 3 ? pack.get(0).blockPosition() : null;
    }

    private static void celebrate(ServerLevel level, ServerPlayer player, ChristmasVillages data, long village, int second) {
        BlockPos center = BlockPos.of(village);
        BlockPos hearth = BlockPos.of(data.villages.get(village));
        if (!level.isLoaded(hearth)) return;
        long time = level.getDayTime() % 24000L;
        RandomSource random = level.random;

        if (level.getBiome(hearth).value().coldEnoughToSnow(hearth)) {
            level.sendParticles(player, ParticleTypes.SNOWFLAKE, false, player.getX(), player.getY() + 5, player.getZ(),
                    25, 8.0D, 2.0D, 8.0D, 0.01D);
        }
        // campanas: cada mañana
        if (inSecond(time, 1000L)) {
            play(level, center, ChristmasContent.CHURCH_BELLS.get(), 3.0F);
        }
        if (time < 11500L || time > 14000L) return;              // la velada

        List<AbstractVillager> people = level.getEntitiesOfClass(AbstractVillager.class, new AABB(hearth).inflate(32, 8, 32),
                v -> available(v));
        for (AbstractVillager v : people) gather(v, hearth, random);
        if (second % 90 == 0) {
            SoundEvent carol = switch (random.nextInt(3)) {
                case 0 -> ChristmasContent.CAROL_HARP.get();
                case 1 -> ChristmasContent.CAROL_FIDDLE.get();
                default -> ChristmasContent.CAROL_FLUTE.get();
            };
            play(level, hearth, carol, 2.0F);
        }
        if (second % 20 == 10) play(level, hearth, ChristmasContent.HEARTH_CHATTER.get(), 1.0F);
        if (people.isEmpty()) return;

        AbstractVillager speaker = people.get(random.nextInt(people.size()));
        if (second % 8 == 0 && people.size() > 1) {              // se ofrecen comida unos a otros
            speaker.swing(InteractionHand.MAIN_HAND);
            level.sendParticles(ParticleTypes.HEART, speaker.getX(), speaker.getEyeY() + 0.4D, speaker.getZ(), 1, 0, 0, 0, 0);
        }
        if (second % 60 == 30) {                                 // un relato junto al fuego
            say(level, hearth, speaker, "christmas.wolfwalkers.tale." + random.nextInt(FestiveBlock.TALES));
        }
        perform(level, center, hearth, people);
    }

    /**
     * La función de los mimos o la del reyezuelo, alternando cada día: una frase cada tres segundos, turnándose los actores,
     * una vez por aldea y día. El progreso se guarda en el primer actor elegido.
     */
    private static void perform(ServerLevel level, BlockPos center, BlockPos hearth, List<AbstractVillager> people) {
        long today = level.getDayTime() / 24000L;
        boolean wren = today % 2 == 1;
        String key = PLAY_DAY + center.asLong();
        var store = level.getServer().overworld().getDataStorage();
        PlayLog log = store.computeIfAbsent(PlayLog::load, PlayLog::new, "wolfwalkers_christmas_play");
        long saved = log.tag.getLong(key + "D");
        int line = saved == today + 1 ? log.tag.getInt(key + "L") : 0;
        int total = wren ? WREN_LINES : MUMMING_LINES;
        if (line >= total || level.getServer().getTickCount() % 60 != 0) return;
        AbstractVillager actor = people.get(line % Math.min(3, people.size()));
        actor.swing(InteractionHand.MAIN_HAND);
        say(level, hearth, actor, "christmas.wolfwalkers." + (wren ? "wren." : "mumming.") + line);
        level.sendParticles(ParticleTypes.NOTE, actor.getX(), actor.getEyeY() + 0.5D, actor.getZ(), 2, 0.2D, 0.1D, 0.2D, 1.0D);
        log.tag.putLong(key + "D", today + 1);                   // +1: el día 0 no se confunde con "nunca"
        log.tag.putInt(key + "L", line + 1);
        log.setDirty();
    }

    private static boolean available(AbstractVillager v) {
        if (v.isNoAi() || v.isSleeping() || v.isTrading() || v instanceof Traveler || ChessSeats.isSeated(v)) return false;
        if (v instanceof WolfwalkerNpc npc) return !npc.isWolfForm() && npc.getTarget() == null;
        return v.getLastHurtByMob() == null;
    }

    private static void gather(AbstractVillager v, BlockPos hearth, RandomSource random) {
        if (v.blockPosition().distSqr(hearth) < 25.0D) {
            v.getLookControl().setLookAt(hearth.getX() + 0.5D, hearth.getY() + 0.5D, hearth.getZ() + 0.5D);
            return;
        }
        BlockPos spot = hearth.offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
        if (v instanceof Villager) {
            v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(spot, 0.5F, 2));
        } else {
            v.getNavigation().moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, 0.45D);
        }
    }

    private static boolean inSecond(long time, long mark) {
        return time >= mark && time < mark + 20;
    }

    private static void play(ServerLevel level, BlockPos pos, SoundEvent sound, float volume) {
        level.playSound(null, pos, sound, SoundSource.RECORDS, volume, 1.0F);
    }

    private static void say(ServerLevel level, BlockPos hearth, AbstractVillager speaker, String key) {
        Component line = Component.literal("<").append(speaker.getDisplayName()).append("> ").append(Component.translatable(key));
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().distSqr(hearth) < 16 * 16) p.sendSystemMessage(line);
        }
    }

    // ---------------------------------------------------------------- intercambio de regalos
    /** Agachado y con comida de fiesta en la mano: se la regalas y te corresponde (una vez al día por aldeano). */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onGift(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getEntity().isShiftKeyDown()) return;
        if (!(event.getTarget() instanceof AbstractVillager villager) || villager.isNoAi()) return;
        ItemStack held = event.getEntity().getMainHandItem();
        if (!isFestiveFood(held.getItem())) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();
        long today = level.getDayTime() / 24000L + 1;
        if (villager.getPersistentData().getLong(GIFT_DAY) == today) return;   // ya regalado: se abre la conversación
        villager.getPersistentData().putLong(GIFT_DAY, today);
        if (!player.getAbilities().instabuild) held.shrink(1);
        List<Item> gifts = List.of(ChristmasContent.OAT_BREAD.get(), ChristmasContent.HAZELNUT.get(),
                ChristmasContent.WALNUT.get(), ChristmasContent.DRIED_FRUIT.get(), ChristmasContent.TURNIP.get(),
                ChristmasContent.CABBAGE.get(), ChristmasContent.STRAW_CROSS.get().asItem(),
                ChristmasContent.WOODEN_WREN.get().asItem());
        ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(gifts.get(level.random.nextInt(gifts.size()))));
        level.sendParticles(ParticleTypes.HEART, villager.getX(), villager.getEyeY() + 0.4D, villager.getZ(), 5, 0.3D, 0.2D, 0.3D, 0);
        player.displayClientMessage(Component.translatable("christmas.wolfwalkers.gift"), true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    private static boolean isFestiveFood(Item item) {
        return item == ChristmasContent.OAT_BREAD.get() || item == ChristmasContent.BARLEY_BREAD.get()
                || item == ChristmasContent.ROAST_GOOSE.get() || item == ChristmasContent.MEAT_PIE.get()
                || item == ChristmasContent.WALNUT.get() || item == ChristmasContent.HAZELNUT.get()
                || item == ChristmasContent.DRIED_FRUIT.get();
    }

    // ---------------------------------------------------------------- recolección
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.getPlayer().isCreative()) return;
        BlockState state = event.getState();
        Item drop = null;
        float chance = 0.05F;
        if (state.is(Blocks.OAK_LEAVES)) drop = ChristmasContent.HAZELNUT.get();
        else if (state.is(Blocks.DARK_OAK_LEAVES)) drop = ChristmasContent.WALNUT.get();
        else if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
            chance = 0.15F;
            if (state.is(Blocks.WHEAT)) drop = ChristmasContent.CABBAGE.get();
            else if (state.is(Blocks.BEETROOTS)) drop = ChristmasContent.TURNIP.get();
        }
        if (drop != null && level.random.nextFloat() < chance) {
            net.minecraft.world.level.block.Block.popResource((Level) level, event.getPos(), new ItemStack(drop));
        }
    }
}
