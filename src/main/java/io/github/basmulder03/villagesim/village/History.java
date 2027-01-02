package io.github.basmulder03.villagesim.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;

/**
 * What a village gathers, kept so that it can go on while unloaded.
 *
 * @param seen  game time it was last loaded; 0 if never noted
 * @param day   the in-game day {@code today} counts
 * @param today items gathered that day, by item id
 * @param rate  items gathered on a usual day
 * @param raided the in-game day of the last raid; 0 if none
 */
public record History(long seen, long day, Map<String, Integer> today, Map<String, Integer> rate,
        long raided) {
    public static final Codec<History> CODEC = RecordCodecBuilder.create(history -> history.group(
            Codec.LONG.fieldOf("seen").forGetter(History::seen),
            Codec.LONG.fieldOf("day").forGetter(History::day),
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("today").forGetter(History::today),
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("rate").forGetter(History::rate),
            Codec.LONG.fieldOf("raided").forGetter(History::raided))
            .apply(history, History::new));

    public static final History NONE = new History(0, 0, Map.of(), Map.of(), 0);
    public static final int DAY = 24000;
    /** The most days made up for at once, which bounds both gains and costs. */
    public static final int MAX_DAYS = 7;

    public History {
        today = Map.copyOf(today);
        rate = Map.copyOf(rate);
    }

    /** Closes the counted day when a new one has begun: the usual day is the mean of it and the one before. */
    public History on(long now) {
        if (now == day) {
            return this;
        }
        if (today.isEmpty()) {
            return new History(seen, now, today, rate, raided);
        }
        Map<String, Integer> next = new HashMap<>(rate.isEmpty() ? today : rate);
        if (!rate.isEmpty()) {
            today.forEach((item, count) -> next.merge(item, count, Integer::sum));
            next.replaceAll((item, count) -> (count + 1) / 2);
        }
        return new History(seen, now, Map.of(), next, raided);
    }

    public History gathered(long now, String item, int count) {
        History current = on(now);
        Map<String, Integer> counted = new HashMap<>(current.today);
        counted.merge(item, count, Integer::sum);
        return new History(seen, current.day, counted, current.rate, raided);
    }

    public History seenAt(long time) {
        return new History(time, day, today, rate, raided);
    }

    public History raidedOn(long date) {
        return new History(seen, day, today, rate, date);
    }

    /** Whole days to make up for when loaded again at {@code now}. */
    public int daysAway(long now) {
        return seen == 0 ? 0 : (int) Math.max(0, Math.min(MAX_DAYS, (now - seen) / DAY));
    }
}
