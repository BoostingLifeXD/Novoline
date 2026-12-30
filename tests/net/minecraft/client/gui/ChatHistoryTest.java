package net.minecraft.client.gui;

public final class ChatHistoryTest {
    public static void main(String[] args) {
        GuiNewChat chat = new GuiNewChat(null);
        chat.addToSentMessages("first");
        chat.addToSentMessages("second");
        chat.clearChatMessages();
        chat.clearChatMessages();
        if (!chat.getSentMessages().isEmpty()) throw new AssertionError("F3+D left sent history");
        chat.addToSentMessages("second");
        if (chat.getSentMessages().size() != 1) throw new AssertionError("cannot add after clear");
        System.out.println("PASS chat history reset");
    }
}
