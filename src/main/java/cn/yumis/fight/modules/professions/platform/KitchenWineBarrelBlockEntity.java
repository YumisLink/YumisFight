package cn.yumis.fight.modules.professions.platform;

import cn.yumis.fight.platform.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 酒桶方块实体：记录水果家族与陈酿阶段。 */
public final class KitchenWineBarrelBlockEntity extends BlockEntity {
    private static final String[] WORDS={"one","two","three","four","five","six","seven","eight","nine","ten"};
    private static final int FERMENT_TICKS=400;
    /** 一桶酒可以舀出的杯数。 */
    public static final int SERVINGS_PER_BARREL=64;
    private String family="";
    private String input="";
    private int age;
    private int timer;
    private int servings;

    public KitchenWineBarrelBlockEntity(BlockPos pos,BlockState state){super(KitchenContent.WINE_BARREL_BE.get(),pos,state);}
    public boolean isCann(ItemStack stack){return KitchenContent.CANN_ITEM.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());}
    /** 放入水果：必须是已登记果酒家族对应的水果。 */
    public boolean insertFruit(Player player,ItemStack stack){
        if(!family.isEmpty())return false;
        String id=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        String fruitFamily=KitchenContent.WINE_FRUITS.get(id);
        if(fruitFamily==null)return false;
        family=fruitFamily;
        input=id;
        age=0;
        timer=0;
        servings=SERVINGS_PER_BARREL;
        if(!player.getAbilities().instabuild)stack.shrink(1);
        setChanged();
        return true;
    }
    /** 用酒罐取酒；返回 false 表示当前没有可取的酒。 */
    public boolean takeWine(Player player){
        if(family.isEmpty()||age<=0||servings<=0)return false;
        String itemId=age>WORDS.length?"best_"+family+"_wine":family+"_wine_"+WORDS[age-1];
        ItemStack wine=ItemRegistry.item(itemId,1);
        if(wine.isEmpty())return false;
        if(!player.getInventory().add(wine))player.drop(wine,false);
        if(!player.getAbilities().instabuild)player.getInventory().removeItem(player.getInventory().findSlotMatchingItem(new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(KitchenContent.CANN_ITEM)))),1);
        servings--;
        if(servings<=0)emptyBarrel();
        setChanged();
        return true;
    }
    /** 舀空之后回到空桶，需要重新放水果开酿。 */
    private void emptyBarrel(){
        family="";
        input="";
        age=0;
        timer=0;
        servings=0;
        var level=getLevel();
        if(level!=null&&!level.isClientSide()&&getBlockState().getValue(KitchenWineBarrelBlock.STAGE)!=0)
            level.setBlock(worldPosition,getBlockState().setValue(KitchenWineBarrelBlock.STAGE,0),2);
    }
    /** 服务端每刻推进：每 400 刻提升一个陈酿阶段，十段之后变成最佳果酒。 */
    public void tick(){
        var level=getLevel();
        if(level==null||level.isClientSide()||isRemoved())return;
        if(family.isEmpty()||age>WORDS.length)return;
        if(++timer<FERMENT_TICKS)return;
        timer=0;
        age++;
        setChanged();
        int stage=Math.min(age/3,3);
        BlockState state=getBlockState();
        if(state.getValue(KitchenWineBarrelBlock.STAGE)!=stage)level.setBlock(worldPosition,state.setValue(KitchenWineBarrelBlock.STAGE,stage),2);
    }
    public void dropContents(){
        var level=getLevel();
        if(level==null||family.isEmpty())return;
        var box=new net.minecraft.world.SimpleContainer(1);
        ItemStack drop=input.isEmpty()?ItemStack.EMPTY:ItemRegistry.item(input.split(":", 1)[1],1);
        if(drop.isEmpty())drop=ItemRegistry.item(family,1);
        box.setItem(0,drop);
        net.minecraft.world.Containers.dropContents(level,worldPosition,box);
        family="";
        input="";
        age=0;
        timer=0;
    }
    @Override protected void saveAdditional(ValueOutput out){
        super.saveAdditional(out);
        out.putInt("wine_barrel_schema",1);
        out.putString("family",family);
        out.putString("input",input);
        out.putInt("age",age);
        out.putInt("timer",timer);
        out.putInt("servings",servings);
    }
    @Override protected void loadAdditional(ValueInput in){
        super.loadAdditional(in);
        family="";
        input="";
        age=0;
        timer=0;
        servings=0;
        if(in.getIntOr("wine_barrel_schema",0)!=1)return;
        family=in.getStringOr("family","");
        input=in.getStringOr("input","");
        age=in.getIntOr("age",0);
        timer=in.getIntOr("timer",0);
        servings=in.getIntOr("servings",family.isEmpty()?0:SERVINGS_PER_BARREL);
    }
}
