package dev.echopantheons;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import org.lwjgl.opengl.GL11;

final class ShrineRenderer implements ISimpleBlockRenderingHandler {
    @Override public int getRenderId(){return ForgeContent.renderId;}
    @Override public boolean shouldRender3DInInventory(int id){return true;}

    @Override public void renderInventoryBlock(Block b,int meta,int model,RenderBlocks render){
        ForgeContent.ShrineBlock block=(ForgeContent.ShrineBlock)b;
        GL11.glPushMatrix();
        try{
            GL11.glTranslatef(-.5f,-.5f,-.5f);
            if(Furnishing.height(block.def.id,0)>1){
                GL11.glTranslatef(.2f,0,.2f);GL11.glScalef(.6f,.6f,.6f);
            }
            Tessellator t=Tessellator.instance;
            t.startDrawingQuads();
            for(Furnishing box:Furnishing.parts(block.def.id,0)){
                render.setRenderBounds(box.x,box.y,box.z,box.u,box.v,box.w);
                IIcon icon=block.icons.get(box.texture);
                t.setNormal(0,-1,0);render.renderFaceYNeg(b,0,0,0,icon);
                t.setNormal(0,1,0);render.renderFaceYPos(b,0,0,0,icon);
                t.setNormal(0,0,-1);render.renderFaceZNeg(b,0,0,0,icon);
                t.setNormal(0,0,1);render.renderFaceZPos(b,0,0,0,icon);
                t.setNormal(-1,0,0);render.renderFaceXNeg(b,0,0,0,icon);
                t.setNormal(1,0,0);render.renderFaceXPos(b,0,0,0,icon);
            }
            t.draw();
        }finally{
            render.setRenderBounds(0,0,0,1,1,1);
            GL11.glPopMatrix();
        }
    }

    @Override public boolean renderWorldBlock(IBlockAccess level,int x,int y,int z,Block b,int id,RenderBlocks render){
        ForgeContent.ShrineBlock block=(ForgeContent.ShrineBlock)b;
        boolean breaking=render.hasOverrideBlockTexture();
        boolean all=render.renderAllFaces;
        render.renderAllFaces=!Furnishing.tile(block.def.id);
        try{
            for(Furnishing box:Furnishing.parts(block.def.id,level.getBlockMetadata(x,y,z))){
                if(!breaking)render.setOverrideBlockTexture(block.icons.get(box.texture));
                render.setRenderBounds(box.x,box.y,box.z,box.u,box.v,box.w);
                render.renderStandardBlock(b,x,y,z);
            }
        }finally{
            render.renderAllFaces=all;
            if(!breaking)render.clearOverrideBlockTexture();
            render.setRenderBounds(0,0,0,1,1,1);
        }
        return true;
    }
}
