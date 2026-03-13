package pro.sky.telegrambot.service;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pro.sky.telegrambot.entity.NotificationTask;
import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final TelegramBot bot;

    public NotificationService(TelegramBot bot) {
        this.bot = bot;
    }

    public void sendNotifications(List<NotificationTask> tasks) {
        for (NotificationTask task : tasks) {
            SendMessage msg = new SendMessage(task.getChatId(), task.getMessageText());
            var response = bot.execute(msg);
            if (response.isOk()) {
                log.info("Отправлено напоминание в чат {}", task.getChatId());
            } else {
                log.error("Ошибка отправки: {}", response.description());
            }
        }
    }
}