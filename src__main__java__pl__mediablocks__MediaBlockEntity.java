package pl.mediablocks;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

public class MediaBlockEntity extends BlockEntity {
    private String youtubeUrl = "";
    private float volume = 0.5F;
    private float brightness = 1.0F;
    private boolean playing = false;

    public MediaBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MEDIA_BLOCK_ENTITY, pos, state);
    }

    public String getYoutubeUrl() {
        return this.youtubeUrl;
    }

    public float getVolume() {
        return this.volume;
    }

    public float getBrightness() {
        return this.brightness;
    }

    public boolean isPlaying() {
        return this.playing;
    }

    public boolean isRadio() {
        return this.getBlockState().is(ModBlocks.RADIO);
    }

    /** Przyjmuje tylko linki http/https; brak schematu (np. "youtube.com/...") dostaje https://. */
    public static String sanitizeUrl(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim();
        if (s.length() > 512) {
            s = s.substring(0, 512);
        }
        if (s.isEmpty()) {
            return "";
        }
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c) || Character.isISOControl(c)) {
                return "";
            }
        }
        String lower = s.toLowerCase(Locale.ROOT);
        if (!lower.contains("://")) {
            s = "https://" + s;
            lower = s.toLowerCase(Locale.ROOT);
        }
        if (!(lower.startsWith("https://") || lower.startsWith("http://"))) {
            return "";
        }
        return s;
    }

    public void updateMedia(String url, float volume, float brightness, boolean playing) {
        this.youtubeUrl = sanitizeUrl(url);
        this.volume = Math.max(0.0F, Math.min(1.0F, volume));
        this.brightness = Math.max(0.1F, Math.min(1.0F, brightness));
        this.playing = playing;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            BlockState state = this.getBlockState();
            if (state.hasProperty(MediaBlock.ON) && state.getValue(MediaBlock.ON) != this.playing) {
                state = state.setValue(MediaBlock.ON, this.playing);
                this.level.setBlock(this.worldPosition, state, 3);
            }
            this.level.sendBlockUpdated(this.worldPosition, state, state, 3);
        }
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level != null && level.isClientSide()) {
            ClientMedia.track(this);
        }
    }

    // Dzięki temu gracze, którzy dopiero wchodzą w zasięg / na serwer, dostają link, głośność i stan.
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString("youtubeUrl", this.youtubeUrl);
        output.putFloat("volume", this.volume);
        output.putFloat("brightness", this.brightness);
        output.putBoolean("playing", this.playing);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.youtubeUrl = sanitizeUrl(input.getStringOr("youtubeUrl", ""));
        this.volume = Math.max(0.0F, Math.min(1.0F, input.getFloatOr("volume", 0.5F)));
        this.brightness = Math.max(0.1F, Math.min(1.0F, input.getFloatOr("brightness", 1.0F)));
        this.playing = input.getBooleanOr("playing", false);
    }
}
