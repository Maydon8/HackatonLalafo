package kg.lalafo.stay.identity.api;

import jakarta.servlet.http.HttpServletRequest;
import kg.lalafo.stay.shared.OwnerAuthorization;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Проверка токена хозяина для входа в веб-кабинет. */
@RestController
@RequestMapping("/api/owner")
public class OwnerSessionController {
    private final OwnerAuthorization authorization;

    public OwnerSessionController(OwnerAuthorization authorization) { this.authorization = authorization; }

    @GetMapping("/check")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void check(HttpServletRequest request) { authorization.require(request); }
}
