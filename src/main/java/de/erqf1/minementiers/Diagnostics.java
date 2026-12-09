package de.erqf1.minementiers;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Counts why a name was or was not decorated, so "I don't see anything" can be answered from
 * {@code /minemen-tiers} or the log instead of guessing.
 */
public final class Diagnostics {

    public enum Outcome {
        SHOWN("shown"),
        OFF("turned off in config"),
        WRONG_SERVER("off on this server (onlyOnMinemen)"),
        BAD_NAME("name is not a Minecraft name"),
        WAITING("lookup queued or running"),
        NO_PAGE("no Minemen page / lookup failed"),
        NO_TIER("no tier in this mode");

        public final String text;

        Outcome(String text) {
            this.text = text;
        }
    }

    public enum Place {NAMETAG, ABOVE_HEAD, TAB}

    private static final Map<Place, Map<Outcome, AtomicLong>> COUNTS = new EnumMap<>(Place.class);

    static {
        for (Place place : Place.values()) {
            Map<Outcome, AtomicLong> map = new EnumMap<>(Outcome.class);
            for (Outcome o : Outcome.values()) {
                map.put(o, new AtomicLong());
            }
            COUNTS.put(place, map);
        }
    }

    private Diagnostics() {
    }

    public static void count(Place place, Outcome outcome) {
        COUNTS.get(place).get(outcome).incrementAndGet();
    }

    private static final AtomicLong PASSENGER_WITHOUT_NAME = new AtomicLong();
    private static volatile String passengerSample;

    /** A text riding a player that does not contain the player's name (not decorated). */
    public static void passengerWithoutName(String text) {
        PASSENGER_WITHOUT_NAME.incrementAndGet();
        passengerSample = text.length() > 60 ? text.substring(0, 60) + "..." : text;
    }

    public static String passengerInfo() {
        long n = PASSENGER_WITHOUT_NAME.get();
        return n == 0 ? null : "texts on players without their name: " + n + " (e.g. \"" + passengerSample + "\")";
    }

    /** One line per place with every outcome that happened, for example "tab: shown 812, no tier in this mode 40". */
    public static List<String> summary() {
        List<String> lines = new ArrayList<>();
        for (Place place : Place.values()) {
            StringBuilder sb = new StringBuilder(switch (place) {
                case NAMETAG -> "name tags: ";
                case ABOVE_HEAD -> "above head: ";
                case TAB -> "tab list: ";
            });
            boolean any = false;
            for (Map.Entry<Outcome, AtomicLong> e : COUNTS.get(place).entrySet()) {
                long n = e.getValue().get();
                if (n > 0) {
                    sb.append(any ? ", " : "").append(e.getKey().text).append(' ').append(n);
                    any = true;
                }
            }
            if (!any) {
                sb.append("never asked (nothing rendered yet)");
            }
            lines.add(sb.toString());
        }
        String passenger = passengerInfo();
        if (passenger != null) {
            lines.add(passenger);
        }
        return lines;
    }

    public static boolean anyActivity() {
        for (Map<Outcome, AtomicLong> map : COUNTS.values()) {
            for (AtomicLong n : map.values()) {
                if (n.get() > 0) {
                    return true;
                }
            }
        }
        return false;
    }
}
