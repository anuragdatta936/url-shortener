package com.urlshortener;

import com.urlshortener.controller.UrlController;
import com.urlshortener.exception.UrlExpiredException;
import com.urlshortener.service.*;

import java.util.Map;

/**
 * Integration test — exercises the full stack from Controller → Service → Storage.
 *
 * Uses InMemoryStorageService so no external dependencies are needed.
 *
 * Run: javac -d out src/**​/*.java && java -cp out com.urlshortener.UrlServiceIntegrationTest
 */
public class UrlServiceIntegrationTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        testShortenAndResolve();
        testShortenWithExpiry();
        testDeleteMapping();
        testResolveNotFound();
        testAnalyticsClickCount();
        testInvalidUrlRejected();

        System.out.println("\n=== Results: " + passed + " passed, " + failed + " failed ===");
    }

    // ── Tests ─────────────────────────────────────────────────────────────────

    static void testShortenAndResolve() {
        UrlController controller = freshController();
        String longUrl = "https://www.example.com/some/long/path?query=value";

        Map<String, Object> shortenResp = controller.shorten(longUrl, null);
        assertEqual("shorten returns 200", 200, shortenResp.get("status"));

        String shortCode = (String) shortenResp.get("shortCode");
        assertTrue("short code not null", shortCode != null && !shortCode.isEmpty());

        Map<String, Object> redirectResp = controller.redirect(shortCode);
        assertEqual("redirect returns 302", 302, redirectResp.get("status"));
        assertEqual("redirect location matches", longUrl, redirectResp.get("location"));
    }

    static void testShortenWithExpiry() {
        UrlController controller = freshController();
        Map<String, Object> resp = controller.shorten("https://example.com", 30);
        assertEqual("shorten with expiry returns 200", 200, resp.get("status"));

        String code = (String) resp.get("shortCode");
        Map<String, Object> info = controller.getInfo(code);
        assertTrue("expiresAt is set", !"never".equals(info.get("expiresAt")));
        assertEqual("not yet expired", false, info.get("expired"));
    }

    static void testDeleteMapping() {
        UrlController controller = freshController();
        Map<String, Object> resp = controller.shorten("https://delete-me.com", null);
        String code = (String) resp.get("shortCode");

        Map<String, Object> deleteResp = controller.delete(code);
        assertEqual("delete returns 200", 200, deleteResp.get("status"));

        // Try to resolve after deletion
        Map<String, Object> afterDelete = controller.redirect(code);
        assertEqual("resolve after delete returns 404", 404, afterDelete.get("status"));
    }

    static void testResolveNotFound() {
        UrlController controller = freshController();
        Map<String, Object> resp = controller.redirect("doesNotExist");
        assertEqual("unknown code returns 404", 404, resp.get("status"));
    }

    static void testAnalyticsClickCount() {
        UrlController controller = freshController();
        Map<String, Object> resp = controller.shorten("https://click-counter.com", null);
        String code = (String) resp.get("shortCode");

        // Resolve the same code 3 times
        controller.redirect(code);
        controller.redirect(code);
        controller.redirect(code);

        Map<String, Object> info = controller.getInfo(code);
        assertEqual("click count after 3 redirects", 3L, info.get("clicks"));
    }

    static void testInvalidUrlRejected() {
        UrlController controller = freshController();

        Map<String, Object> r1 = controller.shorten("", null);
        assertEqual("blank URL returns 400", 400, r1.get("status"));

        Map<String, Object> r2 = controller.shorten("not-a-url", null);
        assertEqual("relative URL returns 400", 400, r2.get("status"));

        Map<String, Object> r3 = controller.shorten("ftp://some-server.com", null);
        assertEqual("ftp:// URL returns 400", 400, r3.get("status"));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    static UrlController freshController() {
        StorageService storage = new InMemoryStorageService();
        UrlService service     = new UrlServiceImpl(storage);
        return new UrlController(service);
    }

    static void assertEqual(String label, Object expected, Object actual) {
        if (expected.equals(actual)) {
            passed++;
            System.out.println("  ✓ " + label);
        } else {
            failed++;
            System.out.println("  ✗ FAIL: " + label + " — expected: " + expected + ", got: " + actual);
        }
    }

    static void assertTrue(String label, boolean condition) {
        if (condition) { passed++; System.out.println("  ✓ " + label); }
        else           { failed++; System.out.println("  ✗ FAIL: " + label); }
    }
}
