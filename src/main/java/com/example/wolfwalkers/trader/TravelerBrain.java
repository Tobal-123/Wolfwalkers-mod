package com.example.wolfwalkers.trader;

import com.example.wolfwalkers.util.Lang;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * El viaje de un comerciante, una vez por segundo y sin teletransportes:
 *
 *  - VIAJAR: camina hacia la aldea de destino en tramos de unos 22 bloques (el buscador de rutas no llega más lejos),
 *    rodeando lo que le cierra el paso. Si cae la noche en el camino, planta su carpa y duerme (NIGHT_CAMP).
 *    Si pasan 3 días de Minecraft sin llegar, desiste y vuelve.
 *  - ACAMPAR: al llegar (a menos de 28 bloques del centro) planta su carpa en un sitio llano cerca de la aldea,
 *    comercia en el puesto de la entrada de día y se recoge en ella de noche (STAY, un día completo).
 *  - PARTIR: recoge la carpa y camina de vuelta; se esfuma entre humo solo cuando ningún jugador lo ve.
 *
 * Solo avanza mientras su chunk está cargado (como todo en Minecraft): el viaje se simula cerca de los jugadores, y por
 * eso los comerciantes nacen en el borde de la zona cargada, camino de la aldea que el jugador visita.
 */
public final class TravelerBrain {
    public static final long MAX_TRAVEL = 72_000L;          // 3 días de Minecraft
    public static final long STAY_TICKS = 24_000L;          // un día en el destino
    private static final double ARRIVE_DISTANCE = 28.0D;
    private static final double SPEED = 0.6D;
    private static final double SEEN_DISTANCE = 64.0D;

    private TravelerBrain() { }

    public static boolean isNight(ServerLevel level) {
        long time = level.getDayTime() % 24000L;
        return time >= 13000L && time < 23000L;
    }

    public static void tick(PathfinderMob mob, Traveler traveler) {
        if (!(mob.level() instanceof ServerLevel level) || mob.tickCount % 20 != 7 || !mob.isAlive()) return;
        if (mob instanceof AbstractVillager villager && villager.isTrading()) return;   // atiende al cliente
        if (com.example.wolfwalkers.chess.ChessSeats.isSeated(mob)) return;             // está jugando al ajedrez
        TravelerState s = traveler.travelState();
        long now = level.getGameTime();
        boolean night = isNight(level);
        if (s.destination == null) s.destination = mob.blockPosition();   // sin ruta (huevo): acampa donde está
        if (s.startTick == 0L) s.startTick = s.phaseTick = now;

        switch (s.phase) {
            case TRAVEL -> {
                s.tavernChecked = false;
                if (now - s.startTick > MAX_TRAVEL) {
                    startDeparting(level, mob, s, now);
                } else if (horizontal(mob.position(), s.destination) < ARRIVE_DISTANCE) {
                    arrive(level, mob, traveler, s, now);
                } else if (night) {
                    s.phase = TravelerState.Phase.NIGHT_CAMP;
                    s.phaseTick = now;
                } else {
                    walk(level, mob, s, s.destination);
                }
            }
            case NIGHT_CAMP -> {
                if (!night) {
                    Tents.dismantle(level, s);
                    s.tavern = null;
                    s.phase = TravelerState.Phase.TRAVEL;
                    s.phaseTick = now;
                } else if (!s.tavernChecked) {
                    // una taberna a menos de ~80 bloques: pasa la noche allí, con los demás viajeros, en vez de acampar
                    s.tavernChecked = true;
                    s.tavern = TavernFinder.nearest(level, mob.blockPosition(), 5);
                } else if (s.tavern != null) {
                    goTo(mob, s.tavern, 3.0D);
                } else {
                    if (!s.hasTent() && now >= s.noTentUntil
                            && !Tents.pitch(level, s, mob.blockPosition(), s.destination, traveler.isWolfwalkerCulture())) {
                        s.noTentUntil = now + 1200L;                   // no hay sitio llano: reposa a la intemperie
                    }
                    goTo(mob, s.tentSpot != null ? s.tentSpot : mob.blockPosition(), 1.5D);
                }
            }
            case STAY -> {
                if (!s.hasTent() && now >= s.noTentUntil && s.campCenter != null
                        && !Tents.pitch(level, s, campSite(s), s.destination, traveler.isWolfwalkerCulture())) {
                    s.noTentUntil = now + 1200L;
                }
                if (now - s.phaseTick >= STAY_TICKS && !night) {
                    startDeparting(level, mob, s, now);
                    return;
                }
                BlockPos home = night ? s.tentSpot : s.stallSpot;
                if (home == null) home = s.campCenter != null ? s.campCenter : mob.blockPosition();
                goTo(mob, home, night ? 1.5D : 6.0D);
            }
            case DEPART -> {
                BlockPos target = s.departTarget != null ? s.departTarget : s.destination;
                boolean unseen = level.getNearestPlayer(mob, SEEN_DISTANCE) == null;
                boolean home = s.origin != null && horizontal(mob.position(), s.origin) < 24.0D;
                if ((unseen && now - s.phaseTick > 600L) || home || now - s.phaseTick > 12_000L) {
                    level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + 0.8D, mob.getZ(), 12, 0.3D, 0.5D, 0.3D, 0.02D);
                    mob.discard();                                    // remove() ya recoge la carpa si quedara alguna
                } else {
                    walk(level, mob, s, target);
                }
            }
        }
    }

    private static BlockPos campSite(TravelerState s) {
        // un poco fuera del centro de la aldea, del lado por el que llegó
        BlockPos c = s.campCenter;
        BlockPos d = s.destination;
        double dx = c.getX() - d.getX(), dz = c.getZ() - d.getZ();
        double len = Math.max(1.0D, Math.sqrt(dx * dx + dz * dz));
        double push = Math.max(0.0D, 18.0D - len);
        return c.offset((int) Math.round(dx / len * push), 0, (int) Math.round(dz / len * push));
    }

    private static void arrive(ServerLevel level, PathfinderMob mob, Traveler traveler, TravelerState s, long now) {
        // si venía de noche con la carpa del camino, la recoge: la del destino se planta junto a la aldea
        Tents.dismantle(level, s);
        s.phase = TravelerState.Phase.STAY;
        s.phaseTick = now;
        s.campCenter = mob.blockPosition();
        if (!Tents.pitch(level, s, campSite(s), s.destination, traveler.isWolfwalkerCulture())) s.noTentUntil = now + 1200L;
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(mob) < 48.0D * 48.0D) p.displayClientMessage(Lang.tr("message.wolfwalkers.trader.arrived"), true);
        }
    }

    private static void startDeparting(ServerLevel level, PathfinderMob mob, TravelerState s, long now) {
        Tents.dismantle(level, s);
        s.phase = TravelerState.Phase.DEPART;
        s.phaseTick = now;
        if (s.origin != null) {
            s.departTarget = s.origin;
        } else {
            double angle = mob.getRandom().nextDouble() * Math.PI * 2.0D;
            s.departTarget = mob.blockPosition().offset((int) (Math.cos(angle) * 300), 0, (int) (Math.sin(angle) * 300));
        }
    }

    // ------------------------------------------------------------- movimiento

    private static double horizontal(Vec3 from, BlockPos to) {
        double dx = to.getX() + 0.5D - from.x, dz = to.getZ() + 0.5D - from.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static void goTo(PathfinderMob mob, BlockPos spot, double closeEnough) {
        if (horizontal(mob.position(), spot) > closeEnough) {
            mob.getNavigation().moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, SPEED * 0.8D);
        }
    }

    /** Camina hacia un punto lejano: tramo a tramo, rodeando los obstáculos si se atasca. */
    private static void walk(ServerLevel level, PathfinderMob mob, TravelerState s, BlockPos target) {
        Vec3 pos = mob.position();
        double moved = Double.isNaN(s.lastX) ? 99.0D : Math.hypot(pos.x - s.lastX, pos.z - s.lastZ);
        s.lastX = pos.x;
        s.lastZ = pos.z;
        if (moved >= 3.0D) {
            s.stuck = 0;
            s.detour = 0;
        } else if (moved < 1.0D) {
            s.stuck++;
        }

        double dx = target.getX() + 0.5D - pos.x, dz = target.getZ() + 0.5D - pos.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 1.5D) return;
        if (s.stuck >= 2) {                                         // atascado: prueba otro rumbo, alternando lados
            int k = Math.min(4, s.stuck / 2);
            s.detour = ((s.stuck / 2) % 2 == 0 ? 1 : -1) * (30 + 22 * k);
        }
        double angle = Math.atan2(dz, dx) + Math.toRadians(s.detour);
        double step = Math.min(dist, 22.0D);
        int wx = Mth.floor(pos.x + Math.cos(angle) * step), wz = Mth.floor(pos.z + Math.sin(angle) * step);
        if (!level.hasChunk(wx >> 4, wz >> 4)) {                    // más allá de lo cargado: espera
            mob.getNavigation().stop();
            return;
        }
        int wy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, wx, wz);
        if (!mob.getNavigation().moveTo(wx + 0.5D, wy, wz + 0.5D, SPEED)) s.stuck += 2;   // sin camino (agua, valla...)
    }
}
