package pl.mediablocks.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import pl.mediablocks.MediaBlockEntity;

public class MediaNetworking {
    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(MediaUpdatePayload.TYPE, MediaUpdatePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(MediaUpdatePayload.TYPE, MediaUpdatePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(MediaUpdatePayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            ServerLevel level = player.level();
            if (player.distanceToSqr(Vec3.atCenterOf(payload.pos())) > 100.0) {
                return;
            }
            if (level.getBlockEntity(payload.pos()) instanceof MediaBlockEntity media) {
                media.updateMedia(payload.url(), payload.volume(), payload.brightness(), payload.playing());
                MediaUpdatePayload update = new MediaUpdatePayload(
                        payload.pos(), media.getYoutubeUrl(), media.getVolume(), media.getBrightness(), media.isPlaying());
                for (ServerPlayer viewer : PlayerLookup.tracking(level, payload.pos())) {
                    ServerPlayNetworking.send(viewer, update);
                }
                ServerPlayNetworking.send(player, update);
            }
        });
    }

    public record MediaUpdatePayload(BlockPos pos, String url, float volume, float brightness, boolean playing)
            implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<MediaUpdatePayload> TYPE =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("mediablocks", "media_update"));
        public static final StreamCodec<FriendlyByteBuf, MediaUpdatePayload> CODEC = StreamCodec.of(
                (buf, payload) -> {
                    buf.writeBlockPos(payload.pos);
                    buf.writeUtf(payload.url);
                    buf.writeFloat(payload.volume);
                    buf.writeFloat(payload.brightness);
                    buf.writeBoolean(payload.playing);
                },
                buf -> new MediaUpdatePayload(buf.readBlockPos(), buf.readUtf(512), buf.readFloat(), buf.readFloat(), buf.readBoolean()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
