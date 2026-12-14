package net.liukrast.deployer.lib.network.codec;

@FunctionalInterface
public interface StreamEncoder<O, T> {
    void encode(O buf, T value);
}
