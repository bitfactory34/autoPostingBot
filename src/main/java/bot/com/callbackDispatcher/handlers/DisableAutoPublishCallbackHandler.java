package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.AdminService;
import org.springframework.stereotype.Component;

@Component
public class DisableAutoPublishCallbackHandler implements CallbackHandler {

    private final AdminService adminService;

    public DisableAutoPublishCallbackHandler(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    public boolean supports(String data) {
        return data.equals("DISABLE_AUTO_PUBLISH");
    }

    @Override
    public void handle(long chatId, String data) {
        adminService.disableAutoPublishing(chatId);
    }
}
