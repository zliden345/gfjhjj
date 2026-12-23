package com.cloudmon;

import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.world.biome.BiomeKeys;
import java.util.function.Predicate;

/** В каких биомах появляются дикие клаудмоны. */
public final class Habitats {
    public static Predicate<BiomeSelectionContext> of(Species s) {
        var beach = BiomeSelectors.tag(BiomeTags.IS_BEACH);
        var river = BiomeSelectors.tag(BiomeTags.IS_RIVER);
        var forest = BiomeSelectors.tag(BiomeTags.IS_FOREST);
        var jungle = BiomeSelectors.tag(BiomeTags.IS_JUNGLE);
        var savanna = BiomeSelectors.tag(BiomeTags.IS_SAVANNA);
        var swamp = BiomeSelectors.includeByKey(BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP);
        var plains = BiomeSelectors.includeByKey(BiomeKeys.PLAINS, BiomeKeys.SUNFLOWER_PLAINS, BiomeKeys.MEADOW);
        var dry = savanna.or(BiomeSelectors.tag(BiomeTags.IS_BADLANDS)).or(BiomeSelectors.includeByKey(BiomeKeys.DESERT));
        return switch (s) {
            case FIREROD, UGOLEK -> dry;
            case AKVAN -> beach.or(river).or(swamp);
            case BUL -> swamp.or(river).or(jungle);
            case FITFOT -> beach.or(river).or(jungle);
            case MUSTAFRA -> forest.or(plains);
            case TURTOL -> forest.or(swamp).or(jungle);
            case BLITZ -> plains.or(savanna);
            case ELEKTRO -> plains.or(forest);
            case SNEZHIK -> BiomeSelectors.includeByKey(BiomeKeys.SNOWY_PLAINS, BiomeKeys.SNOWY_TAIGA, BiomeKeys.GROVE,
                BiomeKeys.SNOWY_SLOPES, BiomeKeys.ICE_SPIKES, BiomeKeys.SNOWY_BEACH, BiomeKeys.FROZEN_RIVER);
            case KAMNYUK -> BiomeSelectors.tag(BiomeTags.IS_MOUNTAIN).or(BiomeSelectors.tag(BiomeTags.IS_HILL));
            default -> BiomeSelectors.foundInOverworld();
        };
    }
}
