package io.github.basmulder03.villagesim.job;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * A job as it is played: its file laid over its parent's.
 *
 * @param workStart time of day, in ticks after sunrise, when work begins
 * @param workEnd   when it ends; earlier than the start for night shifts
 * @param tool      item tag of the tool worked with, as {@code #minecraft:hoes}, or an item only shown in hand
 * @param wardrobe  theme in {@code data/villagesim/wardrobe}
 * @param gear      3D piece worn for the job, such as a quiver
 * @param ammo      item tag of what the tool shoots
 * @param salary    coins a day at skill level 0
 * @param strikes   whether unpaid workers stop, instead of working slower
 * @param schooling whether only those who have been to school can take it
 * @param university whether they must have finished university too
 * @param plan      activities, the most urgent first
 */
public record Profession(int workStart, int workEnd, String tool, String wardrobe, Optional<String> gear,
        Optional<String> ammo, int salary, boolean strikes,
        int health, int damage, int armor, boolean schooling, boolean university, List<Activity> plan) {
    public static final int DAY_TICKS = 24000;
    /** Everyone eats when hungry; activities above this priority come before the meal. */
    private static final int EAT_PRIORITY = 50;
    /** A tool is fetched before eating and working, but after fighting. */
    private static final int EQUIP_PRIORITY = 60;

    /** Empty when a file is missing or neither it nor its parents say when, with what and in what to work. */
    public static Optional<Profession> of(JobType job) {
        return resolve(job, JobDefinition.DATA.all());
    }

    static Optional<Profession> resolve(JobType job, Map<String, JobDefinition> files) {
        List<JobDefinition> chain = new ArrayList<>(); // the job itself first, the root last
        for (JobType at = job; at != null; at = at.parent().orElse(null)) {
            JobDefinition file = files.get(at.id());
            if (file == null) {
                return Optional.empty();
            }
            chain.add(file);
        }
        Optional<Integer> start = first(chain, JobDefinition::workStart);
        Optional<Integer> end = first(chain, JobDefinition::workEnd);
        Optional<String> tool = first(chain, JobDefinition::tool);
        Optional<String> wardrobe = first(chain, JobDefinition::wardrobe);
        if (start.isEmpty() || end.isEmpty() || tool.isEmpty() || wardrobe.isEmpty()) {
            return Optional.empty();
        }
        Map<Activity, Integer> priorities = new EnumMap<>(Activity.class);
        priorities.put(Activity.EQUIP, EQUIP_PRIORITY);
        priorities.put(Activity.EAT, EAT_PRIORITY);
        chain.reversed().forEach(file -> priorities.putAll(file.activities()));
        List<Activity> plan = priorities.entrySet().stream().filter(entry -> entry.getValue() > 0)
                .sorted(Map.Entry.<Activity, Integer>comparingByValue(Comparator.reverseOrder()))
                .map(Map.Entry::getKey).toList();
        return Optional.of(new Profession(start.get(), end.get(), tool.get(), wardrobe.get(),
                first(chain, JobDefinition::gear), first(chain, JobDefinition::ammo),
                first(chain, JobDefinition::salary).orElse(10), first(chain, JobDefinition::strikes).orElse(false),
                first(chain, JobDefinition::health).orElse(20), first(chain, JobDefinition::damage).orElse(5),
                first(chain, JobDefinition::armor).orElse(0),
                first(chain, JobDefinition::schooling).orElse(false),
                first(chain, JobDefinition::university).orElse(false), plan));
    }

    private static <T> Optional<T> first(List<JobDefinition> chain, Function<JobDefinition, Optional<T>> field) {
        return chain.stream().map(field).flatMap(Optional::stream).findFirst();
    }

    public boolean worksAt(long time) {
        int now = (int) Math.floorMod(time, (long) DAY_TICKS);
        return workStart <= workEnd ? now >= workStart && now < workEnd : now >= workStart || now < workEnd;
    }
}
