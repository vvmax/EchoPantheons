package dev.echopantheons;

import static java.lang.Math.*;

/** The same animated joints feed the Chronicle, offline album and pose checks.
 * Matrices are row-major 3x4. The character looks down the negative Z axis. */
final class RigView {
    private RigView(){}
    static final class Transform {
        final double[] m;
        Transform(double x,double y,double z,double pitch,double yaw,double roll){
            double a=cos(toRadians(pitch)),b=sin(toRadians(pitch)),c=cos(toRadians(yaw)),d=sin(toRadians(yaw));
            double e=cos(toRadians(roll)),f=sin(toRadians(roll));
            m=new double[]{c*e,b*d*e-a*f,a*d*e+b*f,x,c*f,b*d*f+a*e,a*d*f-b*e,y,-d,b*c,a*c,z};
        }
        Transform(double[] v){m=v;}
        Transform apply(Transform child){
            double[] v=new double[12];
            for(int i=0;i<12;i+=4)for(int j=0;j<4;j++)
                v[i+j]=m[i]*child.m[j]+m[i+1]*child.m[j+4]+m[i+2]*child.m[j+8]+(j==3?m[i+3]:0);
            return new Transform(v);
        }
        double x(double x,double y,double z){return m[0]*x+m[1]*y+m[2]*z+m[3];}
        double y(double x,double y,double z){return m[4]*x+m[5]*y+m[6]*z+m[7];}
        double z(double x,double y,double z){return m[8]*x+m[9]*y+m[10]*z+m[11];}
    }
    interface Visitor { void visit(Mesh.Bone part,Transform world); }
    static void walk(Mesh mesh,Mesh.Pose pose,Transform view,Visitor visitor){
        for(Mesh.Bone root:mesh.roots)gather(root,view,mesh,pose,visitor);
        if(pose!=null&&pose.flight>0&&mesh.projectile!=null){
            Transform spin=new Transform(pose.flightX/mesh.scale,24-pose.flightY/mesh.scale,-pose.flight/mesh.scale,
                pose.spin,0,0);
            Transform center=new Transform(0,mesh.key.equals("thor")?-8.34:0,0,0,0,0);
            visitor.visit(mesh.projectile,view.apply(spin).apply(center));
        }
    }
    private static void gather(Mesh.Bone b,Transform parent,Mesh mesh,Mesh.Pose pose,Visitor visitor){
        if(!b.visible(pose))return;
        if(pose!=null&&pose.flight>0&&b==mesh.projectile)return;
        Transform shift=new Transform(b.lateral(pose),b.height(pose),b.depth(pose),pose==null?b.pitch:b.pitch(pose),
            pose==null?b.yaw:b.yaw(pose),pose==null?b.roll:b.roll(pose));
        if(pose!=null){
            float scale=b.size(pose);
            if(scale!=1)for(int i=0;i<12;i++)if(i%4!=3)shift.m[i]*=scale;
        }
        Transform world=parent.apply(shift);
        for(Mesh.Bone child:b.children)gather(child,world,mesh,pose,visitor);
        visitor.visit(b,world);
    }
}
