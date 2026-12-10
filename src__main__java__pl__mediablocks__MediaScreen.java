package pl.mediablocks;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import pl.mediablocks.network.MediaNetworking;

public class MediaScreen extends Screen {
    private final MediaBlockEntity media;
    private final boolean isRadio;
    private EditBox urlBox;
    private Button playButton;
    private Button volumeLabel;
    private Button brightnessLabel;
    private boolean playing;
    private int volume;
    private int brightness;

    public MediaScreen(MediaBlockEntity media) {
        super(media.getBlockState().getBlock().getName());
        this.media = media;
        this.isRadio = media.getBlockState().is(ModBlocks.RADIO);
        this.playing = media.isPlaying();
        this.volume = Math.round(media.getVolume() * 100.0F);
        this.brightness = Math.round(media.getBrightness() * 100.0F);
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 110;
        int y = this.height / 2 - (this.isRadio ? 60 : 82);
        int titleWidth = this.font.width(this.title);
        this.addRenderableWidget(new StringWidget(this.width / 2 - titleWidth / 2, y, titleWidth, 12, this.title, this.font));
        y += 20;
        this.addRenderableWidget(new StringWidget(left, y, 220, 12, Component.translatable("gui.mediablocks.url_label"), this.font));
        y += 14;
        this.urlBox = new EditBox(this.font, left, y, 220, 20, Component.translatable("gui.mediablocks.url_label"));
        this.urlBox.setMaxLength(512);
        this.urlBox.setHint(Component.translatable("gui.mediablocks.url_hint"));
        this.urlBox.setValue(this.media.getYoutubeUrl());
        this.addRenderableWidget(this.urlBox);
        this.setInitialFocus(this.urlBox);
        y += 24;
        this.addRenderableWidget(new StringWidget(left, y, 220, 12,
                Component.translatable("gui.mediablocks.url_example").withStyle(ChatFormatting.GRAY), this.font));
        y += 20;
        this.addRenderableWidget(Button.builder(Component.literal("-"), b -> this.changeVolume(-10)).bounds(left, y, 30, 20).build());
        this.volumeLabel = Button.builder(this.volumeText(), b -> {}).bounds(left + 34, y, 152, 20).build();
        this.volumeLabel.active = false;
        this.addRenderableWidget(this.volumeLabel);
        this.addRenderableWidget(Button.builder(Component.literal("+"), b -> this.changeVolume(10)).bounds(left + 220 - 30, y, 30, 20).build());
        y += 24;
        if (!this.isRadio) {
            this.addRenderableWidget(Button.builder(Component.literal("-"), b -> this.changeBrightness(-10)).bounds(left, y, 30, 20).build());
            this.brightnessLabel = Button.builder(this.brightnessText(), b -> {}).bounds(left + 34, y, 152, 20).build();
            this.brightnessLabel.active = false;
            this.addRenderableWidget(this.brightnessLabel);
            this.addRenderableWidget(Button.builder(Component.literal("+"), b -> this.changeBrightness(10)).bounds(left + 220 - 30, y, 30, 20).build());
            y += 24;
        }
        this.playButton = Button.builder(this.playText(), btn -> {
            this.playing = !this.playing;
            btn.setMessage(this.playText());
        }).bounds(left, y, 220, 20).build();
        this.addRenderableWidget(this.playButton);
        y += 24;
        this.addRenderableWidget(Button.builder(Component.translatable("gui.mediablocks.save"), btn -> this.sendUpdate())
                .bounds(left, y, 108, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.mediablocks.cancel"), btn -> Minecraft.getInstance().setScreen(null))
                .bounds(left + 110 + 2, y, 108, 20).build());
    }

    private Component playText() {
        return Component.translatable(this.playing ? "gui.mediablocks.stop" : "gui.mediablocks.play");
    }

    private Component volumeText() {
        return Component.translatable("gui.mediablocks.volume", this.volume);
    }

    private Component brightnessText() {
        return Component.translatable("gui.mediablocks.brightness", this.brightness);
    }

    private void changeVolume(int delta) {
        this.volume = Math.max(0, Math.min(100, this.volume + delta));
        this.volumeLabel.setMessage(this.volumeText());
    }

    private void changeBrightness(int delta) {
        this.brightness = Math.max(10, Math.min(100, this.brightness + delta));
        this.brightnessLabel.setMessage(this.brightnessText());
    }

    private void sendUpdate() {
        ClientPlayNetworking.send(new MediaNetworking.MediaUpdatePayload(
                this.media.getBlockPos(), this.urlBox.getValue(), this.volume / 100.0F, this.brightness / 100.0F, this.playing));
        Minecraft.getInstance().setScreen(null);
    }
}
