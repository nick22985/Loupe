package com.nick22985.lib.util;

import com.nick22985.lib.data.AnimationFrame;
import com.nick22985.lib.data.TextureAnimation;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author nick22985 Created on 12/7/26 for NBT-Editor
 */
class TextureAnimationUtilTest {
	@Test
	void squareFramesByDefault() {
		TextureAnimation animation = TextureAnimationUtil.parse("{\"animation\":{\"frametime\":3}}", 16, 64);
		assertEquals(16, animation.frameWidth());
		assertEquals(4, animation.sheetFrames());
		assertEquals(List.of(new AnimationFrame(0, 3), new AnimationFrame(1, 3), new AnimationFrame(2, 3), new AnimationFrame(3, 3)), animation.frames());
		assertEquals(12, animation.totalTicks());
		assertFalse(animation.interpolate());
	}

	@Test
	void customOrderTimesAndSizes() {
		TextureAnimation animation = TextureAnimationUtil.parse("{\"animation\":{\"width\":8,\"height\":4,\"interpolate\":true,\"frames\":[2,{\"index\":0,\"time\":5},9,1]}}", 16, 8);
		assertEquals(4, animation.sheetFrames());
		assertEquals(2, animation.columns(16));
		assertEquals(List.of(new AnimationFrame(2, 1), new AnimationFrame(0, 5), new AnimationFrame(1, 1)), animation.frames());
		assertTrue(animation.interpolate());
	}

	@Test
	void widthOnlyKeepsTheFullHeight() {
		TextureAnimation animation = TextureAnimationUtil.parse("{\"animation\":{\"width\":4}}", 16, 8);
		assertEquals(8, animation.frameHeight());
		assertEquals(4, animation.sheetFrames());
	}

	@Test
	void stillWithoutAnimation() {
		assertFalse(TextureAnimationUtil.parse(null, 16, 16).animated());
		assertFalse(TextureAnimationUtil.parse("{\"texture\":{\"blur\":true}}", 16, 16).animated());
		assertFalse(TextureAnimationUtil.parse("{\"animation\":{\"width\":32}}", 16, 16).animated());
		assertTrue(TextureAnimationUtil.animated("{\"animation\":{}}"));
		assertFalse(TextureAnimationUtil.animated("{\"texture\":{}}"));
	}
}
