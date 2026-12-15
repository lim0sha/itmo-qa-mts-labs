package ru.mts.itmo.finalwork;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.*;

import java.sql.*;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
class DbStudentTest {
    @Test
    @Tag("db")
    @Tag("smoke")
    @DisplayName("DB01: Создайте заказ и проверьте его через прямой SELECT: owner/title/quantity/total_rub/status.")
    void DB01_savedOrderHasExpectedColumns() throws Exception {
        try (TestSupport t = new TestSupport()) {
            JsonNode created = App.JSON.readTree(t.request("POST", "/api/orders", "alice", "{\"title\":\"  Книга  \",\"quantity\":4}").body());
            String id = created.get("id").asText();
            try (Connection c = t.app.database().connection();
                 PreparedStatement s = c.prepareStatement("SELECT owner, title, quantity, total_rub, status FROM orders WHERE id=?")) {
                s.setString(1, id);
                try (ResultSet r = s.executeQuery()) {
                    assertTrue(r.next());
                    assertEquals("alice", r.getString("owner"));
                    assertEquals("Книга", r.getString("title"));
                    assertEquals(4, r.getInt("quantity"));
                    assertEquals(3600, r.getInt("total_rub"));
                    assertEquals("NEW", r.getString("status"));
                }
            }
        }
    }

    @Test
    @Tag("db")
    @DisplayName("DB02: Через прямой INSERT попытайтесь записать quantity=0: SQLState 23513. Проверьте отсутствие строки.")
    void DB02_databaseRejectsInvalidQuantity() throws Exception {
        try (TestSupport t = new TestSupport();
             Connection c = t.app.database().connection();
             PreparedStatement s = c.prepareStatement("INSERT INTO orders (id, owner, title, quantity, total_rub, status) VALUES (?,?,?,?,?,?)")) {
            String id = UUID.randomUUID().toString();
            s.setString(1, id);
            s.setString(2, "alice");
            s.setString(3, "Книга");
            s.setInt(4, 0);
            s.setInt(5, 1000);
            s.setString(6, "NEW");
            SQLException error = assertThrows(SQLException.class, s::executeUpdate);
            assertEquals("23513", error.getSQLState());
            try (PreparedStatement check = c.prepareStatement("SELECT COUNT(*) FROM orders WHERE id=?")) {
                check.setString(1, id);
                try (ResultSet r = check.executeQuery()) {
                    assertTrue(r.next());
                    assertEquals(0, r.getInt(1));
                }
            }
        }
    }
}
