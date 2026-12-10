package pl.mediablocks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.Block;

/** Rysuje klatki filmu na froncie telewizora (czarne tło + obraz z zachowaniem proporcji). */
public class TvRenderer implements BlockEntityRenderer<MediaBlockEntity, BlockEntityRenderState> {
    // Prostokąt ekranu w pikselach modelu (1/16 bloku): x0, y0, x1, y1, z płaszczyzny frontu (ściana północna modelu)
    private static final float[] SMALL = {2.75F, 3.75F, 13.25F, 11.25F, 7.0F};
    private static final float[] LARGE = {0.75F, 3.75F, 15.25F, 15.25F, 7.0F};
    private static final float[] HUGE = {0.5F, 0.5F, 15.5F, 15.5F, 13.0F};

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        if (!(mc.level.getBlockEntity(state.blockPos) instanceof MediaBlockEntity be) || !be.isPlaying()) {
            return;
        }
        float[] rect = rectFor(state.blockState.getBlock());
        if (rect == null) {
            return;
        }
        WmSession session = ClientMedia.session(be);
        if (session == null || !session.prepare()) {
            return;
        }

        float x0 = rect[0] / 16.0F;
        float y0 = rect[1] / 16.0F;
        float x1 = rect[2] / 16.0F;
        float y1 = rect[3] / 16.0F;
        final float zBlack = (rect[4] - 0.1F) / 16.0F;
        final float zVideo = (rect[4] - 0.2F) / 16.0F;

        // dopasuj obraz do ekranu z zachowaniem proporcji (paski po bokach / u góry)
        float rw = x1 - x0;
        float rh = y1 - y0;
        float va = session.aspect();
        final float bx0 = x0;
        final float by0 = y0;
        final float bx1 = x1;
        final float by1 = y1;
        if (va > rw / rh) {
            float nh = rw / va;
            float cy = (y0 + y1) / 2.0F;
            y0 = cy - nh / 2.0F;
            y1 = cy + nh / 2.0F;
        } else {
            float nw = rh * va;
            float cx = (x0 + x1) / 2.0F;
            x0 = cx - nw / 2.0F;
            x1 = cx + nw / 2.0F;
        }
        final float vx0 = x0;
        final float vy0 = y0;
        final float vx1 = x1;
        final float vy1 = y1;

        int shade = Math.max(0, Math.min(255, Math.round(be.getBrightness() * 255.0F)));
        final int videoColor = 0xFF000000 | (shade << 16) | (shade << 8) | shade;

        Direction facing = state.blockState.getValue(MediaBlock.FACING);
        float blockstateY = (facing.toYRot() + 180.0F) % 360.0F; // tak jak "y" w blockstates

        Identifier videoTex = session.textureId();
        Identifier blackTex = ScreenTextures.black();

        poseStack.pushPose();
        poseStack.translate(0.5, 0.0, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(-blockstateY));
        poseStack.translate(-0.5, 0.0, -0.5);

        collector.submitCustomGeometry(poseStack, RenderTypes.armorCutoutNoCull(blackTex),
                (pose, vc) -> quad(vc, pose, bx0, by0, bx1, by1, zBlack, 0xFF000000));
        collector.submitCustomGeometry(poseStack, RenderTypes.armorCutoutNoCull(videoTex),
                (pose, vc) -> quad(vc, pose, vx0, vy0, vx1, vy1, zVideo, videoColor));

        poseStack.popPose();
    }

    private static float[] rectFor(Block block) {
        if (block == ModBlocks.SMALL_TV) {
            return SMALL;
        }
        if (block == ModBlocks.LARGE_TV) {
            return LARGE;
        }
        if (block == ModBlocks.HUGE_TV) {
            return HUGE;
        }
        return null;
    }

    /** Czworokąt zwrócony na północ (-Z). Patrząc od frontu większe X jest po lewej stronie ekranu. */
    private static void quad(VertexConsumer vc, PoseStack.Pose pose, float x0, float y0, float x1, float y1, float z, int color) {
        vertex(vc, pose, x1, y1, z, color, 0.0F, 0.0F);
        vertex(vc, pose, x0, y1, z, color, 1.0F, 0.0F);
        vertex(vc, pose, x0, y0, z, color, 1.0F, 1.0F);
        vertex(vc, pose, x1, y0, z, color, 0.0F, 1.0F);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, int color, float u, float v) {
        vc.addVertex(pose, x, y, z)
                .setColor(color)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 0.0F, -1.0F);
    }
}
