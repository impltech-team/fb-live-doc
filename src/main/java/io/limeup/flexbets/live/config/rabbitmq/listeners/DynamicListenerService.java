package io.limeup.flexbets.live.config.rabbitmq.listeners;

import io.limeup.flexbets.live.config.LSportsConfig;
import io.limeup.flexbets.live.config.StatsScoreConfig;
import io.limeup.flexbets.live.model.enums.RabbitMQHost;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.listener.MessageListenerContainer;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.SmartLifecycle;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class DynamicListenerService implements SmartLifecycle {

    private final Map<RabbitMQHost, SimpleMessageListenerContainer> containersMap = new ConcurrentHashMap<>();
    private final Map<MessageListenerContainer, RabbitMQHost> reverseLookupMap = new ConcurrentHashMap<>();

    private boolean running = false;
    private final SimpleRabbitListenerContainerFactory preMatchtrade360Factory;
    private final SimpleRabbitListenerContainerFactory inPlayStateScoreFactory;
    private final LSportsConfig lSportsConfig;
    private final StatsScoreConfig statsScoreConfig;
    private final RedisTemplate<String, String> redisTemplate;

    public DynamicListenerService(@Qualifier("preMatchTrade360ListenerFactory") SimpleRabbitListenerContainerFactory preMatchtrade360Factory,
                                  @Qualifier("inPlayStateScoreListenerFactory") SimpleRabbitListenerContainerFactory inPlayStateScoreFactory,
                                  LSportsConfig lSportsConfig, StatsScoreConfig statsScoreConfig, RedisTemplate<String, String> redisTemplate) {
        this.preMatchtrade360Factory = preMatchtrade360Factory;
        this.inPlayStateScoreFactory = inPlayStateScoreFactory;
        this.lSportsConfig = lSportsConfig;
        this.statsScoreConfig = statsScoreConfig;
        this.redisTemplate = redisTemplate;
    }

    public void registerListener(RabbitMQHost host) {
        try {
            SimpleRabbitListenerContainerFactory factory = factoryFor(host);
            var queueName = getQueueName(host);

            SimpleMessageListenerContainer container = factory.createListenerContainer();
            container.setQueueNames(queueName);
            container.setMessageListener((Message message) -> {
                String msg = new String(message.getBody(), StandardCharsets.UTF_8);

                try {
                    var root = new com.fasterxml.jackson.databind.ObjectMapper().readTree(msg);
                    int type = root.path("Header").path("Type").asInt(-1);
                    if (type == 31 || type == 32) {
                        return;
                    }
                    log.info("Host: {}, Raw message: {}", host.name(), msg);
                    String redisKey = "events:" + host.name().toLowerCase();
                    redisTemplate.convertAndSend(redisKey, msg);
                    redisTemplate.opsForList().leftPush(redisKey, msg);
                    redisTemplate.expire(redisKey, Duration.ofHours(1));
                    log.info("📦 [Redis] Pushed to key: {}", redisKey);

                } catch (Exception e) {
                    log.error("🛑 Failed to process message from {}: {}", host.name(), e.getMessage());
                }
            });

            container.start();

            containersMap.put(host, container);
            reverseLookupMap.put(container, host);

            log.info("✅ Listener for {} started", host);
        } catch (Exception ex) {
            log.error("🛑 Cannot start listener for {}: {}", host, ex.getMessage());
        }
    }

    public void restartListener(RabbitMQHost host) {
        stopListener(host);
        registerListener(host);
    }

    public void stopListener(RabbitMQHost host) {
        var container = containersMap.remove(host);
        if (container != null) {
            reverseLookupMap.remove(container);
            container.stop();
            log.info("⚠️ Listener stopped for {}", host);
        }
    }

    @Override
    public void start() {
        running = true;
    }

    @Override
    public void stop() {
        for (var c : containersMap.values()) {
            try {
                c.stop();
            } catch (Exception e) {
                log.error("🛑 Failed to stop SimpleMessageListenerContainer : {}", e.getMessage());
            }
        }
        running = false;
    }

    public RabbitMQHost resolveHostByContainer(MessageListenerContainer container) {
        return reverseLookupMap.get(container);
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public void stop(Runnable callback) {
        stop();
        callback.run();
    }

    @Override
    public int getPhase() {
        return Integer.MAX_VALUE - 100;
    }

    private SimpleRabbitListenerContainerFactory factoryFor(RabbitMQHost host) {
        return switch (host) {
            case PREMATCH -> preMatchtrade360Factory;
            case STATS_SCORE -> inPlayStateScoreFactory;
        };
    }

    private String getQueueName(RabbitMQHost host) {
        return switch (host) {
            case PREMATCH -> {
                var packageId = lSportsConfig.getPrematch().getPackageId();
                yield String.format("_%s_", packageId);
            }
            case STATS_SCORE -> statsScoreConfig.getUsername();
        };
    }
}
