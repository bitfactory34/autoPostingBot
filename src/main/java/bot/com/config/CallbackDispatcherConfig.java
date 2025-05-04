package bot.com.config;

import bot.com.callbackDispatcher.CallbackDispatcher;
import bot.com.callbackDispatcher.CallbackHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class CallbackDispatcherConfig {

    @Bean
    public CallbackDispatcher callbackDispatcher(List<CallbackHandler> handlers) {
        return new CallbackDispatcher(handlers);
    }
}
