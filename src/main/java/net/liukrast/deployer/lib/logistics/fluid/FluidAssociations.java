package net.liukrast.deployer.lib.logistics.fluid;

import net.liukrast.deployer.lib.Deployer;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The item to fluid links of {@link FluidAssociation}, used by every filter when its item holds no fluid.
 */
public final class FluidAssociations {
    public static final ResourceKey<Registry<FluidAssociation>> REGISTRY =
            ResourceKey.createRegistryKey(Deployer.CONSTANTS.id("fluid_association"));

    private static final Map<RegistryAccess, Map<Item, Fluid>> CACHE = new WeakHashMap<>();

    private FluidAssociations() {}

    /**
     * @return the fluid linked to the item of {@code stack} in the world of {@code level}, or an empty stack
     */
    public static FluidStack get(@Nullable Level level, ItemStack stack) {
        if(level == null || stack.isEmpty()) return FluidStack.EMPTY;
        Fluid fluid = links(level.registryAccess()).get(stack.getItem());
        return fluid == null ? FluidStack.EMPTY : new FluidStack(fluid, 1000);
    }

    private static synchronized Map<Item, Fluid> links(RegistryAccess access) {
        return CACHE.computeIfAbsent(access, a -> a.registry(REGISTRY).map(FluidAssociations::build).orElse(Map.of()));
    }

    private static Map<Item, Fluid> build(Registry<FluidAssociation> registry) {
        Map<Item, Fluid> links = new HashMap<>();
        registry.entrySet().stream()
                .sorted(Comparator.comparing(e -> e.getKey().location()))
                .forEach(e -> {
                    FluidAssociation association = e.getValue();
                    var item = BuiltInRegistries.ITEM.getOptional(association.item());
                    var fluid = BuiltInRegistries.FLUID.getOptional(association.fluid());
                    if(item.isEmpty() || fluid.isEmpty() || fluid.get() == Fluids.EMPTY) {
                        Deployer.CONSTANTS.getLogger().debug("Fluid association {} skipped: {} or {} is not registered", e.getKey().location(), association.item(), association.fluid());
                        return;
                    }
                    Fluid previous = links.putIfAbsent(item.get(), fluid.get());
                    if(previous != null && previous != fluid.get())
                        Deployer.CONSTANTS.getLogger().warn("Fluid association {} skipped: {} is already linked to {}", e.getKey().location(), association.item(), BuiltInRegistries.FLUID.getKey(previous));
                });
        return Map.copyOf(links);
    }
}
