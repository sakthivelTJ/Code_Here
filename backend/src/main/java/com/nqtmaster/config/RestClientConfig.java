package com.nqtmaster.config;

import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Configures bounded connect and read timeouts for outbound RestClient calls (AI providers and code sandboxes).
 */
@Configuration
public class RestClientConfig {

    @Bean
    RestClientCustomizer outboundTimeoutCustomizer() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(22));
        return builder -> builder.requestFactory(requestFactory);
    }
}
