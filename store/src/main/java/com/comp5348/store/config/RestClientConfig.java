package com.comp5348.store.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class RestClientConfig {
    @Bean
    RestClient restClient(@Value("${store.http-timeout-ms:3000}") int timeoutMs) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(timeoutMs));
        return RestClient.builder().requestFactory(requestFactory).build();
//        return RestClient.builder()
//                .requestFactory(factory -> {
//                    factory.setConnectTimeout(Duration.ofMillis(timeoutMs));
//                    factory.setReadTimeout(Duration.ofMillis(timeoutMs));
//                })
//                .build();
    }
}
