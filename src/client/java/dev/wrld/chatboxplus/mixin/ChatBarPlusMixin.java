package dev.wrld.chatboxplus.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.wrld.chatboxplus.ChatBoxPlus;
import dev.wrld.chatboxplus.ChatBoxPlusConfig;
import dev.wrld.chatboxplus.GifDecoder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ChatScreen.class)
public abstract class ChatBarPlusMixin extends Screen {
	@Shadow
	protected EditBox input;

	@Shadow
	public abstract void handleChatInput(String message, boolean addToHistory);

	@Unique
	private int chatboxplus$popup; // 0 = aus, 1 = Emojis, 2 = GIFs
	@Unique
	private int chatboxplus$cat;
	@Unique
	private int chatboxplus$gifCat;
	@Unique
	private int chatboxplus$gifScroll;
	@Unique
	private int chatboxplus$emojiScroll;
	@Unique
	private String chatboxplus$search = "";
	@Unique
	private long chatboxplus$gifSearchAt;
	@Unique
	private String chatboxplus$gifTyped = "";

	protected ChatBarPlusMixin() {
		super(Component.empty());
	}

	@Unique
	private int chatboxplus$buttonsWidth() {
		int w = 0;
		if (ChatBoxPlusConfig.get().showEmojiButton) w += 20;
		if (ChatBoxPlusConfig.get().showGifButton) w += 30;
		return w > 0 ? w + 6 : 0;
	}

	@Unique
	private void chatboxplus$ensureInputWidth() {
		int bw = chatboxplus$buttonsWidth();
		if (bw > 0 && this.input != null) {
			int maxW = Math.max(80, this.width - bw - 8);
			if (this.input.getWidth() > maxW) {
				this.input.setWidth(maxW);
			}
		}
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void chatboxplus$shrinkInput(CallbackInfo ci) {
		chatboxplus$ensureInputWidth();
	}

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void chatboxplus$renderBarAndPopups(GuiGraphicsExtractor g, int mx, int my, float delta, CallbackInfo ci) {
		chatboxplus$ensureInputWidth();

		boolean showEmoji = ChatBoxPlusConfig.get().showEmojiButton;
		boolean showGif = ChatBoxPlusConfig.get().showGifButton;
		int by = this.height - 15;
		int bh = 14;
		int right = this.width - 2;

		if (showGif) {
			int gx = right - 28;
			boolean hov = mx >= gx && mx < gx + 28 && my >= by && my < by + bh;
			boolean act = chatboxplus$popup == 2;
			g.fill(gx, by, gx + 28, by + bh, act ? 0xDD4C2E7A : (hov ? 0xCC282438 : 0xB80E0D16));
			g.outline(gx, by, 28, bh, act ? 0xFFA855F7 : (hov ? 0xFF8B7AAA : 0xFF444058));
			g.centeredText(this.font, "GIF", gx + 14, by + 3, act ? 0xFFFFFFFF : 0xFFE2DEF0);
			right = gx - 2;
		}
		if (showEmoji) {
			int ex = right - 18;
			boolean hov = mx >= ex && mx < ex + 18 && my >= by && my < by + bh;
			boolean act = chatboxplus$popup == 1;
			g.fill(ex, by, ex + 18, by + bh, act ? 0xDD4C2E7A : (hov ? 0xCC282438 : 0xB80E0D16));
			g.outline(ex, by, 18, bh, act ? 0xFFA855F7 : (hov ? 0xFF8B7AAA : 0xFF444058));
			g.centeredText(this.font, "☺", ex + 9, by + 3, act ? 0xFFFFFFFF : 0xFFFFE066);
		}

		// Debounced GIF-Suche
		if (chatboxplus$popup == 2 && !chatboxplus$search.equals(chatboxplus$gifTyped)
				&& System.currentTimeMillis() - chatboxplus$gifSearchAt >= 320L) {
			chatboxplus$gifTyped = chatboxplus$search;
			chatboxplus$gifScroll = 0;
			String q = chatboxplus$search.isEmpty()
				? ChatBoxPlus.GIF_CATEGORIES[chatboxplus$gifCat][1]
				: chatboxplus$search;
			ChatBoxPlus.requestGifs(q);
		}

		// Optionale Inline-GIFs im Chat-Verlauf (Standard AUS)
		if (ChatBoxPlusConfig.get().inlineGifs) {
			chatboxplus$renderInlineGifs(g, mx, my);
		}

		if (chatboxplus$popup == 1) {
			chatboxplus$renderEmojiPopup(g, mx, my);
		} else if (chatboxplus$popup == 2) {
			chatboxplus$renderGifPopup(g, mx, my);
		}
	}

	@Unique
	private void chatboxplus$renderInlineGifs(GuiGraphicsExtractor g, int mx, int my) {
		List<ChatBoxPlus.InlineGif> list = ChatBoxPlus.inlineGifs();
		if (list.isEmpty()) return;
		int maxH = ChatBoxPlusConfig.get().maxInlineHeight;
		int x = 6;
		int y = this.height - 20 - maxH;
		ChatBoxPlus.InlineGif hovered = null;
		for (ChatBoxPlus.InlineGif ig : list) {
			GifDecoder.DecodedMedia dm = ig.media;
			if (dm == null || !dm.ready()) continue;
			Identifier tex = dm.currentTexture(false);
			if (tex == null) continue;
			double sc = Math.min((double) maxH / dm.height, 140.0 / dm.width);
			int dw = Math.max(20, (int) Math.round(dm.width * sc));
			int dh = Math.max(20, (int) Math.round(dm.height * sc));
			boolean hov = mx >= x && mx < x + dw && my >= y + (maxH - dh) && my < y + maxH;
			g.fill(x - 1, y + (maxH - dh) - 1, x + dw + 1, y + maxH + 1, 0xCC101014);
			g.outline(x - 1, y + (maxH - dh) - 1, dw + 2, dh + 2, hov ? 0xFFA78BFA : 0xFF4A4A54);
			g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y + (maxH - dh), 0f, 0f, dw, dh, dw, dh);
			if (hov) hovered = ig;
			x += dw + 6;
			if (x > this.width - 260) break;
		}
		if (hovered != null && hovered.media != null && hovered.media.ready()) {
			GifDecoder.DecodedMedia dm = hovered.media;
			Identifier tex = dm.currentTexture(false);
			if (tex != null) {
				double sc = Math.min(240.0 / dm.width, 160.0 / dm.height);
				int dw = Math.max(1, (int) Math.round(dm.width * sc));
				int dh = Math.max(1, (int) Math.round(dm.height * sc));
				int zx = Math.max(8, Math.min(this.width - dw - 8, mx - dw / 2));
				int zy = Math.max(8, y - dh - 10);
				g.fill(zx - 2, zy - 2, zx + dw + 2, zy + dh + 2, 0xEE101014);
				g.outline(zx - 2, zy - 2, dw + 4, dh + 4, 0xFFA78BFA);
				g.blit(RenderPipelines.GUI_TEXTURED, tex, zx, zy, 0f, 0f, dw, dh, dw, dh);
			}
		}
	}

	@Unique
	private int[] chatboxplus$popupBounds() {
		int pw = chatboxplus$popup == 2 ? 256 : 216;
		int ph = chatboxplus$popup == 2 ? 204 : 162;
		int px = this.width - pw - 4;
		int py = this.height - 18 - ph;
		return new int[] {px, py, pw, ph};
	}

	@Unique
	private void chatboxplus$renderEmojiPopup(GuiGraphicsExtractor g, int mx, int my) {
		int[] b = chatboxplus$popupBounds();
		int px = b[0], py = b[1], pw = b[2], ph = b[3];

		g.fill(px, py, px + pw, py + ph, 0xE8121218);
		g.outline(px, py, pw, ph, 0xFF525260);

		// Suchfeld
		int sx = px + 6, sy = py + 6, sw = pw - 12, sh = 14;
		g.fill(sx, sy, sx + sw, sy + sh, 0xFF1B1B24);
		g.outline(sx, sy, sw, sh, 0xFF666678);
		String shown = chatboxplus$search.isEmpty() ? "Search symbols..." : chatboxplus$search + "_";
		g.text(this.font, this.font.plainSubstrByWidth(shown, sw - 8), sx + 4, sy + 3,
			chatboxplus$search.isEmpty() ? 0xFF888898 : 0xFFFFFFFF);

		// Kategorien-Tabs
		int ty = sy + sh + 4;
		int tabW = (pw - 12) / ChatBoxPlus.CATEGORIES.length;
		for (int i = 0; i < ChatBoxPlus.CATEGORIES.length; i++) {
			int tx = px + 6 + i * tabW;
			boolean sel = chatboxplus$search.isEmpty() && chatboxplus$cat == i;
			boolean hov = mx >= tx && mx < tx + tabW - 1 && my >= ty && my < ty + 14;
			g.fill(tx, ty, tx + tabW - 1, ty + 14, sel ? 0xFF3A2E5E : (hov ? 0xFF262634 : 0xFF1A1A22));
			String lbl = ChatBoxPlus.CATEGORIES[i];
			String cut = this.font.plainSubstrByWidth(lbl, tabW - 4);
			g.centeredText(this.font, cut, tx + tabW / 2, ty + 3, sel ? 0xFFFFFFFF : 0xFFBBBBCC);
		}

		// Symbol-Raster (8 Spalten, 100 % Vanilla-Font-kompatibel)
		List<ChatBoxPlus.SymbolEntry> list = ChatBoxPlus.querySymbols(chatboxplus$cat, chatboxplus$search);
		int gy = ty + 18;
		int cols = 8;
		int cell = 24;
		int gx0 = px + 10;
		String hoverName = null;
		int maxShow = Math.min(list.size(), 40);
		for (int i = 0; i < maxShow; i++) {
			ChatBoxPlus.SymbolEntry e = list.get(i);
			int cx = gx0 + (i % cols) * cell;
			int cy = gy + (i / cols) * 20;
			boolean hov = mx >= cx && mx < cx + cell - 2 && my >= cy && my < cy + 18;
			if (hov) {
				g.fill(cx, cy, cx + cell - 2, cy + 18, 0xFF333048);
				g.outline(cx, cy, cell - 2, 18, 0xFFA78BFA);
				hoverName = e.glyph() + "  " + e.name();
			}
			g.centeredText(this.font, e.glyph(), cx + (cell - 2) / 2, cy + 5, 0xFFFFFFFF);
		}

		g.fill(px + 1, py + ph - 14, px + pw - 1, py + ph - 1, 0xFF181820);
		String footer = hoverName != null ? hoverName : "Vanilla symbols · Click to insert";
		g.text(this.font, this.font.plainSubstrByWidth(footer, pw - 12), px + 6, py + ph - 11, 0xFFAAAABB);
	}

	@Unique
	private void chatboxplus$renderGifPopup(GuiGraphicsExtractor g, int mx, int my) {
		int[] b = chatboxplus$popupBounds();
		int px = b[0], py = b[1], pw = b[2], ph = b[3];

		g.fill(px, py, px + pw, py + ph, 0xEE121218);
		g.outline(px, py, pw, ph, 0xFF525260);

		// Suchfeld
		int sx = px + 6, sy = py + 6, sw = pw - 12, sh = 14;
		g.fill(sx, sy, sx + sw, sy + sh, 0xFF1B1B24);
		g.outline(sx, sy, sw, sh, 0xFF666678);
		String shown = chatboxplus$search.isEmpty() ? "Search Giphy / Tenor..." : chatboxplus$search + "_";
		g.text(this.font, this.font.plainSubstrByWidth(shown, sw - 8), sx + 4, sy + 3,
			chatboxplus$search.isEmpty() ? 0xFF888898 : 0xFFFFFFFF);

		// Discord-style GIF-Kategorien (2 Zeilen à 4 Chips)
		int cy0 = sy + sh + 4;
		int chipW = (pw - 12 - 9) / 4;
		for (int i = 0; i < ChatBoxPlus.GIF_CATEGORIES.length; i++) {
			int col = i % 4, row = i / 4;
			int cx = px + 6 + col * (chipW + 3);
			int cy = cy0 + row * 14;
			boolean act = chatboxplus$search.isEmpty() && chatboxplus$gifCat == i;
			boolean hov = mx >= cx && mx < cx + chipW && my >= cy && my < cy + 12;
			g.fill(cx, cy, cx + chipW, cy + 12, act ? 0xFF4C3A7A : (hov ? 0xFF282836 : 0xFF1A1A24));
			g.outline(cx, cy, chipW, 12, act ? 0xFFA78BFA : 0xFF363646);
			String lbl = this.font.plainSubstrByWidth(ChatBoxPlus.GIF_CATEGORIES[i][0], chipW - 4);
			g.centeredText(this.font, lbl, cx + chipW / 2, cy + 2, act ? 0xFFFFFFFF : 0xFFCCCCDD);
		}

		int gy = cy0 + 30;
		List<ChatBoxPlus.GifItem> items = ChatBoxPlus.gifResults();
		if (ChatBoxPlus.gifLoading() && items.isEmpty()) {
			g.centeredText(this.font, "Loading GIFs...", px + pw / 2, gy + 56, 0xFFBBBBCC);
		} else if (items.isEmpty()) {
			g.centeredText(this.font, "No GIFs found", px + pw / 2, gy + 56, 0xFF9999AA);
		} else {
			int cols = 3, cw = 78, ch = 44, gap = 4;
			int gx0 = px + 6;
			int totalRows = (items.size() + cols - 1) / cols;
			int maxScroll = Math.max(0, totalRows - 3);
			chatboxplus$gifScroll = Math.max(0, Math.min(chatboxplus$gifScroll, maxScroll));
			int start = chatboxplus$gifScroll * cols;
			int end = Math.min(items.size(), start + 9);
			ChatBoxPlus.GifItem hoveredItem = null;
			for (int idx = start; idx < end; idx++) {
				int slot = idx - start;
				ChatBoxPlus.GifItem it = items.get(idx);
				int cx = gx0 + (slot % cols) * (cw + gap);
				int cy = gy + (slot / cols) * (ch + gap);
				boolean hov = mx >= cx && mx < cx + cw && my >= cy && my < cy + ch;
				g.fill(cx, cy, cx + cw, cy + ch, 0xFF1A1A22);
				GifDecoder.DecodedMedia dm = it.media;
				Identifier tex = dm != null && dm.ready() ? dm.currentTexture(false) : null;
				if (tex != null) {
					g.blit(RenderPipelines.GUI_TEXTURED, tex, cx, cy, 0f, 0f, cw, ch, cw, ch);
					if (hov) hoveredItem = it;
				} else {
					g.centeredText(this.font, "…", cx + cw / 2, cy + ch / 2 - 4, 0xFF888898);
				}
				g.outline(cx, cy, cw, ch, hov ? 0xFFA855F7 : 0xFF3A3A46);
			}
			if (hoveredItem != null && hoveredItem.media != null && hoveredItem.media.ready()) {
				GifDecoder.DecodedMedia dm = hoveredItem.media;
				Identifier tex = dm.currentTexture(false);
				if (tex != null) {
					double sc = Math.min(156.0 / dm.width, 110.0 / dm.height);
					int dw = Math.max(40, (int) Math.round(dm.width * sc));
					int dh = Math.max(40, (int) Math.round(dm.height * sc));
					int zx = Math.max(6, px - dw - 8);
					int zy = Math.max(8, py + (ph - dh) / 2);
					g.fill(zx - 3, zy - 3, zx + dw + 3, zy + dh + 3, 0xF012101B);
					g.outline(zx - 3, zy - 3, dw + 6, dh + 6, 0xFFA855F7);
					g.blit(RenderPipelines.GUI_TEXTURED, tex, zx, zy, 0f, 0f, dw, dh, dw, dh);
				}
			}
		}
		g.fill(px + 1, py + ph - 13, px + pw - 1, py + ph - 1, 0xFF181820);
		String foot = (ChatBoxPlusConfig.get().gifDirectSend ? "Click = send" : "Click = insert") + " · Scroll for more (" + items.size() + ")";
		g.text(this.font, this.font.plainSubstrByWidth(foot, pw - 12), px + 6, py + ph - 10, 0xFFAAAABB);
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void chatboxplus$onClick(MouseButtonEvent event, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return;
		double mx = event.x(), my = event.y();

		boolean showEmoji = ChatBoxPlusConfig.get().showEmojiButton;
		boolean showGif = ChatBoxPlusConfig.get().showGifButton;
		int by = this.height - 15, bh = 14, right = this.width - 2;

		if (showGif) {
			int gx = right - 28;
			if (mx >= gx && mx < gx + 28 && my >= by && my < by + bh) {
				chatboxplus$popup = chatboxplus$popup == 2 ? 0 : 2;
				chatboxplus$search = "";
				chatboxplus$gifTyped = "";
				chatboxplus$gifScroll = 0;
				if (chatboxplus$popup == 2) ChatBoxPlus.requestGifs(ChatBoxPlus.GIF_CATEGORIES[chatboxplus$gifCat][1]);
				cir.setReturnValue(true);
				return;
			}
			right = gx - 2;
		}
		if (showEmoji) {
			int ex = right - 18;
			if (mx >= ex && mx < ex + 18 && my >= by && my < by + bh) {
				chatboxplus$popup = chatboxplus$popup == 1 ? 0 : 1;
				chatboxplus$search = "";
				chatboxplus$emojiScroll = 0;
				cir.setReturnValue(true);
				return;
			}
		}

		if (chatboxplus$popup == 0) return;
		int[] b = chatboxplus$popupBounds();
		int px = b[0], py = b[1], pw = b[2], ph = b[3];
		if (mx < px || mx >= px + pw || my < py || my >= py + ph) {
			chatboxplus$popup = 0;
			return;
		}

		if (chatboxplus$popup == 1) {
			// Tab-Klick
			int ty = py + 24;
			int tabW = (pw - 12) / ChatBoxPlus.CATEGORIES.length;
			if (my >= ty && my < ty + 14) {
				int idx = (int) ((mx - (px + 6)) / tabW);
				if (idx >= 0 && idx < ChatBoxPlus.CATEGORIES.length) {
					chatboxplus$cat = idx;
					chatboxplus$search = "";
				}
				cir.setReturnValue(true);
				return;
			}
			// Symbol-Klick
			List<ChatBoxPlus.SymbolEntry> list = ChatBoxPlus.querySymbols(chatboxplus$cat, chatboxplus$search);
			int gy = ty + 18, cols = 8, cell = 24, gx0 = px + 10;
			int maxShow = Math.min(list.size(), 40);
			for (int i = 0; i < maxShow; i++) {
				int cx = gx0 + (i % cols) * cell;
				int cy = gy + (i / cols) * 20;
				if (mx >= cx && mx < cx + cell - 2 && my >= cy && my < cy + 18) {
					String glyph = list.get(i).glyph();
					ChatBoxPlus.recordUsed(glyph);
					if (this.input != null) {
						this.input.insertText(glyph);
					}
					cir.setReturnValue(true);
					return;
				}
			}
			cir.setReturnValue(true);
		} else if (chatboxplus$popup == 2) {
			// Kategorie-Chips
			int cy0 = py + 24;
			int chipW = (pw - 12 - 9) / 4;
			for (int i = 0; i < ChatBoxPlus.GIF_CATEGORIES.length; i++) {
				int col = i % 4, row = i / 4;
				int cx = px + 6 + col * (chipW + 3);
				int cy = cy0 + row * 14;
				if (mx >= cx && mx < cx + chipW && my >= cy && my < cy + 12) {
					chatboxplus$gifCat = i;
					chatboxplus$search = "";
					chatboxplus$gifTyped = "";
					chatboxplus$gifScroll = 0;
					ChatBoxPlus.requestGifs(ChatBoxPlus.GIF_CATEGORIES[i][1]);
					cir.setReturnValue(true);
					return;
				}
			}
			List<ChatBoxPlus.GifItem> items = ChatBoxPlus.gifResults();
			int gy = cy0 + 30, cols = 3, cw = 78, ch = 44, gap = 4, gx0 = px + 6;
			int start = chatboxplus$gifScroll * cols;
			int end = Math.min(items.size(), start + 9);
			for (int idx = start; idx < end; idx++) {
				int slot = idx - start;
				int cx = gx0 + (slot % cols) * (cw + gap);
				int cy = gy + (slot / cols) * (ch + gap);
				if (mx >= cx && mx < cx + cw && my >= cy && my < cy + ch) {
					String url = items.get(idx).shareUrl;
					chatboxplus$popup = 0;
					if (ChatBoxPlusConfig.get().gifDirectSend) {
						this.handleChatInput(url, true);
						this.onClose();
					} else if (this.input != null) {
						String cur = this.input.getValue();
						this.input.insertText((cur.isEmpty() || cur.endsWith(" ")) ? url : " " + url);
					}
					cir.setReturnValue(true);
					return;
				}
			}
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
	private void chatboxplus$onScroll(double mx, double my, double sx, double sy, CallbackInfoReturnable<Boolean> cir) {
		if (chatboxplus$popup == 2) {
			int[] b = chatboxplus$popupBounds();
			if (mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3]) {
				int totalRows = (ChatBoxPlus.gifResults().size() + 2) / 3;
				int maxScroll = Math.max(0, totalRows - 3);
				chatboxplus$gifScroll = Math.max(0, Math.min(maxScroll, chatboxplus$gifScroll - (int) Math.signum(sy)));
				cir.setReturnValue(true);
			}
		}
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void chatboxplus$onKey(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (chatboxplus$popup == 0) return;
		int key = event.key();
		if (key == InputConstants.KEY_ESCAPE) {
			chatboxplus$popup = 0;
			cir.setReturnValue(true);
		} else if ((key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) && chatboxplus$popup == 2) {
			chatboxplus$gifTyped = chatboxplus$search;
			chatboxplus$gifScroll = 0;
			String q = chatboxplus$search.isEmpty() ? ChatBoxPlus.GIF_CATEGORIES[chatboxplus$gifCat][1] : chatboxplus$search;
			ChatBoxPlus.requestGifs(q);
			cir.setReturnValue(true);
		} else if (key == InputConstants.KEY_BACKSPACE && !chatboxplus$search.isEmpty()) {
			chatboxplus$search = chatboxplus$search.substring(0, chatboxplus$search.length() - 1);
			chatboxplus$gifSearchAt = System.currentTimeMillis();
			cir.setReturnValue(true);
		}
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (chatboxplus$popup != 0) {
			String s = event.codepointAsString();
			if (s != null && !s.isEmpty() && !Character.isISOControl(s.charAt(0)) && chatboxplus$search.length() < 28) {
				chatboxplus$search += s;
				chatboxplus$gifSearchAt = System.currentTimeMillis();
				return true;
			}
		}
		return super.charTyped(event);
	}
}
