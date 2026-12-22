package com.brandimpact;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.*;
import org.springframework.stereotype.Service;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;

@Service
@Profile("live")
class EncryptedClientStore implements OAuth2AuthorizedClientService {
    record Tokens(String access, Instant issued, Instant expiry, String refresh, Instant refreshIssued, Set<String> scopes) {}
    private final JdbcTemplate db;
    private final ClientRegistrationRepository registrations;
    private final ObjectMapper mapper;
    private final SecretKeySpec key;
    private final SecureRandom randomness=new SecureRandom();
    EncryptedClientStore(JdbcTemplate db,ClientRegistrationRepository registrations,ObjectMapper mapper,
                         @Value("${brand.token-key}") String encoded) {
        this.db=db;this.registrations=registrations;this.mapper=mapper;
        byte[] decoded=Base64.getDecoder().decode(encoded);
        if(decoded.length!=32) throw new IllegalArgumentException("BRAND_TOKEN_KEY must decode to 32 bytes");
        this.key=new SecretKeySpec(decoded,"AES");
        Arrays.fill(decoded,(byte)0);
    }
    @Override @SuppressWarnings("unchecked")
    public <T extends OAuth2AuthorizedClient> T loadAuthorizedClient(String id,String principal) {
        if(!id.equals("google")) return null;
        return (T) db.query("SELECT token_ciphertext FROM brand_oauth_client WHERE principal=?",
                (r,i) -> decode(principal,r.getString(1)),principal).stream().findFirst().orElse(null);
    }
    @Override
    public void saveAuthorizedClient(OAuth2AuthorizedClient client, Authentication auth) {
        if(!client.getClientRegistration().getRegistrationId().equals("google")) return;
        var a=client.getAccessToken();
        var r=client.getRefreshToken();
        var principal=auth.getName();
        var tokens=new Tokens(a.getTokenValue(),a.getIssuedAt(),a.getExpiresAt(),r==null?null:r.getTokenValue(),
                r==null?null:r.getIssuedAt(),a.getScopes());
        String sealed=encode(principal,tokens);
        db.update("INSERT INTO brand_oauth_client(principal,token_ciphertext) VALUES(?,?) ON DUPLICATE KEY UPDATE token_ciphertext=?",
                principal,sealed,sealed);
    }
    @Override
    public void removeAuthorizedClient(String id,String principal) {
        if(id.equals("google")) db.update("DELETE FROM brand_oauth_client WHERE principal=?", principal);
    }
    private String encode(String principal,Tokens tokens) {
        try {
            byte[] nonce=new byte[12];randomness.nextBytes(nonce);
            var cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,key,new GCMParameterSpec(128,nonce));
            cipher.updateAAD(principal.getBytes(StandardCharsets.UTF_8));
            byte[] body=cipher.doFinal(mapper.writeValueAsBytes(tokens));
            byte[] sealed=Arrays.copyOf(nonce,nonce.length+body.length);
            System.arraycopy(body,0,sealed,nonce.length,body.length);
            return Base64.getEncoder().encodeToString(sealed);
        } catch(Exception e){ throw new IllegalStateException("Could not store YouTube connection",e); }
    }
    private OAuth2AuthorizedClient decode(String principal,String ciphertext) {
        try {
            byte[] sealed=Base64.getDecoder().decode(ciphertext);
            var cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Arrays.copyOf(sealed,12)));
            cipher.updateAAD(principal.getBytes(StandardCharsets.UTF_8));
            var t=mapper.readValue(cipher.doFinal(Arrays.copyOfRange(sealed,12,sealed.length)),Tokens.class);
            var access=new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER,t.access(),t.issued(),t.expiry(),t.scopes());
            var refresh=t.refresh()==null?null:new OAuth2RefreshToken(t.refresh(),t.refreshIssued());
            return new OAuth2AuthorizedClient(registrations.findByRegistrationId("google"),principal,access,refresh);
        } catch(Exception e){ throw new IllegalStateException("Could not read YouTube connection",e); }
    }
}

