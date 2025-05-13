package io.limeup.flexbets.live.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "statscore")
@Getter
@Setter
public class StatsScoreConfig {
    private String username;
    private String password;
    private Inplay inplay = new StatsScoreConfig.Inplay();

    @Getter @Setter
    public static class Inplay {
        private Rabbitmq rabbitmq = new Rabbitmq();
    }

    @Getter @Setter
    public static class Rabbitmq {
        private String host;
        private String port;
        private String virtualhost;
    }
}
