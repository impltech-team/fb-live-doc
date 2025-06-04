package io.limeup.flexbets.live.error.rabbitmq;

import io.limeup.flexbets.live.config.rabbitmq.listeners.DynamicListenerService;
import io.limeup.flexbets.live.model.enums.RabbitMQHost;
import io.limeup.flexbets.live.service.trade360.Trade360ClientService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.listener.ListenerContainerConsumerFailedEvent;
import org.springframework.amqp.rabbit.listener.MessageListenerContainer;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
//TODO check if we need alert(if it will be added) in case of ListenerContainerConsumerFailedEvent
public class ListenerFailureHandler implements ApplicationListener<ListenerContainerConsumerFailedEvent> {
    private final DynamicListenerService listenerService;
    private final Trade360ClientService trade360ClientService;

    public ListenerFailureHandler(DynamicListenerService listenerService, Trade360ClientService trade360ClientService) {
        this.listenerService = listenerService;
        this.trade360ClientService = trade360ClientService;
    }

    @Override
    public void onApplicationEvent(ListenerContainerConsumerFailedEvent event) {
        Throwable ex = event.getThrowable();

        if (ex.getMessage() != null && ex.getMessage().contains("Authentication failure")) {
            MessageListenerContainer container = (MessageListenerContainer) event.getSource();
            RabbitMQHost host = listenerService.resolveHostByContainer(container);

            if (host != null) {
                log.warn("⚠️ Authentication failed for listener: {}. Trying to recover.", host);
                tryEnableAuthenticationAndReconnect(host);
            } else {
                log.warn("⚠️ Could not resolve host for failed listener container.");
            }
        }
    }

    private void tryEnableAuthenticationAndReconnect(RabbitMQHost host) {
        //Add IN_PLAY host to this check if in play data needed
        if(RabbitMQHost.PREMATCH.equals(host)) {
            try {
                boolean success = trade360ClientService.getActualDataFromSnapshotAndSendAsRedisEvent(host.name());
                if (success) {
                    log.info("🔓 Auth enabled for {} — restarting listener", host);
                    listenerService.restartListener(host);
                }
            } catch (Exception e) {
                log.error("🔴 Error during reconnect process for {}: {}", host, e.getMessage());
            }
        }
    }
}
