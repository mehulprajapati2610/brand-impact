package com.brandimpact;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClientResponseException;

@Service
@Profile("live")
class LiveReports {
    static final class Reconnect extends RuntimeException {}
    private final LiveStore db;
    private final YouTubeClient api;
    private final OAuth2AuthorizedClientManager manager;
    private final OAuth2AuthorizedClientService clients;
    private final org.slf4j.Logger log=LoggerFactory.getLogger(getClass());
    LiveReports(LiveStore db,YouTubeClient api,AuthorizedClientServiceOAuth2AuthorizedClientManager manager,
                OAuth2AuthorizedClientService clients) {
        this.db=db;this.api=api;this.manager=manager;this.clients=clients;
    }

    List<YouTubeClient.Channel> eligible(String principal) {
        return authorizedChannels(principal,token(principal));
    }

    private List<YouTubeClient.Channel> authorizedChannels(String principal,String token) {
        try {return api.channels(token);}
        catch(RestClientResponseException e){
            if(e.getStatusCode().value()==401){clear(principal);throw new Reconnect();}
            throw e;
        }
    }

    synchronized void confirm(String principal,String channelId) {
        var authorized=eligible(principal).stream().anyMatch(c->c.id().equals(channelId));
        if(!authorized || !db.linkIfAbsent(principal,channelId)) throw new IllegalArgumentException("Choose one authorized channel.");
        sync(principal);
    }

    synchronized boolean syncOnRequest(String principal) {
        if(db.latest(principal).map(x->Instant.parse(x.syncedAt()).isAfter(Instant.now().minusSeconds(60))).orElse(false)) return false;
        sync(principal);
        return true;
    }

    synchronized void sync(String principal) {
        var link=db.link(principal).orElseThrow(Reconnect::new);
        String token=token(principal);
        var channel=authorizedChannels(principal,token).stream()
                .filter(c->c.id().equals(link.channelId())).findFirst();
        if(channel.isEmpty()){ clear(principal);throw new Reconnect(); }
        try {db.write(principal,api.report(token,channel.get()),Instant.now());}
        catch(RestClientResponseException e){
            if(e.getStatusCode().value()==401){ clear(principal);throw new Reconnect(); }
            throw e;
        }
    }

    @Scheduled(cron="${brand.refresh-cron:0 0 3 * * *}",zone="UTC")
    void daily() {
        db.purgeExpired();
        for(var link:db.links()){
            try {sync(link.principal());}
            catch(Reconnect e){log.info("Cleared an expired or revoked YouTube connection.");}
            catch(RuntimeException e){log.warn("Daily YouTube sync failed ({})",e.getClass().getSimpleName());}
        }
    }

    synchronized boolean disconnect(String principal) {
        var c=clients.loadAuthorizedClient("google",principal);
        boolean revoked=true;
        if(c!=null){
            var payload=new LinkedMultiValueMap<String,String>();
            payload.add("token",c.getRefreshToken()==null?c.getAccessToken().getTokenValue():c.getRefreshToken().getTokenValue());
            try {LiveSecurity.http("https://oauth2.googleapis.com").post().uri("/revoke")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED).body(payload).retrieve().toBodilessEntity();}
            catch(RestClientResponseException e){revoked=e.getStatusCode().value()==400;}
            catch(RuntimeException e){revoked=false;}
        }
        clear(principal);
        return revoked;
    }

    private String token(String principal) {
        try {
            var client=manager.authorize(OAuth2AuthorizeRequest.withClientRegistrationId("google").principal(principal).build());
            if(client==null||client.getAccessToken().getExpiresAt()==null||!client.getAccessToken().getExpiresAt().isAfter(Instant.now())){
                clear(principal);throw new Reconnect();
            }
            return client.getAccessToken().getTokenValue();
        } catch(OAuth2AuthorizationException e){
            if("invalid_grant".equals(e.getError().getErrorCode())){
                clear(principal);throw new Reconnect();
            }
            throw e;
        }
    }

    private void clear(String principal) {
        db.unlink(principal);
        clients.removeAuthorizedClient("google",principal);
    }
}

