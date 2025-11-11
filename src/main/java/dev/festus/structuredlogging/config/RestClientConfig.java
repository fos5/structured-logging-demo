package dev.festus.structuredlogging.config;

import dev.festus.structuredlogging.jsonPlaceHolder.JsonPlaceHolderConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    private final JsonPlaceHolderConfig config;

    public RestClientConfig(JsonPlaceHolderConfig config) {
        this.config = config;
    }

    @Bean
    public RestClient jsonPlaceHolderRestClient() {
        return RestClient.builder()
                .requestFactory(customRequestFactory())
                .baseUrl(config.getBaseUrl())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .requestInterceptor(new ClientLoggerRequestInterceptor(config))
                .build();
    }
    private ClientHttpRequestFactory customRequestFactory(){
        HttpComponentsClientHttpRequestFactory requestFactory = new HttpComponentsClientHttpRequestFactory();
        requestFactory.setConnectTimeout(config.getConnectionTimeout());
        requestFactory.setReadTimeout(config.getConnectionTimeout());
        return requestFactory;
    }
}
