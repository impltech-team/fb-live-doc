package io.limeup.flexbets.live.config.resttemplate;

import io.limeup.flexbets.live.error.Trade360ApiErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class Trade360ApiConfig {

    @Bean
    public RestTemplate trade360RestTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        restTemplate.setErrorHandler(new Trade360ApiErrorHandler());
        return restTemplate;
    }
}
