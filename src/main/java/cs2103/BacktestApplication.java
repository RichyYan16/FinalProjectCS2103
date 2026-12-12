package cs2103;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Starts the Spring Boot stock strategy backtesting application.
 */
@SpringBootApplication
public class BacktestApplication {
    /**
     * Launches the application.
     *
     * @param args the args value.
     */
    public static void main(String[] args) {
        SpringApplication.run(BacktestApplication.class, args);
    }
}
