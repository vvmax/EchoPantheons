package dev.echopantheons;

import java.util.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.minecraft.client.gui.*;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

final class Signs implements BossGauge.Canvas {
    private static final Map<String,HeldRelic> held=new HashMap<>();
    private static final Theme THEME=new Theme();
    private static Ground terrain;
    private static final Ground.Source SURFACES=new Ground.Source(){
        final net.minecraft.core.BlockPos.MutableBlockPos pos=new net.minecraft.core.BlockPos.MutableBlockPos();
        public int tops(int x,int y,int z){
            var world=Minecraft.getInstance().level;
            if(world==null||!world.hasChunkAt(pos.set(x,y,z)))return Ground.UNKNOWN;
            var state=world.getBlockState(pos);
            if(state.isAir())return 0;
            if(state.isSolidRender())return Ground.FULL;
            var fluid=state.getFluidState();
            double water=fluid.isEmpty()?0:fluid.getHeight(world,pos);
            var shape=state.getBlock() instanceof net.minecraft.world.level.block.SnowLayerBlock?
                state.getShape(world,pos):state.getCollisionShape(world,pos);
            if(shape.isEmpty())return Ground.solid(water);
            // AxisCycle for Y takes the local Z coordinate first, then X.
            var axis=Direction.Axis.Y;
            if(state.getBlock() instanceof net.minecraft.world.level.block.StairBlock){
                return Ground.steps(Math.max(water,shape.max(axis,.25,.25)),Math.max(water,shape.max(axis,.25,.75)),
                    Math.max(water,shape.max(axis,.75,.25)),Math.max(water,shape.max(axis,.75,.75)));
            }
            return Ground.solid(Math.max(water,shape.max(axis)));
        }
    };
    private final Map<String,ItemStack> icons=new HashMap<>();
    private final Map<String,Identifier> textures=new HashMap<>();
    private GuiGraphicsExtractor hud;
    private void draw(GuiGraphicsExtractor graphics){
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||mc.gui.screen()!=null||mc.getDebugOverlay().showDebugScreen())return;
        hud=graphics;
        try{
            int h=hud.guiHeight();
            int bars=((dev.echopantheons.mixin.VanillaBars)mc.gui.hud.getBossOverlay()).echopantheons$events().size();
            int occupied=bars==0?0:Math.min(bars*19+3,h/3+9);
            int w=hud.guiWidth();
            boolean en=!mc.options.languageCode.startsWith("ru");
            int top=BossGauge.CLIENT.draw(this,w,h,occupied);
            int y=mc.player.getActiveEffects().isEmpty()?7:58;
            int side=BossGauge.CLIENT.indicators(this,w,w<424?Math.max(y,top+3):y,Meter.gaze(),en);
            Lookout.CLIENT.draw(this,w,h,top,side);
            if(!mc.player.isSpectator()){
                Meter.draw(this,mc.level.getGameTime(),w,h,top,en);
                if(occupied==0&&top==0&&mc.level.dimension()==Level.OVERWORLD&&mc.getCameraEntity()==mc.player)
                    Compass.CLIENT.draw(this,w,en,mc.player.getX(),mc.player.getZ(),
                        mc.player.getYRot()+(mc.options.getCameraType().isMirrored()?180:0));
            }
        }finally{hud=null;}
    }
    public int width(String text){return Minecraft.getInstance().font.width(text);}
    public void texture(String name,int x,int y,int w,int h){
        var tex=textures.computeIfAbsent(name,k->EchoFabric.id("textures/gui/"+k+".png"));
        hud.blit(GuiPipeline.TEXTURED,tex,x,y,0f,0f,w,h,w,h);
    }
    public void text(int x,int y,String line,int color){hud.text(Minecraft.getInstance().font,line,x,y,color,true);}
    public void icon(String key,int x,int y){hud.item(icons.computeIfAbsent(key,k->FabricContent.stack(k,1)),x,y);}
    public void box(int x,int y,int w,int h,int color){hud.fill(x,y,x+w,y+h,color);}

    private static void play(Soundscape.Note n,float volume,double x,double y,double z){
        SoundSource category=n.key.startsWith("entity.")?(n.friendly?SoundSource.NEUTRAL:SoundSource.HOSTILE):
            n.key.startsWith("rite.")?SoundSource.BLOCKS:SoundSource.PLAYERS;
        var source=new SimpleSoundInstance(EchoFabric.id(n.key),category,volume,n.pitch,
            SoundInstance.createUnseededRandom(),false,0,SoundInstance.Attenuation.LINEAR,x,y,z,false);
        Minecraft.getInstance().getSoundManager().play(source);
    }
    static void tick(Minecraft client){
        ClientPrefs.LOCAL.refresh(client.options.graphicsPreset().get()==net.minecraft.client.GraphicsPreset.FAST||
            client.options.particles().get()==net.minecraft.server.level.ParticleStatus.MINIMAL,
            client.options.hideLightningFlash().get());
        var level=client.level;
        var listener=client.getCameraEntity();
        if(level!=null&&listener!=null&&client.player!=null){
            var pick=client.crosshairPickEntity;
            BossGauge.CLIENT.select(level,(int)level.getGameTime(),client.player.getId(),pick==null?-1:pick.getId(),
                Meter.encounter(),listener.getX(),listener.getY(),listener.getZ(),
                !client.options.languageCode.startsWith("ru"),id->level.getEntity(id) instanceof EchoMob e&&e.isAlive());
        }else BossGauge.CLIENT.select(null,0,0,0,0,0,0,0,false,null);
        if(level!=null&&listener!=null)
            Soundscape.CLIENT.flush(level,listener.getX(),listener.getEyeY(),listener.getZ(),Signs::play);
        else Soundscape.CLIENT.flush(null,0,0,0,Signs::play);
        THEME.tick(client);
        Trails.tick(level,level==null?0:level.getGameTime());
        Traces.CLIENT.tick(level,level==null?0:level.getGameTime(),id->level.getEntity(id) instanceof EchoMob e&&e.isAlive());
        terrain=listener==null?null:Traces.CLIENT.project(SURFACES,listener.getX(),listener.getY(),listener.getZ());
        if(level!=null&&listener!=null&&client.player!=null){
            var main=BossGauge.CLIENT.current();
            double yaw=listener.getYRot()+(client.options.getCameraType().isMirrored()?180:0);
            Lookout.CLIENT.tick(level,Traces.CLIENT.view(),(int)level.getGameTime(),main==null?-1:main.id,
                listener.getX(),listener.getY(),listener.getZ(),yaw,!client.options.languageCode.startsWith("ru"));
        }else Lookout.CLIENT.tick(null,null,0,-1,0,0,0,0,false);
        if(level==null||level.dimension()!=Level.OVERWORLD){Hints.reset();return;}
        if(!Hints.due())return;
        Hints.scan(new Blueprint.Terrain(){
            public String at(Point p){
                var pos=FabricWorld.pos(p);
                if(level.isOutsideBuildHeight(pos)||!level.hasChunkAt(pos))return "unloaded";
                return FabricContent.Field.blockName(level.getBlockState(pos));
            }
            public int mode(Point p){
                var pos=FabricWorld.pos(p);
                return level.hasChunkAt(pos)?level.getBlockState(pos).getValueOrElse(FabricContent.MODE,0):0;
            }
            public boolean solid(Point p){
                var pos=FabricWorld.pos(p);
                return level.hasChunkAt(pos)&&level.getBlockState(pos).isFaceSturdy(level,pos,Direction.UP);
            }
        });
    }
    static void setup(){
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,EchoFabric.id("abilities"),new Signs()::draw);
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{
            Hints.Frame marks=Hints.frame;
            Traces.Frame[] frames=Traces.CLIENT.view();
            Ground snapshot=terrain;
            var level=Minecraft.getInstance().level;
            Flourish[] effects=Trails.follow((id,a)->{
                if(level==null||!(level.getEntity(id) instanceof net.minecraft.world.entity.player.Player p))return false;
                var point=p.getPosition(ctx.levelState().worldPartialTicks);
                a.at(point.x(),point.y(),point.z(),point.y()+p.getEyeHeight(),p.getYRot());
                a.left=p.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT;
                return true;
            });
            if(marks.empty()&&frames.length==0&&effects.length==0)return;
            var camera=ctx.levelState().cameraRenderState.pos;
            double x=camera.x(),y=camera.y(),z=camera.z();
            double age=ctx.levelState().gameTime+(double)ctx.levelState().worldPartialTicks;
            Trails.models(effects,(id,a,b,c,yaw,pitch,roll,size,frame)->{
                HeldRelic model=held.computeIfAbsent(id,HeldRelic::new);
                var stack=ctx.poseStack();
                stack.pushPose();stack.translate((float)(a-x),(float)(b-y),(float)(c-z));
                stack.rotateDegrees(Axis.YP,yaw);stack.rotateDegrees(Axis.XP,pitch);stack.rotateDegrees(Axis.YP,roll);
                stack.scale(size,size,size);stack.translate(-.5f,-.5f,-.5f);
                model.render(stack,ctx.submitNodeCollector(),0x00f000f0,OverlayTexture.NO_OVERLAY,false,null,frame);
                stack.popPose();
            },age);
            ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),RenderTypes.debugQuads(),(pose,buffer)->{
                Glyphs.Sink out=MeshWriter.ink(pose,buffer,x,y,z);
                if(!marks.empty())Glyphs.blueprint(out,marks,x,y,z,age);
                Traces.draw(frames,snapshot,out,x,y,z,age);
                Trails.draw(effects,out,age,x,y,z);
            });
        });
    }
}
