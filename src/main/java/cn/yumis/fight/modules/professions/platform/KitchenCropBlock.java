package cn.yumis.fight.modules.professions.platform;

import cn.yumis.fight.platform.ItemRegistry;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** 通用作物：生长阶段上限由子类固定，种子按物品ID在运行时解析；掉落由方块战利品表给出。 */
public abstract class KitchenCropBlock extends CropBlock {
    private final String seed;
    protected KitchenCropBlock(BlockBehaviour.Properties properties,String seed){super(properties);this.seed=seed;}
    @Override public MapCodec<? extends CropBlock> codec(){return CropBlock.CODEC;}
    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> builder){builder.add(getAgeProperty());}
    @Override protected ItemLike getBaseSeedId(){return ItemRegistry.ALL.get(seed).get();}
    /** 八阶段作物（卷心菜）。 */
    public static final class Eight extends KitchenCropBlock {
        public Eight(BlockBehaviour.Properties properties,String seed){super(properties,seed);}
        @Override protected IntegerProperty getAgeProperty(){return BlockStateProperties.AGE_7;}
        @Override public int getMaxAge(){return 7;}
    }
    /** 四阶段作物（洋葱、番茄、水稻）。 */
    public static final class Four extends KitchenCropBlock {
        public Four(BlockBehaviour.Properties properties,String seed){super(properties,seed);}
        @Override protected IntegerProperty getAgeProperty(){return BlockStateProperties.AGE_3;}
        @Override public int getMaxAge(){return 3;}
    }
}
