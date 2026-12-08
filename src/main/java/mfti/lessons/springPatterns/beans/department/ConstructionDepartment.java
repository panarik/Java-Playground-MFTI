package mfti.lessons.springPatterns.beans.department;

import mfti.lessons.springPatterns.beans.notification.Notifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Строительный отдел. Добавлен вторым классом, а не вторым if в чужом методе.
 * Этот файл не пишет в переменные книжного отдела. Смешанный запрос его не затирает.
 */
@Component
@Order(2)
public class ConstructionDepartment implements Department {

    private static final Logger log = LoggerFactory.getLogger(ConstructionDepartment.class);

    private final Notifier notifier;

    public ConstructionDepartment(Notifier notifier) {
        this.notifier = notifier;
        log.info(
                "контейнер создал ConstructionDepartment и положил в него {}, объект {}",
                notifier.getClass().getSimpleName(),
                System.identityHashCode(notifier)
        );
    }

    @Override
    public boolean matches(String body) {
        return body.contains("бульдозер");
    }

    @Override
    public String place(String body) {
        notifier.send("строительный отдел: " + body);
        return "принят на стройку: " + body;
    }
}
