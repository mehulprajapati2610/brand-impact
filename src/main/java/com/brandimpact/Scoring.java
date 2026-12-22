package com.brandimpact;

import java.util.OptionalDouble;

final class Scoring {
    private Scoring() {}
    record Scores(OptionalDouble reach, OptionalDouble engagement, OptionalDouble growth) {
        OptionalDouble overall() {
            if (reach.isEmpty() || engagement.isEmpty() || growth.isEmpty()) return OptionalDouble.empty();
            return OptionalDouble.of(.30 * reach.getAsDouble() + .40 * engagement.getAsDouble() + .30 * growth.getAsDouble());
        }
    }
    static Scores score(double avgViews, long subscribers, long likes, long comments, long views,
                        long subscribersBefore, long subscribersNow, long earlierWindowViews, long currentWindowViews) {
        var reach = subscribers <= 0 || !Double.isFinite(avgViews) || avgViews < 0
                ? OptionalDouble.empty() : OptionalDouble.of(normalize(avgViews / subscribers, .20));
        var engagement = views <= 0 || likes < 0 || comments < 0
                ? OptionalDouble.empty() : OptionalDouble.of(normalize(((double) likes + comments) / views, .05));
        var sg = change(subscribersBefore, subscribersNow);
        var vg = change(earlierWindowViews, currentWindowViews);
        var growth = sg.isEmpty() || vg.isEmpty() ? OptionalDouble.empty()
                : OptionalDouble.of((normalize(sg.getAsDouble(), .05) + normalize(vg.getAsDouble(), .05)) / 2);
        return new Scores(reach, engagement, growth);
    }
    static OptionalDouble change(long before, long now) {
        return before <= 0 || now < 0 ? OptionalDouble.empty() : OptionalDouble.of(((double) now - before) / before);
    }
    private static double normalize(double ratio, double maximum) { return 100 * Math.max(0, Math.min(1, ratio / maximum)); }
}

