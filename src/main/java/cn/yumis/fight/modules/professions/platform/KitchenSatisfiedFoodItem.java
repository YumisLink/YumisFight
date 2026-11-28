package cn.yumis.fight.modules.professions.platform;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 带「心满意足」增益的食物：吃完后挂上对应效果并顶替其它心满意足效果。 */
public class KitchenSatisfiedFoodItem extends Item {
    private final String buff;
    public KitchenSatisfiedFoodItem(Properties properties,String buff){
        super(properties);
        this.buff=buff;
    }
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity entity){
        ItemStack result=super.finishUsingItem(stack,level,entity);
        if(!level.isClientSide()&&entity instanceof ServerPlayer player)KitchenBuffs.grant(player,buff);
        return result;
    }
}
