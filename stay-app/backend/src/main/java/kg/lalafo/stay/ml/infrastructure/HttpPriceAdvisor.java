package kg.lalafo.stay.ml.infrastructure;

import com.fasterxml.jackson.annotation.JsonProperty;
import kg.lalafo.stay.ml.domain.*;
import kg.lalafo.stay.shared.ApiExceptionHandler.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Вызывает ml-сервис: POST {ML_URL}/predict. Формат запроса — ml/app/main.py. */
@Component
@ConditionalOnProperty(name = "app.ml.enabled", havingValue = "true")
class HttpPriceAdvisor implements PriceAdvisor {
    private static final Logger log = LoggerFactory.getLogger(HttpPriceAdvisor.class);

    record Req(String city, String district,
               @JsonProperty("property_type") String propertyType, int rooms, int capacity,
               @JsonProperty("has_wifi") boolean hasWifi, @JsonProperty("has_parking") boolean hasParking,
               @JsonProperty("has_ac") boolean hasAc, String condition, String date, double occupancy,
               @JsonProperty("nearby_median_price") BigDecimal nearbyMedianPrice) {}

    record Res(@JsonProperty("suggested_price") BigDecimal suggestedPrice, String currency, String period,
               Map<String, String> model, @JsonProperty("inputs_used") Map<String, Object> inputsUsed,
               List<String> warnings) {}

    private final RestClient client;

    HttpPriceAdvisor(@Value("${app.ml-url}") String url, @Value("${app.ml.timeout-seconds}") int timeoutSeconds) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(timeoutSeconds * 1000);
        this.client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    @Override
    public PriceAdvice advise(PriceFeatures f) {
        Res res;
        try {
            res = client.post().uri("/predict").body(new Req(f.city(), f.district(), f.propertyType(), f.rooms(),
                    f.capacity(), f.hasWifi(), f.hasParking(), f.hasAc(), f.condition(), f.date().toString(),
                    f.occupancy(), f.nearbyMedianPrice())).retrieve().body(Res.class);
        } catch (RestClientResponseException e) {
            log.warn("ML service answered {}: {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new ServiceUnavailableException("ML-сервис отклонил запрос (" + e.getStatusCode().value() + ")");
        } catch (RestClientException e) {
            log.warn("ML service unreachable: {}", e.getMessage());
            throw new ServiceUnavailableException("ML-сервис недоступен. Он мог «спать» — попробуйте через минуту");
        }
        if (res == null || res.suggestedPrice() == null)
            throw new ServiceUnavailableException("ML-сервис вернул пустой ответ");
        Map<String, String> model = res.model() == null ? Map.of() : res.model();
        return new PriceAdvice(res.suggestedPrice(), res.currency(), res.period(),
                model.getOrDefault("name", "unknown"), model.getOrDefault("version", "?"),
                res.inputsUsed() == null ? Map.of() : res.inputsUsed(),
                res.warnings() == null ? List.of() : res.warnings());
    }
}
