package net.liukrast.deployer.lib.logistics.fluid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

/**
 * Links an item to a fluid for filters only: a filter holding {@code item} matches {@code fluid},
 * as if the item contained that fluid. Nothing is drained or filled.
 * Loaded from {@code data/<namespace>/deployer/fluid_association/<name>.json}.
 *
 * @param item  the item used as filter
 * @param fluid the fluid it stands for
 */
public record FluidAssociation(ResourceLocation item, ResourceLocation fluid) {
    public static final Codec<FluidAssociation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("item").forGetter(FluidAssociation::item),
            ResourceLocation.CODEC.fieldOf("fluid").forGetter(FluidAssociation::fluid)
    ).apply(instance, FluidAssociation::new));
}
