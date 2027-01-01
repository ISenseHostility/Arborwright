package io.github.isensehostility.arborwright;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The preview of a tree. It's only an entity so that it gets drawn with the world, and no server ever has one. */
public class HologramEntity extends Entity {
	/** The tree to show, or null. */
	public TreeSite site;

	public HologramEntity(EntityType<? extends HologramEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	static EntityType<HologramEntity> type(String name) {
		return EntityType.Builder.<HologramEntity>of(HologramEntity::new, MobCategory.MISC).sized(0.1F, 0.1F).noSave().noSummon().noLootTable().fireImmune()
			.build(ResourceKey.create(Registries.ENTITY_TYPE, Compat.id(name)));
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
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
