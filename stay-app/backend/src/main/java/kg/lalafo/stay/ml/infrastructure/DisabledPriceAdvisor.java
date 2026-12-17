package kg.lalafo.stay.ml.infrastructure;

import kg.lalafo.stay.ml.domain.*;
import kg.lalafo.stay.shared.ApiExceptionHandler.ServiceUnavailableException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** По умолчанию ML выключен (app.ml.enabled=false): остальное API работает без него. */
@Component
@ConditionalOnProperty(name = "app.ml.enabled", havingValue = "false", matchIfMissing = true)
class DisabledPriceAdvisor implements PriceAdvisor {
    @Override public PriceAdvice advise(PriceFeatures f) {
        throw new ServiceUnavailableException("Рекомендация цены выключена (ML_ENABLED=false)");
    }
}
