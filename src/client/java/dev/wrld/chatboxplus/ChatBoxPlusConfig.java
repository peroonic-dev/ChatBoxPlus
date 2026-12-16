package dev.wrld.chatboxplus;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public final class ChatBoxPlusConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("chatboxplus.json");

	public boolean showEmojiButton = true;
	public boolean showGifButton = true;
	public boolean gifDirectSend = true;
	public boolean inlineGifs = false;
	public int maxInlineHeight = 64;
	public boolean pauseWhenClosed = true;
	public String giphyApiKey = "";
	public String tenorApiKey = "";

	private static ChatBoxPlusConfig instance = new ChatBoxPlusConfig();

	public static ChatBoxPlusConfig get() {
		return instance;
	}

	public static void load() {
		try {
			if (Files.exists(FILE)) {
				ChatBoxPlusConfig loaded = GSON.fromJson(Files.readString(FILE), ChatBoxPlusConfig.class);
				if (loaded != null) instance = loaded;
			}
		} catch (Throwable ignored) {
		}
	}

	public static void save() {
		try {
			Files.writeString(FILE, GSON.toJson(instance));
		} catch (Throwable ignored) {
		}
	}
}
