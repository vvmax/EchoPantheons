package dev.echopantheons;

import dev.echopantheons.Content.Def;
import java.util.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.creativetab.v1.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.equipment.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.*;

final class FabricContent {
    static final Map<String,Item> ITEMS=new LinkedHashMap<>();
    static final Map<String,ShrineBlock> BLOCKS=new LinkedHashMap<>();
    static final IntegerProperty MODE=IntegerProperty.create("mode",0,15);
    static void register(){
        for(Def d:Content.ITEMS.values()){
            Identifier id=EchoFabric.id(d.id);
            Item.Properties props=new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id));
            if(d.unique())props.stacksTo(1);
            if(d.durability>0)props.durability(d.durability);
            Item item;
            if(d.block){
                BlockBehaviour.Properties properties=BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK,id))
                    .strength(d.fixture?-1:d.seed?.15f:2,d.fixture||d.cat.equals("altar")?3600000:6)
                    .pushReaction(PushReaction.IMMOVEABLE).lightLevel(state->Furnishing.light(d.id,state.getValue(MODE)));
                if(!Furnishing.tile(d.id))properties.noOcclusion();
                if(d.seed)properties.noCollision().randomTicks();
                ShrineBlock block=Registry.register(BuiltInRegistries.BLOCK,id,new ShrineBlock(d,properties));
                BLOCKS.put(d.id,block);
                item=d.cat.equals("altar")?new Portable(block,props.useBlockDescriptionPrefix()):new BlockItem(block,props.useBlockDescriptionPrefix());
            }else if(d.armor){
                ArmorMaterial iron=ArmorMaterials.IRON;
                ResourceKey<EquipmentAsset> art=ResourceKey.create(EquipmentAssets.ROOT_ID,EchoFabric.id(Content.SCHOOL[d.group]));
                ArmorMaterial mat=new ArmorMaterial(20,Map.of(ArmorType.HELMET,3,ArmorType.CHESTPLATE,7,
                    ArmorType.LEGGINGS,6,ArmorType.BOOTS,2),16,iron.equipSound(),0,0,iron.repairIngredient(),art);
                item=new Item(props.humanoidArmor(mat,ArmorType.valueOf(d.cat.toUpperCase(Locale.ROOT))).durability(d.durability));
            }else{
                if(d.cat.equals("food"))props.food(new FoodProperties.Builder()
                    .nutrition(d.attack).saturationModifier(d.attack==4?.5f:.6f).build());
                else if(d.attack>1){
                    props.attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE,new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                            d.attack-1,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED,new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                            d.id.endsWith("axe")||d.id.equals("oni_kanabo")?-3:-2.4,AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND).build());
                }
                if(d.shield())props.component(DataComponents.USE_EFFECTS,new UseEffects(false,false,.65f));
                item=new Relic(d,props);
            }
            ITEMS.put(d.id,Registry.register(BuiltInRegistries.ITEM,id,item));
        }
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,EchoFabric.id("treasury"),
            FabricCreativeModeTab.builder().title(Component.translatable("itemGroup.echopantheons"))
                .icon(()->new ItemStack(ITEMS.get("pantheon_codex"))).build());
        CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,EchoFabric.id("treasury")))
            .register(output->ITEMS.forEach((k,v)->{
                    if(!Content.ITEMS.get(k).fixture)output.accept(v);
                }));
    }
    static String key(ItemStack stack){
        if(stack.isEmpty())return "";
        Identifier id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if(id.getNamespace().equals(Roster.DOMAIN))return id.getPath();
        if(!id.getNamespace().equals("minecraft"))return "";
        String path=id.getPath();
        if(path.endsWith("_wool"))return "white_wool";
        return path.equals("salmon")?"cod":path;
    }
    static ItemStack stack(String id,int count){
        Item item=ITEMS.get(id);
        if(item==null)item=BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(id));
        if(item==null||item==Items.AIR)throw new IllegalArgumentException(id);
        return new ItemStack(item,count);
    }
    static boolean precious(ItemStack stack){
        return stack.isEnchanted()||stack.has(DataComponents.CUSTOM_NAME)||stack.has(DataComponents.CUSTOM_DATA)
            ||!stack.getOrDefault(DataComponents.LORE,ItemLore.EMPTY).lines().isEmpty();
    }
    static String tag(ItemStack stack){
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getStringOr("Echo","");
    }
    static void tag(ItemStack stack,String text){
        CustomData.update(DataComponents.CUSTOM_DATA,stack,t->t.putString("Echo",text));
    }

    static final class Portable extends BlockItem {
        Portable(ShrineBlock block,Properties properties){super(block,properties);}
        @Override protected boolean placeBlock(net.minecraft.world.item.context.BlockPlaceContext ctx,BlockState state){
            String data=tag(ctx.getItemInHand());
            if(!Ritual.portable(data)||!(ctx.getLevel() instanceof ServerLevel level))return super.placeBlock(ctx,state);
            FabricWorld w=new FabricWorld(level);
            Point pos=FabricWorld.point(ctx.getClickedPos());
            String key=((ShrineBlock)getBlock()).def.id;
            if(!Ritual.validTicket(w,pos,key,data))return false;
            BlockState prior=level.getBlockState(ctx.getClickedPos());
            if(!super.placeBlock(ctx,state))return false;
            if(Ritual.redeem(w,pos,key,data))return true;
            level.setBlock(ctx.getClickedPos(),prior,Block.UPDATE_ALL);
            return false;
        }
        @Override public void appendHoverText(ItemStack s,TooltipContext ctx,TooltipDisplay display,Consumer<Component> add,TooltipFlag flags){
            String data=tag(s);
            if(Ritual.portable(data))add.accept(Component.literal(Ritual.label(data,Language.client.get())));
        }
    }

    static class Relic extends Item {
        final Def def;
        Relic(Def d,Properties props){super(props);def=d;}
        @Override public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx){
            if(ctx.getHand()!=InteractionHand.MAIN_HAND||!def.id.equals("abundance_bowl"))return InteractionResult.PASS;
            if(!(ctx.getPlayer() instanceof ServerPlayer player))return InteractionResult.SUCCESS;
            var p=new FabricWorld.Visitor(player);var at=FabricWorld.point(ctx.getClickedPos());
            if(!p.reach(at)||Powers.field(p.world(),at)==null)return InteractionResult.PASS;
            return Powers.hand(p,at)?InteractionResult.SUCCESS:InteractionResult.FAIL;
        }
        @Override public int getUseDuration(ItemStack s,LivingEntity holder){
            return def.shield()?60:super.getUseDuration(s,holder);
        }
        @Override public ItemUseAnimation getUseAnimation(ItemStack s){
            return def.shield()?ItemUseAnimation.BLOCK:super.getUseAnimation(s);
        }
        @Override public InteractionResult use(Level world,Player p,InteractionHand hand){
            if(hand!=InteractionHand.MAIN_HAND||p.isSpectator())return super.use(world,p,hand);
            if(def.shield()&&(!p.isShiftKeyDown()||def.cooldown==0)){
                if(p instanceof ServerPlayer player&&!new FabricWorld.Visitor(player).raise())return InteractionResult.FAIL;
                p.startUsingItem(hand);
                return InteractionResult.CONSUME;
            }
            if(Powers.active(def)&&!def.charm()){
                if(p instanceof ServerPlayer player)Powers.hand(new FabricWorld.Visitor(player),null);
                // The authoritative cue drives this gesture, including a refused use.
                return InteractionResult.CONSUME;
            }
            return super.use(world,p,hand);
        }
        @Override public void hurtEnemy(ItemStack stack,LivingEntity target,LivingEntity attacker){
            if(def.durability>0)stack.hurtAndBreak(1,attacker,InteractionHand.MAIN_HAND);
        }
        @Override public void appendHoverText(ItemStack s,TooltipContext ctx,TooltipDisplay display,Consumer<Component> add,TooltipFlag flags){
            for(String line:Language.client.get().details(def,tag(s)))add.accept(Component.literal(line));
        }
    }

    static class Field implements Garden.Soil {
        final ServerLevel level;
        Field(ServerLevel l){level=l;}
        @Override public String block(int x,int y,int z){
            BlockPos p=new BlockPos(x,y,z);
            if(!level.hasChunkAt(p)||level.isOutsideBuildHeight(p))return "unloaded";
            return blockName(level.getBlockState(p));
        }
        static String blockName(BlockState b){
            if(b.isAir())return "air";
            if(b.getBlock() instanceof ShrineBlock sb)return sb.def.id;
            Identifier id=BuiltInRegistries.BLOCK.getKey(b.getBlock());
            return id.getNamespace().equals("minecraft")?id.getPath():"other";
        }
        @Override public int mode(int x,int y,int z){
            BlockPos p=new BlockPos(x,y,z);
            return level.hasChunkAt(p)?level.getBlockState(p).getValueOrElse(MODE,0):0;
        }
        @Override public boolean set(int x,int y,int z,String id,int mode){
            BlockPos p=new BlockPos(x,y,z);
            if(!level.hasChunkAt(p))return false;
            return level.setBlock(p,placement(id,mode),Block.UPDATE_CLIENTS);
        }
        static BlockState placement(String id,int mode){
            ShrineBlock own=BLOCKS.get(id);
            if(own!=null)return own.defaultBlockState().setValue(MODE,mode);
            return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(id)).defaultBlockState();
        }
    }
    static class ShrineBlock extends Block {
        final Def def;
        final VoxelShape[] bounds=new VoxelShape[16];
        ShrineBlock(Def d,Properties props){
            super(props);def=d;
            registerDefaultState(stateDefinition.any().setValue(MODE,0));
            for(int i=0;i<16;i++){
                double r=Furnishing.half(d.id);
                bounds[i]=Shapes.box(.5-r,0,.5-r,.5+r,Furnishing.height(d.id,i),.5+r);
            }
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){
            builder.add(MODE);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState state,ServerLevel level,BlockPos pos,boolean moved){
            if(def.id.equals(Waystones.BLOCK)&&!level.getBlockState(pos).is(this))
                Waystones.removed(new FabricWorld(level),FabricWorld.point(pos));
            super.affectNeighborsAfterRemoval(state,level,pos,moved);
        }
        @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p){
            if(!def.seed)return true;
            Block below=l.getBlockState(p.below()).getBlock();
            return below==Blocks.FARMLAND||def.id.equals("olive_sapling")&&(below==Blocks.DIRT||below==Blocks.GRASS_BLOCK);
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext ctx){
            return bounds[s.getValue(MODE)];
        }
        @Override protected void randomTick(BlockState s,ServerLevel l,BlockPos p,RandomSource random){
            if(!def.seed)return;
            if(!canSurvive(s,l,p)){l.destroyBlock(p,true);return;}
            if(random.nextInt(3)==0&&l.getRawBrightness(p,0)>=8)
                Garden.grow(new Field(l),def.id,p.getX(),p.getY(),p.getZ(),false);
        }
        @Override protected List<ItemStack> getDrops(BlockState state,LootParams.Builder params){
            ArrayList<ItemStack> stacks=new ArrayList<>();
            Garden.harvest(def,state.getValue(MODE),params.getLevel().getRandom().nextFloat())
                .forEach((id,n)->stacks.add(stack(id,n)));
            return stacks;
        }
    }
}
