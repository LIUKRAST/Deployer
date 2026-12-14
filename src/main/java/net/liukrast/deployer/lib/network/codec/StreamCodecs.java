package net.liukrast.deployer.lib.network.codec;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.fluids.FluidStack;

import java.util.UUID;

public interface StreamCodecs {
    StreamCodec<FriendlyByteBuf, BlockPos> BLOCK_POS = StreamCodec.of(FriendlyByteBuf::writeBlockPos, FriendlyByteBuf::readBlockPos);
    StreamCodec<FriendlyByteBuf, ResourceLocation> RESOURCE_LOCATION = StreamCodec.of(FriendlyByteBuf::writeResourceLocation, FriendlyByteBuf::readResourceLocation);
    StreamCodec<FriendlyByteBuf, UUID> UUID = StreamCodec.of(FriendlyByteBuf::writeUUID, FriendlyByteBuf::readUUID);
    StreamCodec<FriendlyByteBuf, Direction> DIRECTION = ByteBufCodecs.enumCodec(Direction.class);
    StreamCodec<FriendlyByteBuf, InteractionHand> HAND = ByteBufCodecs.enumCodec(InteractionHand.class);
    StreamCodec<FriendlyByteBuf, BlockHitResult> BLOCK_HIT_RESULT = StreamCodec.of(FriendlyByteBuf::writeBlockHitResult, FriendlyByteBuf::readBlockHitResult);
    StreamCodec<FriendlyByteBuf, Component> COMPONENT = StreamCodec.of(FriendlyByteBuf::writeComponent, FriendlyByteBuf::readComponent);
    StreamCodec<FriendlyByteBuf, ItemStack> ITEM_STACK = StreamCodec.of((buf, stack) -> buf.writeItemStack(stack, false), FriendlyByteBuf::readItem);
    StreamCodec<FriendlyByteBuf, ItemStack> OPTIONAL_ITEM_STACK = ITEM_STACK;
    StreamCodec<FriendlyByteBuf, FluidStack> FLUID_STACK = StreamCodec.of((buf, stack) -> stack.writeToPacket(buf), FluidStack::readFromPacket);
    StreamCodec<FriendlyByteBuf, FluidStack> OPTIONAL_FLUID_STACK = FLUID_STACK;
    StreamCodec<FriendlyByteBuf, FactoryPanelPosition> FACTORY_PANEL_POSITION = StreamCodec.ofMember(FactoryPanelPosition::send, FactoryPanelPosition::receive);
}
