package net.liukrast.deployer.lib.logistics.stockTicker;

import java.util.function.Function;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.Hash;
import net.minecraft.network.FriendlyByteBuf;
import net.liukrast.deployer.lib.network.codec.StreamCodec;

import java.util.List;

public record GenericOrderContained<V>(
        GenericOrder<V> orderedStacks
) {

    public List<V> stacks() {
        return orderedStacks.stacks();
    }

    public boolean isEmpty() {
        return orderedStacks.isEmpty();
    }

    public static <V> GenericOrderContained<V> empty() {
        return new GenericOrderContained<>(GenericOrder.empty());
    }

    public static <V> GenericOrderContained<V> simple(List<V> stacks, Hash.Strategy<? super V> strategy) {
        return new GenericOrderContained<>(new GenericOrder<>(stacks, strategy));
    }

    public static <V> StreamCodec<FriendlyByteBuf, GenericOrderContained<V>> fromOrderStreamCodec(
            StreamCodec<? super FriendlyByteBuf, GenericOrder<V>> codec
    ) {
        return StreamCodec.composite(
                codec, GenericOrderContained::orderedStacks,
                GenericOrderContained::new
        );
    }

    public static <V> Codec<GenericOrderContained<V>> fromOrderCodec(
            Codec<GenericOrder<V>> codec,
            Codec<V> alternative,
            Hash.Strategy<? super V> strategy
    ) {
        Codec<GenericOrderContained<V>> primary = RecordCodecBuilder.create(i -> i.group(
                codec.fieldOf("ordered_stacks").forGetter(GenericOrderContained::orderedStacks)
        ).apply(i, GenericOrderContained::new));
        Codec<GenericOrderContained<V>> fallback = RecordCodecBuilder.create(i -> i.group(
                Codec.list(alternative).fieldOf("entries").forGetter(GenericOrderContained::stacks)
        ).apply(i, list -> GenericOrderContained.simple(list, strategy)));
        return Codec.either(primary, fallback).xmap(either -> either.map(Function.identity(), Function.identity()), Either::left);
    }
}
