package cn.yumis.fight.modules.professions.platform;

import cn.yumis.fight.platform.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import java.util.*;

/** 煎锅方块实体：两份食材、锅底要热，按烹饪表出锅。 */
public final class KitchenSkilletBlockEntity extends BlockEntity {
    public static final int SLOTS=2;
    private final List<ItemStack> contents=new ArrayList<>();
    private ItemStack result=ItemStack.EMPTY;
    private int progress;

    public KitchenSkilletBlockEntity(BlockPos pos,BlockState state){super(KitchenContent.SKILLET_BE.get(),pos,state);}
    public boolean hasResult(){return !result.isEmpty();}

    public boolean insert(Player player,ItemStack stack){
        if(stack.isEmpty()||hasResult()||contents.size()>=SLOTS)return false;
        contents.add(stack.copyWithCount(1));
        if(!player.getAbilities().instabuild)stack.shrink(1);
        setChanged();
        return true;
    }
    public boolean takeBack(Player player){
        if(hasResult()||contents.isEmpty())return false;
        ItemStack stack=contents.remove(contents.size()-1);
        if(!player.getInventory().add(stack))player.drop(stack,false);
        setChanged();
        return true;
    }
    public boolean take(Player player){
        if(result.isEmpty())return false;
        ItemStack stack=result;
        result=ItemStack.EMPTY;
        if(!player.getInventory().add(stack))player.drop(stack,false);
        if(player instanceof net.minecraft.server.level.ServerPlayer server)
            cn.yumis.fight.modules.professions.application.ProfessionEvents.cooked(server,BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
        setChanged();
        return true;
    }
    public void clear(Player player){
        for(ItemStack stack:contents)if(!player.getInventory().add(stack))player.drop(stack,false);
        contents.clear();
        if(!result.isEmpty()){if(!player.getInventory().add(result))player.drop(result,false);result=ItemStack.EMPTY;}
        progress=0;
        setChanged();
    }
    /** 服务端每刻推进烹饪：锅底必须仍是热源。 */
    public void tick(){
        var level=getLevel();
        if(level==null||level.isClientSide()||isRemoved())return;
        if(!result.isEmpty()||contents.isEmpty())return;
        if(!KitchenCookingPotBlock.heatSource(level.getBlockState(worldPosition.below()))){progress=0;return;}
        var recipe=KitchenStationRecipes.cook(ids());
        if(recipe==null){progress=0;return;}
        progress++;
        if(progress<recipe.time())return;
        contents.clear();
        progress=0;
        result=stack(recipe.item(),recipe.count());
        setChanged();
    }
    private List<String> ids(){
        List<String> ids=new ArrayList<>(contents.size());
        for(ItemStack stack:contents)ids.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        return ids;
    }
    public void dropContents(){
        var level=getLevel();
        if(level==null)return;
        SimpleContainer box=new SimpleContainer(contents.size()+1);
        for(int index=0;index<contents.size();index++)box.setItem(index,contents.get(index));
        box.setItem(contents.size(),result);
        net.minecraft.world.Containers.dropContents(level,worldPosition,box);
        contents.clear();
        result=ItemStack.EMPTY;
        progress=0;
    }
    private static ItemStack stack(String id,int count){
        if(id.indexOf(':')<0)return ItemRegistry.item(id,count);
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)),count);
    }
    @Override protected void saveAdditional(ValueOutput out){
        super.saveAdditional(out);
        out.putInt("skillet_schema",1);
        var list=out.childrenList("contents");
        for(ItemStack stack:contents){var child=list.addChild();child.store("stack",ItemStack.OPTIONAL_CODEC,stack);}
        out.store("result",ItemStack.OPTIONAL_CODEC,result);
        out.putInt("progress",progress);
    }
    @Override protected void loadAdditional(ValueInput in){
        super.loadAdditional(in);
        contents.clear();
        if(in.getIntOr("skillet_schema",0)!=1){result=ItemStack.EMPTY;progress=0;return;}
        for(var child:in.childrenListOrEmpty("contents"))contents.add(child.read("stack",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        result=in.read("result",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        progress=in.getIntOr("progress",0);
    }
}
