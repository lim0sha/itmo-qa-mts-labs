package ru.mts.itmo.finalwork;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.*;

import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
class ApiStudentTest {
    @Test
    @Tag("api")
    @Tag("smoke")
    @DisplayName("API01: POST /api/orders от alice: статус 201, поля владельца/суммы/состояния и чтение созданного ID.")
    void API01_createOrderOverHttp() throws Exception {
        try (TestSupport t = new TestSupport()) {
            HttpResponse<String> created = t.request("POST", "/api/orders", "alice", "{\"title\":\"Книга\",\"quantity\":3}");
            assertEquals(201, created.statusCode());
            JsonNode order = App.JSON.readTree(created.body());
            assertEquals("alice", order.get("owner").asText());
            assertEquals("Книга", order.get("title").asText());
            assertEquals(3, order.get("quantity").asInt());
            assertEquals(2700, order.get("totalRub").asInt());
            assertEquals("NEW", order.get("status").asText());
            String id = order.get("id").asText();
            assertFalse(id.isBlank());
            HttpResponse<String> read = t.request("GET", "/api/orders/" + id, "alice", null);
            assertEquals(200, read.statusCode());
            assertEquals(id, App.JSON.readTree(read.body()).get("id").asText());
        }
    }

    @Test
    @Tag("api")
    @DisplayName("API02: POST с количеством 6: статус 400, code VALIDATION, новая запись не появилась.")
    void API02_invalidQuantityIsRejected() throws Exception {
        try (TestSupport t = new TestSupport()) {
            HttpResponse<String> rejected = t.request("POST", "/api/orders", "alice", "{\"title\":\"Книга\",\"quantity\":6}");
            assertEquals(400, rejected.statusCode());
            assertEquals("VALIDATION", App.JSON.readTree(rejected.body()).get("code").asText());
            HttpResponse<String> list = t.request("GET", "/api/orders", "alice", null);
            assertEquals(0, App.JSON.readTree(list.body()).size());
        }
    }

    @Test
    @Tag("api")
    @DisplayName("API03: Создайте заказ alice, прочитайте его от bob: 403, FORBIDDEN, ответ не содержит название заказа.")
    void API03_anotherUserCannotRead() throws Exception {
        try (TestSupport t = new TestSupport()) {
            JsonNode created = App.JSON.readTree(t.request("POST", "/api/orders", "alice", "{\"title\":\"Секретный подарок\",\"quantity\":1}").body());
            String id = created.get("id").asText();
            HttpResponse<String> response = t.request("GET", "/api/orders/" + id, "bob", null);
            assertEquals(403, response.statusCode());
            assertEquals("FORBIDDEN", App.JSON.readTree(response.body()).get("code").asText());
            assertFalse(response.body().contains("Секретный подарок"));
        }
    }
}
