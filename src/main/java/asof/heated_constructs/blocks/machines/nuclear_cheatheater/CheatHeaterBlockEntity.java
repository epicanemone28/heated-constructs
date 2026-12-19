package asof.heated_constructs.blocks.machines.nuclear_cheatheater;

import asof.heated_constructs.blocks.AbstractHeatMachineBlockEntity;
import asof.heated_constructs.blocks.components.RecipeProcessor;
import asof.heated_constructs.heat_network.ServerHeatNetwork;
import asof.heated_constructs.helpers.ItemInteractionWrapper;
import asof.heated_constructs.helpers.ItemUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import javax.annotation.ParametersAreNonnullByDefault;

import static asof.heated_constructs.RegisterIndustryBlocks.CHEAT_HEATER_BLOCK_ENTITY;
import static asof.heated_constructs.RegisterIndustryBlocks.COAL_GENERATOR_BLOCK_ENTITY;

@ParametersAreNonnullByDefault
public class CheatHeaterBlockEntity extends AbstractHeatMachineBlockEntity {

    public CheatHeaterBlockEntity(BlockPos pos, BlockState blockState) {
        super(CHEAT_HEATER_BLOCK_ENTITY.get(), pos, blockState);
        items = NonNullList.withSize(0,ItemStack.EMPTY);
    }

    @Override
    public int getProduction() {
        return 24;
    }

    public void tick(){

    }

    public static void staticTick(Level level, BlockPos pos, BlockState state, CheatHeaterBlockEntity coalGen) {
        coalGen.tick();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ServerHeatNetwork.readNetworkData(this,level,worldPosition, tag);

    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ServerHeatNetwork.writeNetworkData(this, tag);
    }

    // Create an update tag here, like above.
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = this.saveWithoutMetadata(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        super.handleUpdateTag(tag, lookupProvider);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
