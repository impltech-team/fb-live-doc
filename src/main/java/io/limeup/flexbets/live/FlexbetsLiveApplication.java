package io.limeup.flexbets.live;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration;

@SpringBootApplication(exclude = {
        RabbitAutoConfiguration.class
})
public class FlexbetsLiveApplication {

    public static void main(String[] args) {
        SpringApplication.run(FlexbetsLiveApplication.class, args);
    }

}
