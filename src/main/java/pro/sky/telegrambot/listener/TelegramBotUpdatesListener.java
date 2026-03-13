package pro.sky.telegrambot.listener;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.response.SendResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pro.sky.telegrambot.entity.NotificationTask;
import pro.sky.telegrambot.repository.NotificationTaskRepository;

import javax.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TelegramBotUpdatesListener implements UpdatesListener {

    private static final Logger logger = LoggerFactory.getLogger(TelegramBotUpdatesListener.class);

    // Регулярное выражение для формата: 15.03.2025 14:30 Текст напоминания
    private static final Pattern REMINDER_PATTERN =
            Pattern.compile("^(\\d{2}\\.\\d{2}\\.\\d{4}\\s+\\d{2}:\\d{2})\\s+(.+)$");

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final TelegramBot telegramBot;
    private final NotificationTaskRepository taskRepository;

    @Autowired
    public TelegramBotUpdatesListener(
            TelegramBot telegramBot,
            NotificationTaskRepository taskRepository) {
        this.telegramBot = telegramBot;
        this.taskRepository = taskRepository;
    }

    @PostConstruct
    public void init() {
        telegramBot.setUpdatesListener(this);
    }

    @Override
    public int process(List<Update> updates) {
        updates.forEach(update -> {
            // Пропускаем обновления, в которых нет сообщения
            if (update.message() == null) {
                return;
            }

            String text = update.message().text();
            long chatId = update.message().chat().id();

            logger.info("Получено сообщение: '{}' из чата: {}", text, chatId);

            // Обработка команды /start
            if ("/start".equals(text)) {
                String welcome =
                        "Добрый день!\n\n" +
                                "Я бот для создания напоминаний.\n" +
                                "Чтобы создать напоминание, отправьте сообщение в формате:\n" +
                                "15.03.2026 14:30 Купить продукты\n\n" +
                                "Дата должна быть в будущем.";

                sendMessage(chatId, welcome);
                return;
            }

            // Обработка сообщения с напоминанием
            Matcher matcher = REMINDER_PATTERN.matcher(text.trim());
            if (matcher.matches()) {
                String dateTimeStr = matcher.group(1);
                String reminderText = matcher.group(2).trim();

                try {
                    LocalDateTime notificationTime = LocalDateTime.parse(dateTimeStr, DATE_FORMATTER);

                    // Простая проверка — дата в будущем (можно убрать или усилить)
                    if (notificationTime.isBefore(LocalDateTime.now())) {
                        sendMessage(chatId, "Укажите дату и время в будущем.");
                        return;
                    }

                    NotificationTask task = new NotificationTask();
                    task.setChatId(chatId);
                    task.setMessageText(reminderText);
                    task.setNotificationDateTime(notificationTime);

                    taskRepository.save(task);

                    sendMessage(chatId, "Напоминание успешно создано на " + dateTimeStr);
                } catch (DateTimeParseException e) {
                    sendMessage(chatId,
                            "Неверный формат даты/времени.\n" +
                                    "Правильный пример: 15.03.2026 14:30 Купить билеты");
                }
            }
            // Если сообщение не распознано — можно ничего не делать или отправить подсказку
        });

        return UpdatesListener.CONFIRMED_UPDATES_ALL;
    }

    /**
     * Вспомогательный метод для отправки сообщения
     */
    private void sendMessage(long chatId, String text) {
        SendMessage request = new SendMessage(chatId, text);
        SendResponse response = telegramBot.execute(request);

        if (!response.isOk()) {
            logger.error("Ошибка отправки сообщения в чат {}: {}", chatId, response.description());
        }
    }
}