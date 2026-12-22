package com.brandimpact;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import static org.junit.jupiter.api.Assertions.*;

class LiveStoreTest {
 @Test void sameDayUpsertSeparateAccountsAndDelete(){
  var ds=new DriverManagerDataSource("jdbc:h2:mem:brandstore;MODE=MySQL;DB_CLOSE_DELAY=-1","sa","");
  new ResourceDatabasePopulator(new ClassPathResource("live-schema.sql")).execute(ds);
  var jdbc=new JdbcTemplate(ds);
  var store=new LiveStore(jdbc,new ObjectMapper().findAndRegisterModules());
  assertTrue(store.linkIfAbsent("owner1","UC1"));
  assertFalse(store.linkIfAbsent("owner1","UC2"));
  assertTrue(store.linkIfAbsent("owner2","UC2"));
  var ch=new YouTubeClient.Channel("UC1","Test","UU1",null,10L);
  var a=new YouTubeClient.Report(ch,List.of(new YouTubeClient.Video("A","Title","2026-12-11",10L,null,null)));
  var b=new YouTubeClient.Report(ch,List.of(new YouTubeClient.Video("A","Title","2026-12-11",30L,null,null)));
  store.write("owner1",a,Instant.parse("2026-12-19T10:00:00Z"));
  store.write("owner1",b,Instant.parse("2026-12-19T14:00:00Z"));
  assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM brand_snapshot",Integer.class));
  assertEquals(30L,store.latest("owner1").orElseThrow().report().videos().get(0).views());
  assertTrue(store.latest("owner2").isEmpty());
  store.unlink("owner1");
  assertTrue(store.latest("owner1").isEmpty());
  assertTrue(store.link("owner2").isPresent());
 }
}
