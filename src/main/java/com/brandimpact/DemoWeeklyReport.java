package com.brandimpact;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
final class DemoWeeklyReport {
    record Weekly(long score, int reach, int engagement, int growth, long delta, String levelReason, String deltaReason,
                  List<DemoReport.Action> actions, List<DemoReport.Video> videos) {}
    private volatile Weekly report=build();

    Weekly current(){return report;}

    @Scheduled(cron="${brand.demo-weekly-cron:0 10 3 * * MON}",zone="UTC")
    void refresh(){report=build();}

    private static Weekly build(){
        var score=DemoReport.CURRENT;
        var previous=DemoReport.PREVIOUS;
        int[] weights={30,40,30};
        String[] names={"Reach","Engagement","Growth"};
        double[] now={score.reach().orElseThrow(),score.engagement().orElseThrow(),score.growth().orElseThrow()};
        double[] last={previous.reach().orElseThrow(),previous.engagement().orElseThrow(),previous.growth().orElseThrow()};
        int best=0,gap=0,change=0;
        for(int i=1;i<3;i++){
            if(now[i]>now[best])best=i;
            if((100-now[i])*weights[i]>(100-now[gap])*weights[gap])gap=i;
            if(Math.abs(now[i]-last[i])*weights[i]>Math.abs(now[change]-last[change])*weights[change])change=i;
        }
        String level=names[best]+(now[best]>=100?" hit full marks. ":" led this week. ")+names[gap]+" was the biggest gap.";
        String movement=change==1?"Engagement went from 3.1% to 2.4%.":names[change]+" made the largest change.";
        long current=Math.round(score.overall().orElseThrow());
        long prior=Math.round(previous.overall().orElseThrow());
        return new Weekly(current,DemoReport.points(now[0],30),DemoReport.points(now[1],40),DemoReport.points(now[2],30),
                          current-prior,level,movement,DemoReport.actions(.024,.031,3,3600,1200),DemoReport.VIDEOS);
    }
}
