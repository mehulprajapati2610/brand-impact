package com.brandimpact;
import java.util.List;

final class DemoReport {
    record Video(String title, long totalViews) {}
    record Action(String title, String evidence) {}
    static int points(double normalized, int max) { return (int)Math.round(normalized * max / 100); }
    static List<Action> actions(double recentEngagement, double priorEngagement, int comparableVideos,
                                long breakoutViews, long baselineViews) {
        var result = new java.util.ArrayList<Action>();
        if (comparableVideos >= 3 && priorEngagement > 0 && recentEngagement < priorEngagement * .8) {
            var evidence = String.format(java.util.Locale.ROOT, "Engagement fell to %.1f%%. Ask a question viewers can answer in one sentence.", recentEngagement * 100);
            result.add(new Action("Pin one specific question", evidence));
        }
        if (comparableVideos >= 3 && baselineViews > 0 && breakoutViews / (double)baselineViews >= 3) {
            result.add(new Action("Make a follow-up to your top video",
                    "Your top upload drew at least 3× your typical first-week views. Try a sequel."));
        }
        return List.copyOf(result);
    }
    static final Scoring.Scores CURRENT = Scoring.score(2120, 1020, 206, 34, 10000, 1000, 1020, 10000, 10300);
    static final Scoring.Scores PREVIOUS = Scoring.score(2120, 1010, 279, 31, 10000, 1000, 1010, 10000, 10350);
    static final List<Video> VIDEOS = List.of(new Video("Inside the studio", 4250), new Video("How we plan a shoot", 1460));
}
