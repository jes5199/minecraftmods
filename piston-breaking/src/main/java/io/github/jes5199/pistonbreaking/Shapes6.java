package io.github.jes5199.pistonbreaking;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Shapes drawn facing up, turned to face each of the six ways. */
final class Shapes6 {
    private Shapes6() {
    }

    /**
     * A box measured as if the block faced up: {@code low} to {@code high} along the way it faces
     * (16 is the face), and {@code edge} to {@code 16 - edge} across.
     */
    static VoxelShape box(Direction facing, double low, double high, double edge) {
        double a = edge;
        double b = 16 - edge;
        double from = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? low : 16 - high;
        double to = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? high : 16 - low;
        switch (facing.getAxis()) {
            case X:
                return Block.box(from, a, a, to, b, b);
            case Y:
                return Block.box(a, from, a, b, to, b);
            default:
                return Block.box(a, a, from, b, b, to);
        }
    }

    /** The back: the 12 pixels of a block away from the way it faces. */
    static Map<Direction, VoxelShape> back() {
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        for (Direction facing : Direction.values()) {
            shapes.put(facing, box(facing, 0, 12, 0));
        }
        return shapes;
    }

    /** The front: a plate 4 pixels thick at the face, and a rod 4 pixels wide behind it. */
    static Map<Direction, VoxelShape> front() {
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        for (Direction facing : Direction.values()) {
            shapes.put(facing, Shapes.or(box(facing, 12, 16, 0), box(facing, 0, 12, 6)));
        }
        return shapes;
    }
}
