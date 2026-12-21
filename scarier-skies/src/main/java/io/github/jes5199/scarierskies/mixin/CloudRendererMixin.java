package io.github.jes5199.scarierskies.mixin;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mojang.blaze3d.platform.NativeImage;

import io.github.jes5199.scarierskies.CloudFaces;
import io.github.jes5199.scarierskies.MobFaces;
import io.github.jes5199.scarierskies.ScarierSkies;
import io.github.jes5199.scarierskies.SkyCarver;
import net.minecraft.client.renderer.CloudRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * When the game reads its cloud map (at start-up and on every resource reload), carve the faces into
 * it before the game uses it. The skins come through the same resource manager, so a resource
 * pack's clouds and skins are the ones used. If anything goes wrong the clouds stay as they were.
 */
@Mixin(CloudRenderer.class)
public abstract class CloudRendererMixin {
    @Inject(method = "prepare(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)Ljava/util/Optional;",
            at = @At("RETURN"), cancellable = true)
    private void scarierskies$carveFaces(ResourceManager resources, ProfilerFiller profiler,
            CallbackInfoReturnable<Optional<CloudRenderer.TextureData>> result) {
        Optional<CloudRenderer.TextureData> read = result.getReturnValue();
        if (read == null || read.isEmpty()) {
            return;
        }
        CloudRenderer.TextureData map = read.get();
        try {
            Map<String, MobFaces.Skin> cache = new HashMap<>();
            List<CloudFaces.Face> faces = MobFaces.load(path -> cache.computeIfAbsent(path, p -> scarierskies$readSkin(resources, p)));
            SkyCarver.Carved carved = SkyCarver.carve(map.cells(), map.width(), map.height(), faces);
            result.setReturnValue(Optional.of(new CloudRenderer.TextureData(carved.cells(), map.width(), map.height())));
            ScarierSkies.LOGGER.info("Scarier Skies: carved {} faces into the clouds", carved.placements().size());
        } catch (RuntimeException e) {
            ScarierSkies.LOGGER.warn("Scarier Skies: left the clouds as they are", e);
        }
    }

    /** A skin from the resource packs, copied out of the game's image, or null if there is none. */
    private static MobFaces.Skin scarierskies$readSkin(ResourceManager resources, String path) {
        Optional<Resource> resource = resources.getResource(Identifier.withDefaultNamespace(path));
        if (resource.isEmpty()) {
            return null;
        }
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            int w = image.getWidth();
            int h = image.getHeight();
            int[] argb = new int[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    argb[y * w + x] = image.getPixel(x, y);
                }
            }
            return new MobFaces.ArraySkin(w, h, argb);
        } catch (IOException e) {
            ScarierSkies.LOGGER.warn("Scarier Skies: couldn't read {}", path, e);
            return null;
        }
    }
}
