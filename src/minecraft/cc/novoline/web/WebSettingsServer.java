package cc.novoline.web;

import cc.novoline.Novoline;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.configurations.property.exception.PropertyException;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

/** Local, same-origin control panel. Never pass HTTP input or client exceptions to the log. */
public final class WebSettingsServer implements AutoCloseable {
    private static final String ADDRESS = "127.0.0.1";
    private static final String ROOT = "/assets/minecraft/novoline/web/";
    private final HttpServer server;
    private final ExecutorService workers;
    private final Executor clientThread;
    private final Supplier<ModuleManager> modules;
    private final String host;
    private final byte[] html = resource("index.html");
    private final byte[] css = resource("panel.css");
    private final byte[] js = resource("panel.js");

    public static WebSettingsServer start(Novoline client) {
        try {
            int port = Integer.parseInt(System.getProperty("novoline.web.port", "18878"));
            if (port == 0) return null;
            WebSettingsServer panel = new WebSettingsServer(port,
                    task -> client.getMinecraft().addScheduledTask(task), client::getModuleManager);
            Novoline.getLogger().info("Web settings listening on http://" + panel.host + "/");
            return panel;
        } catch (IOException | RuntimeException | LinkageError unavailable) {
            Novoline.getLogger().warn("Web settings unavailable. Check novoline.web.port and bundled assets.");
            return null;
        }
    }

    WebSettingsServer(int port, Executor clientThread, Supplier<ModuleManager> modules) throws IOException {
        this.clientThread = clientThread;
        this.modules = modules;
        server = HttpServer.create(new InetSocketAddress(ADDRESS, port), 8);
        host = port() == 80 ? ADDRESS : ADDRESS + ":" + port();
        workers = Executors.newFixedThreadPool(2, task -> {
            Thread thread = new Thread(task, "Novoline web settings");
            thread.setDaemon(true);
            return thread;
        });
        server.setExecutor(workers);
        server.createContext("/", this::handle);
        server.start();
    }

    int port() {
        return server.getAddress().getPort();
    }

    @Override
    public void close() {
        server.stop(0);
        workers.shutdownNow();
    }

    private void handle(HttpExchange request) throws IOException {
        try {
            Headers headers = request.getRequestHeaders();
            String origin = headers.getFirst("Origin");
            if (!host.equals(headers.getFirst("Host")) || (origin != null && !origin.equals("http://" + host))) {
                error(request, 403);
                return;
            }
            String path = request.getRequestURI().getRawPath();
            boolean edit = "/api/change".equals(path);
            if (!(edit ? "POST" : "GET").equals(request.getRequestMethod())) {
                error(request, 405);
                return;
            }
            switch (path) {
                case "/":
                    send(request, 200, "text/html", html);
                    break;
                case "/panel.css":
                    send(request, 200, "text/css", css);
                    break;
                case "/panel.js":
                    send(request, 200, "application/javascript", js);
                    break;
                case "/api/state":
                    dispatch(request, null);
                    break;
                case "/api/change":
                    if (!"application/json".equalsIgnoreCase(headers.getFirst("Content-Type"))
                            || !"1".equals(headers.getFirst("X-Novoline"))) {
                        error(request, 403);
                        return;
                    }
                    JsonObject change;
                    try {
                        change = readChange(request);
                    } catch (IOException | IllegalStateException | IllegalArgumentException malformed) {
                        error(request, 400);
                        return;
                    }
                    dispatch(request, change);
                    break;
                default:
                    error(request, 404);
            }
        } finally {
            request.close();
        }
    }

    private void dispatch(HttpExchange request, JsonObject change) throws IOException {
        // A timed-out task must not run later when a stalled client resumes.
        FutureTask<JsonElement> task = new FutureTask<>(() -> {
            ModuleManager manager = modules.get();
            if (manager == null) throw new IllegalStateException();
            if (change == null) return WebSettings.snapshot(manager);
            return WebSettings.update(manager, change) ? new JsonObject() : null;
        });
        try {
            clientThread.execute(task);
            JsonElement result = task.get(2, TimeUnit.SECONDS);
            if (result == null) error(request, 409);
            else send(request, 200, "application/json", result.toString().getBytes(StandardCharsets.UTF_8));
        } catch (ExecutionException failure) {
            Throwable cause = failure.getCause();
            error(request, cause instanceof IllegalArgumentException || cause instanceof PropertyException ? 400 : 503);
        } catch (InterruptedException interrupted) {
            task.cancel(false);
            Thread.currentThread().interrupt();
        } catch (TimeoutException | RuntimeException unavailable) {
            task.cancel(false);
            error(request, 503);
        }
    }

    // Read only a flat edit with primitive values or a list of selected option names.
    private static JsonObject readChange(HttpExchange request) throws IOException {
        int size = Integer.parseInt(request.getRequestHeaders().getFirst("Content-Length"));
        if (size <= 0 || size > 8192 || request.getRequestHeaders().containsKey("Transfer-Encoding")) {
            throw new IOException();
        }
        JsonReader reader = new JsonReader(new InputStreamReader(request.getRequestBody(), StandardCharsets.UTF_8.newDecoder()));
        JsonObject change = new JsonObject();
        reader.beginObject();
        while (reader.hasNext()) {
            String key = reader.nextName();
            if (change.has(key)) throw new IOException();
            switch (key) {
                case "module":
                case "setting":
                case "value":
                case "expected":
                    change.add(key, readValue(reader));
                    break;
                default:
                    throw new IOException();
            }
        }
        reader.endObject();
        if (reader.peek() != JsonToken.END_DOCUMENT || !change.has("module")
                || !change.has("expected") || !change.has("value")) throw new IOException();
        return change;
    }

    private static JsonElement readValue(JsonReader reader) throws IOException {
        switch (reader.peek()) {
            case BOOLEAN: return new JsonPrimitive(reader.nextBoolean());
            case STRING: return new JsonPrimitive(reader.nextString());
            case NUMBER: return new JsonPrimitive(reader.nextDouble());
            case BEGIN_ARRAY:
                JsonArray array = new JsonArray();
                reader.beginArray();
                while (reader.hasNext()) {
                    if (reader.peek() != JsonToken.STRING) throw new IOException();
                    array.add(new JsonPrimitive(reader.nextString()));
                }
                reader.endArray();
                return array;
            default:
                throw new IOException();
        }
    }

    private static byte[] resource(String name) throws IOException {
        try (InputStream input = WebSettingsServer.class.getResourceAsStream(ROOT + name)) {
            if (input == null) throw new IOException();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int n;
            while ((n = input.read(buffer)) != -1) bytes.write(buffer, 0, n);
            return bytes.toByteArray();
        }
    }

    private static void error(HttpExchange request, int status) throws IOException {
        send(request, status, "application/json", "{}".getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange request, int status, String type, byte[] body) throws IOException {
        Headers headers = request.getResponseHeaders();
        headers.set("Content-Type", type + "; charset=utf-8");
        headers.set("Cache-Control", "no-store");
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("Content-Security-Policy", "default-src 'self'; frame-ancestors 'none'; object-src 'none'; base-uri 'none'");
        request.sendResponseHeaders(status, body.length);
        request.getResponseBody().write(body);
    }
}
