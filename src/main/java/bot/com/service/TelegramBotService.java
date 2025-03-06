package bot.com.service;


import org.springframework.stereotype.Service;

import bot.com.model.TelegramUpdate;
import java.util.List;

@Service
public class TelegramBotService {

    private final AdminService adminService;

    public TelegramBotService(AdminService adminService) {
        this.adminService = adminService;
    }

    public void processUpdate(TelegramUpdate update) {
        if (update.getMessage() != null) {
            long chatId = update.getMessage().getChat().getId();
            String text = update.getMessage().getText();
            String command = text != null && text.startsWith("/") ? text.split(" ")[0] : null;

            // Получаем фото (если есть)
            List<TelegramUpdate.PhotoSize> photos = update.getMessage().getPhoto();
            String photoFileId = (photos != null && !photos.isEmpty()) ? photos.get(photos.size() - 1).getFile_id() : null;

            // Получаем видео (если есть)
            TelegramUpdate.Video video = update.getMessage().getVideo();
            String videoFileId = (video != null) ? video.getFile_id() : null;

            if (command != null) {
                adminService.processAdminCommand(chatId, command, text != null ? text.replaceFirst(command, "").trim() : null, photoFileId, videoFileId);
            }
        }
    }


}