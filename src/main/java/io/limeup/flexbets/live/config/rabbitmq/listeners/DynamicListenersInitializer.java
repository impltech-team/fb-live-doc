package io.limeup.flexbets.live.config.rabbitmq.listeners;

import io.limeup.flexbets.live.model.enums.RabbitMQHost;
import io.limeup.flexbets.live.service.trade360.Trade360ClientService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import static io.limeup.flexbets.live.model.enums.RabbitMQHost.PREMATCH;

@Component
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class DynamicListenersInitializer implements ApplicationRunner {

    DynamicListenerService dynamicListenerService;
    Trade360ClientService trade360ClientService;

    @Override
    public void run(ApplicationArguments args) {
        log.info("🚀 Application started. Registering RabbitMQ listeners...");
        for (RabbitMQHost host : RabbitMQHost.values()) {
            if (PREMATCH.equals(host)) {
                if (trade360ClientService.startDistribution()) {
                    log.info("Distribution started successfully for service - {}.", PREMATCH);
                    dynamicListenerService.registerListener(PREMATCH);
                }
            } else {
                dynamicListenerService.registerListener(host);
            }
        }
        log.info("Finished attempting to start all RabbitMQ listeners");
    }
}
