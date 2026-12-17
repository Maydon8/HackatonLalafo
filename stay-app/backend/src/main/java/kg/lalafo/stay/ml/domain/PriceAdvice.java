package kg.lalafo.stay.ml.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record PriceAdvice(BigDecimal suggestedPrice, String currency, String period, String modelName,
                          String modelVersion, Map<String, Object> inputsUsed, List<String> warnings) {}
