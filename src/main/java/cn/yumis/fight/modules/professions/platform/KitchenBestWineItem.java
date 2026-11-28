package cn.yumis.fight.modules.professions.platform;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** 最佳果酒：喝下后把当前所有药水效果延长为永久（与原整合包一致）。 */
public class KitchenBestWineItem extends Item {
    public KitchenBestWineItem(Properties properties){super(properties);}
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        ItemStack stack=player.getItemInHand(hand);
        if(level.isClientSide())return InteractionResult.SUCCESS;
        for(MobEffectInstance effect:player.getActiveEffects()){
            player.addEffect(new MobEffectInstance(effect.getEffect(),Integer.MAX_VALUE,effect.getAmplifier(),
                effect.isAmbient(),effect.isVisible()));
        }
        level.playSound(null,player.getX(),player.getY(),player.getZ(),SoundEvents.GENERIC_DRINK,SoundSource.PLAYERS,1f,1f);
        if(!player.getAbilities().instabuild)stack.shrink(1);
        if(!player.getAbilities().instabuild){
            ItemStack cup=new ItemStack(Items.GLASS_BOTTLE);
            if(!player.getInventory().add(cup))player.drop(cup,false);
        }
        return InteractionResult.SUCCESS;
    }
}
