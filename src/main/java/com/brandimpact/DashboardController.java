package com.brandimpact;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import java.util.Map;

@Controller
class DashboardController {
    private final Environment environment;
    private final DemoWeeklyReport reports;
    DashboardController(Environment environment,DemoWeeklyReport reports) {this.environment=environment;this.reports=reports;}
    @GetMapping("/")
    String dashboard(Model model,@RequestParam(required=false) String connection) {
        var r=reports.current();
        model.addAttribute("liveEnabled",environment.matchesProfiles("live"));
        model.addAttribute("connection",connection);
        model.addAttribute("score",r.score());
        model.addAttribute("deltaCopy",r.delta()==0?"No change from last week":
            (r.delta()>0?"↑ ":"↓ ")+Math.abs(r.delta())+(Math.abs(r.delta())==1?" point":" points")+" from last week");
        model.addAttribute("levelReason",r.levelReason());
        model.addAttribute("deltaReason",r.deltaReason());
        model.addAttribute("reach",r.reach());
        model.addAttribute("engagement",r.engagement());
        model.addAttribute("growth",r.growth());
        model.addAttribute("videos",r.videos());
        model.addAttribute("actions",r.actions());
        return "dashboard";
    }
    @GetMapping("/api/demo/report")
    @ResponseBody Map<String,Object> demo() {
        var r=reports.current();
        return Map.of("source","synthetic","score",r.score(),"videos",r.videos(),"actions",r.actions(),
                      "weeklyChange",r.delta(),"levelReason",r.levelReason(),"deltaReason",r.deltaReason());
    }
}
