package io.limeup.flexbets.live.config.rabbitmq;

import com.rabbitmq.client.ConnectionFactory;
import io.limeup.flexbets.live.config.LSportsConfig;
import io.limeup.flexbets.live.config.StatsScoreConfig;
import io.limeup.flexbets.live.model.enums.RabbitMQHost;
import io.limeup.flexbets.live.service.trade360.Trade360ClientService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.Connection;
import org.springframework.amqp.rabbit.connection.ConnectionListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
@Slf4j
//TODO check if we need alert(if it will be added) onCreate or onClose methods
public class RabbitMQConfig {
    private final LSportsConfig lsportsConfig;
    private final StatsScoreConfig statsScoreConfig;
    private final Trade360ClientService trade360ClientService;

    @Bean(name = "preMatchTrade360ConnectionFactory")
    public CachingConnectionFactory preMatchTrade360ConnectionFactory() {
        var rabbitMqConfig = lsportsConfig.getPrematch().getRabbitmq();
        CachingConnectionFactory factory = getConnectionFactory(rabbitMqConfig.getHost(), rabbitMqConfig.getPort(),
                lsportsConfig.getUsername(), lsportsConfig.getPassword(), rabbitMqConfig.getVirtualhost());

        factory.addConnectionListener(new ConnectionListener() {
            @Override
            public void onCreate(Connection connection) {
                boolean isDataSend = trade360ClientService.getActualDataFromSnapshotAndSendAsRedisEvent(RabbitMQHost.PREMATCH.name());
                if (isDataSend) {
                    log.info("🔄 PREMATCH Trade360 RabbitMQ connected/reconnected");
                } else {
                    log.warn("⚠️ PREMATCH Trade360 RabbitMQ connection process is failed");
                }
            }

            @Override
            public void onClose(Connection connection) {
                log.warn("⚠️ PREMATCH Trade360 RabbitMQ connection closed");
            }
        });

        return factory;
    }

    @Bean(name = "inPlayTrade360ConnectionFactory")
    public CachingConnectionFactory inPlayTrade360ConnectionFactory() {
        var rabbitMqConfig = lsportsConfig.getInplay().getRabbitmq();
        CachingConnectionFactory factory = getConnectionFactory(rabbitMqConfig.getHost(), rabbitMqConfig.getPort(),
                lsportsConfig.getUsername(), lsportsConfig.getPassword(), rabbitMqConfig.getVirtualhost());

        factory.addConnectionListener(new ConnectionListener() {
            @Override
            public void onCreate(Connection connection) {
                log.info("🔄 IN_PLAY Trade360 RabbitMQ connected/reconnected");
            }

            @Override
            public void onClose(Connection connection) {
                log.warn("⚠️ IN_PLAY Trade360 RabbitMQ connection closed");
            }
        });

        return factory;
    }

    @Bean(name = "inPlayStateScoreConnectionFactory")
    public CachingConnectionFactory inPlayStateScoreConnectionFactory() {
        var rabbitMqConfig = statsScoreConfig.getInplay().getRabbitmq();
        CachingConnectionFactory factory = getConnectionFactory(rabbitMqConfig.getHost(), rabbitMqConfig.getPort(),
                statsScoreConfig.getUsername(), statsScoreConfig.getPassword(), rabbitMqConfig.getVirtualhost());

        factory.addConnectionListener(new ConnectionListener() {
            @Override
            public void onCreate(Connection connection) {
                log.info("🔄 IN_PLAY StatScore RabbitMQ connected/reconnected");
            }

            @Override
            public void onClose(Connection connection) {
                log.warn("⚠️ IN_PLAY StatScore RabbitMQ connection closed");
            }
        });

        return factory;
    }

    private CachingConnectionFactory getConnectionFactory(String host, String port, String username,
                                                          String password, String virtualHost) {
        CachingConnectionFactory factory = new CachingConnectionFactory();
        factory.setHost(host);
        factory.setPort(Integer.parseInt(port));
        factory.setUsername(username);
        factory.setPassword(password);
        factory.setVirtualHost(virtualHost);
        factory.setRequestedHeartBeat(580);

        ConnectionFactory rabbitClientFactory = factory.getRabbitConnectionFactory();

        rabbitClientFactory.setAutomaticRecoveryEnabled(true);
        rabbitClientFactory.setNetworkRecoveryInterval(1000);

        return factory;
    }
}
