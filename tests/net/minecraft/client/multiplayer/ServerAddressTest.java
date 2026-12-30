package net.minecraft.client.multiplayer;

import java.net.InetAddress;

public final class ServerAddressTest {
    public static void main(String[] args) throws Exception {
        address("[::1]:25570", "::1", 25570);
        address("[2001:db8::1]", "2001:db8::1", 25565);
        address("2001:db8::", "2001:db8::", 25565);
        address("::", "::", 25565);
        address("fe80::42%3", "fe80::42%3", 25565);
        address("127.0.0.1:25566", "127.0.0.1", 25566);
        address("bücher.example:25566", "xn--bcher-kva.example", 25566);
        subnet("2001:db8:0:0:8000::1", "2001:db8:0:0:8000::", 65, true);
        subnet("2001:db8::1", "2001:db8:0:0:8000::", 65, false);
        subnet("::1", "::1", 128, true);
        subnet("::1", "::2", 128, false);
        subnet("::1", "::2", 129, false);
        subnet("::1", "127.0.0.1", 0, false);
        subnet("192.0.2.1", "192.0.2.1", 32, true);
        subnet("192.0.2.1", "192.0.2.128", 25, false);
        subnet("192.0.2.1", "0.0.0.0", 0, true);
        subnet("192.0.2.1", "0.0.0.0", -1, false);
        System.out.println("PASS server addresses and IPv4/IPv6 subnet boundaries");
    }

    private static void address(String input, String host, int port) {
        ServerAddress parsed = ServerAddress.func_78860_a(input);
        if (!host.equals(parsed.getIP()) || port != parsed.getPort()) throw new AssertionError(input);
    }

    private static void subnet(String ip, String net, int prefix, boolean expected) throws Exception {
        if (GuiConnecting.isIpInSubnet(InetAddress.getByName(ip), InetAddress.getByName(net), prefix) != expected) {
            throw new AssertionError(ip + " in " + net + "/" + prefix);
        }
    }
}
