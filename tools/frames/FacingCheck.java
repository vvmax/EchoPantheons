package dev.echopantheons;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteBuffer;
import javax.imageio.ImageIO;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import org.lwjgl.opengl.GL11;

/** Run in a separate LWJGL 2 process. Compare real depth-tested, textured
 * display lists twice with the exact same camera and animation sample. */
public final class FacingCheck {
    private static final int SIDE=288;
    private static final ByteBuffer BOTH=BufferUtils.createByteBuffer(SIDE*SIDE*4);
    private static final ByteBuffer OUTSIDE=BufferUtils.createByteBuffer(SIDE*SIDE*4);
    private static int views,mirrors,horses,throwsSeen,orbs,peak;
    private static long changed,covered,edges,holes;
    private static EchoClient.SpiritRenderer renderer;

    private static int texture(String id)throws Exception{
        BufferedImage picture;
        try(InputStream asset=Roster.resource("textures/entity/"+id+".png")){
            picture=ImageIO.read(asset);
        }
        int width=picture.getWidth(),height=picture.getHeight();
        ByteBuffer pixels=BufferUtils.createByteBuffer(width*height*4);
        for(int y=0;y<height;y++)for(int x=0;x<width;x++){
            int c=picture.getRGB(x,y);
            pixels.put((byte)(c>>16)).put((byte)(c>>8)).put((byte)c).put((byte)(c>>24));
        }
        pixels.flip();
        int texture=GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D,texture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MIN_FILTER,GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D,GL11.GL_TEXTURE_MAG_FILTER,GL11.GL_NEAREST);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D,0,GL11.GL_RGBA8,width,height,0,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,pixels);
        return texture;
    }

    private static void draw(ByteBuffer pixels,Mesh mesh,Mesh.Pose pose,boolean mirror,boolean weapon){
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT|GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glPushMatrix();
        try(Surface.Pass pass=new Surface.Pass()){
            if(pixels==OUTSIDE&&!mirror)GL11.glEnable(GL11.GL_CULL_FACE);
            else GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glScalef(mirror?mesh.scale:-mesh.scale,-mesh.scale,mesh.scale);
            if(weapon){
                GL11.glRotatef(pose.spin,1,0,0);
                if(pose.id.equals("thor"))GL11.glTranslatef(0,-8.34f,0);
                pass.draw(mesh.projectile,10,15);
            }else{
                GL11.glTranslatef(0,-24,0);
                for(Mesh.Bone root:mesh.roots)renderer.draw(root,pose,mesh,pass);
            }
        }finally{GL11.glPopMatrix();}
        pixels.clear();
        GL11.glReadPixels(0,0,SIDE,SIDE,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,pixels);
        int e=GL11.glGetError();
        if(e!=0)throw new AssertionError("OpenGL error "+e);
    }

    private static boolean blank(ByteBuffer buffer,int at){
        return at<0||at>=buffer.capacity()||(buffer.get(at)==0&&buffer.get(at+1)==0&&buffer.get(at+2)==0);
    }

    private static void compare(Roster.Kind kind,Mesh mesh,Mesh.Pose pose,int yaw,int pitch,boolean mirror,boolean weapon){
        double h=kind.height;
        boolean rolling=pose.ball!=null&&pose.strike>=2;
        double full=weapon?1.6:rolling?2.45:h*(pose.mounted?2.45:pose.ball!=null?3.7:1.85);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GL11.glOrtho(-full*.5,full*.5,-full*.5,full*.5,-64,64);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glLoadIdentity();
        GL11.glRotatef(pitch,1,0,0);
        GL11.glRotatef(180-yaw,0,1,0);
        if(rolling)GL11.glTranslated(0,-.94,-pose.ball.depth*mesh.scale);
        else if(!weapon)GL11.glTranslated(0,-h*(pose.mounted?.72:.5),pose.ball==null?0:1.13);
        draw(BOTH,mesh,pose,mirror,weapon);
        draw(OUTSIDE,mesh,pose,mirror,weapon);
        int diff=0,n=0;
        int stride=SIDE*4;
        for(int j=0;j<BOTH.capacity();j+=4){
            int a=BOTH.getInt(j),b=OUTSIDE.getInt(j);
            if(!blank(BOTH,j))n++;
            if(a!=b){
                diff++;
                if(blank(OUTSIDE,j))holes++;
                if(blank(BOTH,j-4)||blank(BOTH,j+4)||blank(BOTH,j-stride)||blank(BOTH,j+stride))edges++;
            }
        }
        if(diff>16||n==0)System.out.println(kind.id+" "+pose.shape+" "+yaw+" "+pitch+" "+diff+"/"+n);
        if(n==0||diff>Math.max(8,n/200))throw new AssertionError(kind.id+" visible discrepancy "+diff+"/"+n);
        peak=Math.max(peak,diff);
        changed+=diff;covered+=n;views++;
        if(mirror)mirrors++;
        if(weapon)throwsSeen++;
        if(pose.mounted)horses++;
        if(pose.ball!=null)orbs++;
    }

    private static void inspect(Roster.Kind kind){
        Mesh mesh=Mesh.mob(kind);
        for(int angle:new int[]{0,26,90,137,180,266}){
            Mesh.Pose pose=new Mesh.Pose(kind,42+angle,.18f,0,0);
            compare(kind,mesh,pose,angle,angle%57-24,false,false);
        }
        if(kind.elite){
            Mesh.Pose pose=new Mesh.Pose(kind,51,0,0,0);
            Performance.arrival(pose,56);
            compare(kind,mesh,pose,41,9,false,false);
        }
        for(int i=1;i<=kind.moves.length;i++){
            int phase=kind.phase(0);
            while(phase>1&&!kind.inPhase(i,phase))phase--;
            Cue cue=new Cue(kind,i,phase,0,0,0,0,1,0,5);
            if(kind.id.equals("solar_scarab")&&cue.move.shape.equals("boulder")){
                SunBall.prepare(null,cue);
                for(int k=0;k<32;k++){
                    Mesh.Pose rolling=new Mesh.Pose(kind,114,0,i,cue.wind+3+k*.267f,cue);
                    if(rolling.ball==null)throw new AssertionError("Missing orb");
                    compare(kind,mesh,rolling,15+k*11,31-k*2,false,false);
                }
            }
            cue.point(4,0);cue.point(4,2);cue.point(4,-2);
            for(int t:new int[]{-5,1}){
                Mesh.Pose pose=new Mesh.Pose(kind,112+t,0,i,cue.wind+t+.25f,cue);
                compare(kind,mesh,pose,t<0?37:221,t<0?23:-14,false,false);
                if(pose.flight>0&&mesh.projectile!=null)compare(kind,mesh,pose,36,23,false,true);
                for(int j=0;j<pose.reflections();j++){
                    Mesh.Pose echo=pose.reflection(j);
                    if(echo!=null)compare(kind,mesh,echo,29+j*60,12,true,false);
                }
            }
        }
    }

    public static void main(String[] args)throws Exception{
        Display.setDisplayMode(new DisplayMode(SIDE,SIDE));Display.create();
        try{
            OpenGlHelper.initializeTextures();
            System.out.println("graphics "+GL11.glGetString(GL11.GL_RENDERER));
            renderer=new EchoClient.SpiritRenderer();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_LIGHT0);
            GL11.glEnable(GL11.GL_NORMALIZE);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            for(Roster.Kind kind:Roster.ALL.values()){
                int tex=texture(kind.id);
                try{inspect(kind);}finally{GL11.glDeleteTextures(tex);}
            }
            if(covered<1000000||peak>20||holes!=0||mirrors*horses*throwsSeen*orbs==0)
                throw new AssertionError("Discrepancy: holes="+holes+", coverage="+covered+" "+peak+" "+mirrors+" "+horses+" "+throwsSeen+" "+orbs);
            System.out.println("PASS "+views+" views, "+changed+"/"+covered+" visible pixels differ, peak "+peak+
                ", boundary "+edges+", holes "+holes+", mirrors "+mirrors+", mounted "+horses+", thrown "+throwsSeen+", solar orbs "+orbs);
        }finally{Display.destroy();}
    }
}
