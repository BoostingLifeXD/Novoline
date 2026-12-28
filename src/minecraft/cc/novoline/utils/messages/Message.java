package cc.novoline.utils.messages;

import net.minecraft.util.ChatComponentStyle;
import net.minecraft.util.IChatComponent;

/**
 * @author xDelsy
 */
public class Message extends ChatComponentStyle {

    @Override
    public String getUnformattedTextForChat() {
        return "";
    }

    @Override
    public IChatComponent createCopy() {
        return copyTo(new Message());
    }

    protected <T extends Message> T copyTo(T copy) {
        copy.setChatStyle(getChatStyle().createShallowCopy());
        for (IChatComponent sibling : getSiblings()) {
            copy.appendSibling(sibling.createCopy());
        }
        return copy;
    }

}
