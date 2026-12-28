package cc.novoline.gui.screen.alt.repository.tclient;

import cc.novoline.gui.screen.alt.repository.hypixel.HypixelProfile;
import cc.novoline.gui.screen.alt.repository.hypixel.HypixelProfileFactory;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * @author xDelsy
 */
public final class TClient {

	private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/78.0.3904.108 Safari/537.36 OPR/65.0.3467.62";
	private static final String CONTENT_TYPE = "application/json";
	private static final String LICENSE_KEY = "YWjDcNZfiryPSQBosg07bC4EVXkpI9GHT5MUnqwtmDdMTXgRENCkoSeatncvKiWq";
	private static final int TIMEOUT = 5_000;

	/* fields */
	private final Logger logger = LogManager.getLogger();
	private final JsonParser parser = new JsonParser();

	/* methods */
	public @Nullable HypixelProfile find(@NotNull UUID uuid) {
		if (uuid == null) return null;

		HttpURLConnection connection = null;
		try {
			logger.info("Opening connection with TClient");
			connection = (HttpURLConnection) new URL(
					"https://tclient.club/Modules/api/hypixel?cmd=stats&lang=ENG&service=other&no_images=1&args="
							+ uuid.toString()).openConnection();
			connection.setRequestMethod("GET");
			connection.setConnectTimeout(TIMEOUT);
			connection.setReadTimeout(TIMEOUT);
			connection.setRequestProperty("User-Agent", USER_AGENT);
			connection.setRequestProperty("Content-Type", CONTENT_TYPE);
			connection.setRequestProperty("license-key", LICENSE_KEY);
			connection.setUseCaches(false);
			connection.setDoInput(true);
			connection.setDoOutput(false);
			connection.connect();

			int status = connection.getResponseCode();
			if (status < 200 || status >= 300) {
				logger.error("Server returned code " + status);
				return null;
			}

			try (InputStream input = connection.getInputStream();
				 InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
				return parseProfile(parser.parse(reader));
			}
		} catch (IOException e) {
			logger.error("An I/O error occurred while reading the TClient response", e);
			return null;
		} catch (JsonParseException | IllegalStateException | IllegalArgumentException | ArithmeticException e) {
			logger.error("TClient returned an invalid response", e);
			return null;
		} finally {
			if (connection != null) connection.disconnect();
		}
	}

	private @Nullable HypixelProfile parseProfile(@Nullable JsonElement jsonElement) {
		if (jsonElement == null || !jsonElement.isJsonObject()) return null;

		JsonObject jsonObject = jsonElement.getAsJsonObject();
		JsonElement okElement = jsonObject.get("ok");
		if (okElement == null || !okElement.isJsonPrimitive()
				|| !okElement.getAsJsonPrimitive().isBoolean() || !okElement.getAsBoolean()) return null;

		JsonElement contentElement = jsonObject.get("response");
		if (contentElement == null || !contentElement.isJsonObject()) return null;
		JsonElement statsElement = contentElement.getAsJsonObject().get("stats");
		if (statsElement == null || !statsElement.isJsonObject()) return null;
		JsonObject statsObject = statsElement.getAsJsonObject();

		JsonElement rankElement = statsObject.get("privilege");
		JsonElement levelElement = statsObject.get("level");
		JsonElement guildElement = statsObject.get("guild");
		JsonElement achievementPointsElement = statsObject.get("achievementPoints");
		JsonElement questsElement = statsObject.get("quests");
		JsonElement friendsElement = statsObject.get("friends");
		JsonElement firstLoginElement = statsObject.get("firstLogin_timestamp");
		JsonElement lastLoginElement = statsObject.get("lastLogin_timestamp");
		JsonElement cachedElement = statsObject.get("cached_timestamp");

		if (!isPrimitive(rankElement) || !isPrimitive(levelElement) || !isPrimitive(guildElement)
				|| !isPrimitive(achievementPointsElement) || !isPrimitive(questsElement) || !isPrimitive(friendsElement)
				|| !isPrimitive(firstLoginElement) || !isPrimitive(lastLoginElement) || !isPrimitive(cachedElement)) {
			return null;
		}

		long cached = Math.multiplyExact(cachedElement.getAsLong(), 1_000L);
		return HypixelProfileFactory.hypixelProfile(rankElement.getAsString(), levelElement.getAsInt(),
				guildElement.getAsString(), achievementPointsElement.getAsInt(), questsElement.getAsInt(),
				friendsElement.getAsInt(), firstLoginElement.getAsLong(), lastLoginElement.getAsLong(), cached);
	}

	private static boolean isPrimitive(@Nullable JsonElement element) {
		return element != null && element.isJsonPrimitive();
	}

}
