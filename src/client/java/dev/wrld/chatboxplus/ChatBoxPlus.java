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
		"Favorites", "Faces", "Hearts", "Gaming"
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

	// Curated vanilla-safe symbols (clean, compact list)
	public static final List<SymbolEntry> SYMBOLS = List.of(
		new SymbolEntry("☺", "Smile", "smile happy face", 1),
		new SymbolEntry("☻", "Smile Filled", "smile happy face", 1),
		new SymbolEntry("☹", "Sad", "sad frown face", 1),
		new SymbolEntry("ツ", "Shrug", "shrug tsu smile", 1),
		new SymbolEntry("✌", "Peace", "peace victory hand", 1),
		new SymbolEntry("☃", "Snowman", "winter snow snowman", 1),
		new SymbolEntry("★", "Star", "star favorite", 1),
		new SymbolEntry("✦", "Sparkle", "star sparkle", 1),

		new SymbolEntry("❤", "Heart", "heart love red", 2),
		new SymbolEntry("♥", "Heart Solid", "heart love", 2),
		new SymbolEntry("♡", "Heart Outline", "heart love", 2),
		new SymbolEntry("✿", "Flower", "flower nature", 2),
		new SymbolEntry("♫", "Music", "music note song", 2),
		new SymbolEntry("♪", "Note", "music note", 2),
		new SymbolEntry("☀", "Sun", "sun day weather", 2),
		new SymbolEntry("❄", "Snowflake", "snow ice winter", 2),

		new SymbolEntry("⚔", "Swords", "sword pvp fight", 3),
		new SymbolEntry("⛏", "Pickaxe", "pickaxe mine minecraft", 3),
		new SymbolEntry("☠", "Skull", "skull kill death", 3),
		new SymbolEntry("⚡", "Lightning", "lightning speed fast", 3),
		new SymbolEntry("♛", "Crown", "crown king win", 3),
		new SymbolEntry("⚠", "Warning", "warning alert", 3),
		new SymbolEntry("✔", "Check", "check ok yes done", 3),
		new SymbolEntry("✖", "Cross", "cross x no close", 3),
		new SymbolEntry("→", "Arrow Right", "arrow right", 3),
		new SymbolEntry("←", "Arrow Left", "arrow left", 3),
		new SymbolEntry("↑", "Arrow Up", "arrow up", 3),
		new SymbolEntry("↓", "Arrow Down", "arrow down", 3),
		new SymbolEntry("▶", "Play", "play triangle", 3),
		new SymbolEntry("∞", "Infinity", "infinity forever", 3),
		new SymbolEntry("♦", "Diamond", "diamond card", 3),
		new SymbolEntry("✪", "Badge Star", "star badge rank", 3)
	);

	private static final LinkedList<String> FAVORITES = new LinkedList<>(List.of(
		"❤", "★", "✔", "✖", "⚔", "⛏", "☺", "⚡", "♛", "♫", "☀", "✦"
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
		Matcher m = GIPHY_FALLBACK.matcher(html);
		while (m.find() && out.size() < 24) {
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
