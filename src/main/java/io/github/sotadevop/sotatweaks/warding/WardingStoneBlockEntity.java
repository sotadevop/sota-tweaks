package io.github.sotadevop.sotatweaks.warding;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Holds a Warding Stone's settings. They are copied to the item when the stone is broken (loot
 * table: copy_components) and back when it is placed, and sent to clients so the camouflage shows.
 */
public class WardingStoneBlockEntity extends BlockEntity {
	private static final String KEY = "settings";
	private WardSettings settings = WardSettings.DEFAULT;

	public WardingStoneBlockEntity(BlockPos pos, BlockState state) {
		super(WardingStone.BLOCK_ENTITY, pos, state);
	}

	public WardSettings settings() {
		return this.settings;
	}

	/** Server side: new settings from the screen; the level's list and the clients are updated. */
	public void setSettings(WardSettings settings) {
		this.settings = settings;
		this.setChanged();
		if (this.level instanceof ServerLevel serverLevel) {
			WardingStone.track(serverLevel, this.worldPosition, settings);
			BlockState state = this.getBlockState();
			serverLevel.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		WardSettings old = this.settings;
		this.settings = input.read(KEY, WardSettings.CODEC).orElse(WardSettings.DEFAULT);
		// On the client, a new camouflage needs the chunk section rebuilt.
		if (this.level != null && this.level.isClientSide() && !old.camouflage().equals(this.settings.camouflage())) {
			BlockState state = this.getBlockState();
			this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store(KEY, WardSettings.CODEC, this.settings);
	}

	@Override
	protected void applyImplicitComponents(DataComponentGetter components) {
		super.applyImplicitComponents(components);
		WardSettings fromItem = components.get(WardingStone.SETTINGS);
		if (fromItem != null) {
			this.settings = fromItem;
		}
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		components.set(WardingStone.SETTINGS, this.settings);
	}

	@Override
	public void removeComponentsFromTag(ValueOutput output) {
		super.removeComponentsFromTag(output);
		output.discard(KEY);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return this.saveCustomOnly(registries);
	}

	/** For the client's model: the camouflage block, or null for the stone's own look. */
	@Override
	public Object getRenderData() {
		return this.settings.camouflage().flatMap(BuiltInRegistries.BLOCK::getOptional).orElse(null);
	}
}
