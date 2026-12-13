package ma.amine.bookspace.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeConfig {

    /** "Now" in the timezone of the rooms, whatever the timezone of the server. */
    @Bean
    Clock clock(@Value("${app.timezone}") ZoneId zone) {
        return Clock.system(zone);
    }
}
