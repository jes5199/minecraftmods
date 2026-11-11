package io.github.jes5199.luckyblockfight;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * A lucky block that remembers which side of the world it's on, so it can show that ball's
 * player's face. As an item it's always the plain yellow block.
 */
public class LuckyBlock extends Block {
    public enum Face implements StringRepresentable {
        NONE("none"), BALL_1("ball_1"), BALL_2("ball_2");

        private final String name;

        Face(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }

        /** The dividing line is X 0, halfway between the balls. Blocks on it stay yellow. */
        public static Face forX(int x) {
            return x < 0 ? BALL_1 : x > 0 ? BALL_2 : NONE;
        }
    }

    public static final EnumProperty<Face> FACE = EnumProperty.create("face", Face.class);

    public LuckyBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(FACE, Face.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACE, Face.forX(context.getClickedPos().getX()));
    }
}
