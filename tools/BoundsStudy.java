package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;

/** Sweep poses in client coordinates. Positive "buried" means below the
 * ground plane, "reach" is horizontal along the actor's forward direction. */
public final class BoundsStudy {
    static final class Box {
        double bottom=-1e6,top=1e6,front=1e6,back=-1e6,left=1e6,right=-1e6;
        String heel="",tip="";
        void add(Mesh.Bone b,FrameStudy.Transform parent,Mesh mesh,Mesh.Pose p){
            if(!b.visible(p)||b==mesh.projectile&&p.flight>0)return;
            FrameStudy.Transform local=new FrameStudy.Transform(b.lateral(p),b.height(p),b.depth(p),b.pitch(p),b.yaw(p),b.roll(p));
            double scale=b.size(p);
            for(int i=0;i<12;i++)if(i%4!=3)local.m[i]*=scale;
            FrameStudy.Transform world=parent.apply(local);
            double[] m=world.m;
            for(int i=0;i<b.vertices.length;i+=5){
                double x=b.vertices[i],y=b.vertices[i+1],z=b.vertices[i+2];
                double u=x*m[0]+y*m[1]+z*m[2]+m[3];
                double v=x*m[4]+y*m[5]+z*m[6]+m[7];
                double w=x*m[8]+y*m[9]+z*m[10]+m[11];
                if(v>bottom){bottom=v;heel=b.name;}
                if(w<front){front=w;tip=b.name;}
                left=min(left,u);right=max(right,u);
                top=min(top,v);back=max(back,w);
            }
            for(Mesh.Bone child:b.children)add(child,world,mesh,p);
        }
    }
    static Box sample(Mesh mesh,Mesh.Pose p){
        Box bounds=new Box();
        FrameStudy.Transform world=new FrameStudy.Transform(0,-24,0,0,0,0);
        for(Mesh.Bone root:mesh.roots)bounds.add(root,world,mesh,p);
        return bounds;
    }
    public static void main(String[] args){
        int slot=Integer.parseInt(args[0]);
        float step=Float.parseFloat(args[1]);
        List<String> ids=Arrays.asList(args).subList(2,args.length);
        for(Roster.Kind kind:Roster.ALL.values()){
            if(!ids.isEmpty()&&!ids.contains(kind.id))continue;
            Mesh m=new Mesh(kind);
            int a=slot<0?1:slot,b=slot<0?kind.moves.length:slot;
            for(int act=a;act<=b;act++){
                MotionBook.Take clip=MotionBook.take(kind.id,act);
                if(act>=110&&clip==null||act<100&&act>kind.moves.length)continue;
                Cue c=act>=110||act==0?null:new Cue(kind,act,1,0,0,50,0,0,1,8);
                float from=act>=110?0:c==null?0:-c.wind;
                float to=act>=110?clip.time[clip.time.length-1]:c==null?0:max(c.duration,clip==null?0:clip.time[clip.time.length-1]);
                double low=-1e7,high=-1e7,reach=0,hit=0;
                String joint="",tip="";
                float at=0;
                for(float t=from;t<=to+.001;t+=step){
                    Mesh.Pose p=new Mesh.Pose(kind,t+120,0,act,t-from,c);
                    if(act>=110)p.frame=clip.at(t);
                    if(act==110)p.fallen=t;
                    Box box=sample(m,p);
                    if(c!=null&&c.move.shape.equals("leap")&&t>0&&t<12){
                        double lift=7.6*(t/12.)*(1-t/12.)/m.scale;
                        box.bottom-=lift;
                        box.top-=lift;
                    }
                    if(box.bottom>low){low=box.bottom;joint=box.heel;at=t;}
                    if(-box.front>reach){reach=-box.front;tip=box.tip;}
                    if(abs(t)<.001)hit=-box.front;
                    high=max(high,-box.top);
                }
                System.out.printf(Locale.ROOT,"%s %d %.3f %s %.2f %.2f %.2f %s %.2f%n",
                    kind.id,act,low*m.scale,joint,at,high*m.scale,reach*m.scale,tip,hit*m.scale);
            }
        }
    }
}
