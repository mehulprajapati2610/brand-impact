package com.brandimpact;

import java.security.Principal;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@Profile("live")
class LiveController {
    private final LiveStore store;
    private final LiveReports reports;
    LiveController(LiveStore store,LiveReports reports){ this.store=store;this.reports=reports; }

    @GetMapping("/live")
    String live(Principal who,Model view,@RequestParam(required=false) String status) {
        String p=who.getName();view.addAttribute("status",status);
        view.addAttribute("linked",store.link(p).isPresent());
        if(store.link(p).isPresent()) {
            var latest=store.latest(p).orElse(null);
            view.addAttribute("latest",latest);
            view.addAttribute("stale",latest!=null && java.time.Instant.parse(latest.syncedAt()).isBefore(java.time.Instant.now().minus(java.time.Duration.ofHours(26))));
        } else {
            try {view.addAttribute("candidates",reports.eligible(p));}
            catch(LiveReports.Reconnect e){view.addAttribute("reconnect",true);}
            catch(RuntimeException e){view.addAttribute("status","unavailable");}
        }
        return "live";
    }

    @PostMapping("/live/confirm")
    String confirm(Principal who,@RequestParam String channelId) {
        try {reports.confirm(who.getName(),channelId);return "redirect:/live";}
        catch(LiveReports.Reconnect e){return "redirect:/live?status=reconnect";}
        catch(IllegalArgumentException e){return "redirect:/live?status=choice";}
        catch(RuntimeException e){return "redirect:/live?status=unavailable";}
    }

    @PostMapping("/live/sync")
    String sync(Principal who) {
        try {
            if(!reports.syncOnRequest(who.getName())) return "redirect:/live?status=recent";
            return "redirect:/live";
        }
        catch(LiveReports.Reconnect e){return "redirect:/live?status=reconnect";}
        catch(RuntimeException e){return "redirect:/live?status=unavailable";}
    }

    @PostMapping("/live/disconnect")
    String disconnect(Principal who) {
        return reports.disconnect(who.getName()) ? "redirect:/?connection=deleted" : "redirect:/?connection=revoke";
    }

    @GetMapping("/privacy")
    String privacy(){return "privacy";}
}

