package net.liukrast.deployer.lib.network.codec;

@FunctionalInterface
public interface StreamDecoder<I, T> {
    T decode(I buf);
}
