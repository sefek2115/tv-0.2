package pl.mediablocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class MediaBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ON = BooleanProperty.create("on");
    private final double[] box;
    private VoxelShape[] shapes;

    public MediaBlock(Properties properties, double[] box) {
        super(properties);
        this.box = box;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ON, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ON);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(ON, false);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (this.shapes == null) {
            double x0 = this.box[0], y0 = this.box[1], z0 = this.box[2];
            double x1 = this.box[3], y1 = this.box[4], z1 = this.box[5];
            VoxelShape[] s = new VoxelShape[4];
            s[0] = Block.box(x0, y0, z0, x1, y1, z1);
            s[1] = Block.box(16.0 - z1, y0, x0, 16.0 - z0, y1, x1);
            s[2] = Block.box(16.0 - x1, y0, 16.0 - z1, 16.0 - x0, y1, 16.0 - z0);
            s[3] = Block.box(z0, y0, 16.0 - x1, z1, y1, 16.0 - x0);
            this.shapes = s;
        }
        return switch (state.getValue(FACING)) {
            case EAST -> this.shapes[1];
            case SOUTH -> this.shapes[2];
            case WEST -> this.shapes[3];
            default -> this.shapes[0];
        };
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MediaBlockEntity(pos, state);
    }
}
