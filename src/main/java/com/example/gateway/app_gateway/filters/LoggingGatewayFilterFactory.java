package com.example.gateway.app_gateway.filters;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;
import java.util.Arrays;
import java.util.List;

@Component
public class LoggingGatewayFilterFactory extends AbstractGatewayFilterFactory<LoggingGatewayFilterFactory.Config> {
    // extend AbstractGatewayFilterFactory<Config> so that Spring Cloud Gateway
    // knows:
    // This is a filter factory.
    // It will use the Config class.
    private static final Logger logger = LoggerFactory.getLogger(LoggingGatewayFilterFactory.class);

    public LoggingGatewayFilterFactory() {
        super(Config.class);
    }

    @Override
    public List<String> shortcutFieldOrder() {
        // logLevel → can be info, debug, trace.
        return Arrays.asList("logLevel");
    }

    @Override
    public GatewayFilter apply(Config config) { // Spring calls apply(...) once per route
        return (exchange, chain) -> {
            long start = System.nanoTime();
            var req = exchange.getRequest(); // current request

            String path = req.getURI().getPath();
            logger.info("Request received for path: {}", path);// incoming request path.
            // spring.cloud.gateway.server.webflux.routes[0].filters[1]=Logging=INFO
            if ("info".equalsIgnoreCase(config.getLogLevel())) {// true
                logger.info("Log Level: INFO");
            } else if ("debug".equalsIgnoreCase(config.getLogLevel())) {
                logger.debug("Log Level: DEBUG");
            } else {
                logger.trace("Log Level: TRACE");
            }
            // call chain.filter(exchange) to pass the request
            return chain.filter(exchange).then(
                    // after response returns (log status code, latency, etc.)
                    Mono.fromRunnable(() -> {
                        long ms = (System.nanoTime() - start) / 1_000_000;
                        int status = exchange.getResponse().getStatusCode() != null
                                ? exchange.getResponse().getStatusCode().value()
                                : 0;
                        logger.info("RES {} {} → {} ({} ms)", req.getMethod(), req.getURI().getPath(), status, ms);
                        // logger.info("Response sent for path: {}", path)
                    }));
        };
    }

    public static class Config {
        private String logLevel; // "info" | "debug" | "trace"

        public String getLogLevel() {
            return logLevel;
        }

        public void setLogLevel(String logLevel) {
            this.logLevel = logLevel;
        }
    }
}
