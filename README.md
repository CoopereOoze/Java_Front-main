# Java_Front — JavaFX-клиент для fun-student

## Запуск
Сначала запустите сервер fun-student — локально (`mvn spring-boot:run`) или в Docker (`docker compose up --build`
в папке fun-student-master). Сервер должен работать на http://localhost:8080.

```bash
cd client/student-client
mvn javafx:run
```
Адрес сервера можно поменять на экране входа: «Настройки подключения».

Учётные записи: superadmin@example.com / superAdmin, admin@example.com / admin, teacher@example.com / teacher.

## Тесты
```bash
cd client/student-client
mvn test
```
`ApiClientTest` запускает маленький тестовый HTTP-сервер и проверяет: вход и роли, сообщение при неверном пароле,
разбор списка студентов и отправку токена, ошибку 404, текст ошибки сервера (повторный email),
сообщение при выключенном сервере и нормализацию адреса сервера.
