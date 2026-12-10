package pl.mediablocks;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.net.URI;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.watermedia.api.player.AWTEngine;
import org.watermedia.api.player.GFXEngine;
import org.watermedia.api.player.MRL;
import org.watermedia.api.player.MediaPlayer;
import org.watermedia.api.player.PlayerAPI;
import org.watermedia.api.player.SFXEngine;
import org.watermedia.api.util.MediaQuality;

/**
 * Jedna sesja odtwarzania (jeden telewizor lub radio) oparta o WATERMeDIA.
 * Wideo ląduje w BufferedImage (AWTEngine), a stąd w DynamicTexture Minecrafta - działa tak samo na OpenGL i Vulkan.
 */
final class WmSession {
    private static final Logger LOGGER = LoggerFactory.getLogger("MediaBlocks");
    private static final AtomicInteger SERIAL = new AtomicInteger();
    private static final int FETCH_TIMEOUT_TICKS = 20 * 120; // pierwsze użycie YouTube może pobierać yt-dlp
    private static final int CREATE_RETRIES = 100;

    final String url;
    private final boolean radio;
    private final boolean huge;

    private MRL mrl;
    private MediaPlayer player;
    private AWTEngine awt;
    private final AtomicBoolean frameFlag = new AtomicBoolean();
    private boolean failed;
    private int waitTicks;
    private int createTries;
    private boolean gotFrame;

    private NativeImage image;
    private DynamicTexture texture;
    private Identifier textureId;
    private int texW;
    private int texH;
    private float aspect = 16.0F / 9.0F;

    WmSession(MediaBlockEntity be) {
        this.url = be.getYoutubeUrl();
        this.radio = be.isRadio();
        this.huge = be.getBlockState().is(ModBlocks.HUGE_TV);
    }

    float aspect() {
        return this.aspect;
    }

    Identifier textureId() {
        return this.textureId;
    }

    // ------------------------------------------------------------------ odtwarzanie

    void tick(int volumePercent) {
        if (this.failed) {
            return;
        }
        try {
            if (this.player == null) {
                this.startPlayer(volumePercent);
                return;
            }
            this.player.volume(volumePercent);
            if (this.player.status() == MediaPlayer.Status.ERROR) {
                Throwable t = this.player.exception();
                this.fail(t != null ? String.valueOf(t.getMessage()) : "playback error", t);
            }
        } catch (Throwable t) {
            this.fail(String.valueOf(t.getMessage()), t);
        }
    }

    private void startPlayer(int volumePercent) {
        if (this.mrl == null) {
            this.mrl = PlayerAPI.mrl(URI.create(this.url));
        }
        MRL.Status st = this.mrl.status();
        if (st.failed()) {
            Throwable t = this.mrl.exception();
            this.fail(t != null ? String.valueOf(t.getMessage()) : st.name(), t);
            return;
        }
        if (st == MRL.Status.EXPIRED || st == MRL.Status.FORGOTTEN) {
            this.mrl = this.mrl.reload();
            return;
        }
        if (st != MRL.Status.LOADED) {
            if (++this.waitTicks > FETCH_TIMEOUT_TICKS) {
                this.fail("timeout (link nie odpowiada)", null);
            }
            return;
        }

        final boolean audioOnly = this.radio;
        MediaPlayer p = PlayerAPI.player(this.mrl, 0,
                () -> {
                    GFXEngine gfx;
                    if (audioOnly) {
                        gfx = PlayerAPI.headlessEngine();
                    } else {
                        this.awt = PlayerAPI.awtEngine(() -> this.frameFlag.set(true));
                        gfx = this.awt;
                    }
                    return gfx;
                },
                () -> {
                    SFXEngine sfx = PlayerAPI.alEngine();
                    return sfx;
                });
        if (p == null) {
            if (++this.createTries > CREATE_RETRIES) {
                this.fail("nie udało się utworzyć odtwarzacza (czy jest zainstalowany WATERMeDIA: Binaries?)", null);
            }
            return;
        }

        p.quality(this.radio ? MediaQuality.LOWEST : (this.huge ? MediaQuality.LOWISH : MediaQuality.LOW));
        if (!this.radio) {
            if (this.huge) {
                p.scale(854, 480);
            } else {
                p.scale(640, 360);
            }
        }
        p.repeat(true);
        p.volume(volumePercent);
        p.start();
        this.player = p;
    }

    private void fail(String detail, Throwable t) {
        this.failed = true;
        LOGGER.error("Odtwarzanie nie powiodło się dla {}: {}", this.url, detail, t);
        ClientMedia.chat(Component.translatable("mediablocks.error.load", detail));
        this.releasePlayer();
    }

    // ------------------------------------------------------------------ tekstura (tylko wątek renderujący)

    /** Kopiuje najnowszą klatkę do tekstury. Zwraca true, gdy jest już co rysować. */
    boolean prepare() {
        if (this.failed || this.awt == null) {
            return false;
        }
        BufferedImage bi = this.awt.image();
        if (bi == null) {
            return false;
        }
        boolean fresh = this.frameFlag.getAndSet(false);
        if (!this.gotFrame) {
            if (!fresh) {
                return false;
            }
            this.gotFrame = true;
        }
        int w = bi.getWidth();
        int h = bi.getHeight();
        if (w <= 0 || h <= 0) {
            return false;
        }
        if (this.texture == null || w != this.texW || h != this.texH) {
            this.recreateTexture(w, h);
            fresh = true;
        }
        if (fresh) {
            int[] src = ((DataBufferInt) bi.getRaster().getDataBuffer()).getData();
            NativeImage ni = this.image;
            for (int y = 0; y < h; y++) {
                int row = y * w;
                for (int x = 0; x < w; x++) {
                    ni.setPixel(x, y, src[row + x] | 0xFF000000);
                }
            }
            ScreenTextures.upload(this.texture);
        }
        return this.texture != null;
    }

    private void recreateTexture(int w, int h) {
        this.dropTexture();
        this.image = new NativeImage(w, h, false);
        this.texture = ScreenTextures.create("mediablocks_screen", this.image);
        this.textureId = Identifier.fromNamespaceAndPath("mediablocks", "screen/" + SERIAL.incrementAndGet());
        Minecraft.getInstance().getTextureManager().register(this.textureId, this.texture);
        this.texW = w;
        this.texH = h;
        this.aspect = (float) w / (float) h;
    }

    private void dropTexture() {
        if (this.textureId != null) {
            Minecraft.getInstance().getTextureManager().release(this.textureId);
        }
        this.texture = null;
        this.image = null;
        this.textureId = null;
    }

    // ------------------------------------------------------------------ sprzątanie

    private void releasePlayer() {
        MediaPlayer p = this.player;
        this.player = null;
        this.awt = null;
        if (p != null) {
            try {
                p.release();
            } catch (Throwable t) {
                LOGGER.warn("Błąd przy zwalnianiu odtwarzacza", t);
            }
        }
    }

    void close() {
        this.releasePlayer();
        this.dropTexture();
    }
}
