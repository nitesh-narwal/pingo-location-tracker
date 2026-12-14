package me.niteshh.pingo;

/** How long until the edge of a place, in words. */
final class Eta {

    /** Slower than this is standing still, and standing still has no arrival time. */
    static final double MOVING_METERS_PER_SECOND = 0.8;
    static final long MAX_MINUTES = 180;

    private Eta() { }

    /** "about 14 min", "about 1 h 20 min", "under a minute"; empty when it would be a guess. */
    static String words(double metersToGo, double metersPerSecond) {
        if (metersToGo <= 0 || metersPerSecond < MOVING_METERS_PER_SECOND) return "";
        long minutes = Math.round(metersToGo / metersPerSecond / 60);
        if (minutes > MAX_MINUTES) return "";
        if (minutes < 1) return "under a minute";
        if (minutes < 60) return "about " + minutes + " min";
        long hours = minutes / 60;
        long rest = minutes % 60;
        return "about " + hours + " h" + (rest == 0 ? "" : " " + rest + " min");
    }
}
