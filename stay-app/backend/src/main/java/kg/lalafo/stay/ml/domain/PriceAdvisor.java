package kg.lalafo.stay.ml.domain;

/** Порт к ML-сервису. Бросает ServiceUnavailableException, если совет получить нельзя. */
public interface PriceAdvisor {
    PriceAdvice advise(PriceFeatures features);
}
