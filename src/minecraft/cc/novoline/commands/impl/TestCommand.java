package cc.novoline.commands.impl;

import cc.novoline.Novoline;
import cc.novoline.commands.NovoCommand;
import cc.novoline.utils.java.Checks;
import io.netty.buffer.Unpooled;

import java.util.Locale;
import java.util.function.Consumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.command.CommandException;
import net.minecraft.network.NetworkManager;
import static net.minecraft.network.NetworkManager.ViaNetworkManager;
import net.minecraft.network.PacketBuffer;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Range;
import viaversion.viaversion.api.data.UserConnection;

import static cc.novoline.utils.messages.MessageFactory.usage;

public class TestCommand extends NovoCommand {

	public TestCommand(@NotNull Novoline novoline) {
		super(novoline, "test");
	}

	@Override
	public void process(String[] args) throws CommandException {
		if(args.length != 1 || args[0] == null) {
			sendHelp( // @off
					"Test help:", ".test",
					usage("(a|b)", "sends a test packet")
			); // @on
			return;
		}

		String s = args[0].toLowerCase(Locale.ROOT);
		int packetId;
		switch(s) {
			case "a":
				packetId = 0x27;
				break;
			case "b":
				packetId = 0x2A;
				break;
			default:
				send("Unexpected value: " + s);
				return;
		}

		Minecraft mc = novoline.getMinecraft();
		if(mc == null || mc.player == null) {
			notifyError("No player");
			return;
		}

		NetHandlerPlayClient sendQueue = mc.player.connection;
		if(sendQueue == null) {
			send("No connection");
			return;
		}

		NetworkManager networkManager = sendQueue.getNetworkManager();

		//noinspection InstanceofConcreteClass
		if(networkManager instanceof ViaNetworkManager) {
			ViaNetworkManager viaNetworkManager = (ViaNetworkManager) networkManager;
			UserConnection userConnection = viaNetworkManager.getUserConnection();
			if(userConnection == null) {
				send("No via");
				return;
			}

			PacketBuffer packetBuffer = constructPacket(10, packetId,
					buf -> buf.writeEnumValue(EnumHand.OFF_HAND));
			userConnection.sendRawPacketToServerClientSide(packetBuffer, false);
		} else {
			send("No via");
		}
	}

	public static void sendPacketWithoutConversion(@NotNull PacketBuffer packetBuffer) {
		Checks.notNull(packetBuffer, "Packet buffer");

		Minecraft mc = Minecraft.getInstance();
		if(mc.player == null) throw new IllegalStateException("mc.player is null");

		NetHandlerPlayClient sendQueue = mc.player.connection;
		if(sendQueue == null) throw new IllegalStateException("player connection is null");
		NetworkManager networkManager = sendQueue.getNetworkManager();
		//noinspection InstanceofConcreteClass
		if(!(networkManager instanceof ViaNetworkManager)) throw new IllegalStateException("No via");

		ViaNetworkManager viaNetworkManager = (ViaNetworkManager) networkManager;
		UserConnection userConnection = viaNetworkManager.getUserConnection();
		if(userConnection == null) throw new IllegalStateException("Via user connection is null");

		/*try {
			ChannelHandlerContext ctx = userConnection.getChannel().pipeline().context(Via.getManager().getInjector().getEncoderName());
			ctx.writeAndFlush(packetBuffer);
		} catch(Throwable e) {
			e.printStackTrace();
			packet.release(); // Couldn't schedule
		}*/

		userConnection.sendRawPacketToServerClientSide(packetBuffer, false);
	}

	@Contract("_, _, _ -> new")
	public static @NotNull PacketBuffer constructPacket(@Range(from = 0, to = Integer.MAX_VALUE) int bufferCapacity,
														@Range(from = 0, to = Integer.MAX_VALUE) int packetId,
														@NotNull Consumer<? super PacketBuffer> transformations) {
		PacketBuffer packetBuffer = new PacketBuffer(Unpooled.buffer(bufferCapacity));
		try {
			packetBuffer.writeVarIntToBuffer(packetId);
			transformations.accept(packetBuffer);
			return packetBuffer;
		} catch (RuntimeException | Error e) {
			packetBuffer.release();
			throw e;
		}
	}

	public enum EnumHand {

		MAIN_HAND,
		OFF_HAND
    }
}
