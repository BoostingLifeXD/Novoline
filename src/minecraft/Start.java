import java.util.Arrays;
import net.minecraft.client.main.Main;

public final class Start {
	private static final String ASSET_INDEX = "1.8";
	private static final String[] DEFAULT_ARGUMENTS = {
		"--version", "mcp",
		"--accessToken", "0",
		"--assetsDir", "assets",
		"--assetIndex", ASSET_INDEX,
		"--userProperties", "{}"
	};

	public static <T> T[] concat(T[] first, T[] second) {
		T[] result = Arrays.copyOf(first, first.length + second.length);
		System.arraycopy(second, 0, result, first.length, second.length);
		return result;
	}

	public static void main(String[] args) {
		Main.main(concat(DEFAULT_ARGUMENTS, args == null ? new String[0] : args));
	}
}
