package dev.echopantheons;

import java.util.ArrayList;
import static java.lang.Math.*;

/** The same animated joints feed the Chronicle, offline album and pose checks.
 * Matrices are row-major 3x4. The character looks down the negative Z axis. */
final class RigView {
    static final class Transform {
        final double[] m=new double[12];
        Transform(){}
        Transform(double x,double y,double z,double pitch,double yaw,double roll){
            set(x,y,z,pitch,yaw,roll);
        }
        Transform set(double x,double y,double z,double pitch,double yaw,double roll){
            double a=cos(toRadians(pitch)),b=sin(toRadians(pitch)),c=cos(toRadians(yaw)),d=sin(toRadians(yaw));
            double e=cos(toRadians(roll)),f=sin(toRadians(roll));
            m[0]=c*e;m[1]=b*d*e-a*f;m[2]=a*d*e+b*f;m[3]=x;
            m[4]=c*f;m[5]=b*d*f+a*e;m[6]=a*d*f-b*e;m[7]=y;
            m[8]=-d;m[9]=b*c;m[10]=a*c;m[11]=z;
            return this;
        }
        Transform apply(Transform child){return apply(child,new Transform());}
        Transform apply(Transform child,Transform out){
            if(out==this||out==child)throw new IllegalArgumentException("Aliased transform");
            for(int i=0;i<12;i+=4)for(int j=0;j<4;j++)
                out.m[i+j]=m[i]*child.m[j]+m[i+1]*child.m[j+4]+m[i+2]*child.m[j+8]+(j==3?m[i+3]:0);
            return out;
        }
        double x(double x,double y,double z){return m[0]*x+m[1]*y+m[2]*z+m[3];}
        double y(double x,double y,double z){return m[4]*x+m[5]*y+m[6]*z+m[7];}
        double z(double x,double y,double z){return m[8]*x+m[9]*y+m[10]*z+m[11];}
    }

    /** Joint transforms are distinct and remain valid until the next walk
     * on this instance. Each portrait owns its own workspace. */
    interface Visitor { void visit(Mesh.Bone part,Transform world); }
    private final Transform local=new Transform();
    private final ArrayList<Transform> joints=new ArrayList<>();
    private int used;
    private Transform next(){
        if(used==joints.size())joints.add(new Transform());
        return joints.get(used++);
    }

    /** Grip is at the origin of the root. Axes Y and Z are inverted
     * relative to the native item display transform. */
    void held(Mesh.Bone root,Grip g,Transform hand,Visitor visitor){
        used=0;
        Transform parent=hand;
        if(g!=Grip.REST){
            parent=hand.apply(local.set(0,0,0,g.pitch,0,0),next());
            parent=parent.apply(local.set(0,0,0,0,-g.yaw,0),next());
            parent=parent.apply(local.set(0,0,0,0,0,-g.roll),next());
        }
        visitor.visit(root,parent);
        for(int i=0;i<root.children.size();i++){
            Mesh.Bone b=root.children.get(i);
            local.set(b.x,g.height(b),b.z,0,g.yaw(b),g.roll(b));
            visitor.visit(b,parent.apply(local,next()));
        }
    }

    void walk(Mesh mesh,Mesh.Pose pose,Transform view,Visitor visitor){
        used=0;
        for(int i=0;i<mesh.roots.size();i++)gather(mesh.roots.get(i),view,mesh,pose,visitor);
        if(pose!=null&&pose.flight>0&&mesh.projectile!=null){
            local.set(pose.flightX/mesh.scale,24-pose.flightY/mesh.scale,-pose.flight/mesh.scale,pose.spin,0,0);
            Transform spin=view.apply(local,next());
            local.set(0,mesh.key.equals("thor")?-8.34:0,0,0,0,0);
            visitor.visit(mesh.projectile,spin.apply(local,next()));
        }
    }
    private void gather(Mesh.Bone b,Transform parent,Mesh mesh,Mesh.Pose pose,Visitor visitor){
        if(!b.visible(pose))return;
        if(pose!=null&&pose.flight>0&&b==mesh.projectile)return;
        local.set(b.lateral(pose),b.height(pose),b.depth(pose),pose==null?b.pitch:b.pitch(pose),
            pose==null?b.yaw:b.yaw(pose),pose==null?b.roll:b.roll(pose));
        if(pose!=null){
            float scale=b.size(pose);
            if(scale!=1)for(int i=0;i<12;i++)if(i%4!=3)local.m[i]*=scale;
        }
        Transform world=parent.apply(local,next());
        for(int i=0;i<b.children.size();i++)gather(b.children.get(i),world,mesh,pose,visitor);
        visitor.visit(b,world);
    }
}
