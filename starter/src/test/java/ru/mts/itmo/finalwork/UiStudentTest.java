package ru.mts.itmo.finalwork;

import com.microsoft.playwright.Page;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
class UiStudentTest {
    @Test
    @Tag("ui")
    @Tag("smoke")
    @DisplayName("UI01: В реальном Chromium создайте заказ из 3 единиц: успех, сумма 2700 и NEW. Затем отмените его и проверьте CANCELLED.")
    void UI01_createAndCancelInBrowser() throws Exception {
        try (TestSupport t = new TestSupport()) {
            Page page = t.page();
            page.locator("#title").fill("Книга");
            page.locator("#quantity").fill("3");
            page.locator("#create button[type=submit]").click();
            page.locator("#orders tr").first().waitFor();
            String created = page.locator("#orders tr").first().textContent();
            assertTrue(created.contains("2700"));
            assertTrue(created.contains("NEW"));
            page.locator("#orders tr").first().getByText("Отменить").click();
            page.getByText("Заказ отменён").waitFor();
            String cancelled = page.locator("#orders tr").first().textContent();
            assertTrue(cancelled.contains("CANCELLED"));
        }
    }

    @Test
    @Tag("ui")
    @DisplayName("UI02: Отправьте пустое название. Форма имеет novalidate: запрос доходит до API. Проверьте текст серверной ошибки и отсутствие строки.")
    void UI02_showServerValidationError() throws Exception {
        try (TestSupport t = new TestSupport()) {
            Page page = t.page();
            page.locator("#title").fill("");
            page.locator("#quantity").fill("1");
            page.locator("#create button[type=submit]").click();
            page.waitForFunction("document.querySelector('#message').textContent.trim().length > 0");
            assertTrue(page.locator("#message").textContent().contains("Название"));
            assertEquals(0, page.locator("#orders tr").count());
        }
    }
}
