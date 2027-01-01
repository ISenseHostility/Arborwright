package io.github.isensehostility.arborwright;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;

/** The preview of a tree. It's only an entity so that it gets drawn with the world, and no server ever has one. */
public class HologramEntity extends Entity {
	/** The tree to show, or null. */
	public TreeSite site;

	public HologramEntity(EntityType<? extends HologramEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	static EntityType<HologramEntity> type(String name) {
		return EntityType.Builder.<HologramEntity>of(HologramEntity::new, MobCategory.MISC).sized(0.1F, 0.1F).noSave().noSummon().fireImmune()
			.build(name);
	}

	@Override
	public void tick() {
	}

	/** Trees can be seen from far away, no matter how small this entity is. */
	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return true;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
	}
}
