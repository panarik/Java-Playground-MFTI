# Семинар по архитектуре

Архитектурные паттерны организации UI-приложений и бэкенда: MVC, MVP, MVVM и слоистая (3-tier) архитектура.
Примеры живут в трёх проектах — ссылки в каждом параграфе.

## MVC (Model-View-Controller)

**Что это.** Классическое разделение UI-приложения на три роли. Model хранит данные и бизнес-логику. View отображает данные. Controller принимает действия пользователя, меняет Model и обновляет View. Ключевая особенность: Controller знает о View и часто пишет в неё напрямую, View при этом может сама наблюдать за Model.

**Где найти пример и что смотреть.** Чат на JavaFX в проекте Java-Playground: пакет `lessons/architecture/mvc` ([ссылка](https://github.com/panarik/Java-Playground/tree/master/src/main/java/com/github/panarik/javaLesson/lessons/architecture/mvc)). Запуск — `main` в `MvcApp.java`, откроется окно чата. Разбор по ролям — в README внутри пакета.
Смотреть:
- `MvcApp.java` — точка входа, загружает View из FXML-файла `mvc_scene_chat.fxml`. FXML — это View: декларативное описание экрана без кода.
- `ChatMainController.java` — Controller: обработчики `sendMessage`, `showAbout`, `exit` привязаны к кнопкам View и напрямую пишут в поля экрана (`chatArea`, `inputField`). Это и есть отличие MVC: контроллер держит ссылки на элементы View и меняет их сам.

## MVP (Model-View-Presenter)

**Что это.** Развитие MVC. View становится полностью пассивной: не содержит логики, не знает о Model, умеет только показать данные и сообщить о действии пользователя. Вся связь идёт через Presenter: он получает события от View, меняет Model, подписан на изменения Model и обновляет View новыми данными. Presenter работает с View через интерфейс, поэтому логику экрана можно тестировать без UI.

**Где найти пример и что смотреть.** Тот же чат, переписанный на MVP, в проекте Java-Playground: пакет `lessons/architecture/mvp` ([ссылка](https://github.com/panarik/Java-Playground/tree/master/src/main/java/com/github/panarik/javaLesson/lessons/architecture/mvp)). Запуск — `main` в `MvpExample.java` (консольный пример, UI не нужен). Разбор по ролям — в README внутри пакета.
Смотреть:
- `view/ChatView.java` — View как интерфейс: `showHistory(...)` + `setSendListener(...)`. Логики ноль.
- `presenter/ChatPresenter.java` — вся логика экрана здесь: слушает и View, и Model.
- `model/ChatModel.java` — данные и бизнес-правило (пустое сообщение не сохраняется), об изменениях сообщает через Observer.
- Сравнить с MVC из соседнего пакета `architecture/mvc`: там контроллер пишет в поля View, здесь View пассивна и ничего не знает о Model.

## MVVM (Model-View-ViewModel)

**Что это.** Дальнейшее ослабление связи View с остальным кодом. ViewModel готовит для View неизменяемое состояние экрана (UiState) и отдаёт его потоком (StateFlow/LiveData). View просто подписывается на состояние и перерисовывается — это и есть «байндинг». ViewModel, в отличие от Presenter, не держит ссылку на View и ничего о ней не знает: подписчиков может быть несколько или ни одного.

**Где найти пример и что смотреть.** Два примера.

Пример 1 — учебный проект App-Android-TestFeatures ([ссылка](https://github.com/panarik/App-Android-TestFeatures/tree/master/app/src/main/java/com/github/panarik/smartFeatures/activity/mvvm)), фича «MVVM Chat» в главном меню приложения. Минимальный MVVM на классических Views:
- `activity/mvvm/MvvmViewModel.kt` — ViewModel: не знает о View, публикует неизменяемый `MvvmUiState` в `LiveData`; события от View приходят через `onSendMessage(...)`.
- `activity/mvvm/MvvmUiState.kt` — иммутабельный снимок экрана.
- `activity/mvvm/MvvmActivity.kt` — View: подписывается на `uiState` через `observe` и только перерисовывается; кнопка лишь пробрасывает событие в ViewModel.
- `activity/mvvm/model/MvvmChatModel.kt` — Model: история сообщений и бизнес-правило (пустое не сохраняется).
- Демо на занятии: отправить пару сообщений и повернуть экран — Activity пересоздалась, а история на месте, потому что состояние живёт в ViewModel.

Пример 2 — боевое приложение life-mission (приватный репозиторий, локально: `/Users/aalevin/Project/life-mission-main`). MVVM там обязателен по правилам проекта: `docs/architecture/ui/mvvm.md`.
Смотреть:
- `app/src/main/java/com/github/panarik/life_mission/screens/garden/viewmodel/GardenViewModel.kt` — ViewModel: подписана на движок (`CareEngine`), собирает состояние и отдаёт наружу `StateFlow<GardenUiState>`; события от View приходят через `onAction(...)`.
- `app/src/main/java/com/github/panarik/life_mission/screens/garden/viewmodel/GardenUiState.kt` — иммутабельный снимок экрана: View получает уже готовую сцену.
- Экран `screens/garden` — View на Jetpack Compose: подписывается на `uiState` через `collectAsStateWithLifecycle` и только рисует.
- Сравнить с MVP: там Presenter сам вызывает `view.showHistory(...)`, здесь ViewModel просто публикует состояние, а кто подписан — не его дело.

## Слоистая (3-tier) архитектура

**Что это.** Разделение приложения на горизонтальные слои: 
- слой представления (HTTP-контроллеры), 
- слой бизнес-логики (сервисы), 
- слой данных (репозитории, внешние интеграции).

Зависимости направлены вниз: контроллер знает о сервисе, сервис — о репозитории, и никогда наоборот. В отличие от MVC/MVP/MVVM, которые про экран, это паттерн уровня всего приложения — на бэкенде это стандарт де-факто. Слои общаются через интерфейсы, поэтому реализации подменяемы (тот же принцип инверсии зависимостей из SOLID).

**Где найти пример и что смотреть.** Spring Boot сервер в этом же репозитории, ветка `spring-1`, пакет `mfti.lessons.springPatterns.beans` ([ссылка](https://github.com/panarik/Java-Playground-MFTI/tree/spring-1/src/main/java/mfti/lessons/springPatterns/beans)). Подробный разбор по строкам — в README внутри пакета `beans`.
Цепочка слоёв буквальная: `OrderController` → `OrderService` → бины `Department` → `Notifier`.
Смотреть:
- `controller/OrderController.java` — слой представления: принимает `POST /order`, весь его метод — передача текста в сервис и возврат ответа. Бизнес-логики ноль.
- `service/OrderService.java` — слой бизнес-логики: принимает в конструкторе `List<Department>` и раскладывает заказ по отделам. Слов «книга»/«бульдозер» нет ни здесь, ни в контроллере.
- `department`, `notification` — отдельные бины-реализации, подключаемые контейнером: книжный и строительный отделы добавляются без изменения сервиса и контроллера; отделы зависят от интерфейса `Notifier`, а не от `EmailNotifier`.
- Запуск и запросы описаны в корневом README репозитория, раздел «Семинар по спрингу».
