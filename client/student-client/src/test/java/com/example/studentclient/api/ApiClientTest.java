package com.example.studentclient.api;

import com.example.studentclient.api.dto.Dto.StudentList;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты ApiClient. Вместо настоящего сервера запускается маленький HTTP-сервер
 * из стандартной Java, который отвечает так же, как fun-student.
 */
class ApiClientTest {

    private HttpServer server;
    private String url;
    /** Заголовок Authorization последнего запроса - проверяем, что токен отправляется. */
    private String lastAuthorization;
    private final ApiClient api = new ApiClient();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/api/v1/auth/login", ex -> {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            if (body.contains("\"admin\"")) {
                reply(ex, 200, "{\"token\":\"abc\",\"type\":\"Bearer\",\"expiresIn\":3600,\"roles\":[\"ROLE_ADMIN\"]}");
            } else {
                reply(ex, 401, "");
            }
        });
        server.createContext("/api/v1/student", ex -> {
            lastAuthorization = ex.getRequestHeaders().getFirst("Authorization");
            if (ex.getRequestURI().getPath().endsWith("/99")) {
                reply(ex, 404, "{\"statusCode\":404,\"message\":\"Student with ID 99 not found!\"}");
            } else {
                reply(ex, 200, "{\"response\":[{\"id\":1,\"name\":\"Michail\",\"surname\":\"Ivanov\"}],\"totalCount\":1}");
            }
        });
        server.createContext("/api/v1/users/save", ex ->
                reply(ex, 400, "{\"statusCode\":400,\"message\":\"Пользователь с таким email уже существует\"}"));
        server.start();
        url = "http://localhost:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private static void reply(HttpExchange ex, int code, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(code, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            try (OutputStream out = ex.getResponseBody()) {
                out.write(bytes);
            }
        }
        ex.close();
    }

    @Test
    void loginSavesSessionWithRoles() throws ApiException {
        Session s = api.login(url, "admin@example.com", "admin");

        assertEquals("abc", s.token());
        assertTrue(s.hasRole(Role.ADMIN));
        assertFalse(s.isExpired());
    }

    @Test
    void wrongPasswordGivesRussianMessage() {
        ApiException e = assertThrows(ApiException.class, () -> api.login(url, "admin@example.com", "wrong"));

        assertEquals("Неверный email или пароль.", e.getMessage());
    }

    @Test
    void studentsAreParsedAndTokenIsSent() throws ApiException {
        api.login(url, "admin@example.com", "admin");

        StudentList list = api.getStudents();

        assertEquals(1, list.totalCount());
        assertEquals("Michail Ivanov", list.response().get(0).fullName());
        assertEquals("Bearer abc", lastAuthorization);
    }

    @Test
    void missingStudentGivesNotFound() throws ApiException {
        api.login(url, "admin@example.com", "admin");

        ApiException e = assertThrows(ApiException.class, () -> api.getStudent(99));

        assertEquals(404, e.status());
    }

    @Test
    void duplicateEmailShowsServerMessage() throws ApiException {
        api.login(url, "admin@example.com", "admin");

        ApiException e = assertThrows(ApiException.class,
                () -> api.createUser(new com.example.studentclient.api.dto.Dto.UserRequest("admin@example.com", "x", java.util.Set.of(Role.ADMIN))));

        assertTrue(e.getMessage().contains("Пользователь с таким email уже существует"));
    }

    @Test
    void stoppedServerGivesConnectionError() {
        server.stop(0);

        ApiException e = assertThrows(ApiException.class, () -> api.login(url, "admin@example.com", "admin"));

        assertEquals(ApiException.Kind.CONNECTION, e.kind());
    }

    @Test
    void serverAddressIsNormalized() {
        assertEquals("http://localhost:8080", ApiClient.normalizeBaseUrl("localhost:8080/"));
        assertEquals(ApiClient.DEFAULT_BASE_URL, ApiClient.normalizeBaseUrl("  "));
    }
}
