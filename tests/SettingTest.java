package cc.novoline.gui.screen.setting;

import cc.novoline.events.EventManager;
import cc.novoline.events.EventTarget;
import cc.novoline.events.events.KeyPressEvent;
import cc.novoline.events.events.SettingEvent;
import cc.novoline.gui.screen.dropdown.Module;
import cc.novoline.gui.screen.dropdown.Tab;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.configurations.property.exception.UnacceptableValueException;
import cc.novoline.modules.configurations.property.object.BooleanProperty;
import cc.novoline.modules.configurations.property.object.ListProperty;
import cc.novoline.modules.configurations.property.object.StringProperty;
import cc.novoline.modules.visual.TabGUI;
import cc.novoline.modules.visual.tabgui.TabModule;
import cc.novoline.modules.visual.tabgui.TabType;
import org.lwjgl.input.Keyboard;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Exercises setting interactions without initializing the Minecraft client. */
public final class SettingTest {
    private final List<SettingEvent> events = new ArrayList<>();
    private final List<Object> observedValues = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        SettingTest test = new SettingTest();
        EventManager.register(test);
        try {
            test.checkValues();
            System.out.println("PASS unset values, silent setters, and rejected edits");
            test.checkRegistryAndMouse();
            System.out.println("PASS registry validation, same-name dropdowns, and mouse row boundaries");
            test.checkDropdown();
            System.out.println("PASS Dropdown click boundaries and empty options");
            test.checkKeyboard();
            System.out.println("PASS TabGUI keyboard events and empty options");
        } finally {
            EventManager.unregister(test);
        }
    }

    @EventTarget
    public void onSetting(SettingEvent event) {
        events.add(event);
        switch (event.getSettingType()) {
            case CHECKBOX:
                observedValues.add(event.getBooleanProperty().get());
                break;
            case COMBOBOX:
                observedValues.add(event.getStringProperty().get());
                break;
            case SELECTBOX:
                observedValues.add(new ArrayList<>(event.getListProperty().get()));
                break;
            default:
                throw new AssertionError("Unexpected setting type");
        }
    }

    private void checkValues() {
        BooleanProperty flag = BooleanProperty.of(null);
        StringProperty mode = StringProperty.of(null).acceptableValues("", "A");
        ListProperty<String> choices = ListProperty.<String>empty().acceptableValues("A", "B");
        choices.setFromConfig(null);
        Setting check = new Setting("check", "Check", SettingType.CHECKBOX, null, flag);
        Setting combo = new Setting("combo", "Combo", SettingType.COMBOBOX, null, mode);
        Setting select = new Setting("select", "Select", SettingType.SELECTBOX, null, choices);
        check(check.getValue() == flag && check.getCheckBoxProperty() == flag, "Checkbox property identity");
        check(combo.getValue() == mode && combo.getComboBoxProperty() == mode, "Combobox property identity");
        check(select.getValue() == choices && select.getSelectBoxProperty() == choices, "Selectbox property identity");
        check(!check.getCheckBoxValue() && combo.getComboBoxValue().isEmpty() && select.getSelectBox().isEmpty(), "Unset values");
        check(mode.get() == null && choices.get() == null, "UI reads changed backing values");

        check.setCheckBoxValue(true);
        combo.setComboBoxValue("A");
        select.setSelectBoxValue(Collections.singletonList("B"));
        check(flag.get() && mode.equals("A") && choices.contains("B"), "Typed setters update their properties");
        combo.selectComboBoxValue("A");
        select.toggleSelectBoxOption("invalid");
        expect(UnacceptableValueException.class, () -> select.setSelectBoxValue(Collections.singletonList("invalid")));
        expect(UnacceptableValueException.class, () -> combo.selectComboBoxValue("invalid"));
        check(events.isEmpty() && flag.get() && mode.equals("A") && choices.contains("B"), "Silent, rejected or unchanged edit fired an event");

        combo.setComboBoxValue(null);
        combo.selectComboBoxValue("");
        checkEvent(combo, "");
        select.setSelectBoxValue(null);
        select.toggleSelectBoxOption("A");
        checkEvent(select, Collections.singletonList("A"));
        select.toggleSelectBoxOption("A");
        checkEvent(select, Collections.emptyList());
    }

    private void checkRegistryAndMouse() throws Exception {
        AbstractModule owner = allocate(TestModule.class);
        Setting combo = new Setting("shared", "Combo", SettingType.COMBOBOX, owner, StringProperty.of("A").acceptableValues("A", "B"));
        Setting select = new Setting("shared", "Select", SettingType.SELECTBOX, owner, ListProperty.<String>empty().acceptableValues("A", "B"));
        List<Setting> registry = Manager.getSettingList();
        expect(NullPointerException.class, () -> Manager.put(null));
        expect(NullPointerException.class, () -> Manager.put(new Setting("orphan", "Orphan", SettingType.CHECKBOX, null, false)));
        expect(NullPointerException.class, () -> new Setting("missing", "Missing", SettingType.SELECTBOX, owner, (ListProperty<String>) null));
        expect(UnsupportedOperationException.class, () -> registry.add(select));
        Manager.put(combo);
        Manager.put(select);
        check(Manager.getSettingsByMod(owner).equals(Arrays.asList(combo, select)) && registry.contains(select), "Registration order and live view");
        check(Manager.getSettingsByMod(null).isEmpty(), "Null module lookup");
        combo.setWidthm(100);
        select.setWidthm(100);
        select.setY(30);
        combo.mouseClicked(95, 0, 0);
        select.mouseClicked(95, 30, 0);
        check(select.isOpened() && !combo.isOpened() && events.isEmpty(), "Opening a same-name setting or firing an event on open");
        check(select.mouseClicked(95, 51, 0), "Second row boundary was not handled");
        checkEvent(select, Collections.singletonList("B"));
        check(!select.mouseClicked(95, 62, 0) && events.isEmpty(), "Click past the last row fired an event");
    }

    private void checkDropdown() throws Exception {
        AbstractModule owner = allocate(TestModule.class);
        Setting select = new Setting("select", "Select", SettingType.SELECTBOX, owner, ListProperty.<String>empty().acceptableValues("A", "B"));
        Setting combo = new Setting("combo", "Combo", SettingType.COMBOBOX, owner, StringProperty.of(null).acceptableValues("A", "B"));
        Manager.put(select);
        Manager.put(combo);
        Tab tab = allocate(Tab.class);
        Module module = new Module(owner, tab);
        tab.modules = Collections.singletonList(module);
        module.opened = true;
        cc.novoline.gui.screen.dropdown.Setting dropdown = module.settings.get(0);
        cc.novoline.gui.screen.dropdown.Setting next = module.settings.get(1);
        dropdown.mouseClicked(5, 29, 0);
        check(!dropdown.opened, "Click on the next setting opened the closed selectbox");
        dropdown.mouseClicked(5, 14, 0);
        check(module.getY() == 17 + dropdown.getHeight() + next.getHeight(), "Module height disagrees with the setting layout");
        dropdown.mouseClicked(5, 31, 0);
        checkEvent(select, Collections.singletonList("A"));
        dropdown.mouseClicked(5, 48, 0);
        checkEvent(select, Arrays.asList("A", "B"));
        dropdown.mouseClicked(5, 48, 2);
        check(events.isEmpty(), "Middle click changed a selection");
        dropdown.mouseClicked(5, 65, 0);
        check(events.isEmpty(), "Click past the last row changed a selection");
        next.mouseClicked(5, 65, 0);
        checkEvent(combo, "A");
        next.mouseClicked(5, 65, 0);
        checkEvent(combo, "B");
        next.mouseClicked(5, 65, 0);
        checkEvent(combo, "A");

        Setting emptyCombo = new Setting("empty", "Empty", SettingType.COMBOBOX, owner, StringProperty.of(null));
        new cc.novoline.gui.screen.dropdown.Setting(emptyCombo, module).mouseClicked(5, 80, 0);
        check(events.isEmpty() && emptyCombo.getComboBoxProperty().get() == null, "Click changed an empty combobox");
    }

    private void checkKeyboard() throws Exception {
        AbstractModule owner = allocate(TestModule.class);
        Setting check = new Setting("check", "Check", SettingType.CHECKBOX, owner, false);
        Setting select = new Setting("select", "Select", SettingType.SELECTBOX, owner, ListProperty.<String>empty().acceptableValues("A"));
        select.setSelectBoxValue(null);
        Setting combo = new Setting("combo", "Combo", SettingType.COMBOBOX, owner, StringProperty.of(null).acceptableValues("A"));
        Setting empty = new Setting("empty", "Empty", SettingType.SELECTBOX, owner, ListProperty.<String>empty());
        for (Setting setting : Arrays.asList(check, select, combo, empty)) Manager.put(setting);
        TabGUI gui = allocate(TabGUI.class);
        TabType type = allocate(TabType.class);
        TabModule module = new TabModule(owner, type);
        gui.types = Collections.singletonList(type);
        setField(type, "modules", Collections.singletonList(module));
        setField(type, "tabGUI", gui);
        type.setOpened(true);
        module.setOpened(true);

        key(gui, Keyboard.KEY_RETURN);
        checkEvent(check, true);
        key(gui, Keyboard.KEY_DOWN);
        key(gui, Keyboard.KEY_RETURN);
        check(events.isEmpty(), "Enter changed a closed selectbox");
        key(gui, Keyboard.KEY_RIGHT);
        key(gui, Keyboard.KEY_RETURN);
        checkEvent(select, Collections.singletonList("A"));
        key(gui, Keyboard.KEY_LEFT);
        key(gui, Keyboard.KEY_DOWN);
        key(gui, Keyboard.KEY_RIGHT);
        key(gui, Keyboard.KEY_RETURN);
        checkEvent(combo, "A");
        key(gui, Keyboard.KEY_RETURN);
        key(gui, Keyboard.KEY_LEFT);
        key(gui, Keyboard.KEY_DOWN);
        key(gui, Keyboard.KEY_RIGHT);
        key(gui, Keyboard.KEY_UP);
        key(gui, Keyboard.KEY_RETURN);
        check(events.isEmpty() && gui.getValueN() == 0 && empty.getSelectBoxOptions().isEmpty(), "Keyboard changed or moved into an empty option list");
    }

    private void checkEvent(Setting setting, Object value) {
        check(events.size() == 1 && observedValues.size() == 1, "Expected a single setting event");
        SettingEvent event = events.remove(0);
        check(event.getModule() == setting.getParentModule() && event.getSettingType() == setting.getSettingType()
                && event.getSettingName().equals(setting.getName()), "Event setting metadata");
        switch (event.getSettingType()) {
            case CHECKBOX:
                check(event.getBooleanProperty() == setting.getCheckBoxProperty()
                        && setting.getDisplayName().equals(event.getDisplayName()), "Checkbox event payload");
                break;
            case COMBOBOX:
                check(event.getStringProperty() == setting.getComboBoxProperty(), "Combobox event payload");
                break;
            case SELECTBOX:
                check(event.getListProperty() == setting.getSelectBoxProperty(), "Selectbox event payload");
                break;
        }
        check(value.equals(observedValues.remove(0)), "Listener did not see the updated value");
    }

    private static void key(TabGUI gui, int key) {
        gui.onKeyPress(new KeyPressEvent(key));
    }

    private static void setField(Object target, String name, Object value) throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    // Skip constructors that initialize the client. The tests populate the state used by the input paths.
    private static <T> T allocate(Class<T> type) throws ReflectiveOperationException {
        Class<?> unsafe = Class.forName("sun.misc.Unsafe");
        Field field = unsafe.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        return type.cast(unsafe.getMethod("allocateInstance", Class.class).invoke(field.get(null), type));
    }

    private static void expect(Class<? extends RuntimeException> type, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            if (type.isInstance(e)) return;
            throw e;
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class TestModule extends AbstractModule {
        private TestModule() {
            super(null, null, null, 0, null, null, null);
        }
    }
}
