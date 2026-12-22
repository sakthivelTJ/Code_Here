package com.nqtmaster.config;

import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import java.time.Duration;

/**
 * Configures HTTP/1.1 connect and read timeouts for outbound RestClient calls (AI providers and code sandboxes).
 */
@Configuration
public class RestClientConfig {

    @Bean
    RestClientCustomizer outboundTimeoutCustomizer() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(10));
        requestFactory.setReadTimeout(Duration.ofSeconds(40));
        return builder -> builder.requestFactory(requestFactory);
    }
}
