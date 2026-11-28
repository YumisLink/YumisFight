package cn.yumis.fight.modules.professions.platform;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import cn.yumis.fight.platform.ItemData;

/** 烹饪内容自带的药水效果。 */
public final class KitchenEffects {
    public static final DeferredRegister<MobEffect> EFFECTS=DeferredRegister.create(Registries.MOB_EFFECT,ItemData.NS);
    /** 舒适：没有饱和度和再生时，每 80 刻回 1 点血。 */
    public static final DeferredHolder<MobEffect,ComfortEffect> COMFORT=EFFECTS.register("comfort",ComfortEffect::new);
    public static final DeferredHolder<MobEffect,MobEffect> SATISFIED_ROAST_CHICKEN=EFFECTS.register("satisfied_roast_chicken",()->new SatisfiedEffect(0xd9822b));
    public static final DeferredHolder<MobEffect,MobEffect> SATISFIED_STUFFED_PUMPKIN=EFFECTS.register("satisfied_stuffed_pumpkin",()->new SatisfiedEffect(0xe07b39));
    public static final DeferredHolder<MobEffect,MobEffect> SATISFIED_HONEY_GLAZED_HAM=EFFECTS.register("satisfied_honey_glazed_ham",()->new SatisfiedEffect(0xe6a23c));
    public static final DeferredHolder<MobEffect,MobEffect> SATISFIED_SHEPHERDS_PIE=EFFECTS.register("satisfied_shepherds_pie",()->new SatisfiedEffect(0xc98a4b));
    public static final DeferredHolder<MobEffect,MobEffect> SATISFIED_SUSHI_PLATTER=EFFECTS.register("satisfied_sushi_platter",()->new SatisfiedEffect(0x4fb3a8));
    public static final DeferredHolder<MobEffect,MobEffect> SATISFIED_CAKE=EFFECTS.register("satisfied_cake",()->new SatisfiedEffect(0xf08bb0));
    private KitchenEffects(){}
    public static void register(IEventBus bus){
        EFFECTS.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post event)->KitchenBuffs.syncAll(event.getServer()));
    }
    /** 返回带「舒适」效果的进食组件。 */
    public static net.minecraft.world.item.component.Consumable comfortFood(int ticks){
        return net.minecraft.world.item.component.Consumables.defaultFood()
            .onConsume(new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(
                new net.minecraft.world.effect.MobEffectInstance(COMFORT,ticks,0),1f))
            .build();
    }

    /** 心满意足系列效果使用同一外观类别，具体属性在 KitchenBuffs 中登记。 */
    public static final class SatisfiedEffect extends MobEffect {
        public SatisfiedEffect(int color){super(MobEffectCategory.BENEFICIAL,color);}
    }
    public static final class ComfortEffect extends MobEffect {
        public ComfortEffect(){super(MobEffectCategory.BENEFICIAL,0xf5d6a0);}
        @Override public boolean shouldApplyEffectTickThisTick(int tickCount,int amplification){return tickCount%80==0;}
        @Override public boolean applyEffectTick(ServerLevel level,LivingEntity entity,int amplification){
            if(entity.hasEffect(MobEffects.REGENERATION))return true;
            if(entity instanceof Player player&&player.getFoodData().getSaturationLevel()>0f)return true;
            if(entity.getHealth()<entity.getMaxHealth())entity.heal(1f);
            return true;
        }
    }
}
