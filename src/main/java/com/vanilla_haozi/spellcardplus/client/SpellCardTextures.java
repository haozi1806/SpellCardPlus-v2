package com.vanilla_haozi.spellcardplus.client;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import javax.annotation.Nullable;

import com.vanilla_haozi.spellcardplus.SpellCardPlus;
import com.vanilla_haozi.spellcardplus.compat.SpellCardBackend;
import com.vanilla_haozi.spellcardplus.compat.CompatRegistry;

import net.minecraft.ReportedException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceList;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

final class SpellCardTextures extends TextureAtlas implements PreparableReloadListener {
    static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(SpellCardPlus.MODID, "textures/atlas/spell_cards.png");
    private static final String TEXTURES_DIRECTORY = "textures/";
    private static final String PNG_EXTENSION = ".png";
    private static ResourceLocation cardTexture;
    private static Map<ResourceLocation, TextureAtlasSprite> sprites = Map.of();
    @Nullable
    private static TextureAtlasSprite cardSheet;
    private final ResourceLocation definition;
    @Nullable
    private final ResourceLocation cardSheetId;

    private SpellCardTextures(SpellCardBackend backend) {
        super(TEXTURE);
        cardTexture = backend.cardTexture();
        definition = backend.atlasDefinition();
        cardSheetId = spriteId(cardTexture);
    }

    static ResourceLocation cardTexture() {
        return cardTexture;
    }

    static void register(RegisterClientReloadListenersEvent event) {
        SpellCardTextures atlas = new SpellCardTextures(CompatRegistry.backend());
        Minecraft.getInstance().getTextureManager().register(TEXTURE, atlas);
        event.registerReloadListener(atlas);
    }

    @Nullable
    static ResourceLocation spriteId(ResourceLocation texture) {
        String path = texture.getPath();
        int end = path.length() - PNG_EXTENSION.length();
        return path.startsWith(TEXTURES_DIRECTORY) && path.endsWith(PNG_EXTENSION) && end > TEXTURES_DIRECTORY.length()
                ? texture.withPath(path.substring(TEXTURES_DIRECTORY.length(), end)) : null;
    }

    @Nullable
    static TextureAtlasSprite cardSheet() {
        return cardSheet;
    }

    @Nullable
    static TextureAtlasSprite icon(@Nullable ResourceLocation id) {
        return id == null ? null : sprites.get(id);
    }

    @Override
    public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager resourceManager,
            ProfilerFiller preparationsProfiler, ProfilerFiller reloadProfiler,
            Executor backgroundExecutor, Executor gameExecutor) {
        // Standalone GUI textures ignore animation metadata. Keep the same sampling when stitching.
        SpriteResourceLoader spriteLoader = SpriteResourceLoader.create(Set.of(TextureMetadataSection.SERIALIZER));
        return CompletableFuture.supplyAsync(() -> SpriteSourceList.load(resourceManager, definition).list(resourceManager),
                        backgroundExecutor)
                .thenCompose(factories -> SpriteLoader.runSpriteSuppliers(spriteLoader, factories, backgroundExecutor))
                .thenApply(contents -> {
                    contents = contents.stream().filter(SpellCardTextures::usesDefaultSampling).toList();
                    try {
                        return SpriteLoader.create(this).stitch(contents, 0, backgroundExecutor);
                    } catch (ReportedException exception) {
                        contents.forEach(SpriteContents::close);
                        SpellCardPlus.LOGGER.warn("Could not stitch spell card textures. Using individual textures.", exception);
                        return null;
                    }
                })
                .thenCompose(barrier::wait)
                .thenAcceptAsync(preparations -> {
                    if (preparations == null) {
                        close();
                    } else {
                        upload(preparations);
                        updateFilter(preparations);
                        sprites = getTextures();
                        cardSheet = icon(cardSheetId);
                    }
                }, gameExecutor);
    }

    private static boolean usesDefaultSampling(SpriteContents sprite) {
        TextureMetadataSection metadata = sprite.metadata().getSection(TextureMetadataSection.SERIALIZER).orElse(null);
        if (metadata == null || (!metadata.isBlur() && !metadata.isClamp())) {
            return true;
        }
        sprite.close();
        return false;
    }

    @Override
    public void tick() {
        // All sprites in this atlas are static.
    }

    @Override
    public void close() {
        sprites = Map.of();
        cardSheet = null;
        clearTextureData();
    }
}
