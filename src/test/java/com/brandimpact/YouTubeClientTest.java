package com.brandimpact;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class YouTubeClientTest {
 @Test void findsOwnedChannelAndBatchesVideoIdsWithoutInventingCounts(){
   RestClient.Builder builder=RestClient.builder().baseUrl("https://youtube.example");
   var server=MockRestServiceServer.bindTo(builder).build();
   server.expect(requestTo(org.hamcrest.Matchers.containsString("/channels?")))
         .andExpect(queryParam("mine","true")).andExpect(header("Authorization","Bearer test-token"))
         .andRespond(withSuccess("""
            {"items":[{"id":"UCown","snippet":{"title":"Owned"},"contentDetails":{"relatedPlaylists":{"uploads":"UUown"}},"statistics":{"hiddenSubscriberCount":true,"viewCount":"100"}}]}
            """,MediaType.APPLICATION_JSON));
   server.expect(requestTo(org.hamcrest.Matchers.containsString("/playlistItems?")))
         .andExpect(queryParam("playlistId","UUown")).andRespond(withSuccess("""
            {"items":[{"contentDetails":{"videoId":"one"}},{"contentDetails":{"videoId":"two"}}]}
            """,MediaType.APPLICATION_JSON));
   server.expect(requestTo(org.hamcrest.Matchers.containsString("/videos?")))
         .andExpect(queryParam("id","one,two")).andRespond(withSuccess("""
            {"items":[{"id":"two","snippet":{"title":"Do not show","channelId":"UCother"},"statistics":{"viewCount":"500"}},{"id":"one","snippet":{"title":"Newest","channelId":"UCown"},"statistics":{"viewCount":"123","likeCount":"0"}}]}
            """,MediaType.APPLICATION_JSON));
   var client=new YouTubeClient(builder.build());
   var channel=client.channels("test-token").get(0);
   assertNull(channel.subscribers());
   var report=client.report("test-token",channel);
   assertEquals(1,report.videos().size());
   var video=report.videos().get(0);
   assertEquals(123L,video.views());assertEquals(0L,video.likes());assertNull(video.comments());
   server.verify();
 }
}
