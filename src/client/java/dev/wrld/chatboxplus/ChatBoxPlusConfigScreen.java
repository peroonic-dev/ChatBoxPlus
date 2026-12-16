package dev.wrld.chatboxplus;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class ChatBoxPlusConfigScreen extends Screen {
	private static final int BG_DIM = 0xD80A0910;
	private static final int PANEL_BG = 0xF212101B;
	private static final int HEADER_BG = 0xFF171424;
	private static final int CARD_BG = 0xFF1A1728;
	private static final int CARD_HOVER = 0xFF221E34;
	private static final int BORDER = 0xFF2E2945;
	private static final int ACCENT = 0xFFA855F7;
	private static final int ACCENT_SOFT = 0xFF3B245E;
	private static final int ACCENT_BRIGHT = 0xFFC084FC;
	private static final int TEXT_MAIN = 0xFFF4F2FA;
	private static final int TEXT_SUB = 0xFF9E97B5;
	private static final int TOGGLE_OFF = 0xFF2C283E;

	private final Screen parent;
	private boolean advancedMode = false;
	private int activeTab = 0;
	private int scroll = 0;

	private record Row(String title, String desc, BooleanSupplier toggle, Supplier<String> value, Runnable onClick) {}

	public ChatBoxPlusConfigScreen(Screen parent) {
		super(Component.literal("ChatBox+"));
		this.parent = parent;
	}

	private String[] tabs() {
		return advancedMode ? new String[]{"General", "GIFs", "Advanced"} : new String[]{"General", "GIFs"};
	}

	private List<Row> rowsForTab(int tab) {
		ChatBoxPlusConfig c = ChatBoxPlusConfig.get();
		List<Row> list = new ArrayList<>();
		if (tab == 0) {
			list.add(new Row("Emoji Picker Button", "Shows the emoji & symbol button next to the chat bar.",
				() -> c.showEmojiButton, null, () -> { c.showEmojiButton = !c.showEmojiButton; ChatBoxPlusConfig.save(); }));
			list.add(new Row("GIF Library Button", "Shows the GIF button with Klipy & Giphy categories.",
				() -> c.showGifButton, null, () -> { c.showGifButton = !c.showGifButton; ChatBoxPlusConfig.save(); }));
		} else if (tab == 1) {
			list.add(new Row("Click Action", "Send GIFs immediately or insert the link into chat.",
				null, () -> c.gifDirectSend ? "Send" : "Insert",
				() -> { c.gifDirectSend = !c.gifDirectSend; ChatBoxPlusConfig.save(); }));
			list.add(new Row("Inline Chat GIFs", "Shows animated previews for GIF links in chat.",
				() -> c.inlineGifs, null, () -> { c.inlineGifs = !c.inlineGifs; ChatBoxPlusConfig.save(); }));
		} else {
			list.add(new Row("Inline GIF Height", "Max height of inline GIF previews above the chat bar.",
				null, () -> c.maxInlineHeight + "px",
				() -> { c.maxInlineHeight = c.maxInlineHeight == 64 ? 96 : (c.maxInlineHeight == 96 ? 128 : 64); ChatBoxPlusConfig.save(); }));
		}
		return list;
	}

	private int[] bounds() {
		int pw = Math.min(this.width - 32, 420);
		int ph = Math.min(this.height - 28, 300);
		return new int[]{(this.width - pw) / 2, (this.height - ph) / 2, pw, ph};
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		g.fill(0, 0, this.width, this.height, BG_DIM);
		int[] b = bounds();
		int px = b[0], py = b[1], pw = b[2], ph = b[3];

		g.fill(px, py, px + pw, py + ph, PANEL_BG);
		g.outline(px, py, pw, ph, BORDER);

		// Header
		g.fill(px + 1, py + 1, px + pw - 1, py + 40, HEADER_BG);
		g.fill(px + 12, py + 12, px + 15, py + 28, ACCENT);
		g.text(this.font, "ChatBox+", px + 22, py + 16, TEXT_MAIN);
		int vx = px + 22 + this.font.width("ChatBox+") + 8;
		g.fill(vx, py + 14, vx + 36, py + 26, ACCENT_SOFT);
		g.centeredText(this.font, "v1.1.0", vx + 18, py + 16, ACCENT_BRIGHT);

		String modeLbl = advancedMode ? "Advanced" : "Simple";
		int mw = 74, mh = 18, mx0 = px + pw - mw - 12, my0 = py + 11;
		boolean modeHov = mx >= mx0 && mx < mx0 + mw && my >= my0 && my < my0 + mh;
		g.fill(mx0, my0, mx0 + mw, my0 + mh, advancedMode ? ACCENT_SOFT : (modeHov ? CARD_HOVER : CARD_BG));
		g.outline(mx0, my0, mw, mh, advancedMode ? ACCENT : BORDER);
		g.centeredText(this.font, modeLbl, mx0 + mw / 2, my0 + 5, advancedMode ? TEXT_MAIN : TEXT_SUB);

		// Tabs
		String[] tabs = tabs();
		if (activeTab >= tabs.length) activeTab = 0;
		int ty = py + 40;
		g.fill(px + 1, ty, px + pw - 1, ty + 26, 0xFF141120);
		int tx = px + 10;
		for (int i = 0; i < tabs.length; i++) {
			int tw = this.font.width(tabs[i]) + 22;
			boolean act = i == activeTab;
			boolean hov = mx >= tx && mx < tx + tw && my >= ty + 3 && my < ty + 23;
			g.fill(tx, ty + 3, tx + tw, ty + 23, act ? ACCENT_SOFT : (hov ? CARD_HOVER : 0x00000000));
			if (act) g.fill(tx, ty + 21, tx + tw, ty + 23, ACCENT);
			g.centeredText(this.font, tabs[i], tx + tw / 2, ty + 9, act ? TEXT_MAIN : TEXT_SUB);
			tx += tw + 4;
		}
		g.fill(px + 1, ty + 25, px + pw - 1, ty + 26, BORDER);

		// Rows
		int listTop = ty + 30, listBot = py + ph - 36;
		List<Row> rows = rowsForTab(activeTab);
		int maxScroll = Math.max(0, rows.size() * 38 - (listBot - listTop));
		scroll = Math.max(0, Math.min(scroll, maxScroll));

		g.enableScissor(px + 2, listTop, px + pw - 2, listBot);
		int ry = listTop - scroll;
		for (Row r : rows) {
			int rx = px + 10, rw = pw - 20, rh = 34;
			boolean hov = mx >= rx && mx < rx + rw && my >= ry && my < ry + rh && my >= listTop && my < listBot;
			g.fill(rx, ry, rx + rw, ry + rh, hov ? CARD_HOVER : CARD_BG);
			g.outline(rx, ry, rw, rh, hov ? ACCENT : BORDER);
			g.text(this.font, r.title, rx + 10, ry + 7, TEXT_MAIN);
			g.text(this.font, this.font.plainSubstrByWidth(r.desc, rw - 92), rx + 10, ry + 19, TEXT_SUB);
			if (r.toggle != null) {
				boolean on = r.toggle.getAsBoolean();
				int sw = 34, sh = 16, sx = rx + rw - sw - 10, sy = ry + 9;
				g.fill(sx, sy, sx + sw, sy + sh, on ? ACCENT : TOGGLE_OFF);
				int kx = on ? sx + sw - 14 : sx + 2;
				g.fill(kx, sy + 2, kx + 12, sy + sh - 2, 0xFFFFFFFF);
			} else if (r.value != null) {
				String val = r.value.get();
				int vw = Math.max(54, this.font.width(val) + 16);
				int sx = rx + rw - vw - 10, sy = ry + 8;
				g.fill(sx, sy, sx + vw, sy + 18, ACCENT_SOFT);
				g.outline(sx, sy, vw, 18, ACCENT);
				g.centeredText(this.font, val, sx + vw / 2, sy + 5, TEXT_MAIN);
			}
			ry += 38;
		}
		g.disableScissor();

		// Footer
		int fy = py + ph - 34;
		g.fill(px + 1, fy, px + pw - 1, py + ph - 1, HEADER_BG);
		g.fill(px + 1, fy, px + pw - 1, fy + 1, BORDER);
		g.text(this.font, "Saved automatically", px + 12, fy + 13, TEXT_SUB);

		int dw = 62, dh = 20, dx = px + pw - dw - 10, dy = fy + 7;
		boolean doneHov = mx >= dx && mx < dx + dw && my >= dy && my < dy + dh;
		g.fill(dx, dy, dx + dw, dy + dh, doneHov ? ACCENT_BRIGHT : ACCENT);
		g.centeredText(this.font, "Done", dx + dw / 2, dy + 6, 0xFF0E0B16);

		int rbw = 54, rbx = dx - rbw - 6;
		boolean rstHov = mx >= rbx && mx < rbx + rbw && my >= dy && my < dy + dh;
		g.fill(rbx, dy, rbx + rbw, dy + dh, rstHov ? 0xFF3A1E28 : CARD_BG);
		g.outline(rbx, dy, rbw, dh, rstHov ? 0xFFE05263 : BORDER);
		g.centeredText(this.font, "Reset", rbx + rbw / 2, dy + 6, rstHov ? 0xFFFF8899 : TEXT_SUB);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubled);
		double mx = event.x(), my = event.y();
		int[] b = bounds();
		int px = b[0], py = b[1], pw = b[2], ph = b[3];

		int mw = 74, mh = 18, mx0 = px + pw - mw - 12, my0 = py + 11;
		if (mx >= mx0 && mx < mx0 + mw && my >= my0 && my < my0 + mh) {
			advancedMode = !advancedMode;
			scroll = 0;
			return true;
		}
		String[] tabs = tabs();
		int ty = py + 40, tx = px + 10;
		for (int i = 0; i < tabs.length; i++) {
			int tw = this.font.width(tabs[i]) + 22;
			if (mx >= tx && mx < tx + tw && my >= ty + 3 && my < ty + 23) {
				activeTab = i;
				scroll = 0;
				return true;
			}
			tx += tw + 4;
		}
		int fy = py + ph - 34, dw = 62, dh = 20, dx = px + pw - dw - 10, dy = fy + 7;
		if (mx >= dx && mx < dx + dw && my >= dy && my < dy + dh) { onClose(); return true; }
		int rbw = 54, rbx = dx - rbw - 6;
		if (mx >= rbx && mx < rbx + rbw && my >= dy && my < dy + dh) {
			ChatBoxPlusConfig c = ChatBoxPlusConfig.get();
			c.showEmojiButton = true; c.showGifButton = true; c.gifDirectSend = false; c.inlineGifs = false; c.maxInlineHeight = 64;
			ChatBoxPlusConfig.save();
			return true;
		}
		int listTop = ty + 30, listBot = py + ph - 36;
		if (my >= listTop && my < listBot) {
			int ry = listTop - scroll;
			for (Row r : rowsForTab(activeTab)) {
				if (mx >= px + 10 && mx < px + pw - 10 && my >= ry && my < ry + 34) {
					r.onClick.run();
					return true;
				}
				ry += 38;
			}
		}
		return super.mouseClicked(event, doubled);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		scroll -= (int) (sy * 18);
		return true;
	}

	@Override
	public void onClose() {
		if (this.minecraft == null) return;
		try { this.minecraft.getClass().getMethod("setScreen", Screen.class).invoke(this.minecraft, this.parent); return; } catch (Throwable ignored) {}
		try { this.minecraft.gui.getClass().getMethod("setScreen", Screen.class).invoke(this.minecraft.gui, this.parent); } catch (Throwable ignored) {}
	}
}
