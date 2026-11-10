package io.github.sotadevop.sotatweaks.client.worldselect;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import org.slf4j.Logger;

/**
 * Deletes worlds exactly like vanilla's Delete button does ({@code WorldListEntry.doDeleteWorld}):
 * open the level's storage access, {@code deleteLevel()}, close. Mods that hook that call keep
 * working; Delete Worlds To Trash, for example, moves the folder to the recycle bin there instead,
 * and keeps the world (with a toast) if that fails, it never falls back to deleting for good.
 */
public final class WorldDeletion {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final int NAMES_SHOWN = 5;

	private WorldDeletion() {
	}

	public static void delete(Minecraft minecraft, List<LevelSummary> worlds) {
		LevelStorageSource source = minecraft.getLevelSource();
		for (LevelSummary world : worlds) {
			String id = world.getLevelId();
			try (LevelStorageSource.LevelStorageAccess access = source.createAccess(id)) {
				access.deleteLevel();
			} catch (IOException e) {
				SystemToast.onWorldDeleteFailure(minecraft, id);
				LOGGER.error("Failed to delete world {}", id, e);
			}
		}
	}

	/** The confirmation text: which worlds, and whether they go to the trash or are lost. */
	public static Component message(List<LevelSummary> worlds) {
		StringBuilder names = new StringBuilder();
		int shown = Math.min(NAMES_SHOWN, worlds.size());
		for (int i = 0; i < shown; i++) {
			names.append(i == 0 ? "" : ", ").append('\'').append(worlds.get(i).getLevelName()).append('\'');
		}
		MutableComponent list = Component.literal(names.toString());
		if (worlds.size() > shown) {
			list = Component.translatable("sotatweaks.worldselect.more", names.toString(), worlds.size() - shown);
		}
		String key = !trashSupported() ? "sotatweaks.worldselect.warning"
				: System.getProperty("os.name", "").startsWith("Windows") ? "sotatweaks.worldselect.recycle_bin"
				: "sotatweaks.worldselect.trash";
		return Component.translatable(key, list);
	}

	/**
	 * Whether Delete Worlds To Trash is installed and works on this system. Asked through its own
	 * check, so the text matches what it will do: without trash support it lets vanilla delete.
	 */
	private static boolean trashSupported() {
		if (!FabricLoader.getInstance().isModLoaded("deleteworldstotrash")) {
			return false;
		}
		try {
			Class<?> handler = Class.forName("fuzs.deleteworldstotrash.common.client.handler.WorldTrashHandler");
			return (boolean) handler.getMethod("isTrashSupported").invoke(null);
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			if (!trashWarned) {
				trashWarned = true;
				LOGGER.warn("[Sota Tweaks] Delete Worlds To Trash is installed but changed its code ({}): "
						+ "the delete confirmation uses the generic text", e.toString());
			}
			return false;
		}
	}

	private static boolean trashWarned;
}
