package dev.echopantheons;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import org.lwjgl.opengl.GL11;

/** Consecutive flat GUI quads in painter's order. Text, art and changes
 * of scissor rectangle form boundaries. Never hold the game's shared
 * Tessellator while asking a font or another mod for measurements. */
final class Panels {
    private final int[] quads=new int[5*96];
    private int count;

    void add(int x,int y,int width,int height,int argb){
        if(width==0||height==0)return;
        if(count==quads.length)flush();
        quads[count++]=Math.min(x,x+width);
        quads[count++]=Math.min(y,y+height);
        quads[count++]=Math.max(x,x+width);
        quads[count++]=Math.max(y,y+height);
        quads[count++]=argb;
    }
    void discard(){count=0;}
    void flush(){
        int n=count;
        if(n==0)return;
        count=0;
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA,GL11.GL_ONE,GL11.GL_ZERO);
        Tessellator t=Tessellator.instance;
        t.startDrawingQuads();
        for(int i=0;i<n;i+=5){
            int x=quads[i],y=quads[i+1],u=quads[i+2],v=quads[i+3],color=quads[i+4];
            t.setColorRGBA_I(color&0xffffff,color>>>24);
            t.addVertex(u,y,0);
            t.addVertex(x,y,0);
            t.addVertex(x,v,0);
            t.addVertex(u,v,0);
        }
        t.draw();
        GL11.glColor4f(1,1,1,1);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_BLEND);
    }
}
