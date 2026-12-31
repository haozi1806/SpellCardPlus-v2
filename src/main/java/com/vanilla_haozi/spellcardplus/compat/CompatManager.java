package com.vanilla_haozi.spellcardplus.compat;

import javax.annotation.Nullable;

import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.neoforgespi.language.IModInfo;
import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

public final class CompatManager {
    public static final String IRON_SPELLS = "irons_spellbooks";
    private static final String SKILLCASTING = "skillcasting";
    private static final ArtifactVersion LEGACY_MIN = new DefaultArtifactVersion("1.21.1-3.16.3");
    private static final ArtifactVersion LEGACY_MAX = new DefaultArtifactVersion("1.21.1-3.16.4");
    private static final ArtifactVersion MODERN_MIN = new DefaultArtifactVersion("1.21.1-4.0.0");
    private static final ArtifactVersion MODERN_LIMIT = new DefaultArtifactVersion("1.21.1-5.0.0");

    private CompatManager() {
    }

    public static SpellApi spellApi() {
        return selectApi(modVersion(IRON_SPELLS), modVersion(SKILLCASTING) != null);
    }

    static SpellApi selectApi(@Nullable ArtifactVersion ironSpellsVersion, boolean skillcastingLoaded) {
        if (ironSpellsVersion == null) {
            return SpellApi.NONE;
        }
        if (ironSpellsVersion.compareTo(LEGACY_MIN) >= 0 && ironSpellsVersion.compareTo(LEGACY_MAX) <= 0) {
            return SpellApi.LEGACY;
        }
        if (skillcastingLoaded && ironSpellsVersion.compareTo(MODERN_MIN) >= 0
                && ironSpellsVersion.compareTo(MODERN_LIMIT) < 0) {
            return SpellApi.SKILLCASTING;
        }
        return SpellApi.NONE;
    }

    @Nullable
    private static ArtifactVersion modVersion(String modId) {
        // Mixins can be selected before NeoForge creates the runtime ModList.
        LoadingModList loading = LoadingModList.get();
        if (loading != null) {
            return findVersion(loading.getMods(), modId);
        }
        ModList loaded = ModList.get();
        return loaded == null ? null : findVersion(loaded.getMods(), modId);
    }

    @Nullable
    private static ArtifactVersion findVersion(Iterable<? extends IModInfo> mods, String modId) {
        for (IModInfo mod : mods) {
            if (modId.equals(mod.getModId())) {
                return mod.getVersion();
            }
        }
        return null;
    }

    public enum SpellApi {
        NONE,
        LEGACY,
        SKILLCASTING
    }
}
