package io.github.jes5199.pistonbreaking;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.jes5199.pistonbreaking.mixin.PistonBaseBlockAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.PistonType;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.redstone.ExperimentalRedstoneUtils;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Holds a telescoping piston's expanders, in order from the base, with bends in the frame the
 * piston faces now, and moves it (EXPANDERS.md D10 to D14). Saved with the world and sent to
 * players.
 *
 * <p>{@link #progress()} is how many blocks of the path beyond the base are taken: 0 when folded,
 * {@code parts().size() + 1} when all the way out. With progress p the head is at path[p] and
 * path[1..p-1] hold the shaft: a straight block for each straight expander, an elbow for each
 * bent one. Each step moves the head one block along the path, with the game's moving-block
 * animation, and takes 2 ticks, as one move of the game's piston does (D12).
 */
public class TelescopingPistonBlockEntity extends BlockEntity {
    /** D12. */
    static final int STEP_TICKS = 2;
    /** D11: how often a blocked piston tries again. */
    static final int RETRY_TICKS = 4;
    /** How often a piston that isn't moving looks to see that its shaft is all there. */
    static final int CHECK_TICKS = 20;

    private List<ExpanderPath.Part> parts = List.of();
    private int progress;

    // Not saved. After loading, the blocks still moving finish on their own, and the shaft is checked.
    private int wait;
    private boolean checked;
    private final List<BlockPos> inFlight = new ArrayList<>();
    private final Map<ServerPlayer, Vec3> riders = new HashMap<>();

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

    /** D26: built from loose pieces, all the way out. The blocks of the path are put in place by {@link Assembly}. */
    void assembled(List<ExpanderPath.Part> parts) {
        this.parts = List.copyOf(parts);
        this.progress = fullyOut();
        // It stays all the way out for the tick it is made in, and follows its power from the next.
        this.wait = 1;
        changed();
    }

    public int progress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
        changed();
    }

    /** All the way out. */
    public int fullyOut() {
        return parts.size() + 1;
    }

    /** D7: parts can only be changed when this is true. */
    public boolean isFolded() {
        return progress == 0;
    }

    public Direction facing() {
        return getBlockState().getValue(TelescopingPistonBlock.FACING);
    }

    public boolean sticky() {
        return getBlockState().getBlock() instanceof TelescopingPistonBlock block && block.sticky();
    }

    /** The whole unfolded path, base first and head last, relative to this block. */
    public List<ExpanderPath.Node> path() {
        return ExpanderPath.unfold(ExpanderParts.dir(facing()), parts);
    }

    /** Where path[k] is in the world. */
    public BlockPos at(List<ExpanderPath.Node> path, int k) {
        ExpanderPath.Vec v = path.get(k).pos();
        return worldPosition.offset(v.x(), v.y(), v.z());
    }

    private static Direction dir(ExpanderPath.Dir d) {
        return ExpanderParts.direction(d);
    }

    /** The head, if it stops at path[k]: its plate faces the way the shaft goes on from there, its rod goes back the way it came. */
    public BlockState headState(List<ExpanderPath.Node> path, int k) {
        ExpanderPath.Node node = path.get(k);
        return TelescopingHeadBlock.headFor(sticky()).state(dir(node.out()), dir(node.in()).getOpposite());
    }

    /** The shaft at path[k] once the head has gone past it. */
    public static BlockState segmentState(List<ExpanderPath.Node> path, int k) {
        ExpanderPath.Node node = path.get(k);
        if (node.kind() == ExpanderPath.NodeKind.ELBOW) {
            return PistonBreaking.EXPANDER_ELBOW.get().state(dir(node.in()).getOpposite(), dir(node.out()));
        }
        return PistonBreaking.EXPANDER_SHAFT.get().state(dir(node.in()).getAxis());
    }

    /** What should be at path[k] (1 to progress) now. */
    public BlockState expectedState(List<ExpanderPath.Node> path, int k) {
        return k == progress ? headState(path, k) : segmentState(path, k);
    }

    /** D8: whether this piston has this very block out, {@code steps} blocks along its path. */
    boolean holds(BlockPos pos, BlockState state, int steps) {
        if (steps > progress) {
            return false;
        }
        List<ExpanderPath.Node> path = path();
        return steps < path.size() && at(path, steps).equals(pos) && expectedState(path, steps).equals(state);
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // The movement

    /** Whether the base has power, by the game's own rule for pistons: any side but the front, and the block above's sides. */
    private boolean powered(Level level) {
        return ((PistonBaseBlockAccess) Blocks.PISTON).pistonbreaking$neighborSignal(level, worldPosition, facing());
    }

    public void serverTick(Level level) {
        if (wait > 0) {
            wait--;
            return;
        }
        List<ExpanderPath.Node> path = path();
        if (!checked) {
            // On load (D8): the shaft must be as the saved progress says, or the piston folds.
            if (!inPlace(level, path)) {
                fold(level, path);
            }
            checked = true;
        }
        finishMoving(level);
        int target = powered(level) ? fullyOut() : 0;
        if (progress > fullyOut()) {
            fold(level, path);
        } else if (progress < target) {
            wait = extend(level, path) ? STEP_TICKS - 1 : RETRY_TICKS;
        } else if (progress > target) {
            wait = retract(level, path) ? STEP_TICKS - 1 : RETRY_TICKS;
        } else if (level.getGameTime() % CHECK_TICKS == 0 && !inPlace(level, path)) {
            fold(level, path);
        }
        if (getBlockState().getValue(TelescopingPistonBlock.EXTENDED) != (progress > 0)) {
            setExtended(level, progress > 0);
        }
    }

    /**
     * The blocks this piston set moving last step arrive now, as the game's piston makes them
     * arrive when it moves again. A moving block pushes what is in its way half a block each tick
     * it ticks, and the game has ticked it only once since the step began, so it gets its second
     * tick here first (D21): what stood on the head or in front of it goes the whole block.
     */
    private void finishMoving(Level level) {
        for (BlockPos pos : inFlight) {
            if (level.getBlockEntity(pos) instanceof PistonMovingBlockEntity moving) {
                for (int i = 0; i < 2 && !moving.isRemoved() && moving.getProgress(1.0F) < 1.0F; i++) {
                    PistonMovingBlockEntity.tick(level, pos, level.getBlockState(pos), moving);
                }
                if (!moving.isRemoved()) {
                    moving.finalTick();
                }
            }
        }
        inFlight.clear();
        // The game moves its players on their own computers, from moving blocks they are sent; these are not sent, so a player moved here is told where it now is.
        for (Map.Entry<ServerPlayer, Vec3> carried : riders.entrySet()) {
            ServerPlayer player = carried.getKey();
            if (!player.isRemoved() && player.connection != null && player.level() == level && player.position().distanceToSqr(carried.getValue()) > 1.0E-6) {
                player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
            }
        }
        riders.clear();
    }

    /** D21: the players in the way of the blocks now moving, and where they are, so that finishMoving can tell those that were moved. */
    private void watchRiders(Level level) {
        AABB area = null;
        for (BlockPos pos : inFlight) {
            AABB cell = new AABB(pos).inflate(0.01);
            area = area == null ? cell : area.minmax(cell);
        }
        if (area == null) {
            return;
        }
        for (Player player : level.players()) {
            if (player instanceof ServerPlayer serverPlayer && player.getBoundingBox().intersects(area)) {
                riders.put(serverPlayer, player.position());
            }
        }
    }

    private boolean loaded(Level level, BlockPos from, Direction way) {
        for (int i = 0; i <= PistonStructureResolver.MAX_PUSH_DEPTH + 1; i++) {
            if (!level.isLoaded(from.relative(way, i))) {
                return false;
            }
        }
        return true;
    }

    /** Whether the head is where it should be. At progress 0 the head is inside the base. */
    private boolean headInPlace(Level level, List<ExpanderPath.Node> path) {
        return progress == 0 || level.getBlockState(at(path, progress)).equals(headState(path, progress));
    }

    /**
     * The head isn't where it should be. If it is still moving there (just after loading), wait
     * for it: returns false. If it is gone, fold: returns true.
     */
    private boolean headGone(Level level, List<ExpanderPath.Node> path) {
        if (isOurs(level, at(path, progress), headState(path, progress))) {
            return false;
        }
        fold(level, path);
        return true;
    }

    /**
     * One step out (D10, D11). The head goes into the next block of the path, and what was there
     * is pushed on the way the path goes on from it, by the game's own rules for what a piston
     * can push: at an elbow, a pushed block turns with the shaft. Returns false if it can't move.
     */
    private boolean extend(Level level, List<ExpanderPath.Node> path) {
        int p = progress;
        ExpanderPath.Node next = path.get(p + 1);
        Direction move = dir(next.in());
        Direction push = dir(next.out());
        BlockPos from = at(path, p);
        BlockPos to = at(path, p + 1);
        if (!headInPlace(level, path)) {
            return headGone(level, path);
        }
        if (!loaded(level, to, push)) {
            return false;
        }
        // Pushing from the block behind "to", the way "to"'s block will go. That is the head's own block, except at an elbow.
        PistonStructureResolver resolver = new PistonStructureResolver(level, to.relative(push.getOpposite()), push, true);
        if (!resolver.resolve()) {
            return false;
        }
        // As in the game's piston, with this mod's mixin: an open piston about to be pushed from the side splits.
        for (BlockPos pos : List.copyOf(resolver.getToPush())) {
            PistonSplit.split(level, pos, push);
        }
        progress = p + 1;
        BlockState head = headState(path, p + 1);
        inFlight.addAll(moveBlocks(level, resolver, push, true, to, head, move));
        watchRiders(level);
        if (p == 0) {
            setExtended(level, true);
        } else {
            level.setBlock(from, segmentState(path, p), Block.UPDATE_ALL);
        }
        level.playSound(null, to, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5F, level.getRandom().nextFloat() * 0.25F + 0.6F);
        changed();
        return true;
    }

    /**
     * One step back (D13, D14). The head goes back into the block before it, which was shaft. A
     * sticky head pulls the block in front of it into the place it leaves, if the game's sticky
     * piston would pull that block.
     */
    private boolean retract(Level level, List<ExpanderPath.Node> path) {
        int p = progress;
        ExpanderPath.Node here = path.get(p);
        Direction move = dir(here.in()).getOpposite();
        Direction pull = dir(here.out());
        BlockPos headPos = at(path, p);
        BlockPos back = at(path, p - 1);
        if (!headInPlace(level, path)) {
            return headGone(level, path);
        }
        if (!loaded(level, headPos, pull)) {
            return false;
        }
        level.setBlock(headPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        progress = p - 1;
        if (p - 1 > 0) {
            BlockState head = headState(path, p - 1);
            BlockState moving = Blocks.MOVING_PISTON.defaultBlockState().setValue(MovingPistonBlock.FACING, move)
                    .setValue(MovingPistonBlock.TYPE, sticky() ? PistonType.STICKY : PistonType.DEFAULT);
            level.setBlock(back, moving, Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS | Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_INVISIBLE);
            level.setBlockEntity(MovingPistonBlock.newMovingBlockEntity(back, moving, head, move, true, false));
            inFlight.add(back);
        } else {
            // Into the base: the base can't become a moving block without losing what it holds, so the last step isn't drawn moving.
            setExtended(level, false);
        }
        if (sticky()) {
            BlockPos stuckPos = headPos.relative(pull);
            BlockState stuck = level.getBlockState(stuckPos);
            // The game's sticky piston's rule, with this mod's mixin: an open piston's head counts as a block that can be pulled.
            PushReaction reaction = stuck.is(Blocks.PISTON_HEAD) ? PushReaction.PUSH_PULL : stuck.getPistonPushReaction();
            if (!stuck.isAir() && PistonBaseBlock.isPushable(stuck, level, stuckPos, pull.getOpposite(), false, pull)
                    && (reaction == PushReaction.PUSH_PULL || stuck.is(Blocks.PISTON) || stuck.is(Blocks.STICKY_PISTON))) {
                PistonStructureResolver resolver = new PistonStructureResolver(level, headPos.relative(pull.getOpposite()), pull, false);
                if (resolver.resolve()) {
                    for (BlockPos pos : List.copyOf(resolver.getToPush())) {
                        PistonSplit.split(level, pos, pull.getOpposite());
                    }
                    inFlight.addAll(moveBlocks(level, resolver, pull, false, null, null, null));
                }
            }
        }
        level.updateNeighborsAt(headPos, Blocks.AIR);
        if (p - 1 > 0) {
            level.updateNeighborsAt(back, Blocks.MOVING_PISTON);
        }
        watchRiders(level);
        level.playSound(null, back, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.5F, level.getRandom().nextFloat() * 0.15F + 0.6F);
        changed();
        return true;
    }

    /**
     * The game's PistonBaseBlock.moveBlocks, for a resolver already resolved: the blocks it found
     * become moving blocks one block on, those that break break, and the places they leave become
     * air. {@code direction} is the way a piston doing this would face. If {@code headPos} is
     * given, the head moves into it from one block back along {@code headMove}. Returns where
     * the moving blocks are.
     */
    private List<BlockPos> moveBlocks(Level level, PistonStructureResolver resolver, Direction direction, boolean extending,
            BlockPos headPos, BlockState headState, Direction headMove) {
        Map<BlockPos, BlockState> deleteAfterMove = new HashMap<>();
        List<BlockPos> toPush = resolver.getToPush();
        List<BlockState> toPushShapes = new ArrayList<>();
        for (BlockPos pos : toPush) {
            BlockState state = level.getBlockState(pos);
            toPushShapes.add(state);
            deleteAfterMove.put(pos, state);
        }
        List<BlockPos> toDestroy = resolver.getToDestroy();
        BlockState[] toUpdate = new BlockState[toPush.size() + toDestroy.size()];
        Direction pushDirection = resolver.getPushDirection();
        int updateIndex = 0;
        for (int i = toDestroy.size() - 1; i >= 0; i--) {
            BlockPos pos = toDestroy.get(i);
            BlockState state = level.getBlockState(pos);
            BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
            Block.dropResources(state, level, pos, blockEntity);
            state.onDestroyedByPushReaction(level, pos, direction, level.getFluidState(pos));
            toUpdate[updateIndex++] = state;
        }
        List<BlockPos> moved = new ArrayList<>();
        for (int i = toPush.size() - 1; i >= 0; i--) {
            BlockPos pos = toPush.get(i);
            BlockState state = level.getBlockState(pos);
            pos = pos.relative(pushDirection);
            deleteAfterMove.remove(pos);
            BlockState moving = Blocks.MOVING_PISTON.defaultBlockState().setValue(MovingPistonBlock.FACING, direction);
            level.setBlock(pos, moving, Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS | Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_INVISIBLE);
            level.setBlockEntity(MovingPistonBlock.newMovingBlockEntity(pos, moving, toPushShapes.get(i), direction, extending, false));
            toUpdate[updateIndex++] = state;
            moved.add(pos);
        }
        if (headPos != null) {
            // Not a "source piston" to the game: that would make it vanish when it arrives, as the game's piston head is replaced by its base's.
            BlockState moving = Blocks.MOVING_PISTON.defaultBlockState().setValue(MovingPistonBlock.FACING, headMove)
                    .setValue(MovingPistonBlock.TYPE, sticky() ? PistonType.STICKY : PistonType.DEFAULT);
            deleteAfterMove.remove(headPos);
            level.setBlock(headPos, moving, Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS | Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_INVISIBLE);
            level.setBlockEntity(MovingPistonBlock.newMovingBlockEntity(headPos, moving, headState, headMove, true, false));
            moved.add(headPos);
        }
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos pos : deleteAfterMove.keySet()) {
            level.setBlock(pos, air, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_MOVE_BY_PISTON);
        }
        for (Map.Entry<BlockPos, BlockState> entry : deleteAfterMove.entrySet()) {
            BlockPos pos = entry.getKey();
            entry.getValue().updateIndirectNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
            air.updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
            air.updateIndirectNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
        }
        Orientation orientation = ExperimentalRedstoneUtils.initialOrientation(level, pushDirection, null);
        updateIndex = 0;
        for (int i = toDestroy.size() - 1; i >= 0; i--) {
            BlockState state = toUpdate[updateIndex++];
            BlockPos pos = toDestroy.get(i);
            if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                state.affectNeighborsAfterRemoval(serverLevel, pos, false);
            }
            state.updateIndirectNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
            level.updateNeighborsAt(pos, state.getBlock(), orientation);
        }
        for (int i = toPush.size() - 1; i >= 0; i--) {
            level.updateNeighborsAt(toPush.get(i), toUpdate[updateIndex++].getBlock(), orientation);
        }
        if (headPos != null) {
            level.updateNeighborsAt(headPos, headState.getBlock(), orientation);
        }
        return moved;
    }

    private void setExtended(Level level, boolean extended) {
        BlockState state = getBlockState();
        if (state.getValue(TelescopingPistonBlock.EXTENDED) != extended) {
            level.setBlock(worldPosition, state.setValue(TelescopingPistonBlock.EXTENDED, extended), Block.UPDATE_ALL);
        }
    }

    /** Whether path[1..progress] hold what they should. A block still moving into place counts; a place not loaded can't be checked, so passes. */
    private boolean inPlace(Level level, List<ExpanderPath.Node> path) {
        if (progress < 0 || progress >= path.size()) {
            return false;
        }
        for (int k = 1; k <= progress; k++) {
            BlockPos pos = at(path, k);
            if (!level.isLoaded(pos)) {
                continue;
            }
            if (!isOurs(level, pos, expectedState(path, k))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isOurs(Level level, BlockPos pos, BlockState expected) {
        BlockState state = level.getBlockState(pos);
        if (state.equals(expected)) {
            return true;
        }
        return state.is(Blocks.MOVING_PISTON) && level.getBlockEntity(pos) instanceof PistonMovingBlockEntity moving && moving.getMovedState().equals(expected);
    }

    /**
     * Takes away every block of shaft this piston has out, without drops (D8). A block that isn't
     * one this piston would put there is left; if it is a part, it finds it has no piston and goes.
     */
    private void clearParts(Level level, List<ExpanderPath.Node> path) {
        for (int k = Math.min(progress, path.size() - 1); k >= 1; k--) {
            BlockPos pos = at(path, k);
            if (level.isLoaded(pos) && (isOurs(level, pos, headState(path, k)) || isOurs(level, pos, segmentState(path, k)))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    private void fold(Level level, List<ExpanderPath.Node> path) {
        clearParts(level, path);
        progress = 0;
        inFlight.clear();
        riders.clear();
        setExtended(level, false);
        changed();
    }

    /** D8: the base is going, by whatever means. Its shaft goes with it. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide() && progress > 0) {
            clearParts(level, path());
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        parts = List.copyOf(input.read("parts", ExpanderParts.PARTS_CODEC).orElse(List.of()));
        progress = input.getIntOr("progress", 0);
        checked = false;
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

    /** D8, D27: what a Telescoping Piston item picked with its data keeps. Breaking it drops its pieces instead (TelescopingPistonBlock.getDrops). */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(PistonBreaking.EXPANDERS.get(), new ExpanderParts(facing(), parts));
    }
}
