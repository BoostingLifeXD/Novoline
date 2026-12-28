package cc.novoline.utils;

import cc.novoline.Novoline;
import cc.novoline.modules.AbstractModule;
import cc.novoline.modules.binds.KeyboardKeybind;
import cc.novoline.modules.binds.ModuleKeybind;
import cc.novoline.modules.configurations.holder.ModuleHolder;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.AxisAlignedBB;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.input.Keyboard;

public final class PlayerUtils {

	private static final Pattern TEAM_COLOR = Pattern.compile("(?i)\u00a7([0-9a-f])");

	public static void onBindInGui() {
		if(Keyboard.getEventKeyState() && !Keyboard.isRepeatEvent()) {
			int k = Keyboard.getEventKey() == 0 ? Keyboard.getEventCharacter() + 256 : Keyboard.getEventKey();

			for(ModuleHolder<?> holder : Novoline.getInstance().getModuleManager().getModuleManager().values()) {
				AbstractModule module = holder.getModule();
				ModuleKeybind keybind = module.getKeybind().get();

				//noinspection InstanceofConcreteClass
				if(keybind instanceof KeyboardKeybind && keybind.getKey() == k) {
					module.toggle();
				}
			}
		}
	}

	public static boolean inTeam(@NotNull ICommandSender entity0, @NotNull ICommandSender entity1) {
		Matcher color0 = TEAM_COLOR.matcher(entity0.getDisplayName().getFormattedText());
		Matcher color1 = TEAM_COLOR.matcher(entity1.getDisplayName().getFormattedText());
		return color0.find() && color1.find() && color0.group(1).equalsIgnoreCase(color1.group(1));
	}

	public static boolean inTeamWithMinecraftPlayer(@NotNull ICommandSender entity) {
		final Minecraft mc = Minecraft.getInstance();
		return mc != null && mc.player != null && inTeam(mc.player, entity);
	}

	public static @NotNull String teamColor(@NotNull ICommandSender player) {
		Matcher matcher = TEAM_COLOR.matcher(player.getDisplayName().getFormattedText());
		return matcher.find() ? matcher.group(1) : "f";
	}

	/* --- helpers used by the ported Myau Scaffold --- */

	public static boolean isAirBelow() {
		return canMove(0.0, 0.0, -1.0);
	}

	public static boolean isAirAbove() {
		return canMove(0.0, 0.0, 1.0);
	}

	public static boolean canMove(double x, double z) {
		return canMove(x, z, -1.0);
	}

	public static boolean canMove(double x, double z, double y) {
		final Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.player == null || mc.world == null) return false;
		final AxisAlignedBB boundingBox = mc.player.getEntityBoundingBox().offset(x, y, z);
		return mc.world.getCollidingBoundingBoxes(mc.player, boundingBox).isEmpty();
	}

	public static boolean isUsingItem() {
		final Minecraft mc = Minecraft.getInstance();
		return mc != null && mc.currentScreen == null && mc.player != null && mc.gameSettings != null
				&& GameSettings.isKeyDown(mc.gameSettings.keyBindUseItem);
	}

	@Contract(value = "-> fail", pure = true)
	private PlayerUtils() {
		throw new java.lang.UnsupportedOperationException("This is a utility class and cannot be instantiated");
	}
}
