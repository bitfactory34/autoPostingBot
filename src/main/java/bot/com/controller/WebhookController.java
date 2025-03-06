package bot.com.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import bot.com.model.TelegramUpdate;
import bot.com.service.TelegramBotService;

@RestController
@RequestMapping("/webhook")
public class WebhookController {

    private final TelegramBotService botService;

    public WebhookController(TelegramBotService botService) {
        this.botService = botService;
    }

    @PostMapping
    public ResponseEntity<String> receiveUpdate(@RequestBody TelegramUpdate update) {
        System.out.println("🔹 Webhook получен: " + update);
        botService.processUpdate(update);
        return ResponseEntity.ok("OK");
    }
}