package cn.yumis.fight.modules.professions.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import java.util.ArrayList;
import java.util.List;

/** 果树树苗：原版橡木当树干、对应果树树叶当树冠，树冠外侧挂几个果实。 */
public final class KitchenFruitSaplingBlock extends SaplingBlock {
    private final String family;
    private final String fruitFamily;
    public KitchenFruitSaplingBlock(Properties properties,String family,String fruitFamily){
        super(TreeGrower.OAK,properties);
        this.family=family;
        this.fruitFamily=fruitFamily;
    }
    @Override protected void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
        if(level.getMaxLocalRawBrightness(pos.above())>=9&&random.nextInt(7)==0)performBonemeal(level,random,pos,state);
    }
    @Override public void performBonemeal(ServerLevel level,RandomSource random,BlockPos pos,BlockState state){
        Block leaves=block(family+"_leaves");
        if(leaves==null)leaves=Blocks.OAK_LEAVES;
        int height=4+random.nextInt(2);
        BlockState trunk=Blocks.OAK_LOG.defaultBlockState();
        for(int i=0;i<height;i++)level.setBlock(pos.above(i),trunk,3);
        BlockPos crown=pos.above(height-1);
        List<BlockPos> leafSpots=new ArrayList<>();
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)for(int dy=-1;dy<=1;dy++){
            if(Math.abs(dx)==2&&Math.abs(dz)==2)continue;
            if(dy==1&&(Math.abs(dx)==2||Math.abs(dz)==2))continue;
            BlockPos target=crown.offset(dx,dy,dz);
            if(level.getBlockState(target).isAir()){
                level.setBlock(target,leaves.defaultBlockState(),3);
                leafSpots.add(target);
            }
        }
        Block fruit=block(fruitFamily+"_crop");
        if(fruit==null)fruit=block(fruitFamily+"_block");
        if(fruit==null||fruit==Blocks.AIR||leafSpots.isEmpty())return;
        BlockState fruitState=fruit.defaultBlockState();
        if(fruitState.hasProperty(KitchenFruitClusterBlock.AGE))fruitState=fruitState.setValue(KitchenFruitClusterBlock.AGE,7);
        List<BlockPos> exposed=new ArrayList<>();
        for(BlockPos spot:leafSpots){
            for(Direction side:Direction.values()){
                if(level.getBlockState(spot.relative(side)).isAir()){
                    exposed.add(spot);
                    break;
                }
            }
        }
        List<BlockPos> candidates=exposed.isEmpty()?leafSpots:exposed;
        for(int placed=0;placed<3&&!candidates.isEmpty();placed++){
            BlockPos target=candidates.remove(random.nextInt(candidates.size()));
            level.setBlock(target,fruitState,3);
        }
    }
    private static Block block(String id){
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(KitchenContent.NS_PREFIX+id));
    }
}
