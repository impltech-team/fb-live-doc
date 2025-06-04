package io.limeup.flexbets.live.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "lsports")
@Getter
@Setter
public class LSportsConfig {
    private String username;
    private String password;
    private Inplay inplay = new Inplay();
    private Prematch prematch = new Prematch();

    @Getter @Setter
    public static class Inplay {
        private String packageId;
        private Rabbitmq rabbitmq = new Rabbitmq();
    }

    @Getter @Setter
    public static class Prematch {
        private String packageId;
        private Rabbitmq rabbitmq = new Rabbitmq();
    }

    @Getter @Setter
    public static class Rabbitmq {
        private String host;
        private String port;
        private String virtualhost;
    }
}
