package com.example.wolfwalkers.totem;

import com.example.wolfwalkers.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Remembers whose totem it is. The progress itself lives with the player's pack data (see WolfPackData.Progress). */
public class PackTotemBlockEntity extends BlockEntity {
    @Nullable private UUID owner;
    private String ownerName = "";

    public PackTotemBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PACK_TOTEM.get(), pos, state);
    }

    @Nullable public UUID getOwner() { return owner; }
    public String getOwnerName() { return ownerName; }

    public void setOwner(UUID owner, String name) {
        this.owner = owner;
        this.ownerName = name;
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PackTotemBlockEntity be) {
        // one pulse every 2 seconds, spread over the totems by position; nothing else happens per tick
        if (be.owner == null || !(level instanceof ServerLevel sl)) return;
        if (Math.floorMod(level.getGameTime() + pos.asLong(), 40L) != 0L) return;
        TotemLogic.pulse(sl, pos, be.owner);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (owner != null) {
            tag.putUUID("Owner", owner);
            tag.putString("OwnerName", ownerName);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
    }
}
