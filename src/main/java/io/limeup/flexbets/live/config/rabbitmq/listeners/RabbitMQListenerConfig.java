package io.limeup.flexbets.live.config.rabbitmq.listeners;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
//TODO check if we need to add alert(if it will be added) to listener ErrorHandler
public class RabbitMQListenerConfig {

    @Bean(name = "preMatchTrade360ListenerFactory")
    public SimpleRabbitListenerContainerFactory preMatchTrade360ListenerFactory(
            @Qualifier("preMatchTrade360ConnectionFactory") CachingConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setErrorHandler(t -> log.error("🔴 Error in listener for PREMATCH Trade360:", t));
        factory.setConnectionFactory(connectionFactory);
        return factory;
    }

    @Bean(name = "inPlayTrade360ListenerFactory")
    public SimpleRabbitListenerContainerFactory inPlayTrade360ListenerFactory(
            @Qualifier("inPlayTrade360ConnectionFactory") CachingConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setErrorHandler(t -> log.error("🔴 Error in listener for IN_PLAY Trade360:", t));
        factory.setConnectionFactory(connectionFactory);
        return factory;
    }

    @Bean(name = "inPlayStateScoreListenerFactory")
    public SimpleRabbitListenerContainerFactory inPlayStateScoreListenerFactory(
            @Qualifier("inPlayStateScoreConnectionFactory") CachingConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setErrorHandler(t -> log.error("🔴 Error in listener for IN_PLAY StatScore:", t));
        factory.setConnectionFactory(connectionFactory);
        return factory;
    }
}
