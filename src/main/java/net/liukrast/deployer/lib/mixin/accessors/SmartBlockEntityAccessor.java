package net.liukrast.deployer.lib.mixin.accessors;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(SmartBlockEntity.class)
public interface SmartBlockEntityAccessor {
    @Accessor("behaviours")
    Map<BehaviourType<?>, BlockEntityBehaviour> deployer$getBehaviours();
}
