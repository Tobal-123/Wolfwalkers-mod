package com.example.wolfwalkers.item;

import com.example.wolfwalkers.pack.WolfOrder;
import com.example.wolfwalkers.totem.PackTotemBlockEntity;
import com.example.wolfwalkers.totem.WolfBinding;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The Pack Staff. Right-click a Pack Totem with it to attune the staff to that totem; then right-click your own
 * tamed wolves to bind them: the totem becomes their home. Sneak + right-click a bound wolf frees it; sneak +

 * right-click the totem clears the staff. Right-click in the air: the staff shows (and sends the wolves to) the nearest water and food, like a shepherd's staff. The clicks are handled in PackEvents (they must happen before the
 * block and the wolf react to the click on their own).
 */
public class PackStaffItem extends Item {
    private static final String POS = "Totem", DIM = "Dim";

    public PackStaffItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static BlockPos linkedTotem(ItemStack stack, Level level) {
        CompoundTag t = stack.getTag();
        if (t == null || !t.contains(POS) || !level.dimension().location().toString().equals(t.getString(DIM))) return null;
        return BlockPos.of(t.getLong(POS));
    }

    /** Right-click on a totem. */
    public static void useOnTotem(ServerPlayer player, ItemStack stack, BlockPos pos, PackTotemBlockEntity totem) {
        if (totem.getOwner() == null) totem.setOwner(player.getUUID(), player.getGameProfile().getName());
        if (!player.getUUID().equals(totem.getOwner())) {
            player.displayClientMessage(Component.translatable("message.wolfwalkers.staff.not_yours"), true);
            return;
        }
        if (player.isShiftKeyDown()) {
            stack.removeTagKey(POS);
            stack.removeTagKey(DIM);
            player.displayClientMessage(Component.translatable("message.wolfwalkers.staff.cleared"), true);
            return;
        }
        stack.getOrCreateTag().putLong(POS, pos.asLong());
        stack.getOrCreateTag().putString(DIM, player.level().dimension().location().toString());
        player.serverLevel().playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.3F);
        player.displayClientMessage(Component.translatable("message.wolfwalkers.staff.attuned"), true);
    }

    /** Right-click on one of the player's own tamed wolves. */
    public static void useOnWolf(ServerPlayer player, ItemStack stack, Wolf wolf) {
        ServerLevel level = player.serverLevel();
        if (!wolf.isTame() || !wolf.isOwnedBy(player)) return;
        if (player.isShiftKeyDown()) {
            if (WolfBinding.totemOf(wolf) != null) {
                WolfBinding.unbind(level, wolf);
                player.displayClientMessage(Component.translatable("message.wolfwalkers.staff.freed", wolf.getDisplayName()), true);
            }
            return;
        }
        BlockPos totem = linkedTotem(stack, level);
        if (totem == null || !(level.getBlockEntity(totem) instanceof PackTotemBlockEntity be) || !player.getUUID().equals(be.getOwner())) {
            player.displayClientMessage(Component.translatable("message.wolfwalkers.staff.no_totem"), true);
            return;
        }
        WolfBinding.bind(level, wolf, totem);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, wolf.getX(), wolf.getY() + 0.8D, wolf.getZ(), 10, 0.4D, 0.4D, 0.4D, 0.0D);
        level.playSound(null, wolf.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.displayClientMessage(Component.translatable("message.wolfwalkers.staff.bound", wolf.getDisplayName()), true);
    }

    /** Right-click in the air (or on any block that is not a totem): the staff shows the way to water and food. */
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) return net.minecraft.world.InteractionResultHolder.pass(stack);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            sp.getCooldowns().addCooldown(this, 80);
            com.example.wolfwalkers.pack.StaffGuide.use(sp);
        }
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().contains(POS);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag t = stack.getTag();
        if (t != null && t.contains(POS)) {
            BlockPos p = BlockPos.of(t.getLong(POS));
            tooltip.add(Component.translatable("item.wolfwalkers.pack_staff.linked", p.getX(), p.getY(), p.getZ()).withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.add(Component.translatable("item.wolfwalkers.pack_staff.unlinked").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.wolfwalkers.pack_staff.hint").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("item.wolfwalkers.pack_staff.guide").withStyle(ChatFormatting.DARK_GRAY));
    }
}
