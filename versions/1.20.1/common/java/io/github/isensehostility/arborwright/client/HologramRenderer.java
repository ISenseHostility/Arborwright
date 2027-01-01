package io.github.isensehostility.arborwright.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.isensehostility.arborwright.HologramEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

public class HologramRenderer extends EntityRenderer<HologramEntity> {
	public HologramRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public ResourceLocation getTextureLocation(HologramEntity entity) {
		return TextureAtlas.LOCATION_BLOCKS;
	}

	@Override
	public boolean shouldRender(HologramEntity entity, Frustum frustum, double x, double y, double z) {
		return true;
	}

	@Override
	public void render(HologramEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
		HologramMesh mesh = HologramMesh.of(entity);
		if (mesh != null) {
			draw(mesh, poseStack.last(), buffers.getBuffer(RenderType.entityTranslucent(this.getTextureLocation(entity))));
		}
	}

	private static void draw(HologramMesh mesh, PoseStack.Pose pose, VertexConsumer buffer) {
		mesh.forEachCorner(pose.pose(), (x, y, z, u, v, color, side) -> buffer.vertex(pose.pose(), x, y, z).color(color).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
			.uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), side.getStepX(), side.getStepY(), side.getStepZ()).endVertex());
	}
}
