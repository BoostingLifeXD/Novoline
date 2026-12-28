package cc.novoline.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import org.checkerframework.checker.nullness.qual.NonNull;

public final class ChatUtils {

    /* fields */
    private final ChatComponentText message;

    /* constructors */
    private ChatUtils(final ChatComponentText message) {
        this.message = message;
    }

    /* methods */
    @NonNull
    public static String addFormat(@NonNull String message, String regex) {
        return message.replaceAll("(?i)" + regex + "([0-9a-fklmnor])", "\u00a7$1");
    }

    public void displayClientSided() {
        Minecraft mc = Minecraft.getInstance();
        EntityPlayerSP player = mc == null ? null : mc.player;
        if (player != null) {
            player.addChatMessage(this.message);
        }
    }

    //region Lombok
    private ChatComponentText getChatComponent() {
        return this.message;
    }
    //endregion

    public static class ChatMessageBuilder {

        private static final EnumChatFormatting defaultMessageColor;

        static {
            defaultMessageColor = EnumChatFormatting.WHITE;
        }

        private final ChatComponentText theMessage;
        private final boolean useDefaultMessageColor;
        private ChatStyle workingStyle;
        private ChatComponentText workerMessage;

        public ChatMessageBuilder(final boolean prependDefaultPrefix, final boolean useDefaultMessageColor) {
            this.theMessage = new ChatComponentText("");
            this.workingStyle = new ChatStyle();
            if (prependDefaultPrefix)
                this.theMessage.appendSibling(new ChatMessageBuilder(false, false).appendText(EnumChatFormatting.AQUA + "Stella ").setColor(EnumChatFormatting.RED).build().getChatComponent());
            this.useDefaultMessageColor = useDefaultMessageColor;
        }

        public ChatMessageBuilder() {
            this(false, false);
        }

        public ChatMessageBuilder appendText(final String text) {
            this.appendSibling();
            this.workerMessage = new ChatComponentText(text);
            this.workingStyle = new ChatStyle();
            if (this.useDefaultMessageColor) {
                this.setColor(ChatMessageBuilder.defaultMessageColor);
            }
            return this;
        }

        public ChatMessageBuilder setColor(final EnumChatFormatting color) {
            this.workingStyle.setColor(color);
            return this;
        }

        public ChatMessageBuilder bold() {
            this.workingStyle.setBold(true);
            return this;
        }

        public ChatMessageBuilder italic() {
            this.workingStyle.setItalic(true);
            return this;
        }

        public ChatMessageBuilder strikethrough() {
            this.workingStyle.setStrikethrough(true);
            return this;
        }

        public ChatMessageBuilder underline() {
            this.workingStyle.setUnderlined(true);
            return this;
        }

        public ChatUtils build() {
            ChatComponentText message = this.theMessage.createCopy();
            if (this.workerMessage != null) {
                message.appendSibling(this.workerMessage.createCopy().setChatStyle(this.workingStyle.createShallowCopy()));
            }
            return new ChatUtils(message);
        }

        private void appendSibling() {
            if (this.workerMessage != null) {
                this.theMessage.appendSibling(this.workerMessage.setChatStyle(this.workingStyle));
            }
        }

    }

}

