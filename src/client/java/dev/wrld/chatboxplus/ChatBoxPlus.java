package dev.wrld.chatboxplus;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChatBoxPlus {
	public record SymbolEntry(String glyph, String name, String keywords, int category) {}

	public static final String[] CATEGORIES = {
		"Favorites", "Faces", "Hearts", "Gaming", "Symbols", "Arrows"
	};

	public static final String[][] GIF_CATEGORIES = {
		{"Trending", ""},
		{"Reactions", "reactions"},
		{"Funny", "funny"},
		{"Gaming", "gaming"},
		{"Minecraft", "minecraft"},
		{"Anime", "anime"},
		{"Memes", "memes"},
		{"GG", "gg win"}
	};

	// Full vanilla-safe emoji & symbol library
	public static final List<SymbolEntry> SYMBOLS = List.of(
		new SymbolEntry("☺", "Smile", "smile happy face grin", 1),
		new SymbolEntry("☻", "Smile Filled", "smile happy face", 1),
		new SymbolEntry("☹", "Sad", "sad frown face", 1),
		new SymbolEntry("ツ", "Shrug", "shrug tsu smile", 1),
		new SymbolEntry("ッ", "Small Smile", "smile katakana", 1),
		new SymbolEntry("シ", "Happy", "happy shi face", 1),
		new SymbolEntry("Ü", "Grin", "grin happy face", 1),
		new SymbolEntry("ت", "Cute Smile", "cute smile face", 1),
		new SymbolEntry("ಠ", "Disapproval", "stare look", 1),
		new SymbolEntry("ฅ", "Cat Paw", "cat paw cute", 1),
		new SymbolEntry("ω", "Cat Mouth", "cat uwu owo", 1),
		new SymbolEntry("◕", "Big Eye", "eye cute face", 1),
		new SymbolEntry("◔", "Side Eye", "eye look", 1),
		new SymbolEntry("☉", "Wide Eye", "eye sun", 1),
		new SymbolEntry("°", "Blush", "degree blush", 1),
		new SymbolEntry("¯", "Shrug Arm", "shrug", 1),
		new SymbolEntry("☃", "Snowman", "winter snow snowman", 1),
		new SymbolEntry("⛄", "Snowman 2", "winter snow", 1),
		new SymbolEntry("✌", "Peace Hand", "peace victory hand", 1),
		new SymbolEntry("✍", "Writing", "write pen hand", 1),
		new SymbolEntry("☝", "Point Up", "point up hand", 1),
		new SymbolEntry("☞", "Point Right", "point right hand", 1),
		new SymbolEntry("☜", "Point Left", "point left hand", 1),
		new SymbolEntry("☟", "Point Down", "point down hand", 1),

		new SymbolEntry("❤", "Heart", "heart love red", 2),
		new SymbolEntry("♥", "Heart Solid", "heart love card", 2),
		new SymbolEntry("♡", "Heart Outline", "heart love empty", 2),
		new SymbolEntry("❥", "Heart Tilted", "heart love", 2),
		new SymbolEntry("❣", "Heart Exclaim", "heart love bang", 2),
		new SymbolEntry("ღ", "Fancy Heart", "heart love cute", 2),
		new SymbolEntry("დ", "Swirl Heart", "heart love", 2),
		new SymbolEntry("✿", "Flower", "flower nature", 2),
		new SymbolEntry("❀", "Blossom", "flower nature", 2),
		new SymbolEntry("❁", "Star Flower", "flower star", 2),
		new SymbolEntry("✾", "Petal", "flower", 2),
		new SymbolEntry("❃", "Snowflower", "flower snow", 2),
		new SymbolEntry("☘", "Clover", "luck clover leaf", 2),
		new SymbolEntry("♫", "Music", "music note song", 2),
		new SymbolEntry("♪", "Note", "music note song", 2),
		new SymbolEntry("♬", "Notes", "music note song", 2),
		new SymbolEntry("♩", "Quarter Note", "music note", 2),
		new SymbolEntry("♭", "Flat", "music flat", 2),
		new SymbolEntry("♯", "Sharp", "music sharp", 2),
		new SymbolEntry("☀", "Sun", "sun day weather", 2),
		new SymbolEntry("☁", "Cloud", "cloud weather", 2),
		new SymbolEntry("☂", "Umbrella", "rain umbrella", 2),
		new SymbolEntry("❄", "Snowflake", "snow ice winter", 2),
		new SymbolEntry("☾", "Moon Left", "moon night", 2),
		new SymbolEntry("☽", "Moon Right", "moon night", 2),
		new SymbolEntry("☄", "Comet", "comet meteor", 2),

		new SymbolEntry("⚔", "Swords", "sword pvp fight battle", 3),
		new SymbolEntry("⛏", "Pickaxe", "pickaxe mine minecraft", 3),
		new SymbolEntry("⚒", "Tools", "hammer craft build", 3),
		new SymbolEntry("☠", "Skull", "skull kill death", 3),
		new SymbolEntry("⚡", "Lightning", "lightning speed fast", 3),
		new SymbolEntry("♛", "Crown", "crown king win", 3),
		new SymbolEntry("♕", "Crown Outline", "crown queen", 3),
		new SymbolEntry("♚", "King", "king chess", 3),
		new SymbolEntry("♔", "King Outline", "king chess", 3),
		new SymbolEntry("♜", "Rook", "rook tower chess", 3),
		new SymbolEntry("♞", "Knight", "knight horse chess", 3),
		new SymbolEntry("⚠", "Warning", "warning alert", 3),
		new SymbolEntry("☢", "Radioactive", "toxic danger", 3),
		new SymbolEntry("☣", "Biohazard", "biohazard toxic", 3),
		new SymbolEntry("⚓", "Anchor", "anchor pirate sea", 3),
		new SymbolEntry("⚙", "Gear", "gear settings tech", 3),
		new SymbolEntry("⚖", "Scale", "balance justice", 3),
		new SymbolEntry("⚗", "Potion", "potion brew alchemy", 3),
		new SymbolEntry("♠", "Spade", "spade card", 3),
		new SymbolEntry("♣", "Club", "club card", 3),
		new SymbolEntry("♦", "Diamond", "diamond card", 3),
		new SymbolEntry("⚀", "Dice 1", "dice roll game", 3),
		new SymbolEntry("⚂", "Dice 3", "dice roll game", 3),
		new SymbolEntry("⚅", "Dice 6", "dice roll win", 3),
		new SymbolEntry("✪", "Badge Star", "star badge rank", 3),
		new SymbolEntry("✴", "Spark", "spark boom star", 3),
		new SymbolEntry("☮", "Peace", "peace", 3),
		new SymbolEntry("☯", "Yin Yang", "yinyang balance", 3),

		new SymbolEntry("★", "Star", "star favorite", 4),
		new SymbolEntry("☆", "Star Outline", "star empty", 4),
		new SymbolEntry("✦", "Sparkle", "star sparkle", 4),
		new SymbolEntry("✧", "Sparkle Outline", "star sparkle", 4),
		new SymbolEntry("✩", "Star Light", "star", 4),
		new SymbolEntry("✫", "Star Bold", "star", 4),
		new SymbolEntry("✬", "Star Center", "star", 4),
		new SymbolEntry("✭", "Star Shadow", "star", 4),
		new SymbolEntry("✮", "Star Heavy", "star", 4),
		new SymbolEntry("✯", "Pinwheel Star", "star", 4),
		new SymbolEntry("✔", "Check", "check ok yes done", 4),
		new SymbolEntry("✓", "Check Thin", "check ok yes", 4),
		new SymbolEntry("✖", "Cross", "cross x no close", 4),
		new SymbolEntry("✘", "Cross Thin", "cross x no", 4),
		new SymbolEntry("✚", "Plus", "plus heal medic", 4),
		new SymbolEntry("•", "Bullet", "dot bullet", 4),
		new SymbolEntry("◦", "Hollow Dot", "dot circle", 4),
		new SymbolEntry("❖", "Diamond Deco", "diamond ornament", 4),
		new SymbolEntry("◆", "Diamond Solid", "diamond", 4),
		new SymbolEntry("◇", "Diamond Empty", "diamond", 4),
		new SymbolEntry("■", "Square", "square block", 4),
		new SymbolEntry("□", "Square Empty", "square block", 4),
		new SymbolEntry("●", "Circle", "circle dot", 4),
		new SymbolEntry("○", "Circle Empty", "circle ring", 4),
		new SymbolEntry("∞", "Infinity", "infinity forever", 4),
		new SymbolEntry("™", "Trademark", "tm brand", 4),
		new SymbolEntry("©", "Copyright", "copyright c", 4),
		new SymbolEntry("®", "Registered", "registered r", 4),
		new SymbolEntry("±", "Plus-Minus", "plus minus math", 4),
		new SymbolEntry("×", "Multiply", "multiply x", 4),
		new SymbolEntry("÷", "Divide", "divide math", 4),
		new SymbolEntry("≠", "Not Equal", "not equal math", 4),
		new SymbolEntry("≈", "Approx", "approx math", 4),
		new SymbolEntry("€", "Euro", "euro money", 4),
		new SymbolEntry("£", "Pound", "pound money", 4),
		new SymbolEntry("¥", "Yen", "yen money", 4),
		new SymbolEntry("«", "Quote Left", "quote left", 4),
		new SymbolEntry("»", "Quote Right", "quote right", 4),
		new SymbolEntry("※", "Note", "note reference", 4),
		new SymbolEntry("§", "Section", "section color", 4),
		new SymbolEntry("†", "Dagger", "dagger cross", 4),
		new SymbolEntry("‡", "Double Dagger", "dagger cross", 4),

		new SymbolEntry("➤", "Arrow Right", "arrow right", 5),
		new SymbolEntry("➜", "Arrow Bold", "arrow right", 5),
		new SymbolEntry("➔", "Arrow Wide", "arrow right", 5),
		new SymbolEntry("➝", "Arrow Triangle", "arrow right", 5),
		new SymbolEntry("→", "Right", "arrow right", 5),
		new SymbolEntry("←", "Left", "arrow left", 5),
		new SymbolEntry("↑", "Up", "arrow up", 5),
		new SymbolEntry("↓", "Down", "arrow down", 5),
		new SymbolEntry("↔", "Left-Right", "arrow both", 5),
		new SymbolEntry("↕", "Up-Down", "arrow both", 5),
		new SymbolEntry("⇒", "Double Right", "arrow double", 5),
		new SymbolEntry("⇐", "Double Left", "arrow double", 5),
		new SymbolEntry("⇑", "Double Up", "arrow double", 5),
		new SymbolEntry("⇓", "Double Down", "arrow double", 5),
		new SymbolEntry("↗", "Up-Right", "arrow diag", 5),
		new SymbolEntry("↘", "Down-Right", "arrow diag", 5),
		new SymbolEntry("↙", "Down-Left", "arrow diag", 5),
		new SymbolEntry("↖", "Up-Left", "arrow diag", 5),
		new SymbolEntry("↩", "Return", "arrow return back", 5),
		new SymbolEntry("↪", "Forward", "arrow forward", 5),
		new SymbolEntry("↻", "Refresh", "arrow reload loop", 5),
		new SymbolEntry("↺", "Undo", "arrow undo", 5),
		new SymbolEntry("⇄", "Swap", "arrow swap trade", 5),
		new SymbolEntry("▶", "Play", "play triangle right", 5),
		new SymbolEntry("◀", "Back", "triangle left", 5),
		new SymbolEntry("▲", "Up Tri", "triangle up", 5),
		new SymbolEntry("▼", "Down Tri", "triangle down", 5),
		new SymbolEntry("『", "Bracket L", "bracket deco", 5),
		new SymbolEntry("』", "Bracket R", "bracket deco", 5),
		new SymbolEntry("【", "Bold Bracket L", "bracket deco", 5),
		new SymbolEntry("】", "Bold Bracket R", "bracket deco", 5),
		new SymbolEntry("═", "Line Double", "line divider", 5),
		new SymbolEntry("─", "Line", "line divider", 5)
	);

	private static final LinkedList<String> FAVORITES = new LinkedList<>(List.of(
		"❤", "★", "✔", "✖", "⚔", "⛏", "☺", "⚡", "♛", "♫", "☀", "✦", "➤", "☠", "✿", "♥"
	));

	public static final class GifItem {
		public final String title;
		public final String shareUrl;
		public final String previewUrl;
		public volatile GifDecoder.DecodedMedia media;

		GifItem(String title, String shareUrl, String previewUrl) {
			this.title = title;
			this.shareUrl = shareUrl;
			this.previewUrl = previewUrl;
		}
	}

	public static final class InlineGif {
		public final String url;
		public volatile GifDecoder.DecodedMedia media;
		public final long addedAt = System.currentTimeMillis();

		InlineGif(String url) {
			this.url = url;
		}
	}

	private static final Pattern GIF_URL = Pattern.compile(
		"(?i)\\b(https?://(?:(?:media\\d*\\.|i\\.)?giphy\\.com/[^\\s]+|(?:media\\.|c\\.)?tenor\\.com/[^\\s]+|(?:i\\.imgur\\.com|cdn\\.discordapp\\.com|media\\.discordapp\\.net)/[^\\s]+\\.gif(?:\\?[^\\s]*)?))");
	private static final Pattern GIPHY_FALLBACK = Pattern.compile(
		"media\\d*\\.giphy\\.com/media/(?:v1\\.[^\"'\\\\\\s<>]+/)?([A-Za-z0-9]{8,24})/");

	private static final ExecutorService POOL = Executors.newFixedThreadPool(8, r -> {
		Thread t = new Thread(r, "chatboxplus-net");
		t.setDaemon(true);
		return t;
	});

	private static final HttpClient HTTP = HttpClient.newBuilder()
		.followRedirects(HttpClient.Redirect.NORMAL)
		.connectTimeout(Duration.ofSeconds(3))
		.build();

	private static volatile List<GifItem> gifResults = List.of();
	private static volatile boolean gifLoading;
	private static volatile String lastGifQuery = null;
	private static final List<InlineGif> INLINE_GIFS = new CopyOnWriteArrayList<>();

	private ChatBoxPlus() {}

	public static synchronized void recordUsed(String glyph) {
		FAVORITES.remove(glyph);
		FAVORITES.addFirst(glyph);
		while (FAVORITES.size() > 24) FAVORITES.removeLast();
	}

	public static List<SymbolEntry> querySymbols(int category, String search) {
		String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
		List<SymbolEntry> out = new ArrayList<>();
		if (!q.isEmpty()) {
			for (SymbolEntry e : SYMBOLS) {
				if (e.name.toLowerCase(Locale.ROOT).contains(q) || e.keywords.contains(q) || e.glyph.equals(q)) {
					out.add(e);
				}
			}
			return out;
		}
		if (category == 0) {
			List<String> favs;
			synchronized (ChatBoxPlus.class) {
				favs = new ArrayList<>(FAVORITES);
			}
			for (String g : favs) {
				for (SymbolEntry e : SYMBOLS) {
					if (e.glyph.equals(g)) {
						out.add(e);
						break;
					}
				}
			}
			return out;
		}
		for (SymbolEntry e : SYMBOLS) {
			if (e.category == category) out.add(e);
		}
		return out;
	}

	public static List<GifItem> gifResults() {
		return gifResults;
	}

	public static boolean gifLoading() {
		return gifLoading;
	}

	public static void requestGifs(String query) {
		String q = query == null ? "" : query.trim();
		if (q.equals(lastGifQuery) && (!gifResults.isEmpty() || gifLoading)) {
			return;
		}
		lastGifQuery = q;
		gifLoading = true;
		POOL.execute(() -> {
			try {
				List<GifItem> items = new ArrayList<>();
				LinkedHashSet<String> seen = new LinkedHashSet<>();
				ChatBoxPlusConfig cfg = ChatBoxPlusConfig.get();

				if (cfg.giphyApiKey != null && !cfg.giphyApiKey.isBlank()) {
					queryGiphyApi(q, cfg.giphyApiKey.trim(), items, seen);
				}
				if (items.size() < 12 && cfg.tenorApiKey != null && !cfg.tenorApiKey.isBlank()) {
					queryTenorApi(q, cfg.tenorApiKey.trim(), items, seen);
				}
				if (items.size() < 6) {
					queryGiphyFallback(q, items, seen);
				}

				gifResults = Collections.unmodifiableList(items);
				gifLoading = false;

				for (GifItem item : items) {
					POOL.execute(() -> {
						if (!q.equals(lastGifQuery)) return;
						GifDecoder.DecodedMedia cached = GifDecoder.getCached(item.previewUrl);
						if (cached != null) {
							item.media = cached;
							return;
						}
						byte[] bytes = fetchBytes(item.previewUrl, 1500 * 1024);
						if (bytes == null) bytes = fetchBytes(item.shareUrl, 2 * 1024 * 1024);
						if (bytes != null && q.equals(lastGifQuery)) {
							GifDecoder.DecodedMedia dm = GifDecoder.decode(bytes, 112, 72);
							if (dm != null) {
								GifDecoder.putCached(item.previewUrl, dm);
								item.media = dm;
							}
						}
					});
				}
			} catch (Throwable ignored) {
				gifLoading = false;
			}
		});
	}

	private static void queryGiphyApi(String q, String key, List<GifItem> out, LinkedHashSet<String> seen) {
		String url = q.isEmpty()
			? "https://api.giphy.com/v1/gifs/trending?api_key=" + enc(key) + "&limit=24&rating=pg-13"
			: "https://api.giphy.com/v1/gifs/search?api_key=" + enc(key) + "&q=" + enc(q) + "&limit=24&rating=pg-13";
		JsonObject root = fetchJson(url);
		if (root == null || !root.has("data") || !root.get("data").isJsonArray()) return;
		for (JsonElement el : root.getAsJsonArray("data")) {
			if (out.size() >= 24) break;
			if (!el.isJsonObject()) continue;
			JsonObject g = el.getAsJsonObject();
			JsonObject imgs = g.has("images") && g.get("images").isJsonObject() ? g.getAsJsonObject("images") : null;
			if (imgs == null) continue;
			String full = nestedStr(imgs, "original", "url");
			if (full.isEmpty()) full = str(g, "url");
			String thumb = nestedStr(imgs, "fixed_width_small", "url");
			if (thumb.isEmpty()) thumb = full;
			if (full.isEmpty() || !seen.add(full)) continue;
			String title = str(g, "title");
			out.add(new GifItem(title.isEmpty() ? (q.isEmpty() ? "Trending" : q) : title, full, thumb));
		}
	}

	private static void queryTenorApi(String q, String key, List<GifItem> out, LinkedHashSet<String> seen) {
		String url = q.isEmpty()
			? "https://tenor.googleapis.com/v2/featured?key=" + enc(key) + "&limit=24&media_filter=gif,tinygif"
			: "https://tenor.googleapis.com/v2/search?key=" + enc(key) + "&q=" + enc(q) + "&limit=24&media_filter=gif,tinygif";
		JsonObject root = fetchJson(url);
		if (root == null || !root.has("results") || !root.get("results").isJsonArray()) return;
		for (JsonElement el : root.getAsJsonArray("results")) {
			if (out.size() >= 24) break;
			if (!el.isJsonObject()) continue;
			JsonObject item = el.getAsJsonObject();
			String full = "";
			String thumb = "";
			if (item.has("media_formats") && item.get("media_formats").isJsonObject()) {
				JsonObject fmts = item.getAsJsonObject("media_formats");
				full = nestedStr(fmts, "gif", "url");
				thumb = nestedStr(fmts, "tinygif", "url");
			}
			if (full.isEmpty()) full = str(item, "itemurl");
			if (thumb.isEmpty()) thumb = full;
			if (full.isEmpty() || !seen.add(full)) continue;
			String title = str(item, "content_description");
			if (title.isEmpty()) title = str(item, "title");
			out.add(new GifItem(title.isEmpty() ? (q.isEmpty() ? "Trending" : q) : title, full, thumb));
		}
	}

	private static void queryGiphyFallback(String q, List<GifItem> out, LinkedHashSet<String> seen) {
		String pageUrl = q.isEmpty()
			? "https://giphy.com/trending-gifs"
			: "https://giphy.com/search/" + enc(q.replace(' ', '-'));
		String html = fetchHtml(pageUrl);
		if (html == null) return;
		html = html.replace("\\/", "/").replace("\\u002F", "/").replace("\\u002f", "/");
		Matcher m = GIPHY_FALLBACK.matcher(html);
		while (m.find() && out.size() < 36) {
			String id = m.group(1);
			String full = "https://media.giphy.com/media/" + id + "/giphy.gif";
			if (!seen.add(full)) continue;
			String thumb = "https://media.giphy.com/media/" + id + "/100w.gif";
			out.add(new GifItem(q.isEmpty() ? "Trending" : q, full, thumb));
		}
	}

	public static void onChat(String plain) {
		if (!ChatBoxPlusConfig.get().inlineGifs || plain == null || plain.isEmpty()) return;
		Matcher m = GIF_URL.matcher(plain);
		if (!m.find()) return;
		String url = m.group(1);
		InlineGif entry = new InlineGif(url);
		INLINE_GIFS.add(0, entry);
		while (INLINE_GIFS.size() > 3) {
			INLINE_GIFS.remove(INLINE_GIFS.size() - 1);
		}
		POOL.execute(() -> {
			GifDecoder.DecodedMedia cached = GifDecoder.getCached(url);
			if (cached != null) {
				entry.media = cached;
				return;
			}
			byte[] bytes = fetchBytes(url, 4 * 1024 * 1024);
			if (bytes != null) {
				GifDecoder.DecodedMedia dm = GifDecoder.decode(bytes, 256, 160);
				if (dm != null) {
					GifDecoder.putCached(url, dm);
					entry.media = dm;
				}
			}
		});
	}

	public static List<InlineGif> inlineGifs() {
		return INLINE_GIFS;
	}

	private static String enc(String s) {
		return URLEncoder.encode(s, StandardCharsets.UTF_8);
	}

	private static String str(JsonObject o, String key) {
		if (o == null || !o.has(key) || o.get(key).isJsonNull()) return "";
		try { return o.get(key).getAsString(); } catch (Exception e) { return ""; }
	}

	private static String nestedStr(JsonObject o, String objKey, String field) {
		if (o == null || !o.has(objKey) || !o.get(objKey).isJsonObject()) return "";
		return str(o.getAsJsonObject(objKey), field);
	}

	static String fetchHtml(String url) {
		try {
			HttpRequest req = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(8))
				.header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
				.header("Accept-Language", "en-US,en;q=0.9")
				.GET().build();
			HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
			if (res.statusCode() >= 200 && res.statusCode() < 300) return res.body();
		} catch (Throwable ignored) {
		}
		return null;
	}

	static byte[] fetchBytes(String url, int maxBytes) {
		try {
			HttpRequest req = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(7))
				.header("User-Agent", "ChatBoxPlus/1.1")
				.GET().build();
			HttpResponse<byte[]> res = HTTP.send(req, HttpResponse.BodyHandlers.ofByteArray());
			if (res.statusCode() >= 200 && res.statusCode() < 300 && res.body() != null && res.body().length <= maxBytes) {
				return res.body();
			}
		} catch (Throwable ignored) {
		}
		return null;
	}

	static JsonObject fetchJson(String url) {
		try {
			HttpRequest req = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(5))
				.header("User-Agent", "ChatBoxPlus/1.1")
				.header("Accept", "application/json")
				.GET().build();
			HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
			if (res.statusCode() >= 200 && res.statusCode() < 300 && res.body() != null) {
				JsonElement el = JsonParser.parseString(res.body());
				if (el.isJsonObject()) return el.getAsJsonObject();
			}
		} catch (Throwable ignored) {
		}
		return null;
	}
}
