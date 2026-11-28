package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 沃土：上方作物每刻有概率额外长一阶段，可用锄头翻成沃土耕地。 */
public final class KitchenRichSoilBlock extends Block {
    private static final float BOOST_CHANCE=.25f;
    public KitchenRichSoilBlock(Properties properties){super(properties);}
    @Override protected MapCodec<? extends Block> codec(){return simpleCodec(KitchenRichSoilBlock::new);}
    @Override protected void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
        BlockPos above=pos.above();
        BlockState aboveState=level.getBlockState(above);
        if(!(aboveState.getBlock() instanceof BonemealableBlock growable))return;
        if(!growable.isValidBonemealTarget(level,above,aboveState))return;
        if(random.nextFloat()>=BOOST_CHANCE)return;
        growable.performBonemeal(level,random,above,aboveState);
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(!(stack.getItem() instanceof HoeItem)||!level.getBlockState(pos.above()).isAir())return InteractionResult.PASS;
        if(level.isClientSide())return InteractionResult.SUCCESS;
        level.playSound(null,pos,SoundEvents.HOE_TILL,SoundSource.BLOCKS,1f,1f);
        level.setBlock(pos,KitchenContent.RICH_SOIL_FARMLAND.get().defaultBlockState(),3);
        if(!player.getAbilities().instabuild){
            int damage=stack.getDamageValue()+1;
            if(damage>=stack.getMaxDamage())stack.shrink(1);
            else stack.setDamageValue(damage);
        }
        return InteractionResult.SUCCESS;
    }
}
