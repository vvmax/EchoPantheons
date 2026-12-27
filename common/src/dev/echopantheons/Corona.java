package dev.echopantheons;

import static java.lang.Math.*;
import static dev.echopantheons.Observatory.*;

/** Client-only ornaments. The renderer already translated to the entity.
 * Resolve the actual position of each emblem through its animated parents,
 * so a beam stays pinned even during an about-face or the final collapse. */
final class Corona {
    static final int[] TONES={0x77f1ff,0xa4ff8a,0xffa4ea,0xff984d,0xffdf67};
    private Corona(){}
    static boolean visible(Mesh.Pose p){
        return p.rift!=null&&p.rift.king&&(p.rift.crest>=0||(p.mode&(Finale.CROWNED|Finale.ERASED))!=0);
    }
    static void anchor(Motion a,Mesh.Bone target,Mesh.Pose p,double scale,double yaw){
        double x=target.lateral(p),y=target.height(p),z=target.depth(p);
        for(Mesh.Bone b=target.parent;b!=null;b=b.parent){
            double pitch=toRadians(b.pitch(p)),turn=toRadians(b.yaw(p)),roll=toRadians(b.roll(p)),s=b.size(p);
            double j=y*cos(pitch)-z*sin(pitch),k=y*sin(pitch)+z*cos(pitch);
            double i=x*cos(turn)+k*sin(turn);
            z=b.depth(p)+s*(k*cos(turn)-x*sin(turn));
            y=b.height(p)+s*(i*sin(roll)+j*cos(roll));
            x=b.lateral(p)+s*(i*cos(roll)-j*sin(roll));
        }
        double t=toRadians(180-yaw);
        a.x=scale*(-x*cos(t)+z*sin(t));a.z=scale*(z*cos(t)+x*sin(t));a.y=scale*(24-y);
    }
    static void draw(Mesh mesh,Mesh.Pose p,float yaw,double x,double y,double z,Glyphs.Sink out){
        boolean dark=(p.mode&Finale.ERASED)!=0;
        boolean link=(p.mode&Finale.CROWNED)!=0;
        Point c=origin((x>0?1:0)+(z>0?2:0));
        boolean arena=abs(x-c.x)<24&&abs(z-c.z)<24&&abs(y-c.y)<14;
        Motion a=new Motion();
        for(Mesh.Bone b:mesh.bones){
            if(!b.name.startsWith("coronet_"))continue;
            int slot=b.name.charAt(8)-'0',tint=TONES[slot];
            double px=c.x+.5+PYLONS[slot][0]-x,py=c.y+2.-y,pz=c.z+.5+PYLONS[slot][1]-z;
            if(dark&&arena&&(p.mode&(1<<(Finale.LIT+slot)))==0){
                double dy=.53+.11*sin(p.age*.15+slot);
                gem(out,px,py+dy,pz,.19,p.age*.08,tint,255);
                gem(out,px,py+dy+.47,pz,.09,-p.age*.08,tint,171);
            }
            if(!link&&slot!=p.rift.crest)continue;
            anchor(a,b,p,mesh.scale,yaw);
            if(slot==p.rift.crest){
                for(int j=0;j<7;j++){
                    double t=p.age*.086+j*2*PI/7,r=.54*p.rift.rise;
                    gem(out,a.x+r*cos(t),a.y+r*sin(t)*.49,a.z+r*sin(t),.056,t,tint,(int)(244*p.rift.rise));
                }
            }
            if(link&&arena)strand(out,a,px,py,pz,p.age+slot*7,p.rift.fade,tint);
        }
    }
    private static void gem(Glyphs.Sink out,double x,double y,double z,double r,double spin,int tint,int alpha){
        int edge=(alpha<<24)|tint,light=(alpha<<24)|0xfffce1;
        double a=cos(spin)*r,b=sin(spin)*r;
        for(int i=0;i<4;i++){
            out.put(x,y+r*1.74,z,light);out.put(x+a,y,z+b,edge);
            out.put(x,y-r*1.74,z,edge);out.put(x-b,y,z+a,i%2==0?edge:light);
            double t=a;a=-b;b=t;
        }
    }
    private static void strand(Glyphs.Sink out,Motion start,double x,double y,double z,double age,double fade,int tint){
        double dx=x-start.x,dy=y-start.y,dz=z-start.z;
        double len=max(.1,hypot(dx,dz)),nx=dz/len,nz=-dx/len;
        double ax=start.x,ay=start.y,az=start.z;
        for(int j=1;j<=20;j++){
            double t=j*.05,path=sin(t*PI),h=path*(2.5+.32*sin(age*.11+4*t));
            double sway=.14*sin(16*t-age*.18)*path;
            double bx=start.x+dx*t+sway*nx,by=start.y+dy*t+h,bz=start.z+dz*t+sway*nz;
            double pulse=max(0,sin(age*.23+t*PI*6));
            double r=.024+.027*pulse;
            int alpha=(int)((152+96*pulse)*max(0,1-fade*1.1)),color=alpha<<24|tint;
            int highlight=pulse>.84?(alpha<<24)|0xfffdea:color;
            out.put(ax,ay-r,az,color);out.put(bx,by-r,bz,color);
            out.put(bx,by+r,bz,highlight);out.put(ax,ay+r,az,highlight);
            out.put(ax+nx*r,ay,az+nz*r,color);out.put(ax-nx*r,ay,az-nz*r,highlight);
            out.put(bx-nx*r,by,bz-nz*r,highlight);out.put(bx+nx*r,by,bz+nz*r,color);
            if(pulse>.88)gem(out,bx,by,bz,.068+(pulse-.88)*.37,age*.11,tint,alpha);
            if(fade>0&&j%2==0)gem(out,bx,by+fade*4,bz,.11*fade,j+fade*6,tint,(int)(253*(1-fade)));
            ax=bx;ay=by;az=bz;
        }
    }
}
