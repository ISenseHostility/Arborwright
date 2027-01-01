package io.github.isensehostility.arborwright.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.isensehostility.arborwright.HologramEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.util.LightCoordsUtil;

public class HologramRenderer extends EntityRenderer<HologramEntity, HologramRenderer.State> {
	public static class State extends EntityRenderState {
		private HologramMesh mesh;
	}

	public HologramRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(HologramEntity entity, State state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.mesh = HologramMesh.of(entity);
	}

	@Override
	protected boolean affectedByCulling(HologramEntity entity) {
		return false;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		HologramMesh mesh = state.mesh;
		if (mesh != null) {
			collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS), (pose, buffer) -> draw(mesh, pose, buffer));
		}
	}

	private static void draw(HologramMesh mesh, PoseStack.Pose pose, VertexConsumer buffer) {
		mesh.forEachCorner(pose.pose(), (x, y, z, u, v, color, side) -> buffer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ()));
	}
}
