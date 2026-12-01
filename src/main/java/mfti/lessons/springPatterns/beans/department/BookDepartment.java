package mfti.lessons.springPatterns.beans.department;

import mfti.lessons.springPatterns.beans.notification.Notifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Книжный отдел. Свой бин, свой класс.
 * Слово «книга» написано только здесь. Контроллер и сервис этот класс не импортируют.
 */
@Component
@Order(1)
public class BookDepartment implements Department {

    private static final Logger log = LoggerFactory.getLogger(BookDepartment.class);

    private final Notifier notifier;

    public BookDepartment(Notifier notifier) {
        this.notifier = notifier;
        log.info(
                "контейнер создал BookDepartment и положил в него {}, объект {}",
                notifier.getClass().getSimpleName(),
                System.identityHashCode(notifier)
        );
    }

    @Override
    public boolean matches(String body) {
        return body.contains("книга");
    }

    @Override
    public String place(String body) {
        notifier.send("книжный отдел: " + body);
        return "принят в книжный: " + body;
    }
}
