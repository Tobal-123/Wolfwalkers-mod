@Nullable
private BlockPos findBed(ServerLevel level, long now) {
    BlockPos origin = wolf.blockPosition();
    BlockPos best = null;
    double bestD = Double.MAX_VALUE;

    for (BlockPos p : BlockPos.betweenClosed(
            origin.offset(-RADIUS, -3, -RADIUS),
            origin.offset(RADIUS, 3, RADIUS))) {

        if (!level.hasChunkAt(p)
                || !level.getBlockState(p).is(ModBlocks.STRAW_BED.get())) {
            continue;
        }

        UUID claimed = data().bedClaimant(p, now);
        if (claimed != null && !claimed.equals(wolf.getUUID())) {
            continue;
        }

        double d = p.distSqr(origin);

        if (d < bestD) {
            bestD = d;
            best = p.immutable();
        }
    }

    return best;
}
