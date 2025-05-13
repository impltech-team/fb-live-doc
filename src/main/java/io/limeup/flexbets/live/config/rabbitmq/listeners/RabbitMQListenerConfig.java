package io.limeup.flexbets.live.config.rabbitmq.listeners;

import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQListenerConfig {

    @Bean(name = "preMatchTrade360ListenerFactory")
    public SimpleRabbitListenerContainerFactory preMatchTrade360ListenerFactory(
            @Qualifier("preMatchTrade360ConnectionFactory") CachingConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        return factory;
    }

    @Bean(name = "inPlayTrade360ListenerFactory")
    public SimpleRabbitListenerContainerFactory inPlayTrade360ListenerFactory(
            @Qualifier("inPlayTrade360ConnectionFactory") CachingConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        return factory;
    }

    @Bean(name = "inPlayStateScoreListenerFactory")
    public SimpleRabbitListenerContainerFactory inPlayStateScoreListenerFactory(
            @Qualifier("inPlayStateScoreConnectionFactory") CachingConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        return factory;
    }

}
