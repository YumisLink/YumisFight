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

/** 切菜板：放一格食材，用手持工具切割后产物暂存，空手右键取回。 */
public final class KitchenCuttingBoardBlockEntity extends BlockEntity {
    private ItemStack input=ItemStack.EMPTY;
    private final List<ItemStack> outputs=new ArrayList<>();
    public KitchenCuttingBoardBlockEntity(BlockPos pos,BlockState state){super(KitchenContent.CUTTING_BOARD_BE.get(),pos,state);}
    public boolean busy(){return !input.isEmpty()||!outputs.isEmpty();}
    public boolean hasInput(){return !input.isEmpty();}
    public boolean hasOutput(){return !outputs.isEmpty();}
    /** 放上一格食材；已有内容时拒绝，创造模式不消耗。 */
    public boolean place(Player player,ItemStack stack){
        if(stack.isEmpty()||busy())return false;
        input=stack.copyWithCount(1);
        if(!player.getAbilities().instabuild)stack.shrink(1);
        setChanged();
        return true;
    }
    /** 用工具切割：匹配配方才成功，消耗食材并暂存产物，工具扣 1 点耐久。 */
    public boolean cut(Player player,ItemStack tool){
        if(input.isEmpty())return false;
        var cut=KitchenStationRecipes.cut(BuiltInRegistries.ITEM.getKey(input.getItem()).toString());
        if(cut==null||!matches(cut.tool(),tool))return false;
        outputs.clear();
        for(var out:cut.outputs())outputs.add(stack(out.item(),out.count()));
        input=ItemStack.EMPTY;
        if(!player.getAbilities().instabuild){
            int damage=tool.getDamageValue()+1;
            if(damage>=tool.getMaxDamage())tool.shrink(1);
            else tool.setDamageValue(damage);
        }
        setChanged();
        if(player instanceof net.minecraft.server.level.ServerPlayer server&&!outputs.isEmpty())
            cn.yumis.fight.modules.professions.application.ProfessionEvents.cooked(server,BuiltInRegistries.ITEM.getKey(outputs.getFirst().getItem()).getPath());
        return true;
    }
    /** 取走产物。 */
    public boolean take(Player player){
        if(outputs.isEmpty())return false;
        for(var stack:outputs)if(!player.getInventory().add(stack))player.drop(stack,false);
        outputs.clear();
        setChanged();
        return true;
    }
    /** 取回还没切的食材。 */
    public boolean takeBack(Player player){
        if(input.isEmpty())return false;
        if(!player.getInventory().add(input))player.drop(input,false);
        input=ItemStack.EMPTY;
        setChanged();
        return true;
    }
    /** 方块被破坏时把食材与产物掉在原地。 */
    public void dropContents(){
        var level=getLevel();
        if(level==null)return;
        SimpleContainer container=new SimpleContainer(1+outputs.size());
        container.setItem(0,input);
        for(int index=0;index<outputs.size();index++)container.setItem(index+1,outputs.get(index));
        net.minecraft.world.Containers.dropContents(level,worldPosition,container);
        input=ItemStack.EMPTY;
        outputs.clear();
    }
    private static boolean matches(KitchenStationRecipes.Tool tool,ItemStack stack){
        return switch(tool){
            case KNIFE->stack.getItem() instanceof KitchenKnifeItem;
            case AXE->stack.is(net.minecraft.tags.ItemTags.AXES);
            case PICKAXE->stack.is(net.minecraft.tags.ItemTags.PICKAXES);
            case SHOVEL->stack.is(net.minecraft.tags.ItemTags.SHOVELS);
            case SHEARS->stack.getItem() instanceof net.minecraft.world.item.ShearsItem;
        };
    }
    private static ItemStack stack(String id,int count){
        if(id.indexOf(':')<0)return ItemRegistry.item(id,count);
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)),count);
    }
    @Override protected void saveAdditional(ValueOutput out){
        super.saveAdditional(out);
        out.putInt("board_schema",1);
        out.store("input",ItemStack.OPTIONAL_CODEC,input);
        var list=out.childrenList("outputs");
        for(var stack:outputs){var child=list.addChild();child.store("stack",ItemStack.OPTIONAL_CODEC,stack);}
    }
    @Override protected void loadAdditional(ValueInput in){
        super.loadAdditional(in);
        if(in.getIntOr("board_schema",0)!=1){input=ItemStack.EMPTY;outputs.clear();return;}
        input=in.read("input",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        outputs.clear();
        for(var child:in.childrenListOrEmpty("outputs"))outputs.add(child.read("stack",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
    }
}
