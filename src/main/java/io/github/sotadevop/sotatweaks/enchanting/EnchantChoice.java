package io.github.sotadevop.sotatweaks.enchanting;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Chosen enchanting: the rules, shared by the screen (to show what is possible) and the server (to
 * check a choice before applying it, so a modified client can't cheat).
 *
 * <ul>
 * <li>Every enchantment that fits the item can be chosen (no curses). A book takes any.</li>
 * <li>The bookshelves set the "power" of the table, like vanilla's top offer: 2 per shelf, at
 * least 8, at most 30. A level can be chosen if its level requirement fits that power.</li>
 * <li>The player needs vanilla's level requirement (the minimum cost, 1 to 30), and pays like
 * vanilla's three offers: level I 1 level + 1 lapis, II 2 + 2, III and up 3 + 3, plus 1 more level
 * for every enchantment the item already has.</li>
 * <li>One enchantment per visit; enchantments that can't go together stay blocked; an existing
 * enchantment can be raised to a higher level.</li>
 * </ul>
 */
public final class EnchantChoice {
	/** Button ids of the enchanting menu from here on mean a choice (vanilla uses 0 to 2). */
	public static final int BUTTON_BASE = 1000;
	private static final int LEVELS_PER_ID = 16;
	public static final int MAX_POWER = 30;
	private static final int MIN_POWER = 8;
	private static final int POWER_PER_SHELF = 2;

	/** Why a level can't be chosen right now, or OK. */
	public enum Status { OK, OWNED, SHELVES, INCOMPATIBLE, LEVELS, LAPIS }

	/** One enchantment that fits the item. */
	public record Option(Holder<Enchantment> enchantment, int currentLevel, boolean compatible) {
	}

	private EnchantChoice() {
	}

	public static int power(int shelves) {
		return Math.clamp((long) shelves * POWER_PER_SHELF, MIN_POWER, MAX_POWER);
	}

	public static Registry<Enchantment> registry(RegistryAccess access) {
		return access.lookupOrThrow(Registries.ENCHANTMENT);
	}

	/** Whether the item can go on the table at all: a book, or anything enchantable. */
	public static boolean enchantable(ItemStack stack) {
		return stack.is(Items.BOOK) || (!stack.isEmpty() && stack.has(DataComponents.ENCHANTABLE) && !stack.is(Items.ENCHANTED_BOOK));
	}

	/** The enchantments that fit the item, by name. */
	public static List<Option> options(ItemStack stack, RegistryAccess access) {
		List<Option> options = new ArrayList<>();
		if (!enchantable(stack)) {
			return options;
		}
		ItemEnchantments existing = EnchantmentHelper.getEnchantmentsForCrafting(stack);
		registry(access).listElements().forEach(holder -> {
			if (holder.is(EnchantmentTags.CURSE) || !(stack.is(Items.BOOK) || holder.value().canEnchant(stack))) {
				return;
			}
			Set<Holder<Enchantment>> others = new HashSet<>(existing.keySet());
			others.remove(holder);
			options.add(new Option(holder, existing.getLevel(holder), EnchantmentHelper.isEnchantmentCompatible(others, holder)));
		});
		options.sort(Comparator.comparing(option -> option.enchantment().value().description().getString()));
		return options;
	}

	/** Vanilla's level requirement for an enchantment level (its minimum cost), 1 to 30. */
	public static int requiredLevel(Holder<Enchantment> enchantment, int level) {
		return Math.clamp(enchantment.value().getMinCost(level), 1, MAX_POWER);
	}

	public static int lapisCost(int level) {
		return Math.min(level, 3);
	}

	/** Levels paid: like vanilla's offers, plus 1 for each enchantment already on the item. */
	public static int levelCost(ItemStack stack, int level) {
		int already = stack.is(Items.BOOK) ? 0 : EnchantmentHelper.getEnchantmentsForCrafting(stack).size();
		return Math.min(level, 3) + already;
	}

	/**
	 * Whether the shelves allow this level: its level requirement (capped at 30, so full shelves
	 * allow every maximum level, like Sharpness V whose vanilla minimum cost is 45) fits the power.
	 */
	public static boolean shelvesAllow(Holder<Enchantment> enchantment, int level, int power) {
		return level <= enchantment.value().getMaxLevel() && requiredLevel(enchantment, level) <= power;
	}

	/** What stands in the way of choosing this level, or OK. */
	public static Status status(Option option, int level, ItemStack stack, ItemStack lapis, Player player, int power) {
		if (level <= option.currentLevel()) {
			return Status.OWNED;
		}
		if (!option.compatible()) {
			return Status.INCOMPATIBLE;
		}
		if (!shelvesAllow(option.enchantment(), level, power)) {
			return Status.SHELVES;
		}
		if (player.hasInfiniteMaterials()) {
			return Status.OK;
		}
		int need = Math.max(requiredLevel(option.enchantment(), level), levelCost(stack, level));
		if (player.experienceLevel < need) {
			return Status.LEVELS;
		}
		return lapis.is(Items.LAPIS_LAZULI) && lapis.getCount() >= lapisCost(level) ? Status.OK : Status.LAPIS;
	}

	public static int buttonId(Registry<Enchantment> registry, Holder<Enchantment> enchantment, int level) {
		return BUTTON_BASE + registry.getId(enchantment.value()) * LEVELS_PER_ID + level;
	}

	public static int levelOf(int buttonId) {
		return (buttonId - BUTTON_BASE) % LEVELS_PER_ID;
	}

	public static int enchantmentIdOf(int buttonId) {
		return (buttonId - BUTTON_BASE) / LEVELS_PER_ID;
	}
}
