package net.liukrast.deployer.lib.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.IForgeRegistry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Stream;

public final class DeployerRegistry<T> implements Iterable<T> {
    private final ResourceKey<Registry<T>> key;
    private Supplier<IForgeRegistry<T>> registry;

    DeployerRegistry(ResourceKey<Registry<T>> key) {
        this.key = key;
    }

    void bind(Supplier<IForgeRegistry<T>> registry) {
        this.registry = registry;
    }

    public ResourceKey<Registry<T>> key() {
        return key;
    }

    public IForgeRegistry<T> forge() {
        if(registry == null) throw new IllegalStateException("Registry " + key.location() + " is not created yet");
        return registry.get();
    }

    public @Nullable T get(@Nullable ResourceLocation id) {
        if(id == null) return null;
        IForgeRegistry<T> forge = forge();
        if(!forge.containsKey(id) && forge.getDefaultKey() == null) return null;
        return forge.getValue(id);
    }

    public Optional<T> getOptional(@Nullable ResourceLocation id) {
        if(id == null || !forge().containsKey(id)) return Optional.empty();
        return Optional.ofNullable(forge().getValue(id));
    }

    public @Nullable ResourceLocation getKey(T value) {
        return forge().getKey(value);
    }

    public Optional<ResourceKey<T>> getResourceKey(T value) {
        return forge().getResourceKey(value);
    }

    public boolean containsKey(ResourceLocation id) {
        return forge().containsKey(id);
    }

    public Set<ResourceLocation> keySet() {
        return forge().getKeys();
    }

    public Set<Map.Entry<ResourceKey<T>, T>> entrySet() {
        return forge().getEntries();
    }

    public Stream<T> stream() {
        return forge().getValues().stream();
    }

    public int size() {
        return forge().getValues().size();
    }

    public Codec<T> byNameCodec() {
        return ResourceLocation.CODEC.comapFlatMap(
                id -> {
                    T value = get(id);
                    return value == null ? DataResult.error(() -> "Unknown entry " + id + " in " + key.location()) : DataResult.success(value);
                },
                value -> Objects.requireNonNull(getKey(value), "Unregistered entry in " + key.location())
        );
    }

    @Override
    public @NotNull Iterator<T> iterator() {
        return forge().getValues().iterator();
    }
}
