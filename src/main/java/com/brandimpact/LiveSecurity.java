package com.brandimpact;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.client.RestClient;
import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
@Profile("live")
class LiveSecurity {
    @Bean(destroyMethod="close")
    HikariDataSource dataSource(@Value("${spring.datasource.url}") String url,
      @Value("${spring.datasource.username}") String user, @Value("${spring.datasource.password}") String password) {
        var ds = new HikariDataSource();
        ds.setJdbcUrl(url); ds.setUsername(user); ds.setPassword(password); ds.setMaximumPoolSize(5);
        return ds;
    }

    @Bean
    SecurityFilterChain liveFilterChain(HttpSecurity http, ClientRegistrationRepository registrations,
                                      OAuth2AuthorizedClientService clients) throws Exception {
        var resolver = new DefaultOAuth2AuthorizationRequestResolver(registrations, "/oauth2/authorization");
        resolver.setAuthorizationRequestCustomizer(builder -> {
            OAuth2AuthorizationRequestCustomizers.withPkce().accept(builder);
            builder.additionalParameters(params -> {
                params.put("access_type","offline");
                params.put("prompt","consent select_account");
            });
        });
        return http.authorizeHttpRequests(a -> a.requestMatchers("/","/api/demo/report","/privacy","/error","/oauth2/**","/login/**").permitAll()
                        .requestMatchers("/live","/live/**").authenticated().anyRequest().denyAll())
                   .oauth2Login(a -> a.authorizationEndpoint(e -> e.authorizationRequestResolver(resolver))
                           .authorizedClientService(clients).defaultSuccessUrl("/live", true).failureUrl("/?connection=failed"))
                   .build();
    }

    @Bean
    AuthorizedClientServiceOAuth2AuthorizedClientManager refreshManager(ClientRegistrationRepository registrations,
                                                                         OAuth2AuthorizedClientService clients) {
        var manager=new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations,clients);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder().refreshToken().build());
        return manager;
    }

    @Bean
    YouTubeClient youtubeClient() { return new YouTubeClient(http("https://www.googleapis.com/youtube/v3")); }

    @Bean
    LiveStore liveStore(JdbcTemplate jdbc, com.fasterxml.jackson.databind.ObjectMapper json) { return new LiveStore(jdbc,json); }

    static RestClient http(String url) {
        var req=new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build());
        req.setReadTimeout(Duration.ofSeconds(15));
        return RestClient.builder().baseUrl(url).requestFactory(req).build();
    }
}

@Configuration
@Profile("!live")
class DemoSecurity {
    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(a -> a.requestMatchers("/","/api/demo/report","/error").permitAll().anyRequest().denyAll()).build();
    }
}

