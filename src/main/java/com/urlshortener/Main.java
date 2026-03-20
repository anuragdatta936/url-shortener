package com.urlshortener;

import com.urlshortener.config.AppConfig;
import com.urlshortener.controller.UrlController;

import java.util.Map;

/**
 * Entry point — demonstrates the full URL shortener flow without Spring Boot.
 *
 * Run this to verify everything works:
 *   javac -d out src/main/java/com/urlshortener/**​/*.java
 *   java -cp out com.urlshortener.Main
 *
 * When you add Spring Boot:
 *   1. Annotate Main with @SpringBootApplication
 *   2. Replace AppConfig with Spring @Bean methods
 *   3. Add @RestController, @GetMapping, etc. to UrlController
 *   4. Run: mvn spring-boot:run
 */
public class Main {

    public static void main(String[] args) {
        AppConfig config = new AppConfig();
        UrlController controller = config.urlController();

        System.out.println("=== URL Shortener Demo ===\n");

        // ── Demo 1: Shorten a permanent URL ──────────────────────────────────
        System.out.println("1. Shorten a permanent URL:");
        Map<String, Object> r1 = controller.shorten("https://www.github.com/octocat/Hello-World", null);
        System.out.println("   " + r1);
        String code1 = (String) r1.get("shortCode");

        // ── Demo 2: Shorten a URL with expiry ────────────────────────────────
        System.out.println("\n2. Shorten with 7-day expiry:");
        Map<String, Object> r2 = controller.shorten("https://www.youtube.com/watch?v=dQw4w9WgXcQ", 7);
        System.out.println("   " + r2);

        // ── Demo 3: Redirect ─────────────────────────────────────────────────
        System.out.println("\n3. Redirect using short code '" + code1 + "':");
        Map<String, Object> r3 = controller.redirect(code1);
        System.out.println("   → HTTP " + r3.get("status") + " Location: " + r3.get("location"));

        // ── Demo 4: Analytics info ───────────────────────────────────────────
        System.out.println("\n4. Analytics info for '" + code1 + "':");
        Map<String, Object> r4 = controller.getInfo(code1);
        System.out.println("   Clicks: " + r4.get("clicks"));
        System.out.println("   Expires: " + r4.get("expiresAt"));
        System.out.println("   Full response: " + r4);

        // ── Demo 5: 404 — unknown code ───────────────────────────────────────
        System.out.println("\n5. Resolve unknown code 'xxxxxx':");
        Map<String, Object> r5 = controller.redirect("xxxxxx");
        System.out.println("   → HTTP " + r5.get("status") + ": " + r5.get("error"));

        // ── Demo 6: Delete ───────────────────────────────────────────────────
        System.out.println("\n6. Delete '" + code1 + "':");
        Map<String, Object> r6 = controller.delete(code1);
        System.out.println("   " + r6);

        // ── Demo 7: Verify deletion ──────────────────────────────────────────
        System.out.println("\n7. Try to resolve after deletion:");
        Map<String, Object> r7 = controller.redirect(code1);
        System.out.println("   → HTTP " + r7.get("status") + ": " + r7.get("error"));

        // ── Demo 8: Validation ───────────────────────────────────────────────
        System.out.println("\n8. Submit invalid URL:");
        Map<String, Object> r8 = controller.shorten("not-a-valid-url", null);
        System.out.println("   → HTTP " + r8.get("status") + ": " + r8.get("error"));

        System.out.println("\n=== Demo complete ===");
    }
}
