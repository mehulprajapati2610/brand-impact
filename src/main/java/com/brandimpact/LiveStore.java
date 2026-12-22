package com.brandimpact;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.*;
import java.util.*;

final class LiveStore {
    record Link(String principal,String channelId) {}
    record Snapshot(String syncedAt, YouTubeClient.Report report) {}
    private final JdbcTemplate db;
    private final ObjectMapper json;
    LiveStore(JdbcTemplate db,ObjectMapper json){this.db=db;this.json=json;}
    List<Link> links(){return db.query("SELECT principal,channel_id FROM brand_channel",(r,i)->new Link(r.getString(1),r.getString(2)));}
    Optional<Link> link(String principal){
        return db.query("SELECT principal,channel_id FROM brand_channel WHERE principal=?",
            (r,i)->new Link(r.getString(1),r.getString(2)),principal).stream().findFirst();
    }
    boolean linkIfAbsent(String principal,String id){
        db.update("INSERT INTO brand_channel(principal,channel_id) VALUES(?,?) ON DUPLICATE KEY UPDATE principal=principal",principal,id);
        return link(principal).filter(x->x.channelId().equals(id)).isPresent();
    }
    void unlink(String principal){db.update("DELETE FROM brand_channel WHERE principal=?",principal);}
    Optional<Snapshot> latest(String principal){
        return db.query("SELECT synced_at,report_json FROM brand_snapshot WHERE principal=? ORDER BY observed_day DESC LIMIT 1",
              (r,i)->new Snapshot(r.getString(1),read(r.getString(2))),principal).stream().findFirst();
    }
    void write(String principal,YouTubeClient.Report report,Instant when) {
        var day=when.atZone(ZoneOffset.UTC).toLocalDate();
        var body=writeJson(report);
        db.update("INSERT INTO brand_snapshot(principal,observed_day,synced_at,report_json) VALUES(?,?,?,?) "
              +"ON DUPLICATE KEY UPDATE synced_at=?,report_json=?",principal,day,when.toString(),body,when.toString(),body);
        // Titles and other non-statistical metadata never linger in this store beyond 30 days.
        db.update("DELETE FROM brand_snapshot WHERE principal=? AND observed_day<=?",principal,day.minusDays(30));
    }
    void purgeExpired(){
        db.update("DELETE FROM brand_snapshot WHERE observed_day<=?",LocalDate.now(ZoneOffset.UTC).minusDays(30));
    }
    private String writeJson(YouTubeClient.Report value){
        try{return json.writeValueAsString(value);}catch(Exception e){throw new IllegalStateException("Cannot store snapshot",e);}
    }
    private YouTubeClient.Report read(String value){
        try{return json.readValue(value,YouTubeClient.Report.class);}catch(Exception e){throw new IllegalStateException("Cannot read snapshot",e);}
    }
}

