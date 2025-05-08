package io.limeup.flexbets.live.config.rabbitmq;

import com.rabbitmq.client.ConnectionFactory;
import io.limeup.flexbets.live.config.LSportsConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class RabbitMQConfig {
    private final LSportsConfig lsportsConfig;

    private static final String PREMATCH_VIRTUAL_HOST = "StmPreMatch";
    private static final String IN_PLAY_VIRTUAL_HOST = "StmInPlay";

    @Bean(name = "preMatchTrade360ConnectionFactory")
    public CachingConnectionFactory preMatchTrade360ConnectionFactory() {
        var rabbitMqConfig = lsportsConfig.getPrematch().getRabbitmq();
        return getConnectionFactory(rabbitMqConfig.getHost(), rabbitMqConfig.getPort(), PREMATCH_VIRTUAL_HOST);
    }

    @Bean(name = "inPlayTrade360ConnectionFactory")
    public CachingConnectionFactory inPlayTrade360ConnectionFactory() {
        var rabbitMqConfig = lsportsConfig.getInplay().getRabbitmq();
        return getConnectionFactory(rabbitMqConfig.getHost(), rabbitMqConfig.getPort(), IN_PLAY_VIRTUAL_HOST);
    }

    private CachingConnectionFactory getConnectionFactory(String host, String port, String virtualHost) {
        CachingConnectionFactory factory = new CachingConnectionFactory();
        factory.setHost(host);
        factory.setPort(Integer.parseInt(port));
        factory.setUsername(lsportsConfig.getUsername());
        factory.setPassword(lsportsConfig.getPassword());
        factory.setVirtualHost(virtualHost);
        factory.setRequestedHeartBeat(580);

        ConnectionFactory rabbitClientFactory = factory.getRabbitConnectionFactory();

        rabbitClientFactory.setAutomaticRecoveryEnabled(true);
        rabbitClientFactory.setNetworkRecoveryInterval(1000);

        return factory;
    }
}
