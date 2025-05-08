package io.limeup.flexbets.live.config.rabbitmq;

import io.limeup.flexbets.live.config.LSportsConfig;
import io.limeup.flexbets.live.config.rabbitmq.listeners.DynamicListenerService;
import io.limeup.flexbets.live.model.enums.RabbitMQHost;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import static io.limeup.flexbets.live.model.enums.RabbitMQHost.IN_PLAY;
import static io.limeup.flexbets.live.model.enums.RabbitMQHost.PREMATCH;

@Component
@Slf4j
public class DynamicQueueInitializer {

    @Value("${lsports.api.url}")
    private String distributionApiUrl;

    private final DynamicListenerService dynamicListenerService;
    private final LSportsConfig lSportsConfig;

    public DynamicQueueInitializer(DynamicListenerService dynamicListenerService, LSportsConfig lSportsConfig) {
        this.dynamicListenerService = dynamicListenerService;
        this.lSportsConfig = lSportsConfig;
    }

    @PostConstruct
    public void init() {
        if (startDistributionByPackageId(IN_PLAY)) {
            log.info("Distribution started successfully for service - {}.", IN_PLAY);
            dynamicListenerService.registerListener(IN_PLAY);
        }

        if (startDistributionByPackageId(PREMATCH)) {
            log.info("Distribution started successfully for service - {}.", PREMATCH);
            dynamicListenerService.registerListener(PREMATCH);
        }
    }

    private boolean startDistributionByPackageId(RabbitMQHost host) {
        try {
            URL url = new URL(distributionApiUrl);
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod("POST");
            con.setRequestProperty("Content-Type", "application/json");
            con.setDoOutput(true);

            var packageId = IN_PLAY.equals(host) ? lSportsConfig.getInplay().getPackageId() : lSportsConfig.getPrematch().getPackageId();

            String json = String.format(
                    "{\"PackageId\": %s, \"UserName\": \"%s\", \"Password\": \"%s\"}",
                    packageId,
                    lSportsConfig.getUsername(),
                    lSportsConfig.getPassword()
            );

            try (OutputStream os = con.getOutputStream()) {
                os.write(json.getBytes(StandardCharsets.UTF_8));
            }

            int code = con.getResponseCode();
            if (code == 200) {
                String response = new String(con.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                return response.contains("Active");
            }
        } catch (Exception e) {
            log.error("Error in startDistribution for {} service", host, e);
        }
        return false;
    }
}
