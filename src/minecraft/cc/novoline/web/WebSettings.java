package cc.novoline.web;

import cc.novoline.events.EventManager;
import cc.novoline.events.events.SettingEvent;
import cc.novoline.gui.screen.setting.Manager;
import cc.novoline.gui.screen.setting.Setting;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.ModuleManager;
import cc.novoline.modules.binds.KeyboardKeybind;
import cc.novoline.modules.binds.ModuleKeybind;
import cc.novoline.modules.binds.MouseKeybind;
import cc.novoline.modules.configurations.holder.ModuleHolder;
import cc.novoline.modules.configurations.property.AbstractNumberProperty;
import cc.novoline.modules.configurations.property.object.IntProperty;
import cc.novoline.modules.configurations.property.object.LongProperty;
import cc.novoline.modules.visual.ClickGUI;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Accessed only on the client thread. Only detached JSON leaves that thread. */
final class WebSettings {
    private static final Pattern SENSITIVE = Pattern.compile(
            "(?i)password|passwd|secret|token|api[ _-]?key|authorization|bearer\\s|private[ _-]?key"
                    + "|://[^\\s/]+@|[a-z0-9_-]{32,}");

    private WebSettings() {}

    static JsonArray snapshot(ModuleManager manager) {
        JsonArray modules = new JsonArray();
        if (manager == null) return modules;
        for (Map.Entry<String, ModuleHolder<?>> entry : manager.getModuleManager().entrySet()) {
            AbstractModule module = entry.getValue().getModule();
            if (module == null || module.isHidden()) continue;
            JsonObject row = new JsonObject();
            row.addProperty("id", entry.getKey());
            String name = module.getDisplayName();
            row.addProperty("name", sensitive(name) ? entry.getKey() : name);
            row.addProperty("category", module.getType().name());
            row.addProperty("enabled", module.isEnabled());
            JsonArray settings = new JsonArray();
            // Names can repeat. Index the full registration list before filtering by supplier.
            List<Setting> all = Manager.getSettingsByMod(module);
            for (int i = 0; i < all.size(); i++) {
                JsonObject item = describe(all.get(i));
                if (item == null) continue;
                item.addProperty("id", i);
                settings.add(item);
            }
            row.add("settings", settings);
            modules.add(row);
        }
        return modules;
    }

    private static JsonObject describe(Setting setting) {
        try {
            if (setting.getSupplier() != null && !Boolean.TRUE.equals(setting.getSupplier().get())) return null;
            if (sensitive(setting.getName()) || sensitive(setting.getDisplayName())) return null;
            JsonObject item = new JsonObject();
            item.addProperty("name", setting.getDisplayName());
            item.addProperty("type", setting.getSettingType().name());
            switch (setting.getSettingType()) {
                case CHECKBOX:
                    item.addProperty("value", setting.getCheckBoxValue());
                    break;
                case SLIDER:
                    AbstractNumberProperty<?, ?> number = setting.getSliderNumber();
                    item.addProperty("min", decimal(number.getMinimum()));
                    item.addProperty("max", decimal(number.getMaximum()));
                    item.addProperty("step", step(setting));
                    item.addProperty("value", decimal(number.get()));
                    break;
                case COMBOBOX:
                    item.add("options", strings(setting.getComboBox().getAcceptableValues()));
                    String selected = setting.getComboBoxValue();
                    if (sensitive(selected)) return null;
                    item.addProperty("value", selected);
                    break;
                case SELECTBOX:
                    item.add("options", strings(setting.getSelectBoxOptions()));
                    item.add("value", strings(setting.getSelectBox()));
                    break;
                case TEXTBOX:
                    String text = setting.getTextBoxValue();
                    if (sensitive(text)) return null;
                    item.addProperty("value", text == null ? "" : text);
                    break;
                case COLOR_PICKER:
                    String rgb = Integer.toHexString(setting.getColorPickerInteger() | 0xff000000);
                    item.addProperty("value", "#" + rgb.substring(2));
                    break;
                case BINDABLE:
                    ModuleKeybind bind = setting.getKeyBindValue().get();
                    int code = bind == null ? 0 : bind.getKey();
                    item.addProperty("value", bind instanceof MouseKeybind ? code - 100 : code);
                    break;
                default:
                    return null;
            }
            return item;
        } catch (RuntimeException unavailable) {
            // Some suppliers depend on a player/world that may not exist at the main menu.
            return null;
        }
    }

    private static boolean sensitive(String text) {
        return text != null && SENSITIVE.matcher(text).find();
    }

    private static JsonArray strings(List<String> values) {
        JsonArray result = new JsonArray();
        for (String value : values) {
            require(!sensitive(value));
            result.add(new JsonPrimitive(value));
        }
        return result;
    }

    /** Compare and apply in one client task. A stale page cannot overwrite a newer ClickGUI edit. */
    static boolean update(ModuleManager manager, JsonObject edit) {
        if (manager == null) return false;
        ModuleHolder<?> holder = manager.getModuleManager().get(string(edit.get("module")));
        if (holder == null) return false;
        AbstractModule module = holder.getModule();
        if (module == null || module.isHidden()) return false;
        JsonElement value = edit.get("value");
        JsonElement expected = edit.get("expected");
        if (!edit.has("setting")) {
            if (bool(expected) != module.isEnabled()) return false;
            module.setEnabled(bool(value));
            return true;
        }
        List<Setting> all = Manager.getSettingsByMod(module);
        int id = integer(edit.get("setting"));
        if (id < 0 || id >= all.size()) return false;
        Setting setting = all.get(id);
        JsonObject current = describe(setting);
        if (current == null || !current.get("value").equals(expected)) return false;
        if (!value.equals(expected)) apply(setting, value, manager);
        return true;
    }

    private static void apply(Setting setting, JsonElement value, ModuleManager manager) {
        AbstractModule module = setting.getParentModule();
        switch (setting.getSettingType()) {
            case CHECKBOX:
                if (setting.getCheckBoxValue() != bool(value)) setting.toggleCheckBox();
                break;
            case SLIDER:
                AbstractNumberProperty<?, ?> number = setting.getSliderNumber();
                double input = number(value);
                double min = decimal(number.getMinimum());
                double max = decimal(number.getMaximum());
                // ClickGUI rounds from zero and then clamps, even for e.g. min 1, step 5.
                double ticks = input / step(setting);
                require(input >= min && input <= max);
                require(input == min || input == max || Math.abs(ticks - Math.rint(ticks)) < 1e-6);
                if (number instanceof IntProperty || number instanceof LongProperty) require(input == Math.rint(input));
                setting.setSliderValue(input);
                EventManager.call(new SettingEvent(module, setting.getName(), number));
                break;
            case COMBOBOX:
                String option = string(value);
                require(setting.getComboBox().getAcceptableValues().contains(option));
                setting.selectComboBoxValue(option);
                break;
            case SELECTBOX:
                require(value.isJsonArray());
                List<String> selection = new ArrayList<>();
                for (JsonElement element : value.getAsJsonArray()) {
                    String choice = string(element);
                    require(setting.getSelectBoxOptions().contains(choice) && !selection.contains(choice));
                    selection.add(choice);
                }
                setting.setSelectBoxValue(selection);
                EventManager.call(new SettingEvent(module, setting.getName(), setting.getSelectBoxProperty()));
                break;
            case TEXTBOX:
                String text = string(value);
                require(text.length() <= 256 && !sensitive(text) && text.chars().noneMatch(Character::isISOControl));
                setting.setTextBoxValue(text);
                break;
            case COLOR_PICKER:
                String rgb = string(value);
                require(rgb.matches("#[a-fA-F0-9]{6}"));
                setting.setColorPickerColor((setting.getColorPickerInteger() & 0xff000000)
                        | Integer.parseInt(rgb.substring(1), 16));
                float[] hsb = setting.getColorPickerHSB();
                // Both GUI designs cache marker positions in pixels, at different widths.
                int width = manager.isRegistered(ClickGUI.class)
                        && manager.getModule(ClickGUI.class).design.equalsIgnoreCase("Dropdown") ? 99 : 70;
                setting.setSeparatorHue(hsb[0] * width);
                setting.setSeparatorSaturation(hsb[1] * width);
                setting.setSeparatorBrightness(hsb[2] * width);
                break;
            case BINDABLE:
                int key = integer(value);
                require(key >= -100 && key <= ModuleKeybind.MAX_KEYBOARD_KEY);
                setting.getKeyBindValue().set(key < 0 ? MouseKeybind.of(key + 100) : KeyboardKeybind.of(key));
                if (module.getNovoline().getDataFolder() != null) manager.getBindManager().save();
                break;
            default:
                throw new IllegalArgumentException();
        }
    }

    private static double decimal(Number value) {
        // Compare floats using the decimal that JSON sends to the browser, e.g. 0.3f -> 0.3.
        double result = Double.parseDouble(value.toString());
        require(Double.isFinite(result));
        return result;
    }

    private static double step(Setting setting) {
        // Some settings pass a float literal to the double increment parameter.
        double step = setting.getIncrement();
        require(Double.isFinite(step) && step > 0);
        return step == (float) step ? decimal((float) step) : step;
    }

    private static boolean bool(JsonElement value) {
        require(value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean());
        return value.getAsBoolean();
    }

    private static String string(JsonElement value) {
        require(value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString());
        return value.getAsString();
    }

    private static double number(JsonElement value) {
        require(value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber());
        double result = value.getAsDouble();
        require(Double.isFinite(result));
        return result;
    }

    private static int integer(JsonElement value) {
        double result = number(value);
        require(result == (int) result);
        return (int) result;
    }

    private static void require(boolean condition) {
        if (!condition) throw new IllegalArgumentException();
    }
}
