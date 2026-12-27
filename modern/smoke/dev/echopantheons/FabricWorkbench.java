package dev.echopantheons;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.component.ItemLore;

final class FabricWorkbench extends WorkbenchCheck {
    private final ServerLevel level;
    FabricWorkbench(ServerLevel level){this.level=level;}

    @Override String craft(String[] grid,Case variant){
        List<ItemStack> slots=new ArrayList<>(9);
        for(String id:grid){
            ItemStack stack=id.equals(".")?ItemStack.EMPTY:FabricContent.stack(id,1);
            if(variant==Case.COLOURED&&id.equals("white_wool"))stack=FabricContent.stack("red_wool",1);
            if(BLANKS.contains(id))switch(variant){
                case WORN->stack.setDamageValue(13);
                case REPAIRED->stack.set(DataComponents.REPAIR_COST,3);
                case LORE->stack.set(DataComponents.LORE,new ItemLore(List.of(Component.literal("A keepsake"))));
                case NAMED->stack.set(DataComponents.CUSTOM_NAME,Component.literal("An heirloom"));
                case ENCHANTED->stack.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(Enchantments.UNBREAKING),1);
                case BOUND->FabricContent.tag(stack,"bound");
            }
            if(BLANKS.contains(id)&&variant.protectedItem()!=FabricContent.precious(stack))
                throw new AssertionError(id+" protection "+variant);
            slots.add(stack);
        }
        var input=CraftingInput.of(3,3,slots);
        var recipe=level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,level);
        if(recipe.isEmpty())return "";
        var match=recipe.get().value();
        for(ItemStack item:match.getRemainingItems(input))if(!item.isEmpty())
            throw new AssertionError("Unexpected remainder "+item);
        ItemStack result=match.assemble(input);
        return FabricContent.key(result)+" "+result.getCount();
    }
}
