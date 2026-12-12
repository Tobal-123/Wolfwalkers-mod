package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.entity.Personalities;
import net.minecraft.world.entity.animal.Wolf;

import java.util.HashMap;
import java.util.Map;

/**
 * Individuality: every wolf already has a fixed personality (see {@link Personalities#ofWolf}). Here each of the
 * 30 personalities is translated into five numbers (0..100) that bend the pack behaviours, so that no two
 * wolves act exactly the same. Nothing is stored: it is derived from the UUID, so it costs no save data.
 */
public final class WolfTraits {
    /** Below this sociability a wolf never joins a pack (lone wolves). */
    public static final int LONER = 20;

    public final int social;    // likes company: joins packs, follows its companion, answers howls
    public final int restful;   // rests / sits often
    public final int roam;      // joins long walks
    public final int vocal;     // howls often
    public final int courage;   // defends packmates (<= 20 never does) and leads the pack

    private WolfTraits(int social, int restful, int roam, int vocal, int courage) {
        this.social = social;
        this.restful = restful;
        this.roam = roam;
        this.vocal = vocal;
        this.courage = courage;
    }

    private static final WolfTraits DEFAULT = new WolfTraits(50, 50, 50, 40, 50);
    private static final Map<String, WolfTraits> BY_ID = new HashMap<>();

    private static void put(String id, int social, int restful, int roam, int vocal, int courage) {
        BY_ID.put(id, new WolfTraits(social, restful, roam, vocal, courage));
    }

    static {
        put("adventurous", 55, 30, 95, 50, 70);  put("rebellious", 30, 35, 80, 55, 70);
        put("protective", 80, 45, 40, 40, 85);   put("maternal", 90, 55, 30, 45, 70);
        put("brave", 60, 35, 60, 50, 95);        put("shy", 35, 60, 30, 15, 20);
        put("distrustful", 25, 50, 40, 20, 50);  put("playful", 85, 25, 70, 65, 55);
        put("mischievous", 70, 30, 75, 60, 50);  put("wise", 65, 55, 40, 70, 65);
        put("observant", 50, 55, 35, 25, 55);    put("territorial", 55, 45, 25, 60, 80);
        put("dominant", 60, 40, 50, 80, 90);     put("lazy", 55, 95, 15, 30, 40);
        put("affectionate", 95, 55, 30, 50, 45); put("solitary", 5, 60, 50, 35, 60);
        put("curious", 55, 30, 85, 45, 50);      put("loyal", 85, 45, 35, 45, 75);
        put("cowardly", 50, 65, 25, 20, 5);      put("pacifist", 70, 65, 30, 30, 15);
        put("aggressive", 30, 30, 60, 65, 95);   put("competitive", 50, 30, 65, 70, 80);
        put("joker", 80, 30, 65, 85, 50);        put("melancholic", 35, 80, 30, 60, 30);
        put("independent", 15, 45, 75, 35, 65);  put("sociable", 100, 40, 55, 85, 50);
        put("jealous", 40, 45, 40, 45, 55);      put("cunning", 45, 40, 60, 30, 60);
        put("impulsive", 55, 25, 85, 55, 60);    put("calm", 60, 80, 25, 25, 60);
    }

    public static WolfTraits of(Wolf wolf) {
        String id = Personalities.WOLF[Personalities.ofWolf(wolf)];
        return BY_ID.getOrDefault(id, DEFAULT);
    }

    /** Who leads the pack: brave and sociable wolves. */
    public int leadership() {
        return courage + social / 2;
    }
}
