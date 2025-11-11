package dev.festus.structuredlogging.jsonPlaceHolder;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "jsonplaceholder")
@Data
public class JsonPlaceHolderConfig {
    private String baseUrl;
    private int connectionTimeout;
}
