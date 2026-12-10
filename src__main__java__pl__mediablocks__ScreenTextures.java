package pl.mediablocks;

import com.mojang.blaze3d.platform.NativeImage;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Pomocnik do tekstur dynamicznych (klatki filmu). Konstruktor DynamicTexture wybierany refleksją, bo zmieniał się między wersjami. */
final class ScreenTextures {
    private static Method uploadMethod;
    private static Identifier blackId;

    private ScreenTextures() {
    }

    static DynamicTexture create(String label, NativeImage image) {
        Supplier<String> labelSupplier = () -> label;
        try {
            for (Constructor<?> c : DynamicTexture.class.getConstructors()) {
                Class<?>[] p = c.getParameterTypes();
                if (p.length == 2 && p[1] == NativeImage.class) {
                    Object first = p[0] == String.class ? label : labelSupplier;
                    return (DynamicTexture) c.newInstance(first, image);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Nie można utworzyć DynamicTexture", e);
        }
        throw new IllegalStateException("Brak pasującego konstruktora DynamicTexture(?, NativeImage)");
    }

    static void upload(DynamicTexture texture) {
        try {
            if (uploadMethod == null) {
                uploadMethod = DynamicTexture.class.getMethod("upload");
            }
            uploadMethod.invoke(texture);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Nie można wysłać tekstury na GPU", e);
        }
    }

    /** Czarne tło ekranu (widoczne w paskach, gdy film nie ma proporcji ekranu). */
    static Identifier black() {
        if (blackId == null) {
            NativeImage ni = new NativeImage(1, 1, false);
            ni.setPixel(0, 0, 0xFF000000);
            DynamicTexture tex = create("mediablocks_black", ni);
            upload(tex);
            Identifier id = Identifier.fromNamespaceAndPath("mediablocks", "screen/black");
            Minecraft.getInstance().getTextureManager().register(id, tex);
            blackId = id;
        }
        return blackId;
    }
}
