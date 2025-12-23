package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.AdminService;
import org.springframework.stereotype.Component;

@Component
public class EnableAutoPublishCallbackHandler implements CallbackHandler {

    private final AdminService adminService;

    public EnableAutoPublishCallbackHandler(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    public boolean supports(String data) {
        return data.equals("ENABLE_AUTO_PUBLISH");
    }

    @Override
    public void handle(long chatId, String data) {
        adminService.enableAutoPublishing(chatId);
    }
}
