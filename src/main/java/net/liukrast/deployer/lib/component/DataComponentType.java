package net.liukrast.deployer.lib.component;

import com.mojang.serialization.Codec;
import net.liukrast.deployer.lib.network.codec.StreamCodec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.UnaryOperator;

public final class DataComponentType<T> {
    private final Codec<T> codec;
    private final @Nullable StreamCodec<? super FriendlyByteBuf, T> streamCodec;
    private ResourceLocation id;

    private DataComponentType(Codec<T> codec, @Nullable StreamCodec<? super FriendlyByteBuf, T> streamCodec) {
        this.codec = codec;
        this.streamCodec = streamCodec;
    }

    public static <T> Builder<T> builder() {
        return new Builder<>();
    }

    void bind(ResourceLocation id) {
        if(this.id != null && !this.id.equals(id)) throw new IllegalStateException("Data component " + this.id + " registered twice as " + id);
        this.id = id;
    }

    public ResourceLocation id() {
        return Objects.requireNonNull(id, "Data component not registered");
    }

    public String key() {
        return id().toString();
    }

    public Codec<T> codec() {
        return codec;
    }

    public @Nullable StreamCodec<? super FriendlyByteBuf, T> streamCodec() {
        return streamCodec;
    }

    public boolean has(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(key());
    }

    public @Nullable T get(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if(tag == null || !tag.contains(key())) return null;
        return codec.parse(NbtOps.INSTANCE, tag.get(key())).result().orElse(null);
    }

    public T getOrDefault(ItemStack stack, T fallback) {
        T value = get(stack);
        return value == null ? fallback : value;
    }

    public void set(ItemStack stack, @Nullable T value) {
        if(value == null) {
            remove(stack);
            return;
        }
        Tag encoded = codec.encodeStart(NbtOps.INSTANCE, value).result().orElse(null);
        if(encoded == null) return;
        stack.getOrCreateTag().put(key(), encoded);
    }

    public void remove(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if(tag == null) return;
        tag.remove(key());
        if(tag.isEmpty()) stack.setTag(null);
    }

    public T update(ItemStack stack, T fallback, UnaryOperator<T> updater) {
        T value = updater.apply(getOrDefault(stack, fallback));
        set(stack, value);
        return value;
    }

    public void copy(ItemStack from, ItemStack to) {
        CompoundTag tag = from.getTag();
        if(tag == null || !tag.contains(key())) {
            remove(to);
            return;
        }
        to.getOrCreateTag().put(key(), Objects.requireNonNull(tag.get(key())).copy());
    }

    @Override
    public String toString() {
        return id == null ? "unregistered" : id.toString();
    }

    public static final class Builder<T> {
        private Codec<T> codec;
        private StreamCodec<? super FriendlyByteBuf, T> streamCodec;

        private Builder() {}

        public Builder<T> persistent(Codec<T> codec) {
            this.codec = codec;
            return this;
        }

        public Builder<T> networkSynchronized(StreamCodec<? super FriendlyByteBuf, T> streamCodec) {
            this.streamCodec = streamCodec;
            return this;
        }

        public Builder<T> cacheEncoding() {
            return this;
        }

        public DataComponentType<T> build() {
            return new DataComponentType<>(Objects.requireNonNull(codec, "A data component needs a persistent codec on Forge 1.20.1"), streamCodec);
        }
    }
}
