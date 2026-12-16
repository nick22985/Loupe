package com.nick22985.lib.update;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.util.ReleaseUtil;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
public final class ReleaseFeed {
	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
	private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(20);
	private static final Duration DOWNLOAD_TIMEOUT = Duration.ofMinutes(5);
	private static final int OK = 200;

	private final Supplier<String> url;
	private final String userAgent;
	private final HttpClient http = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).followRedirects(HttpClient.Redirect.NORMAL).build();

	public ReleaseFeed(Supplier<String> url, String userAgent) {
		this.url = url;
		this.userAgent = userAgent;
	}

	public List<Release> releases() throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(URI.create(this.url.get())).timeout(REQUEST_TIMEOUT).header("Accept", "application/vnd.github+json").header("User-Agent", this.userAgent).GET().build();
		HttpResponse<String> response = this.http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (response.statusCode() != OK) {
			throw new IOException("GitHub answered " + response.statusCode());
		}
		try {
			return ReleaseUtil.parse(response.body());
		} catch (JsonException e) {
			throw new IOException("Could not read the release list: " + e.getMessage(), e);
		}
	}

	public void download(ReleaseAsset asset, Path out) throws IOException, InterruptedException {
		HttpRequest request = HttpRequest.newBuilder(URI.create(asset.url())).timeout(DOWNLOAD_TIMEOUT).header("Accept", "application/octet-stream").header("User-Agent", this.userAgent).GET().build();
		HttpResponse<Path> response = this.http.send(request, HttpResponse.BodyHandlers.ofFile(out));
		if (response.statusCode() != OK) {
			throw new IOException("Downloading " + asset.name() + " failed with " + response.statusCode());
		}
	}
}
