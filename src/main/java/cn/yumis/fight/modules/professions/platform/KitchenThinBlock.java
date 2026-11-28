package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 一格高的薄片方块（地毯、网这类）。 */
public class KitchenThinBlock extends Block {
    private static final VoxelShape SHAPE=Block.box(0,0,0,16,1,16);
    public KitchenThinBlock(Properties properties){super(properties);}
    @Override protected MapCodec<? extends Block> codec(){return simpleCodec(KitchenThinBlock::new);}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return SHAPE;}
}
