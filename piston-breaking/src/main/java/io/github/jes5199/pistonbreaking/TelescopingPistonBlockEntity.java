package io.github.jes5199.pistonbreaking;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Holds a telescoping piston's expanders, in order from the base, with bends in the frame the
 * piston faces now. Saved with the world and sent to players. {@link #progress()} is for the
 * movement (milestone 2): how many steps the head is out along the path, 0 when folded.
 */
public class TelescopingPistonBlockEntity extends BlockEntity {
    private List<ExpanderPath.Part> parts = List.of();
    private int progress;

    public TelescopingPistonBlockEntity(BlockPos pos, BlockState state) {
        super(PistonBreaking.TELESCOPING_PISTON_ENTITY.get(), pos, state);
    }

    public List<ExpanderPath.Part> parts() {
        return parts;
    }

    public void setParts(List<ExpanderPath.Part> parts) {
        this.parts = List.copyOf(parts);
        changed();
    }

    public int progress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
        changed();
    }

    /** D7: parts can only be changed when this is true. */
    public boolean isFolded() {
        return progress == 0;
    }

    public Direction facing() {
        return getBlockState().getValue(TelescopingPistonBlock.FACING);
    }

    /** The whole unfolded path, base first and head last, relative to this block. */
    public List<ExpanderPath.Node> path() {
        return ExpanderPath.unfold(ExpanderParts.dir(facing()), parts);
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        parts = List.copyOf(input.read("parts", ExpanderParts.PARTS_CODEC).orElse(List.of()));
        progress = input.getIntOr("progress", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("parts", ExpanderParts.PARTS_CODEC, parts);
        output.putInt("progress", progress);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    /** D9: from a Telescoping Piston item, placed. The item says which way it faced; the parts turn to the way this one faces. */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        ExpanderParts carried = components.get(PistonBreaking.EXPANDERS.get());
        if (carried != null) {
            parts = carried.partsFacing(facing());
        }
    }

    /** D8: what the dropped item keeps (the loot table copies it). */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(PistonBreaking.EXPANDERS.get(), new ExpanderParts(facing(), parts));
    }
}
