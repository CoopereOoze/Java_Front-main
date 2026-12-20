## Запуск
Сначала запустите сервер fun-student — локально (`mvn spring-boot:run`) или в Docker (`docker compose up --build`
в папке fun-student-master). Сервер должен работать на http://localhost:8080.

```bash
cd client/student-client
mvn javafx:run
```
Учётные записи: superadmin@example.com / superAdmin, admin@example.com / admin, teacher@example.com / teacher.

## Тесты
```bash
cd client/student-client
mvn test
```
