package com.nick22985.lib.fabric.util;

import com.nick22985.lib.platform.CameraView;
import com.nick22985.lib.platform.Position;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * @author nick22985 Created on 12/2/26 for NBT-Editor
 */
public final class McCameraUtil {
	private McCameraUtil() {
	}

	public static Camera main() {
		//? if >=26.2 {
		return Minecraft.getInstance().gameRenderer.mainCamera();
		//?} else
		//return Minecraft.getInstance().gameRenderer.getMainCamera();
	}

	public static Vec3 position(Camera camera) {
		//? if >=1.21.11 {
		return camera.position();
		//?} else
		//return camera.getPosition();
	}

	public static float yaw(Camera camera) {
		//? if >=1.21.11 {
		return camera.yRot();
		//?} else
		//return camera.getYRot();
	}

	public static float pitch(Camera camera) {
		//? if >=1.21.11 {
		return camera.xRot();
		//?} else
		//return camera.getXRot();
	}

	public static CameraView view(Camera camera) {
		Vec3 pos = position(camera);
		float yaw = yaw(camera);
		float pitch = pitch(camera);
		double yawRad = Math.toRadians(yaw);
		double pitchRad = Math.toRadians(pitch);
		double cos = Math.cos(pitchRad);
		Position look = new Position(-Math.sin(yawRad) * cos, -Math.sin(pitchRad), Math.cos(yawRad) * cos);
		return new CameraView(new Position(pos.x, pos.y, pos.z), look, yaw, pitch);
	}
}
