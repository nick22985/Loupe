package com.nick22985.lib.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * @author nick22985 Created on 12/16/26 for NBT-Editor
 */
class VersionUtilTest {
	@Test
	void splitsBuildMetadata() {
		assertEquals("1.0.0-alpha.1", VersionUtil.base("1.0.0-alpha.1+26.3"));
		assertEquals("26.3", VersionUtil.build("1.0.0-alpha.1+26.3"));
		assertEquals("1.2.0", VersionUtil.base("v1.2.0"));
		assertEquals("", VersionUtil.build("1.2.0"));
	}

	@Test
	void ordersLikeSemver() {
		assertTrue(VersionUtil.newer("1.0.0", "1.0.0-alpha.1"));
		assertTrue(VersionUtil.newer("1.0.0-beta", "1.0.0-alpha.9"));
		assertTrue(VersionUtil.newer("1.0.0-alpha.10", "1.0.0-alpha.2"));
		assertTrue(VersionUtil.newer("1.0.0-alpha.1.1", "1.0.0-alpha.1"));
		assertTrue(VersionUtil.newer("1.10.0", "1.9.3"));
		assertTrue(VersionUtil.newer("v2.0.0", "1.9.9+26.3"));
		assertFalse(VersionUtil.newer("1.0.0+1.21.4", "1.0.0+26.3"));
		assertFalse(VersionUtil.newer("1.0", "1.0.0"));
		assertFalse(VersionUtil.newer("1.0.0-rc.1", "1.0.0"));
	}

	@Test
	void spotsPrereleases() {
		assertTrue(VersionUtil.prerelease("1.0.0-alpha.1+26.3"));
		assertFalse(VersionUtil.prerelease("1.0.0+26.3-snapshot"));
	}
}
