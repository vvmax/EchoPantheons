package dev.echopantheons;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Arrays;

/** Exercise the real VertexConsumer defaults, normal transform and pose stack
 * against the previous per-bone submission path, without an OpenGL context. */
public final class RenderCheck {
    private static final int TINT=0xaf58d2b7,OVERLAY=0x51637,LIGHT=0x800083;
    private static final class Trace implements VertexConsumer {
        int[] values=new int[8192];
        int size,vertices;
        void integer(int x){
            if(size==values.length)values=Arrays.copyOf(values,size*2);
            values[size++]=x;
        }
        void number(float x){
            if(!Float.isFinite(x))throw new AssertionError("Invalid vertex");
            integer(x==0?0:Float.floatToIntBits(x));
        }
        public Trace addVertex(float x,float y,float z){vertices++;number(x);number(y);number(z);return this;}
        public Trace setColor(int argb){integer(argb);return this;}
        public Trace setColor(int r,int g,int b,int a){return setColor(a<<24|r<<16|g<<8|b);}
        public Trace setUv(float u,float v){number(u);number(v);return this;}
        public Trace setUv1(int u,int v){integer(u);integer(v);return this;}
        public Trace setUv2(int u,int v){integer(u);integer(v);return this;}
        public Trace setUv3(float u,float v){throw new AssertionError();}
        public Trace setNormal(float x,float y,float z){number(x);number(y);number(z);return this;}
        public Trace setLineWidth(float lineWidth){throw new AssertionError();}
    }

    private final Trace before=new Trace(),after=new Trace();
    private final MeshWriter writer=new MeshWriter();
    private long vertices;
    private int frames,meshes,actions;

    private void compare(String key){
        int i=Arrays.mismatch(before.values,0,before.size,after.values,0,after.size);
        if(i>=0||before.vertices!=after.vertices)
            throw new AssertionError(key+" divergence at field "+i+" of "+before.size+"/"+after.size);
        frames++;vertices+=before.vertices;
        before.size=before.vertices=after.size=after.vertices=0;
    }

    private void surface(Mesh.Bone part,PoseStack.Pose pose,int base,int bright){
        float[] v=part.vertices,n=part.normals;
        for(int i=0;i<v.length;i+=5){
            int j=i/20*3;
            before.addVertex(pose,v[i],v[i+1],v[i+2]).setColor(TINT).setUv(v[i+3],v[i+4])
                .setOverlay(OVERLAY).setLight(i<part.glowStart?base:bright).setNormal(pose,n[j],n[j+1],n[j+2]);
        }
    }

    private void original(PoseStack stack,Mesh m,Mesh.Pose p,Mesh.Bone b){
        if(!b.visible(p))return;
        stack.pushPose();
        stack.translate(b.lateral(p),b.height(p),b.depth(p));
        float scale=b.size(p);
        if(scale!=1)stack.scale(scale,scale,scale);
        stack.rotate(Axis.ZP.rotationDegrees(b.roll(p)));
        stack.rotate(Axis.YP.rotationDegrees(b.yaw(p)));
        stack.rotate(Axis.XP.rotationDegrees(b.pitch(p)));
        if(b==m.projectile?p.flight==0:!p.hidden()){
            int base=Mesh.light(LIGHT,p.reflection(b));
            surface(b,stack.last(),base,Mesh.light(base,p.inlay(b)));
        }
        for(Mesh.Bone child:b.children)original(stack,m,p,child);
        stack.popPose();
    }

    private PoseStack view(int index){
        PoseStack stack=new PoseStack();
        stack.translate(.254f,-1.62f,-6.617f);
        stack.rotate(Axis.XP.rotationDegrees(13));
        stack.rotate(Axis.YP.rotationDegrees(-28));
        switch(index%3){
            case 0 -> stack.scale(-.075f,-.075f,.075f);
            case 1 -> stack.scale(.075f,-.075f,.075f);
            case 2 -> stack.scale(.05f,.04f,-.07f);
        }
        stack.translate(0,-24,0);
        return stack;
    }

    private void frame(Mesh m,Mesh.Pose p,String name){
        PoseStack stack=view(frames);
        for(Mesh.Bone b:m.roots)original(stack,m,p,b);
        writer.body(stack.last(),after,m,p,TINT,OVERLAY,LIGHT);
        compare(name);
    }

    private void check(Mesh m){
        meshes++;
        for(int i=0;i<3;i++){
            PoseStack stack=view(i);
            for(Mesh.Bone b:m.bones){
                surface(b,stack.last(),LIGHT,Mesh.light(LIGHT,14));
                writer.write(stack.last(),after,b,TINT,OVERLAY,LIGHT,Mesh.light(LIGHT,14));
            }
            compare(m.key+" raw "+i);
        }
    }

    private void actor(Roster.Kind k){
        Mesh m=new Mesh(k);
        check(m);
        frame(m,new Mesh.Pose(k,44,.12f,0,0),k.id);
        frame(m,new Mesh.Pose(k,22,0,0,0).with(Battle.SHADE),k.id+" shade");
        for(int a=1;a<=k.moves.length;a++){
            actions++;
            Cue c=new Cue(k,a,1,0,0,80,0,0,1,8);
            for(float dt:new float[]{-c.wind*.5f,0,6.25f}){
                frame(m,new Mesh.Pose(k,44+dt,0,a,c.wind+dt,c),k.id+" "+a+" @"+dt);
            }
        }
    }

    private void leftHand(Mesh mesh){
        // Reflect points independently of the sign on the pose stack.
        // Each quad must reverse the winding with the UV still attached.
        PoseStack hand=new PoseStack();
        hand.scale(-1/16f,-1/16f,-1/16f);
        PoseStack mirror=new PoseStack();
        mirror.scale(1/16f,-1/16f,-1/16f);
        MeshWriter reflected=new MeshWriter(true);
        int bright=Mesh.light(LIGHT,14);
        for(Mesh.Bone b:mesh.bones){
            float[] v=b.vertices,n=b.normals;
            for(int q=0;q<v.length;q+=20){
                int j=q/20*3;
                for(int i=q+15;i>=q;i-=5){
                    before.addVertex(mirror.last(),-v[i],v[i+1],v[i+2]).setColor(TINT).setUv(v[i+3],v[i+4])
                        .setOverlay(OVERLAY).setLight(i<b.glowStart?LIGHT:bright)
                        .setNormal(mirror.last(),-n[j],n[j+1],n[j+2]);
                }
            }
            reflected.write(hand.last(),after,b,TINT,OVERLAY,LIGHT,bright);
        }
        compare(mesh.key+" left");
    }

    private void signs(){
        var pose=view(2).last();
        for(double origin:new double[]{0,29999990.125,-29999990.125}){
            Glyphs.Sink out=MeshWriter.ink(pose,after,origin,72,origin);
            for(int i=-256;i<=256;i++){
                double x=origin+i/96.0,y=72-i/123.0,z=origin+i/111.0;
                before.addVertex(pose,(float)(x-origin),(float)(y-72),(float)(z-origin)).setColor(TINT);
                out.put(x,y,z,TINT);
            }
            compare("ink "+origin);
        }
    }

    public static void main(String[] args){
        RenderCheck test=new RenderCheck();
        for(Roster.Kind k:Roster.ALL.values())test.actor(k);
        for(String item:Content.HELD.keySet()){
            Mesh mesh=Mesh.held(item);
            test.check(mesh);test.leftHand(mesh);
        }
        for(Content.Def item:Content.ITEMS.values())if(item.armor)test.check(Mesh.worn(item.id));
        test.check(Mesh.diadem());
        test.signs();
        if(test.meshes!=123||test.actions!=165||test.vertices<1000000)throw new AssertionError("Coverage "+test.actions);
        System.out.println("Render PASS "+test.meshes+" meshes, "+test.actions+" attacks, "+
            test.frames+" samples, "+test.vertices+" identical vertices");
    }
}
