package cc.novoline.modules.misc;

import cc.novoline.events.EventTarget;
import cc.novoline.events.events.PacketEvent;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.EnumModuleType;
import cc.novoline.modules.ModuleManager;
import net.minecraft.network.play.client.C01PacketChatMessage;
import org.checkerframework.checker.nullness.qual.NonNull;
import org.lwjgl.input.Keyboard;

import java.util.Arrays;
import java.util.stream.Stream;

public final class
ChatFilter extends AbstractModule {


    /* constructors @on */
    public ChatFilter(@NonNull ModuleManager moduleManager) {
        super(moduleManager, "ChatBypass", "Chat Bypass", Keyboard.KEY_NONE, EnumModuleType.MISC, "Bypasses N, F words");
    }

    @EventTarget
    public void onPacketSending(PacketEvent event) {
        if(event.getState().equals(PacketEvent.State.OUTGOING)) {
            if (event.getPacket() instanceof C01PacketChatMessage) {
                final C01PacketChatMessage packet = (C01PacketChatMessage) event.getPacket();
                final String message = packet.getMessage();
                if (message == null || message.isEmpty()) {
                    return;
                }

                final int commandEnd = message.indexOf(' ');
                final String command = commandEnd < 0 ? message : message.substring(0, commandEnd);

                if (message.startsWith("/") && Stream.of("/r", "/shout", "/msg", "/m", "/tell", "/whisper", "/w", "/ac", "/pc", "/gc").anyMatch(command::equalsIgnoreCase)) {
                    if (Stream.of("/r", "/shout", "/ac", "/pc", "/gc").anyMatch(command::equalsIgnoreCase)) {
                        final String[] split = message.split(" ");
                        if (split.length > 1) {
                            packet.setMessage(command + " " + encrypt(String.join(" ", Arrays.copyOfRange(split, 1, split.length))));
                        }
                    } else if (commandEnd >= 0) {
                        int targetStart = commandEnd + 1;
                        while (targetStart < message.length() && message.charAt(targetStart) == ' ') {
                            targetStart++;
                        }

                        if (targetStart < message.length()) {
                            final int targetEnd = message.indexOf(' ', targetStart);
                            if (targetEnd > targetStart) {
                                final int bodyStart = targetEnd + 1;
                                int bodyEnd = message.length();
                                while (bodyEnd > bodyStart && message.charAt(bodyEnd - 1) == ' ') {
                                    bodyEnd--;
                                }

                                if (bodyStart < bodyEnd) {
                                    packet.setMessage(command + " " + message.substring(targetStart, targetEnd) + " "
                                            + encrypt(message.substring(bodyStart, bodyEnd)));
                                }
                            }
                        }
                    }
                }

                if (!packet.getMessage().startsWith("/") && !packet.getMessage().startsWith(".")
                        && !packet.getMessage().startsWith("http") && !message.equalsIgnoreCase("gg")) {
                    packet.setMessage(encrypt(message));
                }
            }
        }
    }

    static String encrypt(String string) {
        StringBuilder msg = new StringBuilder();
        char[] chars = string.toCharArray();

        for (char aChar : chars) {
            msg.append(aChar).append('\u05fc');
        }

        return msg.toString();
    }
}
