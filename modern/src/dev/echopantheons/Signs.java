package dev.echopantheons;

import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;

final class Signs {
    static void tick(Minecraft client){
        var level=client.level;
        Traces.CLIENT.tick(level,level==null?0:level.getGameTime(),id->level.getEntity(id) instanceof EchoMob);
        if(level==null||level.dimension()!=Level.OVERWORLD){Hints.reset();return;}
        if(Hints.blocks.isEmpty())return;
        Hints.tick((p,c,floor)->{
            var at=FabricWorld.pos(p);
            if(!level.hasChunkAt(at))return true;
            var state=level.getBlockState(at);
            String key=state.isAir()?"air":state.getBlock() instanceof FabricContent.ShrineBlock b?
                b.def.id:BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
            if(key.startsWith("minecraft:"))key=key.substring(10);
            return Hints.same(key,state.getValueOrElse(FabricContent.MODE,0),c,floor,state.isFaceSturdy(level,at,Direction.UP));
        });
    }
    static void setup(){
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{
            List<Point> marks=Hints.blocks;
            Traces.Frame[] frames=Traces.CLIENT.view();
            if(marks.isEmpty()&&frames.length==0)return;
            var camera=ctx.levelState().cameraRenderState.pos;
            double x=camera.x(),y=camera.y(),z=camera.z();
            double age=ctx.levelState().gameTime+(double)ctx.levelState().worldPartialTicks;
            ctx.submitNodeCollector().submitCustomGeometry(ctx.poseStack(),RenderTypes.debugQuads(),(pose,buffer)->{
                Glyphs.Sink out=(a,b,c,color)->buffer.addVertex(pose,(float)(a-x),(float)(b-y),(float)(c-z)).setColor(color);
                if(!marks.isEmpty())Glyphs.blueprint(out,marks,x,y,z,age);
                Traces.draw(frames,out,x,y,z,age);
            });
        });
    }
}
