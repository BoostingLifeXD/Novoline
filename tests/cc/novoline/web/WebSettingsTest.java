package cc.novoline.web;

import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.ModuleTestClient;
import cc.novoline.modules.binds.MouseKeybind;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.ColorProperty;
import cc.novoline.modules.configurations.property.object.FloatProperty;
import cc.novoline.modules.configurations.property.object.ListProperty;
import cc.novoline.modules.configurations.property.object.StringProperty;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import static cc.novoline.gui.screen.setting.SettingType.*;
import static cc.novoline.modules.ModuleTestClient.check;

/** Real loopback requests with the same setting registry and properties as ClickGUI. */
public final class WebSettingsTest {
    static final class Example extends AbstractModule {
        Example(ModuleManager manager) {
            super(manager, "Example", EnumModuleType.MISC);
            BooleanProperty visible = BooleanProperty.of(false);
            Manager.put(new Setting("flag", "Show text", CHECKBOX, this, visible));
            Manager.put(new Setting("duplicate", "Message", TEXTBOX, this, "", StringProperty.of("hello"), visible::get));
            Manager.put(new Setting("duplicate", "Mode", COMBOBOX, this, StringProperty.of("A").acceptableValues("A", "B")));
            Manager.put(new Setting("options", "Options", SELECTBOX, this,
                    ListProperty.<String>empty().acceptableValues("A", "B")));
            Manager.put(new Setting("speed", "Speed", SLIDER, this,
                    FloatProperty.of(0.3f).minimum(0.1f).maximum(2f), 0.1f));
            Manager.put(new Setting("color", "Color", COLOR_PICKER, this, ColorProperty.of(0x80336699), null));
            Manager.put(new Setting("unavailable", "Unavailable", CHECKBOX, this, BooleanProperty.of(false),
                    () -> { throw new IllegalStateException(); }));
            Manager.put(new Setting("private", "Password", TEXTBOX, this, "", ""));
        }

        // Avoid starting the renderer-dependent HUD during a headless module toggle.
        @Override public void setEnabled(boolean state) {
            enabled.set(state);
        }
    }

    private final String base;

    private WebSettingsTest(int port) {
        base = "http://127.0.0.1:" + port;
    }

    public static void main(String[] args) throws Exception {
        ModuleManager manager = new ModuleTestClient().modules;
        check(WebSettings.snapshot(null).size() == 0 && WebSettings.snapshot(manager).size() == 0, "empty client");
        manager.register("example", Example::new);
        Example module = manager.getModule(Example.class);
        AtomicReference<ModuleManager> ready = new AtomicReference<>();
        ExecutorService client = Executors.newSingleThreadExecutor();
        WebSettingsTest test;
        try (WebSettingsServer server = new WebSettingsServer(0, client, ready::get)) {
            test = new WebSettingsTest(server.port());
            test.request("/api/state", null, 503);
            ready.set(manager);
            check(test.request("/", null, 200).contains("/panel.js"), "page");
            check(test.request("/panel.js", null, 200).contains("/api/change"), "script");
            check(test.request("/panel.css", null, 200).contains("color-scheme"), "stylesheet");
            test.request("/missing", null, 404);
            test.request("/api/change", null, 405);
            test.request("/api/change", "{}", 403, false);
            test.request("/api/change", "{\"value\":{}}", 400);
            test.request("/api/change", "{\"module\":\"example\",\"expected\":false,\"value\":true} extra", 400);
            System.out.println("PASS loopback HTTP, offline assets, startup and request validation");

            JsonObject initial = test.state();
            check("MISC".equals(initial.get("category").getAsString()) && !initial.get("enabled").getAsBoolean(), "module");
            JsonArray settings = initial.getAsJsonArray("settings");
            check(settings.size() == 6 && settings.get(2).getAsJsonObject().get("id").getAsInt() == 3,
                    "hidden, failing and private settings must not shift IDs");
            test.change(null, "false", "true", 200);
            check(module.isEnabled(), "module on");
            test.change(null, "true", "false", 200);
            check(!module.isEnabled(), "module off");
            test.change(2, "\"hello\"", "\"hidden\"", 409);
            test.change(1, "false", "true", 200);
            check(test.state().getAsJsonArray("settings").size() == 7, "supplier now visible");
            test.change(2, "\"hello\"", "\"你好\"", 200);
            test.change(3, "\"A\"", "\"B\"", 200);
            test.change(4, "[]", "[\"B\",\"A\"]", 200);
            test.change(5, "0.3", "0.7", 200);
            test.change(6, "\"#336699\"", "\"#abcdef\"", 200);
            test.change(0, "0", "30", 200);
            check(module.getKeybind().get().getKey() == 30, "keyboard");
            test.change(0, "30", "-98", 200);
            List<Setting> live = Manager.getSettingsByMod(module);
            check(module.getKeybind().get() instanceof MouseKeybind && module.getKeybind().get().getKey() == 2, "mouse");
            check(live.get(1).getCheckBoxValue() && "你好".equals(live.get(2).getTextBoxValue()), "text and checkbox");
            check("B".equals(live.get(3).getComboBoxValue()), "duplicate setting name");
            check(live.get(4).getSelectBox().equals(Arrays.asList("B", "A")), "choices");
            check(live.get(5).getFloat() == 0.7f, "float slider");
            check(live.get(6).getColorPickerInteger() == 0x80abcdef, "preserve alpha");
            System.out.println("PASS module switch and seven ClickGUI setting types via HTTP");

            test.change(0, "-98", "256", 400);
            test.change(0, "-98", "-101", 400);
            test.change(1, "true", "\"false\"", 400);
            test.change(2, "\"你好\"", "\"a\\nb\"", 400);
            test.change(3, "\"B\"", "\"C\"", 400);
            test.change(4, "[\"B\",\"A\"]", "[\"A\",\"C\"]", 400);
            test.change(5, "0.7", "0.75", 400);
            test.change(5, "0.7", "3", 400);
            test.change(6, "\"#abcdef\"", "\"red\"", 400);
            check(live.get(4).getSelectBox().size() == 2 && live.get(5).getFloat() == 0.7f, "no partial edits");
            client.submit(() -> {
                live.get(3).selectComboBoxValue("A");
                live.get(4).setSelectBoxValue(Collections.singletonList("B"));
                live.get(1).toggleCheckBox();
            }).get();
            test.change(3, "\"B\"", "\"B\"", 409);
            test.change(2, "\"你好\"", "\"stale\"", 409);
            JsonArray changed = test.state().getAsJsonArray("settings");
            check(changed.size() == 6 && "A".equals(changed.get(2).getAsJsonObject().get("value").getAsString()),
                    "ClickGUI to web");
            Setting offset = new Setting("offset", "Offset", SLIDER, module, 1, 1, 255, 5);
            client.submit(() -> Manager.put(offset)).get();
            int index = Manager.getSettingsByMod(module).indexOf(offset);
            test.change(index, "1", "50", 200);
            test.change(index, "50", "51", 400);
            check(offset.getInt() == 50, "step relative to zero, not minimum");
            client.submit(() -> module.setHidden(true)).get();
            check("[]".equals(test.request("/api/state", null, 200)), "hidden module");
            test.change(null, "false", "true", 409);
            System.out.println("PASS client edits, visibility, stale writes and invalid inputs");
        } finally {
            client.shutdownNow();
        }
        try {
            test.request("/", null, 200);
            throw new AssertionError("listener still active");
        } catch (java.net.ConnectException expected) {
            System.out.println("PASS listener shutdown");
        }
        module.setHidden(false);
        AtomicReference<Runnable> queued = new AtomicReference<>();
        try (WebSettingsServer stalled = new WebSettingsServer(0, queued::set, () -> manager)) {
            new WebSettingsTest(stalled.port()).change(null, "false", "true", 503);
            queued.get().run();
            check(!module.isEnabled(), "timed-out edit ran when client resumed");
            System.out.println("PASS stalled client cancels queued change");
        }
    }

    private JsonObject state() throws IOException {
        return new Gson().fromJson(request("/api/state", null, 200), JsonArray.class).get(0).getAsJsonObject();
    }

    private void change(Integer id, String expected, String value, int status) throws IOException {
        String field = id == null ? "" : ",\"setting\":" + id;
        request("/api/change", "{\"module\":\"example\"" + field + ",\"expected\":" + expected
                + ",\"value\":" + value + "}", status);
    }

    private String request(String path, String body, int status) throws IOException {
        return request(path, body, status, true);
    }

    private String request(String path, String body, int status, boolean header) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(base + path).openConnection(Proxy.NO_PROXY);
        connection.setConnectTimeout(3000);
        connection.setReadTimeout(5000);
        try {
            if (body != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json");
                if (header) connection.setRequestProperty("X-Novoline", "1");
                try (java.io.OutputStream out = connection.getOutputStream()) {
                    out.write(body.getBytes(StandardCharsets.UTF_8));
                }
            }
            int actual = connection.getResponseCode();
            check(actual == status, path + " expected " + status + " got " + actual);
            try (InputStream in = status >= 400 ? connection.getErrorStream() : connection.getInputStream()) {
                ByteArrayOutputStream copy = new ByteArrayOutputStream();
                byte[] buffer = new byte[1024];
                int n;
                while ((n = in.read(buffer)) != -1) copy.write(buffer, 0, n);
                String result = copy.toString("UTF-8");
                if (status >= 400) check("{}".equals(result), "error details leaked");
                return result;
            }
        } finally {
            connection.disconnect();
        }
    }
}
