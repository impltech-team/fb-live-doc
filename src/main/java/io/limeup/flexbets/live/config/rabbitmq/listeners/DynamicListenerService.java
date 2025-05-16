package io.limeup.flexbets.live.config.rabbitmq.listeners;

import io.limeup.flexbets.live.config.LSportsConfig;
import io.limeup.flexbets.live.config.StatsScoreConfig;
import io.limeup.flexbets.live.model.enums.RabbitMQHost;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static io.limeup.flexbets.live.model.enums.RabbitMQHost.IN_PLAY;
import static io.limeup.flexbets.live.model.enums.RabbitMQHost.PREMATCH;

@Service
@Slf4j
public class DynamicListenerService {

    private final SimpleRabbitListenerContainerFactory preMatchtrade360Factory;
    private final SimpleRabbitListenerContainerFactory inPlayTrade360Factory;
    private final SimpleRabbitListenerContainerFactory inPlayStateScoreFactory;
    private final LSportsConfig lSportsConfig;
    private final StatsScoreConfig statsScoreConfig;
    private final RedisTemplate<String, String> redisTemplate;

    public DynamicListenerService(@Qualifier("preMatchTrade360ListenerFactory") SimpleRabbitListenerContainerFactory preMatchtrade360Factory,
                                  @Qualifier("inPlayTrade360ListenerFactory") SimpleRabbitListenerContainerFactory inPlayTrade360Factory,
                                  @Qualifier("inPlayStateScoreListenerFactory") SimpleRabbitListenerContainerFactory inPlayStateScoreFactory,
                                  LSportsConfig lSportsConfig, StatsScoreConfig statsScoreConfig, RedisTemplate<String, String> redisTemplate) {
        this.preMatchtrade360Factory = preMatchtrade360Factory;
        this.inPlayTrade360Factory = inPlayTrade360Factory;
        this.inPlayStateScoreFactory = inPlayStateScoreFactory;
        this.lSportsConfig = lSportsConfig;
        this.statsScoreConfig = statsScoreConfig;
        this.redisTemplate = redisTemplate;
    }

    public void registerListener(RabbitMQHost host) {

        SimpleRabbitListenerContainerFactory factory =
                switch (host) {
                    case IN_PLAY -> inPlayTrade360Factory;
                    case PREMATCH -> preMatchtrade360Factory;
                    case STATS_SCORE -> inPlayStateScoreFactory;
                };
        // stascore queue is equal to  host username
        var queueName = statsScoreConfig.getUsername();
        if (host.equals(IN_PLAY) || host.equals(PREMATCH)) {
            var packageId = IN_PLAY.equals(host) ? lSportsConfig.getInplay().getPackageId() : lSportsConfig.getPrematch().getPackageId();
            queueName = String.format("_%s_", packageId);
        }

        SimpleMessageListenerContainer container = factory.createListenerContainer();
        log.info("📥 [RabbitMQ] Listening to queue: {}", queueName);
        container.setQueueNames(queueName);
        container.setMessageListener((Message message) -> {
            String msg = new String(message.getBody(), StandardCharsets.UTF_8);

            log.info("Host: {}, Message: {}", host.name(), msg);
            String redisKey = "events:" + host.name().toLowerCase();
            redisTemplate.convertAndSend(redisKey, msg);
            redisTemplate.opsForList().leftPush(redisKey, msg);
            log.info("📦 [Redis] Pushed to key: {}", redisKey);
            redisTemplate.expire(redisKey, Duration.ofDays(20));
        });

        container.start();
    }
}
