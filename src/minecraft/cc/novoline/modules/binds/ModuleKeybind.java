package cc.novoline.modules.binds;

/**
 * @author xDelsy
 */
public interface ModuleKeybind {

    /**
     * Keyboard codes are the values produced by {@code Keyboard.getEventKey()}.
     * Minecraft reserves zero as the unbound keyboard code and accepts codes
     * through 255.
     */
    int MAX_KEYBOARD_KEY = 255;

    /**
     * Mouse binds retain the raw event button number. Minecraft maps these to
     * key codes from -100 through -1, so the corresponding raw range is 0..99.
     */
    int MAX_MOUSE_BUTTON = 99;

    int getKey();

}
