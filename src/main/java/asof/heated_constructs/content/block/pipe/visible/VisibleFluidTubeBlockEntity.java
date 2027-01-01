package asof.heated_constructs.content.block.pipe.visible;

import static asof.heated_constructs.registry.ModBlockEntities.VISIBLE_FLUID_TUBE_BLOCK_ENTITY;

import asof.heated_constructs.network.fluid.FlowDirection;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public class VisibleFluidTubeBlockEntity extends BlockEntity {

    Fluid fluid = Fluids.EMPTY;
    FlowDirection flowDir = FlowDirection.POSITIVE;

    Direction spill;

    public VisibleFluidTubeBlockEntity(
            BlockPos pos,
            BlockState blockState
    ) {
        super(VISIBLE_FLUID_TUBE_BLOCK_ENTITY.get(), pos, blockState);
    }

    public void setFluid(Fluid fluid) {}

    public void setFluidData(
            Fluid fluid,
            FlowDirection flowDir
    ) {
        if (this.fluid == fluid && this.flowDir == flowDir) {
            return;
        }
        this.flowDir = flowDir;
        this.fluid = fluid;
        setChanged();
        this.level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        super.loadAdditional(tag, registries);
        if (tag.contains("fluid")) {
            this.fluid =
                    BuiltInRegistries.FLUID
                            .byNameCodec()
                            .parse(NbtOps.INSTANCE, tag.get("fluid"))
                            .result()
                            .orElse(Fluids.EMPTY);
        }
        switch (tag.getString("flowDir")) {
            case "negative" -> this.flowDir = FlowDirection.NEGATIVE;
            case "positive" -> this.flowDir = FlowDirection.POSITIVE;
            case "standstill" -> this.flowDir = FlowDirection.STANDSTILL;
            case "mixed" -> this.flowDir = FlowDirection.MIXED;
            default -> {}
        }
    }

    @Override
    protected void saveAdditional(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        super.saveAdditional(tag, registries);
        tag.put("fluid", BuiltInRegistries.FLUID.byNameCodec().encodeStart(NbtOps.INSTANCE, fluid).getOrThrow());
        tag.putString("flowDir", flowDir.getSerializedName());
    }

    // Create an update tag here, like above.
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public void handleUpdateTag(
            CompoundTag tag,
            HolderLookup.Provider lookupProvider
    ) {
        super.handleUpdateTag(tag, lookupProvider);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
