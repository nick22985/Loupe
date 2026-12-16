package com.nick22985.lib.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nick22985.lib.json.JsonException;
import com.nick22985.lib.platform.ModFile;
import com.nick22985.lib.update.Release;
import com.nick22985.lib.update.UpdatePlan;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
class ReleaseUtilTest {
	private static final String FEED = """
		[
		  {"tag_name": "v1.2.0-beta.1", "name": "Loupe 1.2.0-beta.1", "prerelease": true, "draft": false, "body": "", "html_url": "https://example.com/b", "assets": []},
		  {"tag_name": "v1.3.0", "draft": true, "assets": []},
		  {"tag_name": "v1.1.0", "name": "Loupe 1.1.0", "prerelease": false, "draft": false, "body": "## Added\r\n- **Updates**\r\n\r\n", "html_url": "https://example.com/a", "assets": [
		    {"name": "nbteditor-1.1.0+26.3.jar", "size": 10, "digest": "sha256:abc", "browser_download_url": "https://example.com/n.jar"},
		    {"name": "nick22985lib-1.1.0+26.3.jar", "size": 5, "browser_download_url": "https://example.com/l.jar"}
		  ]}
		]
		""";

	@Test
	void readsReleasesAndSkipsDrafts() throws JsonException {
		List<Release> releases = ReleaseUtil.parse(FEED);
		assertEquals(2, releases.size());
		Release stable = releases.get(1);
		assertEquals("1.1.0", stable.version());
		assertEquals("abc", stable.asset("nbteditor-1.1.0+26.3.jar").sha256());
		assertNull(stable.asset("nick22985lib-1.1.0+26.3.jar").sha256());
		assertEquals(List.of("Added", "• Updates"), ReleaseUtil.notes(stable.notes()));
	}

	@Test
	void picksNewestAllowedRelease() throws JsonException {
		List<Release> releases = ReleaseUtil.parse(FEED);
		assertEquals("1.1.0", ReleaseUtil.latest(releases, "1.0.0", false).version());
		assertEquals("1.2.0-beta.1", ReleaseUtil.latest(releases, "1.0.0", true).version());
		assertNull(ReleaseUtil.latest(releases, "1.1.0", false));
	}

	@Test
	void plansMatchingJarsForTheGameVersion() throws JsonException {
		Release release = ReleaseUtil.latest(ReleaseUtil.parse(FEED), "1.0.0", false);
		Path mods = Path.of("mods");
		UpdatePlan plan = ReleaseUtil.plan(release, List.of(
			new ModFile("nbteditor", "1.0.0+26.3", mods.resolve("nbteditor-1.0.0+26.3.jar")),
			new ModFile("forensics", "1.0.0+26.3", mods.resolve("forensics-1.0.0+26.3.jar")),
			new ModFile("nick22985lib", "1.0.0+26.3", null),
			new ModFile("builder", "1.1.0+26.3", mods.resolve("builder-1.1.0+26.3.jar"))));
		assertEquals(1, plan.files().size());
		assertEquals(mods.resolve("nbteditor-1.1.0+26.3.jar"), plan.files().get(0).target());
		assertEquals(List.of("forensics"), plan.missing());
		assertTrue(plan.installable());
	}
}
