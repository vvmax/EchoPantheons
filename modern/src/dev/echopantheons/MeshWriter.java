package dev.echopantheons;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Local to one draw call. Never share a mutable transform across submitted nodes. */
final class MeshWriter {
    private final Vector3f point=new Vector3f(),normal=new Vector3f();
    private final boolean reflected;
    MeshWriter(){this(false);}
    MeshWriter(boolean reflected){this.reflected=reflected;}

    void write(PoseStack.Pose pose,VertexConsumer buffer,Mesh.Bone part,int color,int overlay,int base,int bright){
        float[] v=part.vertices,n=part.normals;
        var matrix=pose.pose();
        for(int start=0,j=0;start<v.length;start+=20,j+=3){
            pose.transformNormal(n[j],n[j+1],n[j+2],normal);
            int light=start<part.glowStart?base:bright;
            // A reflected hand reverses winding. Keep the texture coordinates
            // on their original corners and preserve the outward normal.
            for(int k=0;k<20;k+=5){
                int i=start+(reflected?15-k:k);
                matrix.transformPosition(v[i],v[i+1],v[i+2],point);
                buffer.addVertex(point.x,point.y,point.z,color,v[i+3],v[i+4],overlay,light,normal.x,normal.y,normal.z);
            }
        }
    }

    // Same conversion as Axis.rotationDegrees, reusing one quaternion for the rig.
    private static final float RAD=(float)(Math.PI/180.0);

    void body(PoseStack.Pose root,VertexConsumer buffer,Mesh mesh,Mesh.Pose frame,int tint,int overlay,int light){
        PoseStack joints=new PoseStack();
        joints.last().set(root);
        Quaternionf rotation=new Quaternionf();
        for(Mesh.Bone b:mesh.roots)draw(joints,rotation,buffer,mesh,frame,b,tint,overlay,light);
    }

    private void draw(PoseStack joints,Quaternionf rotation,VertexConsumer buffer,Mesh mesh,Mesh.Pose frame,Mesh.Bone b,
                      int tint,int overlay,int light){
        if(!b.visible(frame))return;
        joints.pushPose();
        joints.translate(b.lateral(frame),b.height(frame),b.depth(frame));
        float scale=b.size(frame);
        if(scale!=1)joints.scale(scale,scale,scale);
        float roll=b.roll(frame),yaw=b.yaw(frame),pitch=b.pitch(frame);
        if(roll!=0)joints.rotate(rotation.rotationZ(roll*RAD));
        if(yaw!=0)joints.rotate(rotation.rotationY(yaw*RAD));
        if(pitch!=0)joints.rotate(rotation.rotationX(pitch*RAD));
        if(b.vertices.length!=0&&(b==mesh.projectile?frame.flight==0:!frame.hidden())){
            int base=Mesh.light(light,frame.reflection(b));
            write(joints.last(),buffer,b,tint,overlay,base,Mesh.light(base,frame.inlay(b)));
        }
        for(Mesh.Bone child:b.children)draw(joints,rotation,buffer,mesh,frame,child,tint,overlay,light);
        joints.popPose();
    }

    /** Untextured warnings use the position/color format. Subtract the camera
     * in double precision before narrowing, including near the world border. */
    static Glyphs.Sink ink(PoseStack.Pose pose,VertexConsumer buffer,double x,double y,double z){
        var matrix=pose.pose();
        var point=new Vector3f();
        return (a,b,c,color)->{
            matrix.transformPosition((float)(a-x),(float)(b-y),(float)(c-z),point);
            buffer.addVertex(point.x,point.y,point.z).setColor(color);
        };
    }
}
