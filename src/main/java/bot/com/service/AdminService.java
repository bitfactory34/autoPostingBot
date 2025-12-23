package bot.com.service;

import bot.com.controller.MessageController;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    private final MessageController messageController;
    private final MessageIdStorageService messageIdStorageService;
    private final BotSettingsService settings;

    public AdminService(MessageController messageController, MessageIdStorageService messageIdStorageService, BotSettingsService settings) {
        this.messageController = messageController;
        this.messageIdStorageService = messageIdStorageService;
        this.settings = settings;
    }

    private String formatTimestamp(long timestampMillis) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                .withZone(ZoneId.systemDefault());
        return formatter.format(Instant.ofEpochMilli(timestampMillis));
    }

    // Показ текущих настроек
    public void showSettingsMenu(long chatId) {
        String lastPostTime = settings.getLastPostTime() ==  0 ? "ещё не было" : formatTimestamp(settings.getLastPostTime());

        String message = String.format(
                """
                Настройки публикации:
                Интервал: %d минут
                Автопубликация: %s
                Последняя публикация: %s""",
                settings.getInterval(),
                settings.isPublishingEnabled() ? "Включена" : "Отключена",
                lastPostTime
        );


        List<List<Map<String, Object>>> keyboard = List.of(
                List.of(messageController.button("Изменить интервал", "CHANGE_INTERVAL")),
                List.of(messageController.button(
                        settings.isPublishingEnabled() ? "Отключить автопубликацию" : "Включить автопубликацию",
                        settings.isPublishingEnabled() ? "DISABLE_AUTO_PUBLISH" : "ENABLE_AUTO_PUBLISH"
                )),
                List.of(messageController.button("Назад", "MAIN_MENU"))
        );

        messageController.editMessageTextAndKeyboard(chatId, messageIdStorageService.getMessageId(chatId), message, keyboard);
    }

    // Установка нового интервала
    public void setInterval(long chatId, String input) {
        Integer interval = parseInterval(input);
        if (interval == null || interval <= 0) {
            messageController.editMessageTextAndKeyboard(chatId, messageIdStorageService.getMessageId(chatId), "Неверный формат интервала. Примеры: 60, 1ч 30м, 45м.", List.of(List.of(messageController.button("Назад", "ADMIN_COMMANDS"))));
            return;
        }

        settings.updatePostInterval(interval);

        messageController.editMessageTextAndKeyboard(chatId, messageIdStorageService.getMessageId(chatId), "Интервал успешно изменён на " + interval + " минут.", List.of(List.of(messageController.button("Назад", "ADMIN_COMMANDS"))));
        showSettingsMenu(chatId);
    }

    // Включение автопубликации
    public void enableAutoPublishing(long chatId) {
        settings.setPublishing(true);
        showSettingsMenu(chatId);
    }

    // Отключение автопубликации
    public void disableAutoPublishing(long chatId) {
        settings.setPublishing(false);
        showSettingsMenu(chatId);
    }

    // Парсинг интервала
    private Integer parseInterval(String input) {
        input = input.toLowerCase().trim();

        // Чисто минуты
        if (input.matches("\\d+")) {
            return Integer.parseInt(input);
        }

        // Парсим часы и минуты
        int hours = 0;
        int minutes = 0;

        // Ищем часы
        if (input.matches(".*\\d+\\s*[чh].*")) {
            hours = Integer.parseInt(input.replaceAll(".*?(\\d+)\\s*[чh].*", "$1").trim());
        }

        // Ищем минуты
        if (input.matches(".*\\d+\\s*[мm].*")) {
            minutes = Integer.parseInt(input.replaceAll(".*?(\\d+)\\s*[мm].*", "$1").trim());
        }

        int totalMinutes = hours * 60 + minutes;
        return totalMinutes > 0 ? totalMinutes : null;
    }
}
