package dev.echopantheons;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import org.lwjgl.opengl.GL11;

final class ShrineRenderer implements ISimpleBlockRenderingHandler {
    // Minecraft 1.7 normally crops an icon to a sub-box's block coordinates.
    // The exported models specify the complete face image on each part.
    // Corner bits select max X, Y, Z in that order. Winding points outward.
    private static final int[][] CORNERS={{6,4,5,7},{3,1,0,2},{7,5,1,3},{2,0,4,6},{2,6,7,3},{4,0,1,5}};
    private static final float[][] NORMALS={{0,0,1},{0,0,-1},{1,0,0},{-1,0,0},{0,1,0},{0,-1,0}};
    private static final float[] LIGHT={.8f,.8f,.62f,.62f,1,.5f};
    private static void draw(ForgeContent.ShrineBlock block,int mode,int x,int y,int z,boolean item){
        Tessellator t=Tessellator.instance;
        for(Furnishing box:Furnishing.parts(block.def.id,mode)){
            IIcon icon=block.icons.get(box.texture);
            for(int i=0;i<6;i++){
                if((box.faces&(1<<i))==0)continue;
                if(item)t.setNormal(NORMALS[i][0],NORMALS[i][1],NORMALS[i][2]);
                else t.setColorOpaque_F(LIGHT[i],LIGHT[i],LIGHT[i]);
                for(int j=0;j<4;j++){
                    int c=CORNERS[i][j];
                    t.addVertexWithUV(x+((c&1)==0?box.x:box.u),y+((c&2)==0?box.y:box.v),
                        z+((c&4)==0?box.z:box.w),j<2?icon.getMinU():icon.getMaxU(),
                        j==0||j==3?icon.getMinV():icon.getMaxV());
                }
            }
        }
    }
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
            draw(block,0,0,0,0,true);
            t.draw();
        }finally{
            render.setRenderBounds(0,0,0,1,1,1);
            GL11.glPopMatrix();
        }
    }

    @Override public boolean renderWorldBlock(IBlockAccess level,int x,int y,int z,Block b,int id,RenderBlocks render){
        ForgeContent.ShrineBlock block=(ForgeContent.ShrineBlock)b;
        boolean breaking=render.hasOverrideBlockTexture();
        if(!breaking&&!Furnishing.tile(block.def.id)){
            Tessellator.instance.setBrightness(b.getMixedBrightnessForBlock(level,x,y,z));
            draw(block,level.getBlockMetadata(x,y,z),x,y,z,false);
            return true;
        }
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
