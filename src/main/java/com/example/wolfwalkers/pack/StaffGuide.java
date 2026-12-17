package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.util.Lang;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * The staff of the pack, like a shepherd's staff that shows the way: it finds the nearest water and the nearest food,
 * draws a trail of light towards each, tells the player where they are, and sends the player's thirsty or hungry wolves there.
 * One search when the staff is used (it has a cooldown), nothing running in the background.
 */
public final class StaffGuide {
    private static final int RADIUS = 32;
    private static final long GUIDE_TIME = 1200L;     // 1 minute to get there

    private StaffGuide() { }

    private record Food(BlockPos pos, boolean animal) { }

    public static void use(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        WaterFinder.Spot water = pointedWater(level, player);                  // water you click on / look at comes first
        if (water == null) water = WaterFinder.findNear(level, player.blockPosition(), level.getRandom(), RADIUS, 120);
        Food food = findFood(level, player);

        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.8F);
        if (water == null && food == null) {
            player.displayClientMessage(Lang.tr("message.wolfwalkers.staff.guide.none"), true);
            return;
        }
        if (water != null) {
            player.sendSystemMessage(Lang.tr("message.wolfwalkers.staff.guide.water", describe(player, water.water())));
            trail(level, player, water.water(), true);
        }
        if (food != null) {
            player.sendSystemMessage(Lang.tr("message.wolfwalkers.staff.guide.food", describe(player, food.pos())));
            trail(level, player, food.pos(), false);
        }

        // send the player's wolves: the more urgent need first
        List<Wolf> chosen = new java.util.ArrayList<>();
        List<Integer> kinds = new java.util.ArrayList<>();
        List<Wolf> wolves = level.getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(RADIUS),
                w -> w.isAlive() && w.isOwnedBy(player) && !w.isOrderedToSit());
        for (Wolf w : wolves) {
            if (WolfOrder.of(w) == WolfOrder.STAY) continue;
            int thirst = water == null ? 100 : WolfNeeds.thirst(w);
            int hunger = food == null ? 100 : WolfNeeds.hunger(w);
            if (thirst >= 80 && hunger >= 80) continue;
            chosen.add(w);
            kinds.add(thirst <= hunger ? WolfGuide.WATER : WolfGuide.FOOD);
        }
        int sent = chosen.size();
        for (int i = 0; i < sent; i++) {
            int kind = kinds.get(i);
            WolfGuide.guide(chosen.get(i), kind, kind == WolfGuide.WATER ? water.stand() : food.pos(), now + GUIDE_TIME, player.getUUID(), sent);
        }
        if (sent > 0) player.displayClientMessage(Lang.tr("message.wolfwalkers.staff.guide.sent", sent), true);
    }

    /** The water block the player is looking at (the ray also hits fluids), within 8 blocks. */
    @Nullable
    private static WaterFinder.Spot pointedWater(ServerLevel level, ServerPlayer player) {
        net.minecraft.world.phys.HitResult hit = player.pick(8.0D, 1.0F, true);
        if (!(hit instanceof net.minecraft.world.phys.BlockHitResult bhr) || hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) return null;
        BlockPos pos = bhr.getBlockPos();
        if (!level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)) {
            pos = pos.relative(bhr.getDirection());                         // the face that was hit may be beside the water
            if (!level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)) return null;
        }
        return WaterFinder.spotAt(level, pos, player.blockPosition());
    }

    private static Component describe(ServerPlayer player, BlockPos pos) {
        int dx = pos.getX() - player.getBlockX(), dz = pos.getZ() - player.getBlockZ();
        String[] dirs = {"e", "se", "s", "sw", "w", "nw", "n", "ne"};
        int idx = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dz, dx)) / 45.0D), 8);
        return Lang.tr("message.wolfwalkers.staff.guide.where", (int) Math.sqrt((double) dx * dx + (double) dz * dz),
                Lang.tr("direction.wolfwalkers." + dirs[idx]), pos.getX(), pos.getY(), pos.getZ());
    }

    @Nullable
    private static Food findFood(ServerLevel level, ServerPlayer player) {
        AABB box = player.getBoundingBox().inflate(RADIUS, 12, RADIUS);
        ItemEntity meat = level.getEntitiesOfClass(ItemEntity.class, box, e -> {
            var props = e.getItem().getFoodProperties(null);
            return e.isAlive() && props != null && props.isMeat();
        }).stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        Animal prey = level.getEntitiesOfClass(Animal.class, box, a -> a.isAlive() && !a.isBaby()
                && (a instanceof Sheep || a instanceof Cow || a instanceof Pig || a instanceof Chicken || a instanceof Rabbit))
                .stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (meat == null && prey == null) return null;
        if (prey == null || (meat != null && meat.distanceToSqr(player) <= prey.distanceToSqr(player))) {
            return new Food(meat.blockPosition(), false);
        }
        return new Food(prey.blockPosition(), true);
    }

    /** A line of little lights from the player to the place, and a mark on it. */
    private static void trail(ServerLevel level, ServerPlayer player, BlockPos to, boolean water) {
        Vec3 from = player.getEyePosition().add(0.0D, -0.4D, 0.0D);
        Vec3 end = Vec3.atCenterOf(to).add(0.0D, 0.6D, 0.0D);
        Vec3 d = end.subtract(from);
        double len = d.length();
        int n = (int) Math.min(26, Math.max(2, len / 1.5D));
        for (int i = 1; i <= n; i++) {
            Vec3 p = from.add(d.scale(i / (double) n * Math.min(1.0D, 40.0D / Math.max(1.0D, len))));
            level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        level.sendParticles(water ? ParticleTypes.SPLASH : ParticleTypes.HAPPY_VILLAGER, end.x, end.y, end.z, 14, 0.4D, 0.3D, 0.4D, 0.05D);
    }
}
