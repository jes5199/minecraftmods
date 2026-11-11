package io.github.jes5199.luckyblockfight;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.textures.GpuTexture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.ClientAsset;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Paints each ball's player's face into the two face textures in the block atlas.
 *
 * <p>Block textures are normally fixed when the game starts, but skins arrive later, so the faces
 * are written straight into the atlas on the graphics card. Every face block shares one of two
 * textures, so painting a texture once changes every block on that side at no cost per block.
 * Client only.
 */
public final class FaceTextures {
    private static final Identifier[] SPRITES = {
            Identifier.fromNamespaceAndPath(LuckyBlockFight.MODID, "block/lucky_face_1"),
            Identifier.fromNamespaceAndPath(LuckyBlockFight.MODID, "block/lucky_face_2"),
    };
    private static final Identifier YELLOW = Identifier.fromNamespaceAndPath(LuckyBlockFight.MODID, "textures/block/lucky_block.png");
    /** The question mark's colours in the lucky block texture, copied on top of each face. */
    private static final int MARK = 0xFFFFF8E6;
    private static final int MARK_SHADOW = 0xFF8F5A00;
    private static final int SIZE = 16;

    private static final UUID[] shown = new UUID[2];
    /** The painted faces, kept so they can be painted again when the atlas is rebuilt. */
    private static final NativeImage[] faces = new NativeImage[2];
    private static HttpClient http;

    private FaceTextures() {
    }

    public static void apply(FacesPayload payload) {
        set(0, payload.ball1());
        set(1, payload.ball2());
    }

    /** Back to yellow, for when the player leaves the world. */
    public static void clear() {
        for (int i = 0; i < 2; i++) {
            shown[i] = null;
            replace(i, null);
        }
    }

    /** The block atlas was rebuilt, for example by a resource pack change, which wiped the faces. */
    public static void repaint() {
        Minecraft.getInstance().execute(() -> {
            for (int i = 0; i < 2; i++) {
                paint(i);
            }
        });
    }

    private static void set(int index, Optional<UUID> player) {
        UUID id = player.orElse(null);
        if (Objects.equals(shown[index], id)) {
            return;
        }
        shown[index] = id;
        if (id == null) {
            replace(index, null);
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        PlayerInfo info = minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(id);
        // Someone who is offline isn't in the player list, so they show their default skin.
        GameProfile profile = info != null ? info.getProfile() : new GameProfile(id, "");
        minecraft.getSkinManager().get(profile)
                .thenCompose(skin -> loadSkinImage(skin.map(PlayerSkin::body).orElse(DefaultPlayerSkin.get(id).body())))
                .whenCompleteAsync((skin, error) -> {
                    if (error != null || skin == null) {
                        LuckyBlockFight.LOGGER.warn("Couldn't load the skin for {}", id, error);
                        return;
                    }
                    try (skin) {
                        if (id.equals(shown[index])) {
                            replace(index, faceFrom(skin));
                        }
                    }
                }, minecraft);
    }

    private static CompletableFuture<NativeImage> loadSkinImage(ClientAsset.Texture texture) {
        if (texture instanceof ClientAsset.DownloadedTexture downloaded) {
            if (http == null) {
                http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
            }
            HttpRequest request = HttpRequest.newBuilder(URI.create(downloaded.url())).build();
            return http.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray()).thenApply(response -> {
                try {
                    return NativeImage.read(response.body());
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
        }
        return CompletableFuture.supplyAsync(() -> readResource(texture.texturePath()), Minecraft.getInstance());
    }

    private static NativeImage readResource(Identifier path) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(path)) {
            return NativeImage.read(in);
        } catch (IOException e) {
            throw new IllegalStateException("Couldn't read " + path, e);
        }
    }

    /** The skin's 8x8 face and hat layer, doubled to 16x16, with the lucky block's question mark on top. */
    private static NativeImage faceFrom(NativeImage skin) {
        NativeImage face = new NativeImage(SIZE, SIZE, false);
        try (NativeImage yellow = readResource(YELLOW)) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    int color = skin.getPixel(8 + x / 2, 8 + y / 2) | 0xFF000000;
                    int hat = skin.getPixel(40 + x / 2, 8 + y / 2);
                    if ((hat >>> 24) >= 128) {
                        color = hat | 0xFF000000;
                    }
                    int mark = yellow.getPixel(x, y);
                    if (mark == MARK || mark == MARK_SHADOW) {
                        color = mark;
                    }
                    face.setPixel(x, y, color);
                }
            }
        }
        return face;
    }

    private static void replace(int index, NativeImage face) {
        if (faces[index] != null) {
            faces[index].close();
        }
        faces[index] = face;
        paint(index);
    }

    /** Writes the face, or yellow if there is none, over the sprite at every mipmap level. */
    private static void paint(int index) {
        Minecraft minecraft = Minecraft.getInstance();
        TextureAtlas atlas = minecraft.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS);
        TextureAtlasSprite sprite = atlas.getSprite(SPRITES[index]);
        if (!sprite.contents().name().equals(SPRITES[index])) {
            return;
        }
        GpuTexture texture = atlas.getTexture();
        int x = Math.round(sprite.getU0() * texture.getWidth(0));
        int y = Math.round(sprite.getV0() * texture.getHeight(0));
        NativeImage image = faces[index] != null ? faces[index] : readResource(YELLOW);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        NativeImage level = image;
        for (int mip = 0; mip < texture.getMipLevels() && (SIZE >> mip) > 0; mip++) {
            if (mip > 0) {
                NativeImage smaller = halve(level);
                if (level != image) {
                    level.close();
                }
                level = smaller;
            }
            encoder.writeToTexture(texture, level, mip, 0, x >> mip, y >> mip);
        }
        if (level != image) {
            level.close();
        }
        if (faces[index] == null) {
            image.close();
        }
    }

    private static NativeImage halve(NativeImage source) {
        int size = source.getWidth() / 2;
        NativeImage out = new NativeImage(size, size, false);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int a = 0, r = 0, g = 0, b = 0;
                for (int dy = 0; dy < 2; dy++) {
                    for (int dx = 0; dx < 2; dx++) {
                        int c = source.getPixel(x * 2 + dx, y * 2 + dy);
                        a += c >>> 24;
                        r += (c >> 16) & 0xFF;
                        g += (c >> 8) & 0xFF;
                        b += c & 0xFF;
                    }
                }
                out.setPixel(x, y, (a / 4) << 24 | (r / 4) << 16 | (g / 4) << 8 | b / 4);
            }
        }
        return out;
    }
}
