package kg.lalafo.stay.shared;

import java.time.LocalDate;
import java.time.ZoneId;

/** «Сегодня» по Бишкеку: сервер на хостинге обычно живёт в UTC. */
public final class Today {
    private Today() {}
    public static LocalDate get() { return LocalDate.now(ZoneId.of("Asia/Bishkek")); }
}
