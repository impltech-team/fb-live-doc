package io.limeup.flexbets.live.config.rabbitmq.listeners;

import io.limeup.flexbets.live.config.LSportsConfig;
import io.limeup.flexbets.live.model.enums.RabbitMQHost;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

import static io.limeup.flexbets.live.model.enums.RabbitMQHost.IN_PLAY;

@Service
@Slf4j
public class DynamicListenerService {

    private final SimpleRabbitListenerContainerFactory preMatchtrade360Factory;
    private final SimpleRabbitListenerContainerFactory inPlayTrade360Factory;
    private final LSportsConfig lSportsConfig;

    public DynamicListenerService(@Qualifier("preMatchTrade360ListenerFactory") SimpleRabbitListenerContainerFactory preMatchtrade360Factory,
                                  @Qualifier("inPlayTrade360ListenerFactory") SimpleRabbitListenerContainerFactory inPlayTrade360Factory,
                                  LSportsConfig lSportsConfig) {
        this.preMatchtrade360Factory = preMatchtrade360Factory;
        this.inPlayTrade360Factory = inPlayTrade360Factory;
        this.lSportsConfig = lSportsConfig;
    }

    public void registerListener(RabbitMQHost host) {
        SimpleRabbitListenerContainerFactory factory =
                switch (host) {
                    case IN_PLAY -> inPlayTrade360Factory;
                    case PREMATCH -> preMatchtrade360Factory;
                };

        var packageId = IN_PLAY.equals(host) ? lSportsConfig.getInplay().getPackageId() : lSportsConfig.getPrematch().getPackageId();
        var queueName = String.format("_%s_", packageId);

        SimpleMessageListenerContainer container = factory.createListenerContainer();
        log.info("📥 [RabbitMQ] Listening to queue: {}", queueName);
        container.setQueueNames(queueName);
        container.setMessageListener((Message message) -> {
            String msg = new String(message.getBody(), StandardCharsets.UTF_8);
            log.info("Host: {}, Message: {}", host.name(), msg);
        });

        container.start();
    }
}
