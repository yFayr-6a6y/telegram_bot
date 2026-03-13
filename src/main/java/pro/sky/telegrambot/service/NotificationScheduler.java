package pro.sky.telegrambot.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pro.sky.telegrambot.entity.NotificationTask;
import pro.sky.telegrambot.repository.NotificationTaskRepository;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class NotificationScheduler {

    private static final Logger log = LoggerFactory.getLogger(NotificationScheduler.class);

    private final NotificationTaskRepository repository;
    private final NotificationService service;

    public NotificationScheduler(NotificationTaskRepository repository, NotificationService service) {
        this.repository = repository;
        this.service = service;
    }

    @Scheduled(cron = "0 * * * * *")   // каждую минуту
    public void checkAndSendDueTasks() {
        LocalDateTime currentMinute = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        log.debug("Проверка задач на минуту: {}", currentMinute);

        List<NotificationTask> tasks = repository.findAllByNotificationDateTime(currentMinute);

        if (!tasks.isEmpty()) {
            log.info("Найдено {} задач к отправке", tasks.size());
            service.sendNotifications(tasks);
        }
    }
}