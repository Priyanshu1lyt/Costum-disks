package com.abilitydiscs;

import java.util.Comparator;
import java.util.PriorityQueue;

/** Tiny tick scheduler used for animated effects. Cleared on server stop. */
public final class Scheduler {
    private record Entry(int at, long seq, Runnable task) {}

    private static final PriorityQueue<Entry> QUEUE =
            new PriorityQueue<>(Comparator.comparingInt(Entry::at).thenComparingLong(Entry::seq));
    private static long seq = 0;

    private Scheduler() {}

    public static void schedule(int atTick, Runnable task) { QUEUE.add(new Entry(atTick, seq++, task)); }

    public static void tick(int now) {
        while (!QUEUE.isEmpty() && QUEUE.peek().at() <= now) {
            Entry e = QUEUE.poll();
            try { e.task().run(); } catch (Throwable t) { AbilityDiscsMod.LOGGER.error("Scheduled task failed", t); }
        }
    }

    public static void clear() { QUEUE.clear(); }
}
