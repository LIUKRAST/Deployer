package net.liukrast.deployer.lib.component;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.function.Supplier;

public final class DataComponentRegister {
    private final String modId;

    private DataComponentRegister(String modId) {
        this.modId = modId;
    }

    public static DataComponentRegister create(String modId) {
        return new DataComponentRegister(modId);
    }

    public <T> DataComponentType<T> register(String name, Supplier<DataComponentType<T>> factory) {
        DataComponentType<T> type = factory.get();
        type.bind(ResourceLocation.fromNamespaceAndPath(modId, name));
        return type;
    }

    public void register(IEventBus bus) {
    }
}
