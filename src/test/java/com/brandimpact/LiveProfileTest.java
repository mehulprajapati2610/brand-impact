package com.brandimpact;

import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
 "spring.datasource.url=jdbc:h2:mem:liveprofile;MODE=MySQL;DB_CLOSE_DELAY=-1",
 "spring.datasource.username=sa", "spring.datasource.password=",
 "spring.security.oauth2.client.registration.google.client-id=test-client",
 "spring.security.oauth2.client.registration.google.client-secret=test-secret",
 "brand.token-key=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
 "brand.refresh-cron=-","brand.demo-weekly-cron=-"
})
@ActiveProfiles("live")
@AutoConfigureMockMvc
class LiveProfileTest {
 @Autowired MockMvc mvc;
 @Autowired EncryptedClientStore clients;
 @Autowired ClientRegistrationRepository registrations;
 @Autowired JdbcTemplate db;

 @Test void connectUsesConsentAndLiveRouteRequiresSignIn() throws Exception {
   mvc.perform(get("/")).andExpect(status().isOk()).andExpect(content().string(containsString("Connect YouTube")));
   mvc.perform(get("/live")).andExpect(status().is3xxRedirection());
   mvc.perform(get("/oauth2/authorization/google")).andExpect(status().is3xxRedirection())
      .andExpect(header().string("Location",containsString("access_type=offline")))
      .andExpect(header().string("Location",containsString("code_challenge=")))
      .andExpect(header().string("Location",containsString("youtube.readonly")));
 }
 @Test void encryptedTokensRoundTripWithoutPlaintextInDatabase() {
   var auth=UsernamePasswordAuthenticationToken.authenticated("owner",null,Set.of());
   var issued=Instant.parse("2026-12-19T00:00:00Z");
   var access=new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER,"sample-access-token",issued,issued.plusSeconds(3600));
   var refresh=new OAuth2RefreshToken("sample-refresh-token",issued);
   clients.saveAuthorizedClient(new OAuth2AuthorizedClient(registrations.findByRegistrationId("google"),"owner",access,refresh),auth);
   var sealed=db.queryForObject("SELECT token_ciphertext FROM brand_oauth_client WHERE principal='owner'",String.class);
   assertFalse(sealed.contains("sample-refresh-token"));
   assertEquals("sample-refresh-token",clients.loadAuthorizedClient("google","owner").getRefreshToken().getTokenValue());
   clients.removeAuthorizedClient("google","owner");
   assertNull(clients.loadAuthorizedClient("google","owner"));
 }
}
