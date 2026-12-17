package com.example.wolfwalkers.hunter;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What each hunting party has learned about the wolf packs of the world. Hunters do NOT know where the wolves are:
 * they pick up signs while patrolling ({@link #addClue}), and only when a party has gathered enough signs near one pack
 * does it learn where that pack rests ({@link #learnDen}).
 *
 * Everything here is in memory on purpose: hunters despawn when nobody is around, so what a party knew dies with it
 * (nothing to save, nothing to migrate). Entries expire by themselves and the whole map is cleared when the server
 * stops, so a single-player session that loads another world never inherits them.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class HuntRegistry {
    /** A party forgets its knowledge after this long without any member using it (ticks). */
    private static final long PARTY_TTL = 24000L;           // 20 minutes
    /** A discovered den is remembered this long (ticks). */
    public static final long DEN_TTL = 12000L;              // 10 minutes
    private static final int CLEANUP_EVERY = 1200;          // 1 minute

    public static final class Party {
        public final UUID id;
        /** Clues gathered per pack (all signs). */
        private final Map<UUID, Integer> clues = new HashMap<>();
        /** Clues gathered per pack while the wolf was close to its own territory (what reveals the den). */
        private final Map<UUID, Integer> denClues = new HashMap<>();
        private final Set<UUID> knownPacks = new HashSet<>();
        @Nullable public BlockPos denPos;
        @Nullable public UUID denPack;
        public long denUntil;
        @Nullable public BlockPos patrolCenter;
        public long patrolUntil;
        public long nextOrder;
        public long lastUsed;

        Party(UUID id, long now) {
            this.id = id;
            this.lastUsed = now;
        }

        public boolean hasDen(long now) { return denPos != null && now < denUntil; }
        public boolean knowsPack(@Nullable UUID pack) { return pack != null && knownPacks.contains(pack); }
        public int cluesFor(UUID pack) { return clues.getOrDefault(pack, 0); }
        public int denCluesFor(UUID pack) { return denClues.getOrDefault(pack, 0); }
    }

    private static final Map<UUID, Party> PARTIES = new HashMap<>();

    private HuntRegistry() { }

    public static Party party(UUID id, long now) {
        Party party = PARTIES.computeIfAbsent(id, key -> new Party(key, now));
        party.lastUsed = now;
        return party;
    }

    /** Moves everything one party knows into another (two bands meeting join forces). */
    public static void merge(UUID into, UUID from, long now) {
        if (into.equals(from)) return;
        Party target = party(into, now);
        Party source = PARTIES.remove(from);
        if (source == null) return;
        source.clues.forEach((pack, n) -> target.clues.merge(pack, n, Math::max));
        source.denClues.forEach((pack, n) -> target.denClues.merge(pack, n, Math::max));
        target.knownPacks.addAll(source.knownPacks);
        if (target.denPos == null && source.denPos != null) {
            target.denPos = source.denPos;
            target.denPack = source.denPack;
            target.denUntil = source.denUntil;
        }
    }

    /** One more sign of a wolf. {@code nearDen} = the wolf was close to the territory its pack rests in. Returns the total for the pack. */
    public static int addClue(Party party, @Nullable UUID pack, int amount, boolean nearDen) {
        if (pack == null) return 0;
        if (nearDen) party.denClues.merge(pack, amount, Integer::sum);
        return party.clues.merge(pack, amount, Integer::sum);
    }

    /** The party now knows where this pack rests, and starts to hunt its members. */
    public static void learnDen(Party party, UUID pack, BlockPos territory, long now) {
        party.knownPacks.add(pack);
        party.denPack = pack;
        party.denPos = territory;
        party.denUntil = now + DEN_TTL;
    }

    public static void forget(Party party, UUID pack) {
        party.knownPacks.remove(pack);
        party.clues.remove(pack);
        party.denClues.remove(pack);
        if (pack.equals(party.denPack)) {
            party.denPack = null;
            party.denPos = null;
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PARTIES.isEmpty()) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.getTickCount() % CLEANUP_EVERY != 0) return;
        long now = server.overworld().getGameTime();
        for (Iterator<Party> it = PARTIES.values().iterator(); it.hasNext(); ) {
            if (now - it.next().lastUsed > PARTY_TTL) it.remove();
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PARTIES.clear();
    }
}
