package net.minecraft.client.network;

import net.minecraft.util.ChatComponentTranslation;

public final class LoginFailureTest {
    public static void main(String[] args) {
        for (String reason : new String[]{null, "", "   "}) {
            ChatComponentTranslation message = NetHandlerLoginClient.loginFailure(reason);
            if (!"disconnect.loginFailed".equals(message.getKey()) || message.getFormatArgs().length != 0) {
                throw new AssertionError("missing generic login failure");
            }
        }
        ChatComponentTranslation message = NetHandlerLoginClient.loginFailure("Service error");
        if (!"disconnect.loginFailedInfo".equals(message.getKey())
                || !"Service error".equals(message.getFormatArgs()[0])) {
            throw new AssertionError("server error detail lost");
        }
        System.out.println("PASS login failure messages");
    }
}
