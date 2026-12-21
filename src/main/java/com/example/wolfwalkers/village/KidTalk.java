package com.example.wolfwalkers.village;

import com.example.wolfwalkers.util.Lang;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.AbstractVillager;

/**
 * What the children of a village answer. Before, every question got one of four lines that had nothing to do with it;
 * now the reply is about what was asked, and it sounds like the child that says it:
 *
 *  - AGE. A villager child takes 20 minutes to grow up. The first half of that it is a TODDLER (short words, repeats
 *    itself, thinks the world is mum, puddles and chickens); the second half it is a CHILD (full sentences, its own
 *    opinions, repeats what the grown-ups say without always understanding it).
 *  - PERSONALITY. Each child has one for life, taken from its UUID: curious (asks everything), shy (hides, whispers),
 *    playful (cannot stand still) or bold (brags, is secretly scared). It colours every answer of a child.
 *  - THE QUESTION. The day (by time of day), the news (a child's news: a beetle, a loose sheep, the golem), work (a child
 *    does not work: it helps, plays, is "learning"), the weather (by the real weather around it), the wolfwalkers (what it
 *    has overheard, so it follows its village's mood: the opinion of that child) and the request for a favour (children
 *    are not given errands, and say so in their own way).
 *
 * Toddlers have fewer lines (they have less to say); the key names are in lang_villagefavors.py, which must keep the
 * numbers below in step.
 */
final class KidTalk {
    private static final String[] VOICES = {"curious", "shy", "playful", "bold"};
    /** A baby villager's age counts up from -24000 to 0: below this it is still a toddler. */
    private static final int TODDLER_BELOW = -12000;

    private static final int HELLO_LINES = 2, NEWS_LINES = 3, NEWS_SPECIAL_LINES = 2, WORK_LINES = 2, WOLVES_LINES = 2;
    private static final int TODDLER_HELLO_LINES = 2, TODDLER_NEWS_LINES = 2, TODDLER_WORK_LINES = 2;

    private KidTalk() { }

    /** curious, shy, playful or bold: fixed for each child. */
    static String voice(AbstractVillager kid) {
        long bits = kid.getUUID().getLeastSignificantBits();
        return VOICES[(int) (((bits >>> 11) ^ (bits >>> 29)) & 3L)];
    }

    static boolean toddler(AbstractVillager kid) {
        return kid.getAge() < TODDLER_BELOW;
    }

    /** The first thing a child says when you start talking to it. */
    static Component hello(AbstractVillager kid) {
        RandomSource random = kid.getRandom();
        if (toddler(kid)) return Lang.tr("talk.wolfwalkers.tot.hello." + random.nextInt(TODDLER_HELLO_LINES));
        return Lang.tr("talk.wolfwalkers.kid.hello." + voice(kid) + "." + random.nextInt(HELLO_LINES));
    }

    /** The answer of a child to one of the topics of the conversation screen (day, news, work, weather, wolfwalkers). */
    static Component reply(ServerLevel level, AbstractVillager kid, int topic) {
        RandomSource random = kid.getRandom();
        String voice = voice(kid);
        boolean little = toddler(kid);
        return switch (topic) {
            case VillagerTalk.DAY -> little
                    ? Lang.tr("talk.wolfwalkers.tot.day." + VillagerTalk.period(level))
                    : Lang.tr("talk.wolfwalkers.kid.day." + VillagerTalk.period(level) + "." + voice);
            case VillagerTalk.NEWS -> news(level, kid, random, voice, little);
            case VillagerTalk.WORK -> little
                    ? Lang.tr("talk.wolfwalkers.tot.work." + random.nextInt(TODDLER_WORK_LINES))
                    : Lang.tr("talk.wolfwalkers.kid.work." + voice + "." + random.nextInt(WORK_LINES));
            case VillagerTalk.WEATHER -> {
                String kind = VillagerTalk.weatherKind(level, kid.blockPosition());
                yield little ? Lang.tr("talk.wolfwalkers.tot.weather." + kind)
                        : Lang.tr("talk.wolfwalkers.kid.weather." + kind + "." + voice);
            }
            case VillagerTalk.WOLVES -> wolves(kid, random, little);
            default -> hello(kid);
        };
    }

    private static Component news(ServerLevel level, AbstractVillager kid, RandomSource random, String voice, boolean little) {
        if (little) return Lang.tr("talk.wolfwalkers.tot.news." + random.nextInt(TODDLER_NEWS_LINES));
        String special = VillagerTalk.newsSpecial(level, kid, random);
        if (special != null) return Lang.tr("talk.wolfwalkers.kid.news." + special + "." + random.nextInt(NEWS_SPECIAL_LINES));
        return Lang.tr("talk.wolfwalkers.kid.news." + voice + "." + random.nextInt(NEWS_LINES));
    }

    /**
     * A child knows what it has heard at home. A toddler only gets the mood (afraid / does not know / likes them);
     * an older child repeats the actual opinion of its own household: hostile, wary, doubtful, friendly or devoted.
     */
    private static Component wolves(AbstractVillager kid, RandomSource random, boolean little) {
        int opinion = VillagerOpinions.opinionOf(kid);
        if (little) {
            int mood = opinion < 0 ? 0 : opinion == 0 ? 1 : 2;
            return Lang.tr("talk.wolfwalkers.tot.wolves." + mood);
        }
        return Lang.tr("talk.wolfwalkers.kid.wolves." + (opinion - VillagerOpinions.MIN) + "." + random.nextInt(WOLVES_LINES));
    }

    /** "Can I help you?" to a child: it is not given errands; it sends you to a grown-up. */
    static Component favor(AbstractVillager kid) {
        return toddler(kid) ? Lang.tr("talk.wolfwalkers.tot.favor") : Lang.tr("talk.wolfwalkers.kid.favor." + voice(kid));
    }
}
