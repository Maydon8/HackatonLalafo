package kg.lalafo.stay.shared;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class OwnerAuthorization {
    private final String token;
    private static final Logger log = LoggerFactory.getLogger(OwnerAuthorization.class);

    public OwnerAuthorization(@Value("${app.owner-token:}") String token) {
        this.token = token;
        // Само значение не логируем — только факт и длину, чтобы можно было диагностировать 401.
        if (token.isBlank()) log.warn("OWNER_API_TOKEN НЕ задан: все операции хозяина будут отвечать 401");
        else log.info("Токен хозяина задан (длина {} симв.)", token.length());
    }

    public void require(HttpServletRequest request) {
        if (!isOwner(request)) {
            throw new ApiExceptionHandler.UnauthorizedException("Valid owner token required");
        }
    }

    public boolean isOwner(HttpServletRequest request) {
        String supplied = request.getHeader("Authorization");
        return !token.isBlank() && supplied != null && supplied.startsWith("Bearer ") &&
                MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),
                        supplied.substring(7).getBytes(StandardCharsets.UTF_8));
    }
}
