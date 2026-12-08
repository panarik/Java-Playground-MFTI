package mfti.lessons.springPatterns.beans.service;

import mfti.lessons.springPatterns.beans.department.Department;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Слой бизнес-логики. Стоит между контроллером и отделами:
 * контроллер вызывает {@link #place(String)}, а обход отделов живёт здесь.
 *
 * Зависит от интерфейса {@link Department}: в этом файле нет импорта
 * BookDepartment и ConstructionDepartment. Контейнер сам собирает
 * все бины отделов в список и передаёт его в конструктор.
 * Новый отдел — новый класс с @Component, этот сервис и контроллер не меняются.
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    // Список бинов Department. Его собрал контейнер при старте и положил в конструктор.
    // Сейчас здесь BookDepartment и ConstructionDepartment. Сервис их по имени не знает.
    private final List<Department> departments;

    public OrderService(List<Department> departments) {
        this.departments = departments;
        log.info(
                "контейнер создал OrderService и положил в него {} отдел(а), объект {}",
                departments.size(),
                System.identityHashCode(this)
        );
    }

    /**
     * Бизнес-операция «оформить заказ»: раздать текст всем отделам,
     * собрать строки тех, кто признал заказ своим.
     * Слов «книга» и «бульдозер» здесь нет: их проверяют сами отделы.
     */
    public String place(String text) {
        List<String> lines = new ArrayList<>();
        for (Department department : departments) {
            if (department.matches(text)) {
                // place получает тот же текст. Отдел шлёт письмо и возвращает свою строку ответа.
                lines.add(department.place(text));
            }
        }
        if (lines.isEmpty()) {
            return "отдел не найден";
        }
        // Для «книга про бульдозер» здесь две строки. Никто не перезаписывает чужую.
        return String.join("\n", lines);
    }
}
