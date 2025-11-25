package live.iyahir.www.booking.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.HashMap;
import java.util.Map;

/**
 * Loads environment variables from .env file early in the Spring Boot
 * lifecycle.
 * This runs BEFORE application.yaml is processed, ensuring that variables like
 * ${POSTGRES_PASSWORD} are available during configuration.
 * 
 * This class is automatically discovered via spring.factories.
 */
public class DotEnvLoader implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        // Load .env file
        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing() // Won't fail if .env is missing (useful for production)
                .load();

        // Convert dotenv entries to a Map
        Map<String, Object> dotenvProperties = new HashMap<>();
        dotenv.entries().forEach(entry -> dotenvProperties.put(entry.getKey(), entry.getValue()));

        // Add to Spring Environment with lower priority than system env vars
        environment.getPropertySources()
                .addLast(new MapPropertySource("dotenvProperties", dotenvProperties));
    }
}
