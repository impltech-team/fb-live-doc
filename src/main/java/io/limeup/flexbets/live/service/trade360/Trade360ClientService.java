package io.limeup.flexbets.live.service.trade360;

import io.limeup.flexbets.live.config.LSportsConfig;
import io.limeup.flexbets.live.dto.trade360.Trade360ApiRequestBodyParams;
import io.limeup.flexbets.live.model.enums.RabbitMQHost;
import io.limeup.flexbets.live.model.enums.Trade360Host;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.ZoneOffset;

@Service
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class Trade360ClientService {

    RestTemplate restTemplate;
    LSportsConfig lSportsConfig;
    RedisTemplate<String, String> redisTemplate;

    private final String BASE_PREMATCH_SNAPSHOT_API_URL = "https://stm-snapshot.lsports.eu/PreMatch";
    private final String BASE_INPLAY_SNAPSHOT_API_URL = "https://stm-snapshot.lsports.eu/InPlay";
    private final String BASE_API_URL = "https://stm-api.lsports.eu";

    public String getEventMarkets(Trade360ApiRequestBodyParams requestBodyParams, String host) {
        return post(resolveBaseSnapshotUrlByHost(host) + "/GetFixtureMarkets", requestBodyParams);
    }

    public boolean getActualDataFromSnapshotAndSendAsRedisEvent(String host){
        boolean isDistributionActive = startDistribution();
        if (isDistributionActive) {
            String msg = getActualDataFromSnapshot(host);
            String redisKey = "events:" + host.toLowerCase();
            redisTemplate.convertAndSend(redisKey, msg);
            log.info("📦 [Redis] Pushed to key: {}", redisKey);
        }

        return isDistributionActive;
    }

    public boolean startDistribution() {
        String response = post(BASE_API_URL + "/Distribution/Start", new Trade360ApiRequestBodyParams());
        return response != null && response.contains("Active");
    }

    public String stopDistribution() {
        return post(BASE_API_URL + "/Distribution/Stop", new Trade360ApiRequestBodyParams());
    }

    private String getActualDataFromSnapshot(String host) {
        Trade360ApiRequestBodyParams apiRequestBodyParams = new Trade360ApiRequestBodyParams();
        LocalDate today = LocalDate.now();
        apiRequestBodyParams.setFromDate(today.atStartOfDay().atZone(ZoneOffset.UTC).toEpochSecond());
        apiRequestBodyParams.setToDate(today.plusDays(5).atStartOfDay().atZone(ZoneOffset.UTC).toEpochSecond());
        return getEventMarkets(apiRequestBodyParams, host);
    }

    private String post(String url, Trade360ApiRequestBodyParams requestBody) {
        requestBody.setUserName(lSportsConfig.getUsername());
        requestBody.setPassword(lSportsConfig.getPassword());
        requestBody.setPackageId(Integer.valueOf(lSportsConfig.getPrematch().getPackageId()));
        return restTemplate.postForObject(url, requestBody, String.class);
    }

    private String resolveBaseSnapshotUrlByHost(String host) {
       if(Trade360Host.PREMATCH.name().equals(host)) {
           return BASE_PREMATCH_SNAPSHOT_API_URL;
       }else {
           return BASE_INPLAY_SNAPSHOT_API_URL;
       }
    }
}
