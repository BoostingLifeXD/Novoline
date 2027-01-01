package cc.novoline.auth;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class IrcPollTest {
    public static void main(String[] args) throws InterruptedException {
        poll();
        moderation();
        System.out.println("PASS IRC poll order, deduplication, retry and concurrent mute protection");
    }

    private static void poll() {
        IrcMutes mutes = new IrcMutes();
        String body = "{\"messages\":[null,false,{},"
                + message("4", "old") + "," + message("7", "first") + "," + message("7.0", "duplicate") + ","
                + message("5", "second") + ",{\"id\":6,\"text\":false}," + message("6", "third") + ","
                + "{\"id\":2147483647,\"text\":[]},{\"id\":200,\"text\":\"   \"},"
                + message("8.5", "fraction") + "," + message("2147483648", "overflow") + ","
                + message("\"9\"", "string") + "," + message("-1", "negative") + "]}";
        List<String> lines = new ArrayList<>();
        int next = IrcClient.processPoll(body, 4, mutes, lines::addAll);
        check(next == 7 && lines.size() == 3, "only distinct valid messages advance the cursor");
        check(lines.get(0).endsWith("first") && lines.get(1).endsWith("second") && lines.get(2).endsWith("third"),
                "server order");
        for (String ignored : new String[] {null, "{", "{}", "{\"messages\":{}}", body,
                "{\"ok\":false,\"messages\":[" + message("8", "rejected") + "]}"}) {
            check(IrcClient.processPoll(ignored, next, mutes, IrcPollTest::unexpected) == next, "no cursor change");
        }

        int cursor = 4;
        try {
            cursor = IrcClient.processPoll(body, cursor, mutes, batch -> { throw new IllegalStateException(); });
            throw new AssertionError("failed scheduling must not commit");
        } catch (IllegalStateException expected) {
            check(cursor == 4, "retry from previous cursor");
        }
        List<String> retry = new ArrayList<>();
        check(IrcClient.processPoll(body, cursor, mutes, retry::addAll) == next && retry.equals(lines), "retry");
    }

    private static String message(String id, String text) {
        return "{\"id\":" + id + ",\"username\":\"Bob\",\"role\":\"Beta\",\"text\":\"" + text + "\"}";
    }

    private static void moderation() throws InterruptedException {
        check(IrcAdminCommands.parse(".irc mute B\u0000ob").getType() == IrcAdminCommands.Type.INVALID,
                "invalid target control character");
        check(IrcAdminCommands.isSelf("\u00a0Alice", "ALICE\u3000"), "consistent whitespace");
        check(!IrcAdminCommands.canExecute(IrcAdminCommands.Type.MUTE, "Admin\u0000"), "invalid role suffix");
        check(IrcCodec.formatChannelLine("\u3000", null, "hi").equals(
                IrcCodec.formatChannelLine(null, null, "hi")), "blank name");

        IrcMutes mutes = new IrcMutes();
        Map<String, String> roles = AuthResponses.parseIrcRoles("{\"users\":["
                + "{\"username\":\"Alice\",\"role\":\"Admin\"},{\"username\":\"Bob\",\"role\":\"Beta\"}]}");
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(8);
        AtomicInteger won = new AtomicInteger();
        for (int i = 0; i < 8; i++) {
            String target = i % 2 == 0 ? "\u00a0Bob" : "BOB";
            new Thread(() -> {
                try {
                    start.await();
                    if (mutes.begin(target)) won.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            }).start();
        }
        start.countDown();
        check(done.await(5, TimeUnit.SECONDS) && won.get() == 1, "one pending change per normalized target");
        check(mutes.checkRoles(IrcAdminCommands.Type.MUTE, "Alice", "Bob", roles) == null
                && mutes.finish("Bob", true), "mute accepted");
        String hidden = "{\"messages\":[" + message("10", "hidden") + "]}";
        check(IrcClient.processPoll(hidden, 7, mutes, IrcPollTest::unexpected) == 10, "advance past hidden messages");
        check(mutes.begin("Bob") && mutes.checkRoles(IrcAdminCommands.Type.MUTE, "Alice", "Bob", roles) == null,
                "change in flight");
        List<String> lines = new ArrayList<>();
        String promotion = hidden.replace("Beta", " Admin ");
        check(IrcClient.processPoll(promotion, 7, mutes, lines::addAll) == 10 && lines.size() == 1, "show admin");
        check(!mutes.finish("bob", true) && !mutes.shouldHide("Bob", "Beta"), "promotion overrides pending change");
    }

    private static void unexpected(List<String> lines) {
        throw new AssertionError("unexpected chat delivery");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
