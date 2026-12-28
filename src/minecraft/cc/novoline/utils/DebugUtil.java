package cc.novoline.utils;

import cc.novoline.utils.messages.MessageFactory;
import cc.novoline.utils.messages.TextMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ChatComponentText;

import java.util.Arrays;

import static net.minecraft.util.EnumChatFormatting.GRAY;
import static net.minecraft.util.EnumChatFormatting.LIGHT_PURPLE;

public class DebugUtil {

    public static void print(Object... debug) {
        if (isDev()) {
            log(Arrays.toString(debug));
        }
    }

    public static void log(Object message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.ingameGUI != null) {
            mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText(String.valueOf(message)));
        }
    }

    public static void log(boolean prefix, Object message) {
        log(prefix ? prefix().getFormattedText() + " " + message : message);
    }

    public static void log(String prefix, Object message) {
        log(prefix(prefix).getFormattedText() + " " + message);
    }


    public static TextMessage prefix(String text) {
        return MessageFactory.text(text, LIGHT_PURPLE).append(" \u00bb ", GRAY);
    }

    public static TextMessage prefix() {
        return MessageFactory.text("Novoline", LIGHT_PURPLE).append(" \u00bb ", GRAY);
    }

    private static boolean isDev() {
        return true;
    }
}
