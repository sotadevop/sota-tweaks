package io.github.sotadevop.sotatweaks.mixin.equipment;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import io.github.sotadevop.sotatweaks.equipment.Elytra;
import io.github.sotadevop.sotatweaks.equipment.ExtraSlot;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DeathProtection;
import net.minecraft.world.item.component.MobVisibility;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.stream.Stream;

/** Equipment Slots: gliding (elytra slot), mob detection (mob heads) and the totem slot. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	/** Entity event that plays the totem animation and sound on clients, as vanilla sends it. */
	private static final byte TOTEM_EVENT = 35;

	// ---- Elytra slot -------------------------------------------------------------------------

	/**
	 * In 26.3, canGlide checks every equipment slot for an item with the "glider" component. The
	 * elytra slot is not one of them, so it is added here, with the same conditions vanilla checks
	 * before looking at the equipment.
	 */
	@ModifyReturnValue(method = "canGlide", at = @At("RETURN"))
	private boolean sotatweaks$glideWithElytraSlot(boolean canGlide) {
		if (canGlide || !((Object) this instanceof Player player) || !Elytra.canGlideWith(player)) {
			return canGlide;
		}
		return !player.onGround() && !player.isPassenger() && !player.hasEffect(MobEffects.LEVITATION);
	}

	/**
	 * updateFallFlying picks one random gliding item every second and wears it by one point. The
	 * elytra slot takes part in that draw; when picked, it is worn here and the vanilla wear call
	 * below is skipped. If no vanilla slot glides, the list would be empty and vanilla's random pick
	 * would crash, so a placeholder slot is returned whose wear call is skipped.
	 */
	@WrapOperation(method = "updateFallFlying", at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;toList()Ljava/util/List;"))
	private List<EquipmentSlot> sotatweaks$includeElytraSlot(Stream<EquipmentSlot> stream, Operation<List<EquipmentSlot>> original,
			@Share("elytraSlotWorn") LocalBooleanRef elytraSlotWorn) {
		List<EquipmentSlot> slots = original.call(stream);
		if ((Object) this instanceof ServerPlayer player && Elytra.canGlideWith(player)
				&& (slots.isEmpty() || player.getRandom().nextInt(slots.size() + 1) == slots.size())) {
			Elytra.wear(player);
			elytraSlotWorn.set(true);
			return slots.isEmpty() ? List.of(EquipmentSlot.CHEST) : slots;
		}
		return slots;
	}

	@WrapOperation(method = "updateFallFlying", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"))
	private void sotatweaks$skipIfElytraSlotWorn(ItemStack stack, int amount, LivingEntity entity, EquipmentSlot slot,
			Operation<Void> original, @Share("elytraSlotWorn") LocalBooleanRef elytraSlotWorn) {
		if (!elytraSlotWorn.get()) {
			original.call(stack, amount, entity, slot);
		}
	}

	// ---- Headgear slot: mob heads --------------------------------------------------------------

	/**
	 * In 26.3, mob heads lower how far "their" mob spots you through the mob_visibility component,
	 * checked for each equipment slot. The headgear slot's item counts as worn on the head.
	 */
	@ModifyReturnValue(method = "getVisibilityPercent", at = @At("RETURN"))
	private double sotatweaks$headgearVisibility(double visibility, ServerLevel level, Entity looker) {
		if (looker == null || !((Object) this instanceof Player player)) {
			return visibility;
		}
		ItemStack headgear = ExtraSlot.HEADGEAR.getIfEnabled(player);
		MobVisibility mobVisibility = headgear.get(DataComponents.MOB_VISIBILITY);
		Equippable equippable = headgear.get(DataComponents.EQUIPPABLE);
		if (mobVisibility == null || equippable == null || equippable.slot() != EquipmentSlot.HEAD
				|| !mobVisibility.targetingEntityTypes().contains(looker.typeHolder())) {
			return visibility;
		}
		return Mth.clamp(visibility * mobVisibility.visibility(), 0.0, 10.0);
	}

	// ---- Totem slot ------------------------------------------------------------------------------

	/**
	 * A totem in the totem slot saves you before a totem held in a hand is touched. Does exactly
	 * what vanilla does with a held totem: statistic, advancement trigger, health 1, the totem's
	 * effects, and the animation for everyone nearby.
	 */
	@Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
	private void sotatweaks$totemSlot(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
		if (!((Object) this instanceof ServerPlayer player) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return;
		}
		ItemStack slotted = ExtraSlot.TOTEM.getIfEnabled(player);
		DeathProtection protection = slotted.get(DataComponents.DEATH_PROTECTION);
		if (protection == null) {
			return;
		}
		ItemStack used = slotted.copy();
		ExtraSlot.TOTEM.set(player, slotted.copyWithCount(slotted.getCount() - 1));

		player.awardStat(Stats.ITEM_USED.get(used.getItem()));
		CriteriaTriggers.USED_TOTEM.trigger(player, used);
		used.causeUseVibration(player, GameEvent.ITEM_INTERACT_FINISH);
		player.setHealth(1.0f);
		protection.applyEffects(used, player);
		player.level().broadcastEntityEvent(player, TOTEM_EVENT);
		cir.setReturnValue(true);
	}
}
