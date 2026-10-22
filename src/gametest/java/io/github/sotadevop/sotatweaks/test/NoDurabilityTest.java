package io.github.sotadevop.sotatweaks.test;

import io.github.sotadevop.sotatweaks.SotaTweaksConfig;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Field;

/**
 * Runs in a real server world (CI: runGameTest) and checks that wear is blocked, repairs still work,
 * the toggle restores vanilla wear and the hunger setting scales exhaustion. Not part of the mod jar.
 *
 * <p>The tests change the shared settings and put them back, so they must not run at the same time:
 * all are in one batch and each restores the defaults in a finally block.
 */
public class NoDurabilityTest {
	private static void defaults() {
		SotaTweaksConfig.get().noDurability.enabled = true;
		SotaTweaksConfig.get().hunger.enabled = true;
		SotaTweaksConfig.get().hunger.percent = 100;
	}

	private static Zombie zombieWith(GameTestHelper helper, EquipmentSlot slot, ItemStack stack) {
		Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, 1, 2, 1);
		zombie.setItemSlot(slot, stack);
		return zombie;
	}

	@GameTest
	public void toolDoesNotWear(GameTestHelper helper) {
		defaults();
		ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		Zombie zombie = zombieWith(helper, EquipmentSlot.MAINHAND, pickaxe);

		pickaxe.hurtAndBreak(5000, zombie, EquipmentSlot.MAINHAND);

		helper.assertValueEqual(pickaxe.getDamageValue(), 0, "pickaxe damage");
		helper.assertTrue(!pickaxe.isEmpty(), "pickaxe should not break");
		helper.succeed();
	}

	@GameTest
	public void armorDoesNotWear(GameTestHelper helper) {
		defaults();
		Zombie zombie = zombieWith(helper, EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));

		DamageSource hit = helper.getLevel().damageSources().generic();
		zombie.hurtArmor(hit, 10_000f);

		helper.assertValueEqual(zombie.getItemBySlot(EquipmentSlot.CHEST).getDamageValue(), 0, "chestplate damage");
		helper.succeed();
	}

	@GameTest
	public void elytraDoesNotWear(GameTestHelper helper) {
		defaults();
		ItemStack elytra = new ItemStack(Items.ELYTRA);
		Zombie zombie = zombieWith(helper, EquipmentSlot.CHEST, elytra);

		elytra.hurtAndBreak(1000, zombie, EquipmentSlot.CHEST);

		helper.assertValueEqual(elytra.getDamageValue(), 0, "elytra damage");
		helper.succeed();
	}

	/** An item that is already damaged keeps its damage, does not wear further and can be repaired. */
	@GameTest
	public void existingDamageStaysAndRepairWorks(GameTestHelper helper) {
		defaults();
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		sword.setDamageValue(100);
		Zombie zombie = zombieWith(helper, EquipmentSlot.MAINHAND, sword);

		sword.hurtAndBreak(50, zombie, EquipmentSlot.MAINHAND);
		helper.assertValueEqual(sword.getDamageValue(), 100, "sword damage after use");

		sword.setDamageValue(0);
		helper.assertValueEqual(sword.getDamageValue(), 0, "sword damage after repair");
		helper.succeed();
	}

	/** With the toggle off, items wear like in vanilla. */
	@GameTest
	public void toggleOffRestoresWear(GameTestHelper helper) {
		try {
			defaults();
			SotaTweaksConfig.get().noDurability.enabled = false;
			ItemStack shovel = new ItemStack(Items.IRON_SHOVEL);
			Zombie zombie = zombieWith(helper, EquipmentSlot.MAINHAND, shovel);

			shovel.hurtAndBreak(10, zombie, EquipmentSlot.MAINHAND);

			helper.assertValueEqual(shovel.getDamageValue(), 10, "shovel damage with the toggle off");
		} finally {
			defaults();
		}
		helper.succeed();
	}

	/** Hunger's own switch restores vanilla hunger whatever the slider says, and doesn't touch wear. */
	@GameTest
	public void hungerSwitchOffRestoresVanilla(GameTestHelper helper) {
		try {
			defaults();
			SotaTweaksConfig.get().hunger.percent = 0;
			SotaTweaksConfig.get().hunger.enabled = false;
			helper.assertValueEqual(exhaustionAfter(4.0f), 4.0f, "exhaustion with the hunger tweak off");

			ItemStack hoe = new ItemStack(Items.IRON_HOE);
			Zombie zombie = zombieWith(helper, EquipmentSlot.MAINHAND, hoe);
			hoe.hurtAndBreak(7, zombie, EquipmentSlot.MAINHAND);
			helper.assertValueEqual(hoe.getDamageValue(), 0, "hoe damage: No Durability is still on");
		} finally {
			defaults();
		}
		helper.succeed();
	}

	/** No Durability switched off doesn't change hunger anymore. */
	@GameTest
	public void durabilityOffKeepsHungerSetting(GameTestHelper helper) {
		try {
			defaults();
			SotaTweaksConfig.get().noDurability.enabled = false;
			SotaTweaksConfig.get().hunger.percent = 25;
			helper.assertValueEqual(exhaustionAfter(4.0f), 1.0f, "exhaustion at 25% with No Durability off");
		} finally {
			defaults();
		}
		helper.succeed();
	}

	@GameTest
	public void hungerScales(GameTestHelper helper) {
		try {
			defaults();
			helper.assertValueEqual(exhaustionAfter(4.0f), 4.0f, "exhaustion at 100%");

			SotaTweaksConfig.get().hunger.percent = 25;
			helper.assertValueEqual(exhaustionAfter(4.0f), 1.0f, "exhaustion at 25%");

			SotaTweaksConfig.get().hunger.percent = 0;
			helper.assertValueEqual(exhaustionAfter(4.0f), 0.0f, "exhaustion at 0%");
		} finally {
			defaults();
		}
		helper.succeed();
	}

	/** FoodData has no getter for exhaustion, so the test reads the private field directly. */
	private static float exhaustionAfter(float amount) {
		FoodData food = new FoodData();
		food.addExhaustion(amount);
		try {
			Field field = FoodData.class.getDeclaredField("exhaustionLevel");
			field.setAccessible(true);
			return field.getFloat(food);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
