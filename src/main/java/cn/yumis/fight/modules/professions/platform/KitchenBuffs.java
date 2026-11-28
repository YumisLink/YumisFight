package cn.yumis.fight.modules.professions.platform;

import cn.yumis.fight.modules.attributes.api.AttributeServices;
import cn.yumis.fight.modules.attributes.api.AttributeSources;
import cn.yumis.fight.modules.attributes.api.Stat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.registries.DeferredHolder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 「心满意足」系列食物增益：同一时间只保留一个，后吃的顶替前一个。 */
public final class KitchenBuffs {
    public static final int DURATION=72000;
    public static final String SOURCE="yumis_dungeon_and_fight:kitchen_satisfied";
    private static final Map<String,DeferredHolder<net.minecraft.world.effect.MobEffect,net.minecraft.world.effect.MobEffect>> EFFECTS=new LinkedHashMap<>();
    private static final Map<String,List<AttributeSources.Value>> VALUES=new LinkedHashMap<>();
    private KitchenBuffs(){}
    static{
        effect("satisfied_roast_chicken",KitchenEffects.SATISFIED_ROAST_CHICKEN,ratio(Stat.STRENGTH,.10));
        effect("satisfied_stuffed_pumpkin",KitchenEffects.SATISFIED_STUFFED_PUMPKIN,resist(320));
        effect("satisfied_honey_glazed_ham",KitchenEffects.SATISFIED_HONEY_GLAZED_HAM,ratio(Stat.PHYSICAL_ATTACK,.10));
        effect("satisfied_shepherds_pie",KitchenEffects.SATISFIED_SHEPHERDS_PIE,ratio(Stat.MAGICAL_ATTACK,.10));
        effect("satisfied_sushi_platter",KitchenEffects.SATISFIED_SUSHI_PLATTER,ratio(Stat.INTELLIGENCE,.10));
        effect("satisfied_cake",KitchenEffects.SATISFIED_CAKE,List.of(
            value(Stat.PHYSICAL_DEFENSE,.20,AttributeSources.Operation.BASE_RATIO),
            value(Stat.MAGICAL_DEFENSE,.20,AttributeSources.Operation.BASE_RATIO)));
    }
    private static void effect(String id,DeferredHolder<net.minecraft.world.effect.MobEffect,net.minecraft.world.effect.MobEffect> holder,List<AttributeSources.Value> values){
        EFFECTS.put(id,holder);
        VALUES.put(id,values);
    }
    private static AttributeSources.Value value(Stat stat,double amount,AttributeSources.Operation operation){
        return new AttributeSources.Value(stat,amount,operation,AttributeSources.Stage.CHARACTER);
    }
    private static List<AttributeSources.Value> ratio(Stat stat,double amount){
        return List.of(value(stat,amount,AttributeSources.Operation.BASE_RATIO));
    }
    private static List<AttributeSources.Value> resist(double amount){
        return List.of(value(Stat.LIGHT_RESIST,amount,AttributeSources.Operation.ADD),
            value(Stat.FIRE_RESIST,amount,AttributeSources.Operation.ADD),
            value(Stat.ICE_RESIST,amount,AttributeSources.Operation.ADD),
            value(Stat.DARK_RESIST,amount,AttributeSources.Operation.ADD));
    }
    /** 吃下对应食物：清掉其它心满意足效果，挂上新效果并替换属性来源。 */
    public static void grant(ServerPlayer player,String buff){
        DeferredHolder<net.minecraft.world.effect.MobEffect,net.minecraft.world.effect.MobEffect> target=EFFECTS.get(buff);
        if(target==null)return;
        for(DeferredHolder<net.minecraft.world.effect.MobEffect,net.minecraft.world.effect.MobEffect> holder:EFFECTS.values())player.removeEffect(holder);
        player.addEffect(new MobEffectInstance(target,DURATION,0));
        applySource(player,buff);
    }
    /** 每 20 刻同步一次：效果到期或重新登录时清理/恢复属性来源。 */
    public static void syncAll(MinecraftServer server){
        if(server==null)return;
        if(server.getTickCount()%20!=0)return;
        for(ServerPlayer player:server.getPlayerList().getPlayers())sync(player);
    }
    private static void sync(ServerPlayer player){
        String active=null;
        for(Map.Entry<String,DeferredHolder<net.minecraft.world.effect.MobEffect,net.minecraft.world.effect.MobEffect>> entry:EFFECTS.entrySet()){
            if(player.hasEffect(entry.getValue())){active=entry.getKey();break;}
        }
        if(active==null)clearSource(player);
        else applySource(player,active);
    }
    private static void applySource(ServerPlayer player,String buff){
        AttributeSources sources=AttributeServices.attributes(player.getUUID());
        List<AttributeSources.Value> values=VALUES.get(buff);
        if(values==null)return;
        synchronized(sources){
            var before=sources.snapshot();
            var existing=before.stream().filter(source->source.id().equals(SOURCE)).findFirst();
            if(existing.isPresent()&&existing.get().values().equals(values))return;
            long revision=Math.incrementExact(sources.revision());
            List<AttributeSources.Source> next=new ArrayList<>(before.stream().filter(source->!source.id().equals(SOURCE)).toList());
            next.add(new AttributeSources.Source(SOURCE,revision,List.copyOf(values)));
            sources.replace(revision,next);
        }
    }
    private static void clearSource(ServerPlayer player){
        AttributeSources sources=AttributeServices.attributes(player.getUUID());
        synchronized(sources){
            var before=sources.snapshot();
            if(before.stream().noneMatch(source->source.id().equals(SOURCE)))return;
            long revision=Math.incrementExact(sources.revision());
            sources.replace(revision,new ArrayList<>(before.stream().filter(source->!source.id().equals(SOURCE)).toList()));
        }
    }
}
