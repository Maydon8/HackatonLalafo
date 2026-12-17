package dev;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import kg.lalafo.stay.StayApplication;
import org.springframework.boot.SpringApplication;

/**
 * Запуск без Docker и без установленного PostgreSQL: поднимает встроенный Postgres (данные стираются при остановке).
 *
 *   mvnw test-compile exec:java "-Dexec.mainClass=dev.DevServer" "-Dexec.classpathScope=test"
 *
 * Переменные: OWNER_API_TOKEN (по умолчанию dev-token), ML_ENABLED, ML_URL.
 */
public class DevServer {
    public static void main(String[] args) throws Exception {
        var pg = EmbeddedPostgres.builder().start();
        String token = System.getenv().getOrDefault("OWNER_API_TOKEN", "dev-token");
        String mlEnabled = System.getenv().getOrDefault("ML_ENABLED", "false");
        String mlUrl = System.getenv().getOrDefault("ML_URL", "http://localhost:8000");
        System.out.println(">>> DevServer: токен хозяина = " + token + "; ML_ENABLED=" + mlEnabled);
        SpringApplication.run(StayApplication.class,
                "--spring.datasource.url=" + pg.getJdbcUrl("postgres", "postgres"),
                "--spring.datasource.username=postgres", "--spring.datasource.password=postgres",
                "--app.owner-token=" + token, "--app.ml.enabled=" + mlEnabled, "--app.ml-url=" + mlUrl);
    }
}
