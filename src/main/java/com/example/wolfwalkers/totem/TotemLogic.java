package com.example.wolfwalkers.totem;

import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.network.TotemDataPacket;
import com.example.wolfwalkers.pack.WolfOrder;
import com.example.wolfwalkers.pack.WolfPackData;
import com.example.wolfwalkers.pack.WolfPackData.Pack;
import com.example.wolfwalkers.pack.WolfPackData.Progress;
import com.example.wolfwalkers.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

import java.util.Optional;
import java.util.UUID;

/** Rules of the Pack Totem: levels, which powers are active, the aura, claiming and calling back fallen wolves. */
public final class TotemLogic {
    public static final int MAX_WOLVES = 20;
    private static final long REVIVE_COOLDOWN = 12000L;        // 10 minutes
    private static final long REVIVE_COOLDOWN_MAX = 6000L;     // 5 minutes with the maximum power

    private TotemLogic() { }

    // ------------------------------------------------------------------ state
    /** Wolves of the player's pack that are alive (dead ones leave the pack), up to the cap of 20. */
    public static int wolves(ServerLevel level, UUID owner) {
        Pack pack = WolfPackData.get(level).packOfOwner(owner);
        return pack == null ? 0 : Math.min(MAX_WOLVES, pack.size());
    }

    public static int levelFor(int wolves) {
        return wolves <= 0 ? 0 : Math.min(5, (wolves - 1) / 4 + 1);
    }

    public static boolean isClaimed(Progress p, TotemPower power) {
        return (p.claimed & (1 << power.ordinal())) != 0;
    }

    /** Active = the pack is big enough right now and, if the power needs it, it was claimed. */
    public static boolean isActive(int level, Progress p, TotemPower power) {
        return level >= power.level && (!power.needsClaim || isClaimed(p, power));
    }

    public static long reviveCooldown(int level, Progress p) {
        return isActive(level, p, TotemPower.MAX) ? REVIVE_COOLDOWN_MAX : REVIVE_COOLDOWN;
    }

    public static long reviveLeft(ServerLevel level, int tier, Progress p) {
        if (p.lastRevive < 0) return 0;
        return Math.max(0, p.lastRevive + reviveCooldown(tier, p) - level.getGameTime());
    }

    // ------------------------------------------------------------------ the aura (once every 2 seconds)
    public static void pulse(ServerLevel level, BlockPos pos, UUID owner) {
        WolfPackData data = WolfPackData.get(level);
        int tier = levelFor(wolves(level, owner));
        if (tier == 0) return;
        Progress prog = data.progressOf(owner);
        double radius = isActive(tier, prog, TotemPower.MAX) ? 12.0D : 8.0D;

        int regen = -1;
        if (isActive(tier, prog, TotemPower.REGENERATION)) regen = 0;
        if (isActive(tier, prog, TotemPower.RECOVERY)) regen = 1;
        if (isActive(tier, prog, TotemPower.ADVANCED)) regen = 2;
        if (isActive(tier, prog, TotemPower.MAX)) regen = 3;
        boolean protection = isActive(tier, prog, TotemPower.PROTECTION);

        var box = new net.minecraft.world.phys.AABB(pos).inflate(radius);
        for (Player p : level.getEntitiesOfClass(Player.class, box, pl -> pl.isAlive() && !pl.isSpectator())) {
            if (regen >= 0) p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, regen, true, false, true));
            if (protection) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false, true));
        }
        Pack pack = data.packOfOwner(owner);
        if (pack != null) {
            boolean heal = isActive(tier, prog, TotemPower.RECOVERY);
            for (Wolf w : pack.loadedWolves()) {
                if (!w.isAlive() || w.distanceToSqr(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D) > 16.0D * 16.0D) continue;
                if (heal && w.getHealth() < w.getMaxHealth()) w.heal(1.0F);
                if (protection) w.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false));
            }
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D,
                2 + tier, 0.5D, 0.6D, 0.5D, 0.0D);
    }

    // ------------------------------------------------------------------ claiming a power
    public static void claim(ServerPlayer player, TotemPower power) {
        ServerLevel level = player.serverLevel();
        WolfPackData data = WolfPackData.get(level);
        Progress prog = data.progressOf(player.getUUID());
        int tier = levelFor(wolves(level, player.getUUID()));
        if (!power.needsClaim || tier < power.level || isClaimed(prog, power)) return;   // never twice
        prog.claimed |= 1 << power.ordinal();
        data.setDirty();
        int salves = power == TotemPower.PROTECTION ? 4 : power == TotemPower.MAX ? 8 : 0;   // one-time gift
        if (salves > 0) {
            ItemStack gift = new ItemStack(ModItems.HEALING_SALVE.get(), salves);
            if (!player.getInventory().add(gift)) player.drop(gift, false);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 0.8F);
        player.displayClientMessage(Component.translatable("message.wolfwalkers.totem.claimed",
                Component.translatable("totem.wolfwalkers.power." + power.key())), true);
    }

    // ------------------------------------------------------------------ calling back a fallen wolf
    public static void revive(ServerPlayer player, BlockPos totem) {
        ServerLevel level = player.serverLevel();
        WolfPackData data = WolfPackData.get(level);
        Progress prog = data.progressOf(player.getUUID());
        int tier = levelFor(wolves(level, player.getUUID()));
        if (!isActive(tier, prog, TotemPower.ADVANCED) || prog.fallen.isEmpty()) return;
        if (reviveLeft(level, tier, prog) > 0) return;
        if (wolves(level, player.getUUID()) >= MAX_WOLVES) {
            player.displayClientMessage(Component.translatable("message.wolfwalkers.totem.full"), true);
            return;
        }

        CompoundTag tag = prog.fallen.remove(prog.fallen.size() - 1);       // taken out first: it can never be used twice
        sanitize(tag, totem);
        Optional<Entity> created = EntityType.create(tag, level);
        if (created.isPresent() && created.get() instanceof Wolf wolf && level.addFreshEntity(wolf)) {
            prog.lastRevive = level.getGameTime();
            data.setDirty();
            level.sendParticles(ParticleTypes.END_ROD, totem.getX() + 0.5D, totem.getY() + 1.5D, totem.getZ() + 0.5D,
                    30, 0.4D, 0.6D, 0.4D, 0.02D);
            level.playSound(null, totem, SoundEvents.WOLF_HOWL, SoundSource.NEUTRAL, 1.0F, 1.2F);
            player.displayClientMessage(Component.translatable("message.wolfwalkers.totem.revived", wolf.getDisplayName()), true);
        } else {
            prog.fallen.add(tag);                                           // it did not work: nothing is lost
            data.setDirty();
        }
    }

    /** Makes the saved wolf a fresh one standing at the totem: new identity, full health, no leftovers of its death. */
    private static void sanitize(CompoundTag tag, BlockPos totem) {
        tag.putUUID("UUID", UUID.randomUUID());                              // a new entity: no clash with anything
        ListTag pos = new ListTag();
        pos.add(DoubleTag.valueOf(totem.getX() + 0.5D));
        pos.add(DoubleTag.valueOf(totem.getY() + 1.0D));
        pos.add(DoubleTag.valueOf(totem.getZ() + 0.5D));
        tag.put("Pos", pos);
        ListTag motion = new ListTag();
        for (int i = 0; i < 3; i++) motion.add(DoubleTag.valueOf(0.0D));
        tag.put("Motion", motion);
        tag.putFloat("Health", 20.0F);
        tag.putShort("DeathTime", (short) 0);
        tag.putShort("HurtTime", (short) 0);
        tag.putShort("Fire", (short) 0);
        tag.putFloat("FallDistance", 0.0F);
        tag.putBoolean("Sitting", false);
        tag.remove("HurtByTimestamp");
        if (tag.contains("ForgeData")) {
            CompoundTag forge = tag.getCompound("ForgeData");
            forge.remove("WwNeeds");        // starts with fresh needs
            forge.remove("WwAlert");
            forge.remove("WwOrder");        // follows its owner again
        }
    }

    // ------------------------------------------------------------------ data for the menu
    /** The wolves bound to this totem, in the order the menu lists them (the menu and the actions must agree on it). */
    private static java.util.List<java.util.Map.Entry<UUID, WolfPackData.Bound>> boundTo(Progress prog, BlockPos pos) {
        java.util.List<java.util.Map.Entry<UUID, WolfPackData.Bound>> list = new java.util.ArrayList<>();
        for (java.util.Map.Entry<UUID, WolfPackData.Bound> e : prog.bound.entrySet()) {
            if (e.getValue().totem == pos.asLong() && list.size() < MAX_WOLVES) list.add(e);
        }
        return list;
    }

    /** The wolf if it is loaded and alive right now (its record is refreshed on the way, so the menu is never stale). */
    @org.jetbrains.annotations.Nullable
    private static Wolf liveWolf(ServerLevel level, UUID id) {
        if (level.getEntity(id) instanceof Wolf wolf && wolf.isAlive()) {
            WolfBinding.snapshot(level, wolf);
            return wolf;
        }
        return null;
    }

    public static void sendData(ServerPlayer player, BlockPos pos, UUID owner, String ownerName) {
        ServerLevel level = player.serverLevel();
        int wolves = wolves(level, owner);
        int tier = levelFor(wolves);
        Progress prog = WolfPackData.get(level).progressOf(owner);
        long now = level.getGameTime();
        java.util.List<TotemDataPacket.WolfInfo> list = new java.util.ArrayList<>();
        for (java.util.Map.Entry<UUID, WolfPackData.Bound> entry : boundTo(prog, pos)) {
            Wolf live = liveWolf(level, entry.getKey());
            WolfPackData.Bound b = entry.getValue();
            int homeDistance = (int) Math.round(Math.sqrt(new BlockPos(b.x, b.y, b.z).distSqr(pos)));
            boolean atHome = homeDistance <= 6 && Math.abs(b.y - pos.getY()) <= 4;
            list.add(new TotemDataPacket.WolfInfo(b.name, Math.round(b.health * 100.0F / Math.max(1.0F, b.maxHealth)),
                    b.hunger, b.thirst, b.energy, b.company, live != null, b.x, b.y, b.z,
                    (int) Math.min(Integer.MAX_VALUE, Math.max(0L, (now - b.seen) / 20L)), homeDistance, atHome,
                    live == null ? -1 : WolfOrder.of(live).ordinal()));
        }
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new TotemDataPacket(pos, wolves, tier,
                prog.claimed, prog.fallen.size(), (int) Math.min(Integer.MAX_VALUE, reviveLeft(level, tier, prog)),
                owner.equals(player.getUUID()), ownerName, list));
    }

    // ------------------------------------------------------------------ locator
    private static final String[] COMPASS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};

    /** "N blocks to the NE, M above" from the player to a point: used in the chat line of the locator. */
    private static Component where(ServerPlayer player, int x, int y, int z) {
        double dx = x + 0.5D - player.getX(), dz = z + 0.5D - player.getZ();
        int meters = (int) Math.round(Math.sqrt(dx * dx + dz * dz + Math.pow(y - player.getY(), 2)));
        int idx = Math.floorMod((int) Math.round(Math.atan2(dx, -dz) / (Math.PI / 4.0D)), 8);
        int dy = (int) Math.round(y - player.getY());
        Component height = Math.abs(dy) < 3 ? Component.empty()
                : Component.translatable(dy > 0 ? "message.wolfwalkers.locate.above" : "message.wolfwalkers.locate.below", Math.abs(dy));
        return Component.translatable("message.wolfwalkers.locate.where", meters,
                Component.translatable("direction.wolfwalkers." + COMPASS[idx]), height, x, y, z);
    }

    /** Wolf number {@code index} of the list: it glows for 15 seconds (you see it through walls, handy in caves). */
    public static void locate(ServerPlayer player, BlockPos totem, int index) {
        ServerLevel level = player.serverLevel();
        Progress prog = WolfPackData.get(level).progressOf(player.getUUID());
        var list = boundTo(prog, totem);
        if (index < 0 || index >= list.size()) return;
        locateOne(player, level, list.get(index));
    }

    public static void locateAll(ServerPlayer player, BlockPos totem) {
        ServerLevel level = player.serverLevel();
        var list = boundTo(WolfPackData.get(level).progressOf(player.getUUID()), totem);
        int found = 0;
        for (var entry : list) {
            Wolf wolf = liveWolf(level, entry.getKey());
            if (wolf != null) {
                wolf.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0, false, false));
                found++;
            }
        }
        player.displayClientMessage(Component.translatable("message.wolfwalkers.locate.all", found, list.size()), true);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.4F);
    }

    private static void locateOne(ServerPlayer player, ServerLevel level, java.util.Map.Entry<UUID, WolfPackData.Bound> entry) {
        WolfPackData.Bound b = entry.getValue();
        Wolf wolf = liveWolf(level, entry.getKey());
        if (wolf != null) {
            wolf.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0, false, false));
            player.displayClientMessage(Component.translatable("message.wolfwalkers.locate.found", b.name,
                    where(player, wolf.getBlockX(), wolf.getBlockY(), wolf.getBlockZ())), false);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.4F);
        } else {
            long minutes = Math.max(0L, (level.getGameTime() - b.seen) / 1200L);
            player.displayClientMessage(Component.translatable("message.wolfwalkers.locate.unseen", b.name,
                    where(player, b.x, b.y, b.z), minutes), false);
        }
    }

    // ------------------------------------------------------------------ sending wolves home
    /** Wolf number {@code index}: it goes back to the totem (RETURN) and stays around it. Only wolves that are loaded can hear. */
    public static void recall(ServerPlayer player, BlockPos totem, int index) {
        ServerLevel level = player.serverLevel();
        var list = boundTo(WolfPackData.get(level).progressOf(player.getUUID()), totem);
        if (index < 0 || index >= list.size()) return;
        Wolf wolf = liveWolf(level, list.get(index).getKey());
        if (wolf == null || !wolf.isOwnedBy(player)) {
            player.displayClientMessage(Component.translatable("message.wolfwalkers.recall.far", list.get(index).getValue().name), true);
            return;
        }
        WolfOrder.apply(wolf, WolfOrder.RETURN);
        player.displayClientMessage(Component.translatable("message.wolfwalkers.recall.one", wolf.getDisplayName()), true);
    }

    public static void recallAll(ServerPlayer player, BlockPos totem) {
        ServerLevel level = player.serverLevel();
        var list = boundTo(WolfPackData.get(level).progressOf(player.getUUID()), totem);
        int sent = 0;
        for (var entry : list) {
            Wolf wolf = liveWolf(level, entry.getKey());
            if (wolf != null && wolf.isOwnedBy(player)) {
                WolfOrder.apply(wolf, WolfOrder.RETURN);
                sent++;
            }
        }
        player.displayClientMessage(Component.translatable("message.wolfwalkers.recall.all", sent, list.size()), true);
    }

    /** The totem was broken: its wolves are no longer listed (they keep their home position but nothing guides them). */
    public static void forgetTotem(ServerLevel level, BlockPos pos, UUID owner) {
        WolfPackData data = WolfPackData.get(level);
        data.progressOf(owner).bound.values().removeIf(b -> b.totem == pos.asLong());
        data.setDirty();
    }
}
