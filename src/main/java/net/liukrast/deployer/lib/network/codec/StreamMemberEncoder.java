package net.liukrast.deployer.lib.network.codec;

@FunctionalInterface
public interface StreamMemberEncoder<O, T> {
    void encode(T value, O buf);
}
