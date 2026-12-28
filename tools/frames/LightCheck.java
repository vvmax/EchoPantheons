package dev.echopantheons;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import net.minecraft.client.renderer.OpenGlHelper;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

public class LightCheck {
    static FloatBuffer buffer=BufferUtils.createFloatBuffer(16);
    static int edges,before,after,draws;
    static float prev;
    static void check(float x,float y){
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glGetFloat(GL11.GL_CURRENT_TEXTURE_COORDS,buffer);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        if(buffer.get(0)!=x||buffer.get(1)!=y||OpenGlHelper.lastBrightnessX!=x||OpenGlHelper.lastBrightnessY!=y)
            throw new AssertionError(buffer.get(0)+"/"+buffer.get(1)+" vs "+x+"/"+y);
        int e=GL11.glGetError();if(e!=0)throw new AssertionError(e);
    }
    static void edge(float target){
        if(target!=prev)after++;
        prev=target;edges++;
    }
    static void exercise(ArrayList<Mesh.Bone> parts,float x,float y,Random r){
        OpenGlHelper.setLightmapTextureCoords(GL13.GL_TEXTURE1,x,y);
        prev=x;
        check(x,y);
        try(Surface.Pass pass=new Surface.Pass()){
            for(Mesh.Bone b:parts){
                int reflection=r.nextInt(11),rune=reflection+r.nextInt(16-reflection);
                float last=x;
                if(b.glowStart>0){
                    last=Math.max(x,reflection*16);
                    if(last!=x)before++;
                    edge(last);
                }
                if(b.glowStart<b.vertices.length){
                    if(last<rune*16)before++;
                    last=Math.max(last,rune*16);
                    edge(last);
                }
                if(last!=x)before++;
                pass.draw(b,reflection,rune);
                check(last,y);
                draws++;
            }
        }
        edge(x);
        check(x,y);
        try(Surface.Pass pass=new Surface.Pass()){
            pass.draw(parts.get(0),11,15);
            throw new IllegalStateException("interrupted");
        }catch(IllegalStateException ex){
            if(!"interrupted".equals(ex.getMessage()))throw ex;
        }
        check(x,y);
    }
    public static void main(String[] args)throws Exception{
        Display.setDisplayMode(new DisplayMode(96,96));Display.create();
        try{
            OpenGlHelper.initializeTextures();
            System.out.println("graphics "+GL11.glGetString(GL11.GL_RENDERER));
            Random r=new Random(33263);
            for(Roster.Kind k:Roster.ALL.values()){
                Mesh m=new Mesh(k);
                ArrayList<Mesh.Bone> list=new ArrayList<>();
                for(Mesh.Bone b:m.bones)if(b.vertices.length!=0)list.add(b);
                for(float x:new float[]{0,6.21f,33,96,173.2f,240}){
                    Collections.shuffle(list,r);
                    exercise(list,x,r.nextFloat()*240,r);
                }
            }
            System.out.println("PASS "+draws+" parts "+edges+" edges "+before+" to "+after);
        }finally{Display.destroy();}
    }
}
