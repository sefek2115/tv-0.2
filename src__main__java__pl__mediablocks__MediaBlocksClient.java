package pl.mediablocks;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import pl.mediablocks.network.MediaNetworking;

public class MediaBlocksClient implements ClientModInitializer {
    @Override
    @SuppressWarnings("deprecation")
    public void onInitializeClient() {
        // Odbiór zmian z serwera (link / głośność / jasność / włączenie)
        ClientPlayNetworking.registerGlobalReceiver(MediaNetworking.MediaUpdatePayload.TYPE, (payload, context) -> {
            Minecraft mc = context.client();
            mc.execute(() -> {
                if (mc.level != null && mc.level.getBlockEntity(payload.pos()) instanceof MediaBlockEntity media) {
                    media.updateMedia(payload.url(), payload.volume(), payload.brightness(), payload.playing());
                }
            });
        });

        // Prawy klik na telewizor / radio otwiera ekran ustawień
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!level.isClientSide()) {
                return InteractionResult.PASS;
            }
            if (hand == InteractionHand.MAIN_HAND && !player.isShiftKeyDown()
                    && level.getBlockEntity(hit.getBlockPos()) instanceof MediaBlockEntity media) {
                Minecraft.getInstance().setScreen(new MediaScreen(media));
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        // Obraz na ekranach telewizorów
        BlockEntityRendererRegistry.<MediaBlockEntity, BlockEntityRenderState>register(
                ModBlockEntities.MEDIA_BLOCK_ENTITY, ctx -> new TvRenderer());

        // Odtwarzanie (WaterMedia) - sesje startują / kończą się w zależności od odległości i stanu bloku
        ClientTickEvents.END_CLIENT_TICK.register(ClientMedia::tick);
    }
}
