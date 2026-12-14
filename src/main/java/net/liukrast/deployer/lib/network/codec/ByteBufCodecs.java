package net.liukrast.deployer.lib.network.codec;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.*;
import java.util.function.IntFunction;

public interface ByteBufCodecs {
    StreamCodec<FriendlyByteBuf, Boolean> BOOL = StreamCodec.of(FriendlyByteBuf::writeBoolean, FriendlyByteBuf::readBoolean);
    StreamCodec<FriendlyByteBuf, Byte> BYTE = StreamCodec.of((buf, v) -> buf.writeByte(v), FriendlyByteBuf::readByte);
    StreamCodec<FriendlyByteBuf, Short> SHORT = StreamCodec.of((buf, v) -> buf.writeShort(v), FriendlyByteBuf::readShort);
    StreamCodec<FriendlyByteBuf, Integer> INT = StreamCodec.of(FriendlyByteBuf::writeInt, FriendlyByteBuf::readInt);
    StreamCodec<FriendlyByteBuf, Integer> VAR_INT = StreamCodec.of(FriendlyByteBuf::writeVarInt, FriendlyByteBuf::readVarInt);
    StreamCodec<FriendlyByteBuf, Long> LONG = StreamCodec.of(FriendlyByteBuf::writeLong, FriendlyByteBuf::readLong);
    StreamCodec<FriendlyByteBuf, Long> VAR_LONG = StreamCodec.of(FriendlyByteBuf::writeVarLong, FriendlyByteBuf::readVarLong);
    StreamCodec<FriendlyByteBuf, Float> FLOAT = StreamCodec.of(FriendlyByteBuf::writeFloat, FriendlyByteBuf::readFloat);
    StreamCodec<FriendlyByteBuf, Double> DOUBLE = StreamCodec.of(FriendlyByteBuf::writeDouble, FriendlyByteBuf::readDouble);
    StreamCodec<FriendlyByteBuf, String> STRING_UTF8 = StreamCodec.of(FriendlyByteBuf::writeUtf, FriendlyByteBuf::readUtf);
    StreamCodec<FriendlyByteBuf, CompoundTag> COMPOUND_TAG = StreamCodec.of(FriendlyByteBuf::writeNbt, buf -> {
        CompoundTag tag = buf.readNbt();
        return tag == null ? new CompoundTag() : tag;
    });
    StreamCodec<FriendlyByteBuf, Optional<CompoundTag>> OPTIONAL_COMPOUND_TAG = StreamCodec.of(
            (buf, v) -> buf.writeNbt(v.orElse(null)),
            buf -> Optional.ofNullable(buf.readNbt())
    );

    static StreamCodec<FriendlyByteBuf, String> stringUtf8(int maxLength) {
        return StreamCodec.of((buf, v) -> buf.writeUtf(v, maxLength), buf -> buf.readUtf(maxLength));
    }

    static <T> StreamCodec<FriendlyByteBuf, T> fromCodec(Codec<T> codec) {
        return StreamCodec.of(
                (buf, v) -> {
                    CompoundTag wrapper = new CompoundTag();
                    wrapper.put("v", codec.encodeStart(NbtOps.INSTANCE, v).getOrThrow(false, s -> {}));
                    buf.writeNbt(wrapper);
                },
                buf -> {
                    CompoundTag wrapper = buf.readNbt();
                    Tag tag = wrapper == null ? null : wrapper.get("v");
                    return codec.parse(NbtOps.INSTANCE, tag).getOrThrow(false, s -> {});
                }
        );
    }

    static <T> StreamCodec<FriendlyByteBuf, T> fromCodecWithRegistries(Codec<T> codec) {
        return fromCodec(codec);
    }

    static <B extends FriendlyByteBuf, V> StreamCodec<B, Optional<V>> optional(StreamCodec<? super B, V> codec) {
        return StreamCodec.of(
                (buf, v) -> {
                    buf.writeBoolean(v.isPresent());
                    v.ifPresent(value -> codec.encode(buf, value));
                },
                buf -> buf.readBoolean() ? Optional.of(codec.decode(buf)) : Optional.empty()
        );
    }

    static <B extends FriendlyByteBuf, V, C extends Collection<V>> StreamCodec<B, C> collection(IntFunction<C> factory, StreamCodec<? super B, V> codec) {
        return collection(factory, codec, Integer.MAX_VALUE);
    }

    static <B extends FriendlyByteBuf, V, C extends Collection<V>> StreamCodec<B, C> collection(IntFunction<C> factory, StreamCodec<? super B, V> codec, int maxSize) {
        return StreamCodec.of(
                (buf, collection) -> {
                    if(collection.size() > maxSize) throw new IllegalStateException("Collection too big: " + collection.size() + " > " + maxSize);
                    buf.writeVarInt(collection.size());
                    for(V v : collection) codec.encode(buf, v);
                },
                buf -> {
                    int size = buf.readVarInt();
                    if(size > maxSize) throw new IllegalStateException("Collection too big: " + size + " > " + maxSize);
                    C collection = factory.apply(Math.min(size, 65536));
                    for(int i = 0; i < size; i++) collection.add(codec.decode(buf));
                    return collection;
                }
        );
    }

    static <B extends FriendlyByteBuf, V, C extends Collection<V>> StreamCodec.CodecOperation<B, V, C> collection(IntFunction<C> factory) {
        return codec -> collection(factory, codec);
    }

    static <B extends FriendlyByteBuf, V> StreamCodec.CodecOperation<B, V, List<V>> list() {
        return codec -> collection(ArrayList::new, codec);
    }

    static <B extends FriendlyByteBuf, V> StreamCodec.CodecOperation<B, V, List<V>> list(int maxSize) {
        return codec -> collection(ArrayList::new, codec, maxSize);
    }

    static <B extends FriendlyByteBuf, K, V, M extends Map<K, V>> StreamCodec<B, M> map(IntFunction<? extends M> factory, StreamCodec<? super B, K> keyCodec, StreamCodec<? super B, V> valueCodec) {
        return StreamCodec.of(
                (buf, map) -> {
                    buf.writeVarInt(map.size());
                    map.forEach((k, v) -> {
                        keyCodec.encode(buf, k);
                        valueCodec.encode(buf, v);
                    });
                },
                buf -> {
                    int size = buf.readVarInt();
                    M map = factory.apply(Math.min(size, 65536));
                    for(int i = 0; i < size; i++) {
                        K k = keyCodec.decode(buf);
                        V v = valueCodec.decode(buf);
                        map.put(k, v);
                    }
                    return map;
                }
        );
    }

    static <B extends FriendlyByteBuf, E extends Enum<E>> StreamCodec<B, E> enumCodec(Class<E> clazz) {
        E[] values = clazz.getEnumConstants();
        return StreamCodec.of((buf, v) -> buf.writeVarInt(v.ordinal()), buf -> values[buf.readVarInt()]);
    }

    static <B extends FriendlyByteBuf, V> StreamCodec<B, V> nullable(StreamCodec<? super B, V> codec) {
        return StreamCodec.of(
                (buf, v) -> {
                    buf.writeBoolean(v != null);
                    if(v != null) codec.encode(buf, v);
                },
                buf -> buf.readBoolean() ? codec.decode(buf) : null
        );
    }
}
