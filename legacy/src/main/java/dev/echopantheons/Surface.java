package dev.echopantheons;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;

/** Cached, disjoint display lists. Lightmap changes must be outside
 * glNewList so we restore the current entity's light, even on a retry. */
final class Surface {
    private static final Map<Mesh.Bone,Surface> CACHE=new IdentityHashMap<>();
    private final int base,glow;

    private Surface(Mesh.Bone b){
        base=compile(b,0,b.glowStart);
        glow=compile(b,b.glowStart,b.vertices.length);
    }
    private static int compile(Mesh.Bone b,int first,int end){
        if(first==end)return 0;
        int list=GL11.glGenLists(1);
        if(list!=0){
            GL11.glNewList(list,GL11.GL_COMPILE);
            emit(b,first,end);
            GL11.glEndList();
        }
        return list;
    }
    private static void emit(Mesh.Bone b,int first,int end){
        float[] v=b.vertices,n=b.normals;
        GL11.glBegin(GL11.GL_QUADS);
        for(int i=first;i<end;i+=20){
            int j=i/20*3;
            GL11.glNormal3f(n[j],n[j+1],n[j+2]);
            for(int t=i;t<i+20;t+=5){
                GL11.glTexCoord2f(v[t+3],v[t+4]);
                GL11.glVertex3f(v[t],v[t+1],v[t+2]);
            }
        }
        GL11.glEnd();
    }
    static void draw(Mesh.Bone b,int reflection,int rune){
        try(Pass pass=new Pass()){pass.draw(b,reflection,rune);}
    }

    /** Keep the original world light across the entire rig, including a
     * bright-to-dark transition. Restore it even when a draw fails. */
    static final class Pass implements AutoCloseable {
        private final float x=OpenGlHelper.lastBrightnessX,y=OpenGlHelper.lastBrightnessY;

        private void light(float value){
            if(value!=OpenGlHelper.lastBrightnessX||y!=OpenGlHelper.lastBrightnessY)
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,value,y);
        }
        void draw(Mesh.Bone b,int reflection,int rune){
            if(b.vertices.length==0)return;
            Surface part=CACHE.computeIfAbsent(b,Surface::new);
            float diffuse=Math.max(x,reflection*16);
            if(b.glowStart>0){
                light(diffuse);
                if(part.base!=0)GL11.glCallList(part.base);
                else emit(b,0,b.glowStart);
            }
            if(b.glowStart<b.vertices.length){
                light(Math.max(diffuse,rune*16));
                if(part.glow!=0)GL11.glCallList(part.glow);
                else emit(b,b.glowStart,b.vertices.length);
            }
        }
        @Override public void close(){light(x);}
    }
}
