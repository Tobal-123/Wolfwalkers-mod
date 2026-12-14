package com.example.wolfwalkers.util;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * Fuente única de verdad para el tamaño humano/lobo y para la comprobación de espacio.
 * La usan tanto el jugador (WolfFormEvents, WolfwalkerBroochItem, WolfLook) como el
 * NPC (WolfwalkerNpc), para que no haya dos soluciones que puedan divergir.
 */
public final class WolfForm {
    public static final float WIDTH = 0.6F;
    public static final float HUMAN_HEIGHT = 1.8F;
    public static final float WOLF_HEIGHT = 0.85F;

    public static final EntityDimensions HUMAN_SIZE = EntityDimensions.scalable(WIDTH, HUMAN_HEIGHT);
    public static final EntityDimensions WOLF_SIZE = EntityDimensions.scalable(WIDTH, WOLF_HEIGHT);

    public static final float WOLF_EYES = 0.68F;
    public static final float WOLF_EYES_SNEAKING = 0.55F;

    /** Mismo margen que usa vanilla en Entity#canEnterPose. */
    private static final double EPSILON = 1.0E-7D;

    private static final ThreadLocal<Boolean> GUARD_OFF = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private WolfForm() {
    }

    public static EntityDimensions sizeFor(boolean wolf) {
        return wolf ? WOLF_SIZE : HUMAN_SIZE;
    }

    /** ¿Cabe una caja de este tamaño, con los pies donde está la entidad ahora mismo? */
    public static boolean fits(Entity entity, EntityDimensions size) {
        AABB box = size.makeBoundingBox(entity.position()).deflate(EPSILON);
        return entity.level().noCollision(entity, box);
    }

    /**
     * RED DE SEGURIDAD: una entidad en forma de lobo (jugador o aldeano) NUNCA debe conservar la caja humana
     * (1,8 de alto, ojos a 1,62). Si por cualquier camino el cambio de forma no re-midió la hitbox (efecto que se
     * añade sin refresco, paquete que llega tarde al cliente, mod que cambia la pose, carga de chunk...), los ojos
     * quedan dentro del techo de un hueco de 1 bloque y la entidad se ahoga. Se llama cada tick, en servidor y cliente;
     * solo hace trabajo si la medida actual no coincide con la de lobo.
     */
    public static void ensureWolfSize(Entity entity) {
        Pose pose = entity.getPose();
        if (pose != Pose.STANDING && pose != Pose.CROUCHING) {
            return; // nadando, durmiendo, planeando, etc.: esas poses tienen sus propias dimensiones
        }

        float expectedEyeHeight = entity instanceof Player && pose == Pose.CROUCHING
                ? WOLF_EYES_SNEAKING
                : WOLF_EYES;
        boolean wrongHeight = Math.abs(entity.getBbHeight() - WOLF_HEIGHT) > 1.0E-3F;
        boolean wrongEyeHeight = Math.abs(entity.getEyeHeight() - expectedEyeHeight) > 1.0E-3F;

        // No basta con comprobar que la caja sea más alta que la del lobo: también reparamos
        // cualquier dimensión incorrecta que haya quedado tras un cambio de pose o sincronización.
        if (wrongHeight || wrongEyeHeight) {
            entity.refreshDimensions();
        }
    }

    public static boolean hasRoomForHuman(Entity entity) {
        return fits(entity, HUMAN_SIZE);
    }

    /** ¿Cabe ahora mismo en forma de lobo (0,6 x 0,85)? Lo usa la IA para no empezar a pasar por huecos que no caben. */
    public static boolean hasRoomForWolf(Entity entity) {
        return fits(entity, WOLF_SIZE);
    }

    /**
     * Devuelve true si el cambio lobo -> humano NO debe ocurrir porque no hay sitio
     * (techo, paredes o bloques dentro de la caja de 0,6 x 1,8).
     * Solo actúa en el servidor. Si es un jugador, le avisa en la action bar.
     */
    public static boolean blocksHumanForm(Entity entity) {
        if (entity.level().isClientSide || GUARD_OFF.get()) {
            return false;
        }
        if (!entity.isAlive() || entity.isSpectator() || entity.noPhysics) {
            return false;
        }
        if (hasRoomForHuman(entity)) {
            return false;
        }
        if (entity instanceof Player player) {
            player.displayClientMessage(Lang.tr("message.wolfwalkers.no_room"), true);
        }
        return true;
    }

    /**
     * Para refrescos internos (p. ej. WolfLook#set, que quita y vuelve a poner el efecto en el
     * mismo tick para cambiar pelaje/ojos) en los que NO se debe aplicar el veto de espacio.
     */
    public static void withoutHumanGuard(Runnable action) {
        // Se restaura el valor ANTERIOR (no un false fijo): si dos llamadas se anidan, la interna no debe
        // reactivar el veto mientras la externa todavía está trabajando.
        boolean previous = GUARD_OFF.get();
        GUARD_OFF.set(Boolean.TRUE);
        try {
            action.run();
        } finally {
            if (previous) {
                GUARD_OFF.set(Boolean.TRUE);
            } else {
                GUARD_OFF.remove();   // no deja la entrada colgada en el hilo del servidor
            }
        }
    }
}
