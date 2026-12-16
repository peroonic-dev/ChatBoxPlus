package dev.wrld.chatboxplus;

import net.fabricmc.api.ClientModInitializer;

public final class ChatBoxPlusMod implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ChatBoxPlusConfig.load();
		ChatBoxPlus.requestGifs("");
	}
}
