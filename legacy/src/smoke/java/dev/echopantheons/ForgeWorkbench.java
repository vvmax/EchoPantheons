package dev.echopantheons;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.world.WorldServer;

final class ForgeWorkbench extends WorkbenchCheck {
    private final WorldServer level;
    ForgeWorkbench(WorldServer level){this.level=level;}

    @Override String craft(String[] grid,Case variant){
        InventoryCrafting input=new InventoryCrafting(new Container(){
            @Override public boolean canInteractWith(EntityPlayer player){return true;}
        },3,3);
        for(int i=0;i<9;i++){
            String id=grid[i];
            if(id.equals("."))continue;
            ItemStack stack=ForgeContent.stack(id,1);
            if(variant==Case.COLOURED&&id.equals("white_wool"))stack.setItemDamage(14);
            if(BLANKS.contains(id))switch(variant){
                case WORN:stack.setItemDamage(13);break;
                case REPAIRED:stack.setRepairCost(3);break;
                case LORE:
                    NBTTagList lines=new NBTTagList();
                    lines.appendTag(new NBTTagString("A keepsake"));
                    NBTTagCompound display=new NBTTagCompound();
                    display.setTag("Lore",lines);stack.setTagInfo("display",display);
                    break;
                case NAMED:stack.setStackDisplayName("An heirloom");break;
                case ENCHANTED:stack.addEnchantment(Enchantment.unbreaking,1);break;
                case BOUND:ForgeContent.tag(stack,"bound");break;
                default:break;
            }
            if(BLANKS.contains(id)&&variant.protectedItem()!=ForgeContent.precious(stack))
                throw new AssertionError(id+" protection "+variant);
            if(stack.getItem().hasContainerItem(stack))throw new AssertionError("Unexpected remainder "+id);
            input.setInventorySlotContents(i,stack);
        }
        ItemStack result=CraftingManager.getInstance().findMatchingRecipe(input,level);
        return result==null?"":ForgeContent.key(result)+" "+result.stackSize;
    }
}
