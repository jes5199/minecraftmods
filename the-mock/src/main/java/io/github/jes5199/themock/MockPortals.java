package io.github.jes5199.themock;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Finds, lights and builds portals to the Mock in a world. {@link PortalFrame} knows the shape
 * and {@link MockPortalRules} knows where portals work. This class reads and places the blocks.
 */
public final class MockPortals {
    /** How far to each side an arriving traveller looks for a portal that is already there. */
    public static final int SEARCH = 8;
    /** Places a block without asking its neighbours to react, so a half-made portal doesn't pop. */
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private MockPortals() {
    }

    /**
     * A frame in the world: the block at the bottom left as jes drew it, which way "across" runs,
     * and which way the drawing's "up" runs. For a frame that stands, that is up. For one lying
     * flat on the ground it is one of the two ways level with the ground and square to "across".
     */
    public record Frame(BlockPos corner, Direction across, Direction up) {
        /** A frame that stands up. */
        public Frame(BlockPos corner, Direction across) {
            this(corner, across, Direction.UP);
        }

        public BlockPos at(int across, int up) {
            return corner.relative(this.across, across).relative(this.up, up);
        }

        public boolean flat() {
            return up != Direction.UP;
        }

        /** What the portal blocks in this frame are told about the way they run. */
        public Direction.Axis portalAxis() {
            return flat() ? Direction.Axis.Y : across.getAxis();
        }

        /** For a flat frame, whether the long side of its opening runs east to west. */
        public boolean turned() {
            return flat() && up.getAxis() == Direction.Axis.X;
        }
    }

    public static String dimension(Level level) {
        return level.dimension().identifier().toString();
    }

    public static PortalFrame.Cell cell(BlockState state) {
        if (state.is(Blocks.CRYING_OBSIDIAN)) {
            return PortalFrame.Cell.CRYING_OBSIDIAN;
        }
        if (state.is(Blocks.OBSIDIAN)) {
            return PortalFrame.Cell.OBSIDIAN;
        }
        return state.isAir() ? PortalFrame.Cell.OPEN : PortalFrame.Cell.OTHER;
    }

    /**
     * The complete frame that this block is part of, if there is one. The frame may face any of
     * the four ways. Seen from behind it is its own mirror image, so that is allowed too.
     *
     * <p>"also we want horizontal portals to work!" (jes, 22096). The same frame may lie flat.
     * Then the top of the drawing may point any of the four ways along the ground, and since a
     * flat frame can be looked at from above or below, its mirror image is allowed as well.
     */
    public static Optional<Frame> frameAround(Level level, BlockPos part) {
        for (Direction across : Direction.Plane.HORIZONTAL) {
            for (Direction up : List.of(Direction.UP, across.getClockWise(), across.getCounterClockWise())) {
                for (int[] place : PortalFrame.frameCells()) {
                    Frame frame = new Frame(part.relative(across, -place[0]).relative(up, -place[1]), across, up);
                    if (PortalFrame.matches((a, u) -> cell(level.getBlockState(frame.at(a, u))))) {
                        return Optional.of(frame);
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** Fills the opening of the frame this block belongs to. False if there is no such frame here, or portals don't work here. */
    public static boolean light(Level level, BlockPos part) {
        if (!MockPortalRules.canLightIn(dimension(level))) {
            return false;
        }
        Optional<Frame> frame = frameAround(level, part);
        frame.ifPresent(found -> fill(level, found));
        return frame.isPresent();
    }

    private static void fill(Level level, Frame frame) {
        for (int[] place : PortalFrame.openingCells()) {
            BlockPos pos = frame.at(place[0], place[1]);
            level.setBlock(pos, TheMock.MOCK_PORTAL.get().at(pos, frame.portalAxis(), frame.turned()), QUIETLY);
        }
    }

    /**
     * Where a traveller from the other side comes out: the portal already standing nearest to the
     * same spot, or a new one built there. Returns the bottom of its opening.
     */
    public static BlockPos arrival(ServerLevel level, BlockPos from, Direction.Axis axis) {
        return nearestPortal(level, from).orElseGet(() -> build(level, from, axis));
    }

    /**
     * The height just above the highest block in a column, or the bottom of the world if the
     * column is empty. This reads the blocks themselves. The game's own record of heights only
     * counts blocks in the blocks_motion tags, which Mock Stone was once missing from.
     */
    public static int topOfLand(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = level.getMinY() + level.getHeight() - 1; y >= level.getMinY(); y--) {
            if (!level.getBlockState(at.set(x, y, z)).isAir()) {
                return y + 1;
            }
        }
        return level.getMinY();
    }

    private static Optional<BlockPos> nearestPortal(ServerLevel level, BlockPos from) {
        Block portal = TheMock.MOCK_PORTAL.get();
        int bottom = level.getMinY();
        int top = bottom + level.getHeight();
        BlockPos nearest = null;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = from.getX() - SEARCH; x <= from.getX() + SEARCH; x++) {
            for (int z = from.getZ() - SEARCH; z <= from.getZ() + SEARCH; z++) {
                for (int y = bottom; y < top; y++) {
                    // Going up, the first portal block met is the bottom of the opening.
                    if (level.getBlockState(at.set(x, y, z)).is(portal)) {
                        if (nearest == null || at.distSqr(from) < nearest.distSqr(from)) {
                            nearest = at.immutable();
                        }
                        break;
                    }
                }
            }
        }
        return Optional.ofNullable(nearest);
    }

    /** A lit frame standing in the middle of a small floor, with room to step out on both sides. */
    private static BlockPos build(ServerLevel level, BlockPos from, Direction.Axis axis) {
        if (axis == Direction.Axis.Y) {
            return buildFlat(level, from);
        }
        Direction across = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        Direction out = across.getClockWise();
        int bottom = level.getMinY();
        int top = bottom + level.getHeight();
        int ground = topOfLand(level, from.getX(), from.getZ());
        // Over the void there is no ground. Build at the traveller's own height then.
        int floor = ground > bottom ? ground - 1 : from.getY() - 1;
        floor = Math.max(bottom + 1, Math.min(floor, top - PortalFrame.HEIGHT - 2));
        Frame frame = new Frame(new BlockPos(from.getX() - 1, floor, from.getZ()), across);
        BlockState ground_ = MockPortalRules.THE_MOCK.equals(dimension(level))
                ? TheMock.MOCK_STONE.get().defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState();

        for (int a = -1; a <= PortalFrame.WIDTH; a++) {
            for (int step = -2; step <= 2; step++) {
                BlockPos column = frame.at(a, 0).relative(out, step);
                level.setBlock(column, ground_, Block.UPDATE_ALL);
                for (int up = 1; up < PortalFrame.HEIGHT; up++) {
                    level.setBlock(column.above(up), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        for (int[] place : PortalFrame.frameCells()) {
            Block block = PortalFrame.mustBeCrying(place[0], place[1]) ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN;
            level.setBlock(frame.at(place[0], place[1]), block.defaultBlockState(), Block.UPDATE_ALL);
        }
        fill(level, frame);
        return frame.at(1, 1);
    }

    /**
     * A lit frame lying flat, level with the ground, for a traveller who went in through a flat
     * portal. There is ground under all of it, so the traveller stands in the opening, and clear
     * air above.
     */
    private static BlockPos buildFlat(ServerLevel level, BlockPos from) {
        int bottom = level.getMinY();
        int top = bottom + level.getHeight();
        int ground = topOfLand(level, from.getX(), from.getZ());
        int floor = ground > bottom ? ground - 1 : from.getY() - 1;
        floor = Math.max(bottom + 2, Math.min(floor, top - 5));
        Frame frame = new Frame(new BlockPos(from.getX() - 1, floor, from.getZ() - 1), Direction.EAST, Direction.SOUTH);
        BlockState ground_ = MockPortalRules.THE_MOCK.equals(dimension(level))
                ? TheMock.MOCK_STONE.get().defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState();
        for (int a = -1; a <= PortalFrame.WIDTH; a++) {
            for (int u = -1; u <= PortalFrame.HEIGHT; u++) {
                BlockPos column = frame.at(a, u);
                level.setBlock(column.below(), ground_, Block.UPDATE_ALL);
                level.setBlock(column, ground_, Block.UPDATE_ALL);
                for (int over = 1; over <= 3; over++) {
                    level.setBlock(column.above(over), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        for (int[] place : PortalFrame.frameCells()) {
            Block block = PortalFrame.mustBeCrying(place[0], place[1]) ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN;
            level.setBlock(frame.at(place[0], place[1]), block.defaultBlockState(), Block.UPDATE_ALL);
        }
        fill(level, frame);
        return frame.at(1, 1);
    }

    /**
     * Flint and steel was used on a block. If the block belongs to a finished frame, in a
     * dimension where the portal works, the portal lights and the flint and steel wears by one
     * use, as it does lighting a Nether portal. Returns whether this was a frame of ours; if
     * not, the game goes on to do what flint and steel always does.
     */
    public static boolean lightWithFlintAndSteel(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!MockPortalRules.canLightIn(dimension(level)) || frameAround(level, pos).isEmpty()) {
            return false;
        }
        if (level.isClientSide()) {
            return true;
        }
        if (!light(level, pos)) {
            return false;
        }
        level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (context.getPlayer() != null) {
            context.getItemInHand().hurtAndBreak(1, context.getPlayer(), context.getHand());
        }
        return true;
    }
}
