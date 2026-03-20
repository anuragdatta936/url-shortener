package com.urlshortener.server;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import com.urlshortener.config.AppConfig;
import com.urlshortener.service.UrlService;
import com.urlshortener.exception.InvalidUrlException;
import com.urlshortener.exception.UrlExpiredException;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.util.Optional;

public class SimpleHttpServer {

    private static final int    PORT     = 8080;
    private static final String BASE_URL = "http://localhost:" + PORT + "/";

    public static void main(String[] args) throws Exception {
        AppConfig  config     = new AppConfig();
        UrlService urlService = config.urlService();

        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // ── POST /shorten — accepts form submission ───────────────────────────
        server.createContext("/shorten", exchange -> {
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                respondHtml(exchange, 405, buildPage("", "Method not allowed", true));
                return;
            }
            // Read POST body: "longUrl=https%3A%2F%2F..."
            String body    = readBody(exchange);
            String longUrl = extractParam(body, "longUrl");

            if (longUrl == null || longUrl.trim().isEmpty()) {
                respondHtml(exchange, 400, buildPage("", "Please enter a URL.", true));
                return;
            }

            try {
                String code     = urlService.shorten(longUrl);
                String shortUrl = BASE_URL + code;
                respondHtml(exchange, 200, buildPage(longUrl, shortUrl, false));
            } catch (InvalidUrlException e) {
                respondHtml(exchange, 400, buildPage(longUrl, e.getMessage(), true));
            } catch (Exception e) {
                respondHtml(exchange, 500, buildPage(longUrl, "Server error: " + e.getMessage(), true));
            }
        });

        // ── GET /{shortCode} — redirect ───────────────────────────────────────
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String code = path.substring(1); // strip leading /

            // Serve the home page for root requests
            if (code.isEmpty()) {
                respondHtml(exchange, 200, buildPage("", "", false));
                exchange.close();
                return;
            }

            try {
                Optional<String> longUrl = urlService.resolve(code);
                if (longUrl.isPresent()) {
                    // HTTP 302 redirect — browser follows automatically
                    exchange.getResponseHeaders().set("Location", longUrl.get());
                    exchange.sendResponseHeaders(302, -1);
                } else {
                    respondHtml(exchange, 404, buildErrorPage(
                            "Link not found",
                            "The short code <code>" + code + "</code> does not exist."
                    ));
                }
            } catch (UrlExpiredException e) {
                respondHtml(exchange, 410, buildErrorPage(
                        "Link expired",
                        "This short link has expired and is no longer active."
                ));
            }
            exchange.close();
        });

        server.start();
        System.out.println("=========================================");
        System.out.println("  URL Shortener running!");
        System.out.println("  Open: http://localhost:" + PORT);
        System.out.println("=========================================");
    }

    // ── HTML page builder ─────────────────────────────────────────────────────

    private static String buildPage(String inputUrl, String resultValue, boolean isError) {
        String resultBlock = "";

        if (!resultValue.isEmpty()) {
            if (isError) {
                resultBlock =
                    "<div class='result error'>" +
                    "  <span class='label'>Error</span>" +
                    "  <p>" + escapeHtml(resultValue) + "</p>" +
                    "</div>";
            } else {
                resultBlock =
                    "<div class='result success'>" +
                    "  <span class='label'>Your short URL</span>" +
                    "  <div class='url-row'>" +
                    "    <a href='" + escapeHtml(resultValue) + "' target='_blank'>" + escapeHtml(resultValue) + "</a>" +
                    "    <button onclick=\"copyToClipboard('" + escapeHtml(resultValue) + "')\" class='copy-btn'>Copy</button>" +
                    "  </div>" +
                    "  <p class='original'>Original: <span>" + escapeHtml(inputUrl) + "</span></p>" +
                    "</div>";
            }
        }

        return "<!DOCTYPE html><html lang='en'><head>" +
            "<meta charset='UTF-8'>" +
            "<meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
            "<title>URL Shortener</title>" +
            "<style>" +
            "  * { box-sizing: border-box; margin: 0; padding: 0; }" +
            "  body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;" +
            "         background: #0f0f13; color: #e2e2e8; min-height: 100vh;" +
            "         display: flex; align-items: center; justify-content: center; padding: 24px; }" +
            "  .card { background: #1a1a24; border: 1px solid #2e2e42; border-radius: 16px;" +
            "          padding: 40px; width: 100%; max-width: 560px;" +
            "          box-shadow: 0 8px 40px rgba(0,0,0,0.4); }" +
            "  .logo { font-size: 28px; font-weight: 700; color: #fff; margin-bottom: 6px; }" +
            "  .logo span { color: #7c6af7; }" +
            "  .subtitle { color: #6b6b80; font-size: 14px; margin-bottom: 32px; }" +
            "  label { display: block; font-size: 13px; font-weight: 500; color: #9090a8; margin-bottom: 8px; }" +
            "  .input-row { display: flex; gap: 10px; }" +
            "  input[type=text] { flex: 1; padding: 12px 16px; background: #0f0f13;" +
            "    border: 1px solid #2e2e42; border-radius: 10px; color: #e2e2e8;" +
            "    font-size: 14px; outline: none; transition: border-color 0.2s; }" +
            "  input[type=text]:focus { border-color: #7c6af7; }" +
            "  input[type=text]::placeholder { color: #44445a; }" +
            "  button[type=submit] { padding: 12px 22px; background: #7c6af7; color: #fff;" +
            "    border: none; border-radius: 10px; font-size: 14px; font-weight: 600;" +
            "    cursor: pointer; white-space: nowrap; transition: background 0.2s; }" +
            "  button[type=submit]:hover { background: #6a58e0; }" +
            "  .result { margin-top: 28px; border-radius: 12px; padding: 20px 22px; }" +
            "  .result.success { background: #0e1f14; border: 1px solid #1d4a2a; }" +
            "  .result.error   { background: #1f0e0e; border: 1px solid #4a1d1d; }" +
            "  .label { font-size: 11px; font-weight: 600; text-transform: uppercase;" +
            "           letter-spacing: 0.08em; color: #6b6b80; }" +
            "  .result.success .label { color: #4ade80; }" +
            "  .result.error   .label { color: #f87171; }" +
            "  .result p { margin-top: 8px; font-size: 14px; color: #a0a0b8; }" +
            "  .url-row { display: flex; align-items: center; gap: 10px; margin-top: 10px; }" +
            "  .url-row a { color: #a78bfa; font-size: 15px; font-weight: 500;" +
            "               text-decoration: none; word-break: break-all; }" +
            "  .url-row a:hover { text-decoration: underline; }" +
            "  .copy-btn { padding: 6px 14px; background: #2e2e42; color: #c4c4d4;" +
            "              border: 1px solid #3e3e58; border-radius: 8px; font-size: 12px;" +
            "              cursor: pointer; white-space: nowrap; transition: all 0.15s; }" +
            "  .copy-btn:hover { background: #3e3e58; color: #fff; }" +
            "  .copy-btn.copied { background: #1d4a2a; color: #4ade80; border-color: #2a6a3a; }" +
            "  .original { margin-top: 10px; font-size: 12px; color: #44445a; word-break: break-all; }" +
            "  .original span { color: #6b6b80; }" +
            "</style></head><body>" +
            "<div class='card'>" +
            "  <div class='logo'>url<span>.</span>short</div>" +
            "  <p class='subtitle'>Paste any link — get a short one instantly</p>" +
            "  <form method='POST' action='/shorten'>" +
            "    <label for='longUrl'>Long URL</label>" +
            "    <div class='input-row'>" +
            "      <input type='text' id='longUrl' name='longUrl'" +
            "             placeholder='https://example.com/your/very/long/link'" +
            "             value='" + escapeHtml(inputUrl) + "' autocomplete='off' autofocus />" +
            "      <button type='submit'>Shorten</button>" +
            "    </div>" +
            "  </form>" +
            resultBlock +
            "</div>" +
            "<script>" +
            "function copyToClipboard(text) {" +
            "  navigator.clipboard.writeText(text).then(function() {" +
            "    var btn = document.querySelector('.copy-btn');" +
            "    btn.textContent = 'Copied!';" +
            "    btn.classList.add('copied');" +
            "    setTimeout(function() {" +
            "      btn.textContent = 'Copy';" +
            "      btn.classList.remove('copied');" +
            "    }, 2000);" +
            "  });" +
            "}" +
            "</script>" +
            "</body></html>";
    }

    private static String buildErrorPage(String title, String message) {
        return "<!DOCTYPE html><html lang='en'><head>" +
            "<meta charset='UTF-8'><title>" + title + "</title>" +
            "<style>" +
            "  body { font-family: -apple-system, sans-serif; background: #0f0f13; color: #e2e2e8;" +
            "         display: flex; align-items: center; justify-content: center; min-height: 100vh; }" +
            "  .box { text-align: center; }" +
            "  h1 { font-size: 48px; color: #7c6af7; margin-bottom: 12px; }" +
            "  p  { color: #6b6b80; font-size: 16px; margin-bottom: 24px; }" +
            "  code { background: #1a1a24; padding: 2px 8px; border-radius: 6px; color: #a78bfa; }" +
            "  a { color: #7c6af7; text-decoration: none; font-size: 14px; }" +
            "  a:hover { text-decoration: underline; }" +
            "</style></head><body>" +
            "<div class='box'>" +
            "  <h1>:(</h1>" +
            "  <p><strong>" + title + "</strong></p>" +
            "  <p>" + message + "</p>" +
            "  <a href='/'>&larr; Back to home</a>" +
            "</div></body></html>";
    }

    // ── HTTP helpers ──────────────────────────────────────────────────────────

    private static void respondHtml(HttpExchange exchange, int status, String html) throws IOException {
        byte[] bytes = html.getBytes("UTF-8");
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody();
             ByteArrayOutputStream buf = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[1024];
            int n;
            while ((n = is.read(chunk)) != -1) buf.write(chunk, 0, n);
            return buf.toString("UTF-8");
        }
    }

    /**
     * Extracts a single URL-decoded value from a form-encoded body.
     * e.g. "longUrl=https%3A%2F%2Fgithub.com" -> "https://github.com"
     */
    private static String extractParam(String body, String key) {
        if (body == null) return null;
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                try {
                    if (URLDecoder.decode(kv[0], "UTF-8").equals(key)) {
                        return URLDecoder.decode(kv[1], "UTF-8");
                    }
                } catch (UnsupportedEncodingException e) {
                    return null;
                }
            }
        }
        return null;
    }

    /** Prevents XSS by escaping special HTML characters in user input. */
    private static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
