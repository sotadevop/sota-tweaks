package io.github.sotadevop.sotatweaks.mixin.enchanting;

import io.github.sotadevop.sotatweaks.SotaTweaks;
import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import io.github.sotadevop.sotatweaks.enchanting.EnchantChoice;
import io.github.sotadevop.sotatweaks.enchanting.EnchantingTable;
import io.github.sotadevop.sotatweaks.mixin.equipment.AbstractContainerMenuInvoker;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.EnchantingTableBlock;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;

/**
 * Chosen enchanting on the server: the table's power (from the bookshelves) is sent to the screen
 * through an extra data slot; vanilla's three random offers are switched off; and a choice arrives
 * as a menu button id (EnchantChoice.buttonId), is checked against the rules and then applied the
 * way vanilla applies an offer (levels, lapis, stats, advancement, sound).
 */
@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin implements EnchantingTable {
	@Shadow @Final private Container enchantSlots;
	@Shadow @Final private ContainerLevelAccess access;
	@Shadow @Final public int[] costs;
	@Shadow @Final public int[] enchantClue;
	@Shadow @Final public int[] levelClue;

	@Shadow
	public abstract void slotsChanged(Container container);

	@Unique
	private DataSlot sotatweaks$power;

	@Override
	public int sotatweaks$power() {
		return this.sotatweaks$power.get();
	}

	@Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
	private void sotatweaks$addPower(int id, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
		this.sotatweaks$power = ((AbstractContainerMenuInvoker) this).sotatweaks$addDataSlot(DataSlot.standalone());
		this.sotatweaks$power.set(EnchantChoice.power(0));
	}

	/** After vanilla rolled its offers: count the shelves, and hide the offers while the tweak is on. */
	@Inject(method = "slotsChanged", at = @At("TAIL"))
	private void sotatweaks$updatePower(Container container, CallbackInfo ci) {
		if (container != this.enchantSlots) {
			return;
		}
		this.access.execute((level, pos) -> {
			int shelves = 0;
			for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
				if (EnchantingTableBlock.isValidBookShelf(level, pos, offset)) {
					shelves++;
				}
			}
			this.sotatweaks$power.set(EnchantChoice.power(shelves));
		});
		if (SotaTweaksConfig.get().enchanting.enabled) {
			Arrays.fill(this.costs, 0);
			Arrays.fill(this.enchantClue, -1);
			Arrays.fill(this.levelClue, -1);
		}
	}

	@Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$chosenEnchant(Player player, int id, CallbackInfoReturnable<Boolean> cir) {
		if (!SotaTweaksConfig.get().enchanting.enabled) {
			return;
		}
		cir.setReturnValue(false); // Vanilla's random offers are off; only choices below count.
		if (id < EnchantChoice.BUTTON_BASE || !(player instanceof ServerPlayer serverPlayer)) {
			return;
		}
		Registry<Enchantment> registry = EnchantChoice.registry(player.level().registryAccess());
		Holder<Enchantment> enchantment = registry.get(EnchantChoice.enchantmentIdOf(id)).orElse(null);
		int level = EnchantChoice.levelOf(id);
		ItemStack stack = this.enchantSlots.getItem(0);
		ItemStack lapis = this.enchantSlots.getItem(1);
		if (enchantment == null || level < 1) {
			SotaTweaks.LOGGER.info("[enchanting] unknown choice {} from {}", id, player.getPlainTextName());
			return;
		}
		EnchantChoice.Option option = EnchantChoice.options(stack, player.level().registryAccess()).stream()
				.filter(o -> o.enchantment().equals(enchantment)).findFirst().orElse(null);
		EnchantChoice.Status status = option == null ? null : EnchantChoice.status(option, level, stack, lapis, player, this.sotatweaks$power.get());
		if (status != EnchantChoice.Status.OK) {
			SotaTweaks.LOGGER.info("[enchanting] {} can't take {} {}: {}", player.getPlainTextName(), enchantment.getRegisteredName(), level,
					option == null ? "doesn't fit the item" : status);
			return;
		}
		int levelCost = EnchantChoice.levelCost(stack, level);
		ItemStack result = stack.is(Items.BOOK) ? stack.transmuteCopy(Items.ENCHANTED_BOOK) : stack;
		EnchantmentHelper.updateEnchantments(result, enchantments -> enchantments.set(enchantment, level));
		if (result != stack) {
			this.enchantSlots.setItem(0, result);
		}
		player.onEnchantmentPerformed(result, levelCost);
		if (!player.hasInfiniteMaterials()) {
			lapis.consume(EnchantChoice.lapisCost(level), player);
		}
		player.awardStat(Stats.ENCHANT_ITEM);
		CriteriaTriggers.ENCHANTED_ITEM.trigger(serverPlayer, result, levelCost);
		this.enchantSlots.setChanged(); // runs slotsChanged, which sends the new item and power
		this.access.execute((world, pos) -> world.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS,
				1.0f, world.getRandom().nextFloat() * 0.1f + 0.9f));
		cir.setReturnValue(true);
	}
}
