package dev.echopantheons;

import java.nio.ByteBuffer;
import java.util.Random;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

/** Compare the old per-rectangle path to the Forge overlay batch at the
 * framebuffer. Texture and string callbacks mark draw boundaries. */
public final class PanelCheck implements BossGauge.Canvas {
    private static final int W=560,H=304;
    private static final ByteBuffer direct=BufferUtils.createByteBuffer(W*H*4);
    private static final ByteBuffer grouped=BufferUtils.createByteBuffer(W*H*4);
    private final Panels fills=new Panels();
    private boolean batch;
    private int boxes,groups,total,calls,run;
    private void flush(){
        if(run==0)return;
        if(batch){
            groups+=(run+95)/96;
            fills.flush();
        }
        run=0;
    }
    public void box(int x,int y,int w,int h,int argb){
        if(w==0||h==0)return;
        if(batch){fills.add(x,y,w,h,argb);boxes++;}
        else Gui.drawRect(x,y,x+w,y+h,argb);
        run++;
    }
    public void text(int x,int y,String line,int color){
        flush();
        Gui.drawRect(x,y,x+width(line),y+7,color);
    }
    public int width(String s){return s.length()*6;}
    public void texture(String id,int x,int y,int w,int h){
        flush();
        Gui.drawRect(x,y,x+w,y+h,0x80674223);
    }
    public void icon(String id,int x,int y){texture(id,x,y,16,16);}

    private void battle(String name,int action){
        Roster.Kind kind=Roster.ALL.get(name);
        BossGauge hud=new BossGauge();
        Lookout extra=new Lookout();
        int flags=name.equals("nameless")?23<<Finale.LIT:0;
        Cue cast=new Cue(kind,action,2,0,0,0,8,0,-1,8);
        int start=100-cast.wind+8;
        BossGauge.View view=new BossGauge.View();
        view.offer(hud,this,kind,40,BattleReport.pack(kind.hp,2,81,0,false,false),
                2,"",flags,start,100,cast,0,0,8,90,kind.hp);
        hud.select(this,100,2,40,0,0,0,0,false,id->true);
        Traces.Frame[] warnings=new Traces.Frame[2];
        for(int i=0;i<2;i++){
            Cue c=new Cue(Roster.ALL.get("loki"),Cue.KNIFE,2,i,0,0,8,0,-1,8);
            warnings[i]=new Traces.Frame(51+i,c,100-c.wind+4+i,"");
        }
        extra.tick(this,warnings,100,40,0,0,0,0,false);
        int y=hud.draw(this,W,H,0);
        int right=hud.indicators(this,W,7,name.equals("medusa")?78:0,false);
        extra.draw(this,W,H,y,right);
    }

    private void stress(int seed){
        Random r=new Random(seed);
        for(int j=0;j<3;j++){
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(8+j*41,10+j*35,460-j*23,184-j*22);
            for(int i=0;i<254;i++){
                box(r.nextInt(W),r.nextInt(H),r.nextInt(91)-45,r.nextInt(81)-40,r.nextInt());
                if(i==147)texture("overlay",26,115,131,31);
            }
            flush();
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }
    }

    private void picture(boolean batched,String name,int code){
        batch=batched;boxes=groups=0;
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        if(name.isEmpty())stress(code);else battle(name,code);
        flush();
        ByteBuffer data=batch?grouped:direct;
        data.clear();
        GL11.glReadPixels(0,0,W,H,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,data);
        int err=GL11.glGetError();
        if(err!=0||!GL11.glIsEnabled(GL11.GL_TEXTURE_2D)||GL11.glIsEnabled(GL11.GL_BLEND))
            throw new AssertionError("OpenGL state "+err);
    }

    private void check(String name,int code){
        picture(false,name,code);picture(true,name,code);
        if(!direct.equals(grouped))throw new AssertionError("Framebuffer changed: "+name+" "+code);
        if(groups>=boxes||groups<=0)throw new AssertionError(name+" "+boxes+" -> "+groups);
        if(!name.isEmpty()){
            System.out.println(name+" "+boxes+" -> "+groups);
            total+=boxes;calls+=groups;
        }
    }

    public static void main(String[] args)throws Exception{
        Display.setDisplayMode(new DisplayMode(W,H));Display.create();
        try{
            OpenGlHelper.initializeTextures();
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glLoadIdentity();
            GL11.glOrtho(0,W,H,0,-1,1);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glClearColor(.34f,.78f,.11f,1);
            PanelCheck test=new PanelCheck();
            for(String key:new String[]{"loki","thor","nameless","medusa","sekhmet","draugr_jarl"})
                test.check(key,key.equals("loki")?2:1);
            for(int seed=1;seed<=36;seed++)test.check("",seed);
            System.out.println("PASS "+test.total+" rectangles to "+test.calls+" batches, 42 pixel comparisons");
        }finally{Display.destroy();}
    }
}
