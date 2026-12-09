package com.example.wolfwalkers.event;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.block.FestiveMarkerBlock;
import com.example.wolfwalkers.registry.ModBlocks;
import com.example.wolfwalkers.util.Season;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * December only: while a player is near, every invisible {@link FestiveMarkerBlock} in the loaded chunks is replaced
 * by its Christmas template (data/wolfwalkers/structures/christmas/). The decoration then stays in the world.
 * Outside December nothing happens, and the markers stay invisible until the next December.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public class FestiveDecorEvents {
    private static final int CHUNK_RADIUS = 3;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side.isClient()) return;
        if (event.player.tickCount % 40 != 0 || !Season.isChristmas()) return;
        if (!(event.player.level() instanceof ServerLevel level)) return;

        int pcx = event.player.blockPosition().getX() >> 4;
        int pcz = event.player.blockPosition().getZ() >> 4;
        List<BlockPos> found = new ArrayList<>();
        for (int dx = -CHUNK_RADIUS; dx <= CHUNK_RADIUS; dx++) {
            for (int dz = -CHUNK_RADIUS; dz <= CHUNK_RADIUS; dz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(pcx + dx, pcz + dz);
                if (chunk != null) collect(chunk, found);
            }
        }
        for (BlockPos pos : found) {
            decorate(level, pos);
        }
    }

    /** Cheap: sections without a marker are skipped by a palette check, only the others are scanned. */
    private static void collect(LevelChunk chunk, List<BlockPos> out) {
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section.hasOnlyAir() || !section.maybeHas(s -> s.is(ModBlocks.FESTIVE_MARKER.get()))) continue;
            int baseY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        if (section.getBlockState(x, y, z).is(ModBlocks.FESTIVE_MARKER.get())) {
                            out.add(new BlockPos(chunk.getPos().getMinBlockX() + x, baseY + y, chunk.getPos().getMinBlockZ() + z));
                        }
                    }
                }
            }
        }
    }

    private static Rotation rotationFor(Direction base, Direction facing) {
        int steps = (facing.get2DDataValue() - base.get2DDataValue() + 4) % 4;   // 2D values: S=0, W=1, N=2, E=3
        return switch (steps) {
            case 1 -> Rotation.CLOCKWISE_90;
            case 2 -> Rotation.CLOCKWISE_180;
            case 3 -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    private static void decorate(ServerLevel level, BlockPos marker) {
        BlockState state = level.getBlockState(marker);
        if (!state.is(ModBlocks.FESTIVE_MARKER.get())) return;
        // Wait until the surroundings are loaded; the marker stays, so we simply try again later.
        if (!level.hasChunksAt(marker.offset(-4, -1, -4), marker.offset(4, 6, 4))) return;

        FestiveMarkerBlock.Kind kind = state.getValue(FestiveMarkerBlock.KIND);
        Direction facing = state.getValue(FestiveMarkerBlock.FACING);
        level.setBlock(marker, Blocks.AIR.defaultBlockState(), 2);   // remove the marker first, whatever happens next

        Optional<StructureTemplate> found = level.getStructureManager()
                .get(new ResourceLocation(WolfwalkersMod.MODID, "christmas/" + kind.getSerializedName()));
        if (found.isEmpty()) return;
        StructureTemplate template = found.get();

        if (kind == FestiveMarkerBlock.Kind.NATIVITY) {
            // The nativity scene takes the place of the plain fire pit: clear it (the scene has its own campfire).
            for (int x = -3; x <= 3; x++) {
                for (int y = -1; y <= 4; y++) {
                    for (int z = -3; z <= 3; z++) {
                        level.setBlock(marker.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }

        // Turn the template from the direction it was written for to the marker's direction, keeping its centre on the marker.
        Rotation rotation = rotationFor(kind.base(), facing);
        Vec3i size = template.getSize();
        BlockPos pivot = new BlockPos(size.getX() / 2, 0, size.getZ() / 2);
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(rotation).setRotationPivot(pivot).setIgnoreEntities(false);
        BlockPos corner = marker.offset(-pivot.getX(), -1, -pivot.getZ());   // markers float one block above the decoration's base
        template.placeInWorld(level, corner, corner, settings, level.getRandom(), 2);
    }
}
