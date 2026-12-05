package dev.luacomp.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.BiFunction;

/** Bloco simples (cubo) que carrega um BlockEntity periférico, como o alto-falante e o sensor. */
public class PeripheralBlock extends BaseEntityBlock {
    private final BiFunction<BlockPos, BlockState, BlockEntity> factory;
    private final VoxelShape shape;

    public PeripheralBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> factory) {
        this(properties, factory, Shapes.block());
    }

    public PeripheralBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> factory, VoxelShape shape) {
        super(properties);
        this.factory = factory;
        this.shape = shape;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shape;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return factory.apply(pos, state);
    }
}
