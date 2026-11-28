package cn.yumis.fight;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** 烹饪第一批：清单、注册代码与资源的一致性检查；不启动游戏。 */
class KitchenContentTest {
    private static final String NS="yumis_dungeon_and_fight";
    private static final Path MANIFEST=Path.of("tools","kitchen_content.json");
    private static final Path ASSETS=Path.of("src","main","resources","assets",NS);
    private static final Path DATA=Path.of("src","main","resources","data",NS);
    private static final Path JAVA=Path.of("src","main","java","cn","yumis","fight","modules","professions","platform","KitchenContent.java");

    private static String text(Path path) throws IOException{return Files.readString(path,StandardCharsets.UTF_8);}
    private static JsonObject json(Path path) throws IOException{return JsonParser.parseString(text(path)).getAsJsonObject();}
    private static JsonObject manifest() throws IOException{return json(MANIFEST);}
    private static List<JsonObject> rows(JsonObject root,String name){
        List<JsonObject> result=new ArrayList<>();
        JsonArray array=root.getAsJsonArray(name);
        if(array!=null)for(JsonElement element:array)result.add(element.getAsJsonObject());
        return result;
    }
    private static Set<String> itemIds(JsonObject manifest){
        Set<String> ids=new HashSet<>();
        for(JsonObject row:rows(manifest,"items"))ids.add(row.get("id").getAsString());
        return ids;
    }
    private static Set<String> seeds(JsonObject manifest){
        Set<String> ids=new HashSet<>();
        for(JsonObject crop:rows(manifest,"crops"))ids.add(crop.get("seed").getAsString());
        return ids;
    }
    private static String strip(String id){return id.startsWith(NS+":")?id.substring(NS.length()+1):id;}


    private static int countOccurrences(String text,String needle){
        int count=0,index=0;
        while((index=text.indexOf(needle,index))>=0){count++;index+=needle.length();}
        return count;
    }

    private static void checkName(JsonObject lang,String prefix,String id,List<String> missing){
        String key=prefix+NS+"."+id;
        if(!lang.has(key)||!lang.get(key).getAsString().matches(".*[\\u4e00-\\u9fff].*"))missing.add(key);
    }

    @Test void everyRecipeReferenceIsRegistered() throws IOException{
        JsonObject manifest=manifest();
        Set<String> known=itemIds(manifest);
        for(JsonObject crop:rows(manifest,"crops")){known.add(crop.get("seed").getAsString());known.add(crop.get("produce").getAsString());}
        for(String section:List.of("plants","saplings","knives","stations","feasts","buildings","containers","desserts")){
            for(JsonObject row:rows(manifest,section))known.add(row.get("id").getAsString());
        }
        List<String> unknown=new ArrayList<>();
        for(JsonObject recipe:rows(manifest,"recipes")){
            checkRef(known,recipe.getAsJsonObject("result").get("id").getAsString(),unknown,"产物");
            if(recipe.has("ingredients"))for(JsonElement node:recipe.getAsJsonArray("ingredients"))checkRef(known,ingredientId(node),unknown,"材料");
            if(recipe.has("key"))for(JsonElement node:recipe.getAsJsonObject("key").asMap().values())checkRef(known,ingredientId(node),unknown,"图案");
            if(recipe.has("ingredient"))checkRef(known,ingredientId(recipe.get("ingredient")),unknown,"熔炼材料");
            for(String field:List.of("template","base","addition"))if(recipe.has(field))checkRef(known,recipe.get(field).getAsString(),unknown,"锻造材料");
        }
        for(JsonObject entry:rows(manifest,"cooking")){
            checkRef(known,entry.getAsJsonObject("result").get("id").getAsString(),unknown,"烹饪产物");
            for(JsonElement item:entry.getAsJsonArray("ingredients"))checkRef(known,item.getAsString(),unknown,"烹饪食材");
        }
        for(JsonObject entry:rows(manifest,"juicing")){
            checkRef(known,entry.getAsJsonObject("result").get("id").getAsString(),unknown,"榨汁产物");
            for(JsonElement item:entry.getAsJsonArray("ingredients"))checkRef(known,item.getAsString(),unknown,"榨汁材料");
        }
        for(JsonObject entry:rows(manifest,"cutting")){
            checkRef(known,entry.get("input").getAsString(),unknown,"切割输入");
            for(JsonElement output:entry.getAsJsonArray("outputs"))checkRef(known,output.getAsJsonObject().get("id").getAsString(),unknown,"切割产物");
        }
        assertTrue(unknown.isEmpty(),"配方引用了未登记内容："+unknown.subList(0,Math.min(10,unknown.size())));
    }


    @Test void feastAndCakeAreMythic() throws IOException{
        String content=text(JAVA);
        assertEquals(5,idsIn(content,"ALL_FEAST_IDS"),"大餐拼盘数量应为 5");
        assertEquals(21,idsIn(content,"ALL_CAKE_IDS"),"蛋糕数量应为 21");
        String display=text(Path.of("src","main","java","cn","yumis","fight","bootstrap","ProfessionItemDisplay.java"));
        assertTrue(display.contains("KitchenContent.ALL_FEAST_IDS")&&display.contains("KitchenContent.ALL_CAKE_IDS"),"大餐与蛋糕未接入稀有度登记");
        assertTrue(display.contains("Rarity.MYTHIC"),"缺少神话稀有度登记");
        assertEquals(14,idsIn(content,"ALL_SATISFIED_FOOD_IDS"),"心满意足菜品应为 14");
        assertEquals(21,idsIn(content,"ALL_CAKE_SLICE_IDS"),"蛋糕切片应为 21");
        assertTrue(display.contains("KitchenContent.ALL_SATISFIED_FOOD_IDS")&&display.contains("KitchenContent.ALL_CAKE_SLICE_IDS"),"取食产物未登记神话稀有度");
    }

    private static int idsIn(String content,String field){
        Matcher matcher=Pattern.compile(field+"=java\\.util\\.List\\.of\\(([^)]*)\\)").matcher(content);
        assertTrue(matcher.find(),"缺少清单："+field);
        Matcher ids=Pattern.compile("\"([a-z0-9_]+)\"").matcher(matcher.group(1));
        int count=0;
        while(ids.find())count++;
        return count;
    }


    @Test void satisfiedBuffsAreWired() throws IOException{
        String content=text(JAVA);
        assertEquals(35,Pattern.compile("new KitchenSatisfiedFoodItem\\(").matcher(content).results().count(),"应为 14 道心满意足菜品 + 21 个蛋糕切片");
        String effects=text(JAVA.resolveSibling("KitchenEffects.java"));
        for(String id:List.of("satisfied_roast_chicken","satisfied_stuffed_pumpkin","satisfied_honey_glazed_ham","satisfied_shepherds_pie","satisfied_sushi_platter","satisfied_cake")){
            assertTrue(effects.contains("\""+id+"\""),"缺少效果："+id);
        }
        for(String id:List.of("comfort","satisfied_roast_chicken","satisfied_stuffed_pumpkin","satisfied_honey_glazed_ham","satisfied_shepherds_pie","satisfied_sushi_platter","satisfied_cake")){
            assertTrue(Files.exists(ASSETS.resolve("textures/mob_effect/"+id+".png")),"缺少效果图标："+id);
        }
        String buffs=text(JAVA.resolveSibling("KitchenBuffs.java"));
        assertTrue(buffs.contains("DURATION=72000"),"心满意足效果应持续一小时");
        for(String stat:List.of("Stat.STRENGTH","Stat.PHYSICAL_ATTACK","Stat.MAGICAL_ATTACK","Stat.INTELLIGENCE","Stat.PHYSICAL_DEFENSE","Stat.MAGICAL_DEFENSE","Stat.LIGHT_RESIST","Stat.FIRE_RESIST","Stat.ICE_RESIST","Stat.DARK_RESIST")){
            assertTrue(buffs.contains(stat),"心满意足缺少属性："+stat);
        }
        assertTrue(buffs.contains("player.removeEffect(holder)"),"后吃的效果应顶替之前的心满意足效果");
        assertTrue(text(JAVA.resolveSibling("KitchenCakeBlock.java")).contains("KitchenBuffs.grant"),"蛋糕方块未接入心满意足效果");
    }


    @Test void noMissingTextureFaces() throws IOException{
        List<String> bad=new ArrayList<>();
        for(String folder:List.of("block","custom")){
            Path dir=ASSETS.resolve("models/"+folder);
            if(!Files.isDirectory(dir))continue;
            try(var stream=Files.list(dir)){
                for(Path model:stream.filter(path->path.toString().endsWith(".json")).toList()){
                    if(text(model).contains("#missing"))bad.add(model.getFileName().toString());
                }
            }
        }
        assertTrue(bad.isEmpty(),"模型仍有 #missing 贴图引用："+bad.subList(0,Math.min(10,bad.size())));
    }

    private static String ingredientId(JsonElement node){
        return node.isJsonObject()?node.getAsJsonObject().get("item").getAsString():node.getAsString();
    }

    private static void checkRef(Set<String> known,String id,List<String> unknown,String role){
        if(id.startsWith(NS+":")){String bare=id.split(":", 2)[1];if(!known.contains(bare))unknown.add(role+" "+bare);}
    }
}
