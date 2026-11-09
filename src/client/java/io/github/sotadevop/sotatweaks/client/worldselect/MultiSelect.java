package io.github.sotadevop.sotatweaks.client.worldselect;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.world.level.storage.LevelSummary;

/**
 * The multi-select state of one world selection screen: whether select mode is on and which worlds
 * are ticked, by level id (the folder name, unique and stable across list reloads and searches).
 * Only worlds that are visible right now count (see {@link #targets}), so a search never hides a
 * ticked world that would then be deleted unseen.
 */
public final class MultiSelect {
	private final Set<String> checked = new LinkedHashSet<>();
	private boolean active;
	/** The world a Shift-click range starts from: the last one clicked. */
	private String anchor;

	public static boolean enabled() {
		return SotaTweaksConfig.get().worldSelect.enabled;
	}

	public boolean active() {
		return this.active && enabled();
	}

	public boolean isChecked(LevelSummary summary) {
		return this.active() && this.checked.contains(summary.getLevelId());
	}

	/** Select mode on or off; either way nothing is ticked afterwards. */
	public void setActive(boolean active) {
		this.active = active;
		this.checked.clear();
		this.anchor = null;
	}

	/**
	 * A click on a world. Outside select mode only Ctrl or Shift get here: they turn select mode on,
	 * starting from the world that was selected before (Ctrl ticks both, Shift the range between).
	 * In select mode a plain or Ctrl click toggles the world, Shift ticks the range from the last
	 * clicked world.
	 */
	public void click(List<LevelSummary> visible, LevelSummary clicked, LevelSummary previous, boolean shift) {
		if (!this.active) {
			this.setActive(true);
			this.anchor = previous != null && previous.canDelete() ? previous.getLevelId() : null;
			if (this.anchor != null && !shift) {
				this.checked.add(this.anchor);
			}
		}
		String id = clicked.getLevelId();
		int from = indexOf(visible, this.anchor);
		if (shift && from >= 0) {
			int to = indexOf(visible, id);
			for (int i = Math.min(from, to); i <= Math.max(from, to); i++) {
				if (visible.get(i).canDelete()) {
					this.checked.add(visible.get(i).getLevelId());
				}
			}
			return;
		}
		if (!this.checked.remove(id)) {
			this.checked.add(id);
		}
		this.anchor = id;
	}

	/** The ticked worlds that are visible and can be deleted, in list order. */
	public List<LevelSummary> targets(List<LevelSummary> visible) {
		List<LevelSummary> targets = new ArrayList<>();
		if (this.active()) {
			for (LevelSummary summary : visible) {
				if (summary.canDelete() && this.checked.contains(summary.getLevelId())) {
					targets.add(summary);
				}
			}
		}
		return targets;
	}

	/** The worlds the list shows right now, in order. */
	public static List<LevelSummary> visible(WorldSelectionList list) {
		List<LevelSummary> visible = new ArrayList<>();
		for (WorldSelectionList.Entry entry : list.children()) {
			if (entry instanceof WorldSelectionList.WorldListEntry world) {
				visible.add(world.getLevelSummary());
			}
		}
		return visible;
	}

	private static int indexOf(List<LevelSummary> visible, String id) {
		for (int i = 0; id != null && i < visible.size(); i++) {
			if (visible.get(i).getLevelId().equals(id)) {
				return i;
			}
		}
		return -1;
	}
}
