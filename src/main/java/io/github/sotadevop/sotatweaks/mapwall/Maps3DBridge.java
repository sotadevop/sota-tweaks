package io.github.sotadevop.sotatweaks.mapwall;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.decoration.ItemFrame;

import java.lang.reflect.Method;

/**
 * Reads and writes 3D Maps' per-frame settings (2D/3D and the level the model starts at) without
 * depending on 3D Maps at compile time: it adds the interface {@code com.maps3d.map.FramedMapSettings}
 * to every item frame, and this calls its methods by name. Without 3D Maps nothing happens.
 */
final class Maps3DBridge {
	static final boolean INSTALLED = FabricLoader.getInstance().isModLoaded("maps3d");
	private static Class<?> settings;
	private static Method isRendering3D;
	private static Method getStartY;
	private static Method setRendering3D;
	private static Method setStartY;
	private static int minY;
	private static int maxY;

	static {
		if (INSTALLED) {
			try {
				settings = Class.forName("com.maps3d.map.FramedMapSettings");
				isRendering3D = settings.getMethod("maps3d$isRendering3D");
				getStartY = settings.getMethod("maps3d$getStartY");
				setRendering3D = settings.getMethod("maps3d$setRendering3D", boolean.class);
				setStartY = settings.getMethod("maps3d$setStartY", int.class);
				minY = settings.getField("MIN_START_Y").getInt(null);
				maxY = settings.getField("MAX_START_Y").getInt(null);
			} catch (ReflectiveOperationException | RuntimeException e) {
				settings = null;
				com.mojang.logging.LogUtils.getLogger().warn("[Sota Tweaks] 3D Maps is installed but changed its code ({}): "
						+ "the map wall's 3D settings are hidden until Sota Tweaks is updated", e.toString());
			}
		}
	}

	private Maps3DBridge() {
	}

	static MapWallPayloads.Maps3D read(ItemFrame frame) {
		if (settings == null || !settings.isInstance(frame)) {
			return MapWallPayloads.Maps3D.NONE;
		}
		try {
			return new MapWallPayloads.Maps3D(true, (boolean) isRendering3D.invoke(frame), (int) getStartY.invoke(frame), minY, maxY);
		} catch (ReflectiveOperationException | RuntimeException e) {
			return MapWallPayloads.Maps3D.NONE;
		}
	}

	static void write(ItemFrame frame, boolean rendering3D, int startY) {
		if (settings == null || !settings.isInstance(frame)) {
			return;
		}
		try {
			setRendering3D.invoke(frame, rendering3D);
			setStartY.invoke(frame, Math.clamp(startY, minY, maxY));
		} catch (ReflectiveOperationException | RuntimeException e) {
			// 3D Maps changed its methods: the wall still works, only without its settings.
		}
	}
}
