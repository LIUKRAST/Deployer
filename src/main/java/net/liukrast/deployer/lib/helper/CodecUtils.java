package net.liukrast.deployer.lib.helper;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public final class CodecUtils {
    private CodecUtils() {}

    public static <T> Optional<Tag> encode(Codec<T> codec, T value) {
        return codec.encodeStart(NbtOps.INSTANCE, value).result();
    }

    public static <T> Optional<T> decode(Codec<T> codec, @Nullable Tag tag) {
        if(tag == null) return Optional.empty();
        return codec.parse(NbtOps.INSTANCE, tag).result();
    }
}
