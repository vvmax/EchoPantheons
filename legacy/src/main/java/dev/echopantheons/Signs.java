package dev.echopantheons;

import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.block.*;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.opengl.GL11;

public final class Signs implements BossGauge.Canvas {
    private final Minecraft mc=Minecraft.getMinecraft();
    private final Panels fills=new Panels();
    private final RenderItem renderer=new RenderItem();
    private static final Theme THEME=new Theme();
    private static Ground terrain;
    // Stair metadata points uphill. At an outer turn only the common
    // high quadrant survives, at an inner turn both high halves remain.
    private static final int[] DX={1,-1,0,0},DZ={0,0,1,-1};
    private static final int[] RISE={Ground.steps(.5,1,.5,1),Ground.steps(1,.5,1,.5),
        Ground.steps(.5,.5,1,1),Ground.steps(1,1,.5,.5)};
    private static int stair(net.minecraft.world.World w,int x,int y,int z){
        if(!(w.getBlock(x,y,z) instanceof BlockStairs))return -1;
        int meta=w.getBlockMetadata(x,y,z);
        return (meta&4)==0?meta&3:-1;
    }
    private static final Ground.Source SURFACES=(x,y,z)->{
        net.minecraft.world.World w=Minecraft.getMinecraft().theWorld;
        if(w==null||!w.blockExists(x,y,z))return Ground.UNKNOWN;
        Block b=w.getBlock(x,y,z);
        if(b==net.minecraft.init.Blocks.air)return 0;
        if(b.isOpaqueCube())return Ground.FULL;
        int meta=w.getBlockMetadata(x,y,z);
        // Do not touch the mutable Block bounds shared with the integrated server.
        if(b instanceof BlockSlab)return (meta&8)==0?Ground.solid(.5):Ground.FULL;
        if(b instanceof BlockCarpet)return Ground.solid(.0625);
        if(b instanceof BlockSnow)return Ground.solid(((meta&7)+1)/8.);
        if(b instanceof BlockFarmland)return Ground.solid(.9375);
        if(b instanceof BlockLiquid)return Ground.solid(1-BlockLiquid.getLiquidHeightPercent(meta));
        if(b instanceof BlockStairs){
            if((meta&4)!=0)return Ground.FULL;
            int side=meta&3;
            int rise=RISE[side];
            for(int s=1;s>=-1;s-=2){
                int turn=stair(w,x+s*DX[side],y,z+s*DZ[side]);
                if(turn<0||(side&2)==(turn&2))continue;
                if(stair(w,x-s*DX[turn],y,z-s*DZ[turn])==side)continue;
                rise=Ground.turn(rise,RISE[turn],s>0);break;
            }
            return rise;
        }
        if(b instanceof ForgeContent.ShrineBlock){
            Content.Def def=((ForgeContent.ShrineBlock)b).def;
            return def.seed?0:Ground.solid(Furnishing.height(def.id,meta));
        }
        return b.getMaterial().blocksMovement()&&b.renderAsNormalBlock()?Ground.FULL:0;
    };
    private final Map<String,ItemStack> icons=new HashMap<>();
    private final Map<String,ResourceLocation> textures=new HashMap<>();
    private final Map<String,Mesh.Bone> held=new HashMap<>();
    public int width(String text){return mc.fontRenderer.getStringWidth(text);}
    public void texture(String name,int x,int y,int w,int h){
        fills.flush();
        ResourceLocation texture=textures.computeIfAbsent(name,k->new ResourceLocation(Roster.DOMAIN,"textures/gui/"+k+".png"));
        GL11.glColor4f(1,1,1,1);
        GL11.glEnable(GL11.GL_BLEND);GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        mc.getTextureManager().bindTexture(texture);
        Gui.func_146110_a(x,y,0f,0f,w,h,w,h);
        GL11.glDisable(GL11.GL_BLEND);
    }
    public void text(int x,int y,String line,int color){fills.flush();mc.fontRenderer.drawStringWithShadow(line,x,y,color);}
    public void icon(String key,int x,int y){
        fills.flush();
        RenderHelper.enableGUIStandardItemLighting();
        renderer.renderItemAndEffectIntoGUI(mc.fontRenderer,mc.getTextureManager(),
            icons.computeIfAbsent(key,k->ForgeContent.stack(k,1)),x,y);
        RenderHelper.disableStandardItemLighting();
    }
    public void box(int x,int y,int w,int h,int color){fills.add(x,y,w,h,color);}
    @SubscribeEvent public void meters(RenderGameOverlayEvent.Post event){
        if(event.type!=RenderGameOverlayEvent.ElementType.ALL||mc.theWorld==null||mc.thePlayer==null||
                mc.currentScreen!=null||mc.gameSettings.showDebugInfo||mc.gameSettings.hideGUI)return;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_CURRENT_BIT|GL11.GL_COLOR_BUFFER_BIT|GL11.GL_TEXTURE_BIT);
        try{
            GL11.glDisable(GL11.GL_DEPTH_TEST);GL11.glDisable(GL11.GL_LIGHTING);
            int occupied=net.minecraft.entity.boss.BossStatus.statusBarTime>0?21:0;
            boolean en=!mc.gameSettings.language.startsWith("ru");
            int w=event.resolution.getScaledWidth(),h=event.resolution.getScaledHeight();
            int top=BossGauge.CLIENT.draw(this,w,h,occupied);
            int side=BossGauge.CLIENT.indicators(this,w,w<424?Math.max(7,top+3):7,Meter.gaze(),en);
            Lookout.CLIENT.draw(this,w,h,top,side);
            Meter.draw(this,mc.theWorld.getTotalWorldTime(),w,h,top,en);
            if(occupied==0&&top==0&&mc.theWorld.provider.dimensionId==0&&mc.renderViewEntity==mc.thePlayer)
                Compass.CLIENT.draw(this,w,en,mc.thePlayer.posX,mc.thePlayer.posZ,
                    mc.thePlayer.rotationYaw+(mc.gameSettings.thirdPersonView==2?180:0));
            fills.flush();
        }finally{fills.discard();GL11.glPopAttrib();}
    }
    @SubscribeEvent public void sand(EntityViewRenderEvent.RenderFogEvent event){
        if(mc.theWorld!=null&&Meter.dust(mc.theWorld.getTotalWorldTime())){
            GL11.glFogf(GL11.GL_FOG_START,Math.min(6,event.farPlaneDistance*.4f));
            GL11.glFogf(GL11.GL_FOG_END,Math.min(16,event.farPlaneDistance));
        }
    }
    @SubscribeEvent public void color(EntityViewRenderEvent.FogColors event){
        if(mc.theWorld!=null&&Meter.dust(mc.theWorld.getTotalWorldTime())){
            event.red=.77f;event.green=.57f;event.blue=.36f;
        }
    }
    static void setup(){
        MinecraftForge.EVENT_BUS.register(THEME);
        MinecraftForge.EVENT_BUS.register(new Signs());
    }
    private static void play(Soundscape.Note n,float volume,double x,double y,double z){
        Minecraft.getMinecraft().getSoundHandler().playSound(new net.minecraft.client.audio.PositionedSoundRecord(
            new ResourceLocation(Roster.DOMAIN,n.key),volume,n.pitch,(float)x,(float)y,(float)z));
    }
    static void tick(Minecraft client){
        ClientPrefs.LOCAL.refresh(!client.gameSettings.fancyGraphics||client.gameSettings.particleSetting>=2,false);
        Entity listener=client.renderViewEntity;
        if(client.theWorld!=null&&listener!=null&&client.thePlayer!=null){
            Entity pick=client.objectMouseOver==null?null:client.objectMouseOver.entityHit;
            BossGauge.CLIENT.select(client.theWorld,(int)client.theWorld.getTotalWorldTime(),client.thePlayer.getEntityId(),
                pick==null?-1:pick.getEntityId(),Meter.encounter(),listener.posX,listener.posY,listener.posZ,
                !client.gameSettings.language.startsWith("ru"),id->{
                    Entity e=client.theWorld.getEntityByID(id);
                    return e instanceof EchoMob&&e.isEntityAlive();
                });
        }else BossGauge.CLIENT.select(null,0,0,0,0,0,0,0,false,null);
        if(client.theWorld!=null&&listener!=null)
            Soundscape.CLIENT.flush(client.theWorld,listener.posX,listener.posY+listener.getEyeHeight(),listener.posZ,Signs::play);
        else Soundscape.CLIENT.flush(null,0,0,0,Signs::play);
        THEME.tick(client);
        Trails.tick(client.theWorld,client.theWorld==null?0:client.theWorld.getTotalWorldTime());
        Traces.CLIENT.tick(client.theWorld,client.theWorld==null?0:client.theWorld.getTotalWorldTime(),
            id->{
                Entity e=client.theWorld.getEntityByID(id);
                return e instanceof EchoMob&&e.isEntityAlive();
            });
        terrain=listener==null?null:Traces.CLIENT.project(SURFACES,listener.posX,listener.posY-listener.yOffset,listener.posZ);
        if(client.theWorld!=null&&listener!=null&&client.thePlayer!=null){
            BossGauge.View main=BossGauge.CLIENT.current();
            double yaw=listener.rotationYaw+(client.gameSettings.thirdPersonView==2?180:0);
            Lookout.CLIENT.tick(client.theWorld,Traces.CLIENT.view(),(int)client.theWorld.getTotalWorldTime(),
                main==null?-1:main.id,listener.posX,listener.posY-listener.yOffset,listener.posZ,
                yaw,!client.gameSettings.language.startsWith("ru"));
        }else Lookout.CLIENT.tick(null,null,0,-1,0,0,0,0,false);
        if(client.theWorld==null||client.theWorld.provider.dimensionId!=0){Hints.reset();return;}
        if(!Hints.due())return;
        ForgeContent.Field field=new ForgeContent.Field(client.theWorld);
        Hints.scan(new Blueprint.Terrain(){
            public String at(Point p){return field.block(p.x,p.y,p.z);}
            public int mode(Point p){return field.mode(p.x,p.y,p.z);}
            public boolean solid(Point p){
                if(!field.level.blockExists(p.x,p.y,p.z))return false;
                Block block=field.level.getBlock(p.x,p.y,p.z);
                return block.isSideSolid(field.level,p.x,p.y,p.z,ForgeDirection.UP)&&!block.getMaterial().isLiquid();
            }
        });
    }
    @SubscribeEvent public void frame(RenderWorldLastEvent event){
        Minecraft mc=Minecraft.getMinecraft();
        Traces.Frame[] frames=Traces.CLIENT.view();
        Ground snapshot=terrain;
        Flourish[] effects=Trails.follow((id,a)->{
            Entity e=mc.theWorld==null?null:mc.theWorld.getEntityByID(id);
            if(!(e instanceof net.minecraft.entity.player.EntityPlayer))return false;
            double f=event.partialTicks,x=e.lastTickPosX+(e.posX-e.lastTickPosX)*f,
                y=e.lastTickPosY+(e.posY-e.lastTickPosY)*f-e.yOffset,z=e.lastTickPosZ+(e.posZ-e.lastTickPosZ)*f;
            a.at(x,y,z,y+(e.isSneaking()?1.49:1.62),e.rotationYaw);
            return true;
        });
        Hints.Frame marks=Hints.frame;
        if(mc.theWorld==null||mc.renderViewEntity==null||marks.empty()&&frames.length==0&&effects.length==0)return;
        Entity view=mc.renderViewEntity;
        double dt=event.partialTicks;
        double x=view.lastTickPosX+(view.posX-view.lastTickPosX)*dt;
        double y=view.lastTickPosY+(view.posY-view.lastTickPosY)*dt;
        double z=view.lastTickPosZ+(view.posZ-view.lastTickPosZ)*dt;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_COLOR_BUFFER_BIT|GL11.GL_CURRENT_BIT|GL11.GL_DEPTH_BUFFER_BIT|GL11.GL_TEXTURE_BIT|GL11.GL_LIGHTING_BIT);
        try{
            double age=mc.theWorld.getTotalWorldTime()+dt;
            GL11.glColor4f(1,1,1,1);
            GL11.glDisable(GL11.GL_CULL_FACE);GL11.glDisable(GL11.GL_LIGHTING);
            Trails.models(effects,(id,a,b,c,yaw,pitch,roll,size,pose)->{
                mc.getTextureManager().bindTexture(textures.computeIfAbsent(id,
                    k->new ResourceLocation(Roster.DOMAIN,"textures/entity/held/"+k+".png")));
                GL11.glPushMatrix();
                GL11.glTranslated(a-x,b-y,c-z);
                GL11.glRotatef(yaw,0,1,0);GL11.glRotatef(pitch,1,0,0);GL11.glRotatef(roll,0,1,0);
                GL11.glScalef(size/16,-size/16,-size/16);
                HeldRelic.draw(held.computeIfAbsent(id,k->Mesh.held(k).roots.get(0)),pose,11,15);
                GL11.glPopMatrix();
            },age);
            GL11.glDisable(GL11.GL_TEXTURE_2D);GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            Tessellator t=Tessellator.instance;
            t.startDrawingQuads();
            Glyphs.Sink out=(a,b,c,color)->{
                t.setColorRGBA_I(color&0xffffff,color>>>24);
                t.addVertex(a-x,b-y,c-z);
            };
            Trails.draw(effects,out,age,x+ActiveRenderInfo.objectX,y+ActiveRenderInfo.objectY,z+ActiveRenderInfo.objectZ);
            if(!marks.empty())Glyphs.blueprint(out,marks,x,y,z,age);
            Traces.draw(frames,snapshot,out,x,y,z,age);
            t.draw();
        }finally{GL11.glPopAttrib();}
    }
}
