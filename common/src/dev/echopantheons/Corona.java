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
        return p.rift!=null&&p.rift.king&&(p.rift.crest>=0||(p.mode&(Finale.CROWNED|Finale.ERASED|Finale.OPEN))!=0);
    }
    static void anchor(Motion a,Mesh.Bone target,Mesh.Pose p,double scale,double yaw){
        at(a,target,p,scale,yaw,0,0,0);
    }
    static void at(Motion a,Mesh.Bone target,Mesh.Pose p,double scale,double yaw,double x,double y,double z){
        for(Mesh.Bone b=target;b!=null;b=b.parent){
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
        if(p.cue!=null&&Convergence.school(p.cue))invoke(mesh,p,yaw,x,y,z,out,a);
        for(Mesh.Bone b:mesh.bones){
            if(b.name.equals("core")&&(p.mode&Finale.OPEN)!=0){
                anchor(a,b,p,mesh.scale,yaw);
                heart(out,a,p.age,p.rift.fade);
            }
            if(!b.name.startsWith("coronet_"))continue;
            int slot=b.name.charAt(8)-'0',tint=TONES[slot];
            double px=c.x+.5+PYLONS[slot][0]-x,py=c.y+2.-y,pz=c.z+.5+PYLONS[slot][1]-z;
            if(dark&&arena&&(p.mode&(1<<(Finale.LIT+slot)))==0){
                boolean locked=(p.mode&1<<(Finale.STEP+slot))!=0;
                if(locked)tint=0xff4b37;
                double dy=.53+.11*sin(p.age*.15+slot);
                gem(out,px,py+dy,pz,.19,p.age*.08,tint,255);
                if(locked){
                    for(int i=0;i<4;i++){
                        double t=i*PI/2+p.age*.12;
                        gem(out,px+.33*cos(t),py+dy,pz+.33*sin(t),.1,t,tint,218);
                    }
                }else gem(out,px,py+dy+.47,pz,.09,-p.age*.08,tint,171);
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
    private static void invoke(Mesh m,Mesh.Pose p,float yaw,double x,double y,double z,Glyphs.Sink out,Motion a){
        Cue c=p.cue;
        double t=p.strike,at=c.floor-y;
        int school=p.rift.crest;
        if(school==0){
            if(c.action==Convergence.ROOT_SPEAR)t-=Convergence.SECOND;
            if(t<0||t>=4)return;
            Ribbons.pin(a,m,p,yaw,"omen_lance",0,38.5,0,84);
            boolean pair=c.action==Convergence.ROOT_SPEAR;
            double u=pair?c.centerU:0,v=pair?c.centerV:0,turn=pair?c.turn:0;
            double fx=u+24*cos(turn),fz=v+24*sin(turn);
            double b=c.wx(fx,fz)-x,d=c.wz(fx,fz)-z;
            Ribbons.strand(out,a.x,a.y,a.z,b,at+.94,d,.087,0x765aefff);
            Ribbons.strand(out,a.x,a.y,a.z,b,at+.94,d,.025,0xfeeffdff);
        }else if(school==1){
            if(t< -19||t>=1)return;
            for(int i=0;i<2&&i<c.marks;i++){
                if(c.gone(i))continue;
                Mesh.Bone branch=m.nodes.get(i==0?"omen_briar_left":"omen_briar_right");
                anchor(a,branch,p,m.scale,yaw);
                double b=c.wx(c.u[i],c.v[i])-x,d=c.wz(c.u[i],c.v[i])-z;
                for(int j=0;j<6;j++){
                    double q=(j+(t+19)*.36%1)/6;
                    gem(out,a.x+(b-a.x)*q,a.y+(at+.93-a.y)*q+.41*sin(PI*q),a.z+(d-a.z)*q,
                        .054+.027*q,j+t*.1,TONES[1],212);
                }
            }
        }else if(school==3&&c.action!=Convergence.SAND_SHADOW){
            if(c.action==Convergence.GLASS_SUN)t-=Convergence.NOON;
            if(t< -6)return;
            double rot=Convergence.sundial(c,t);
            double u=c.centerU+cos(rot)*16,v=c.centerV+sin(rot)*16;
            anchor(a,m.nodes.get("omen_disk"),p,m.scale,yaw);
            double b=c.wx(u,v)-x,d=c.wz(u,v)-z;
            Ribbons.strand(out,a.x,a.y,a.z,b,at+5.55,d,.029,t<0?0x92fedf79:0xe9ffdc78);
            for(int i=0;i<7;i++){
                double q=(i+(t+6)*.28%1)/7;
                gem(out,a.x+(b-a.x)*q,a.y+(at+5.55-a.y)*q,a.z+(d-a.z)*q,.057,t*.1,TONES[3],221);
            }
        }
    }
    private static void heart(Glyphs.Sink out,Motion center,double age,double fade){
        double r=(.49+.026*sin(age*.23))*(1-.82*fade);
        for(int i=0;i<2;i++){
            double axis=age*.037+i*PI*.5,c=cos(axis),s=sin(axis);
            double j=i==0?1:-1;
            double px=0,py=0,pz=0;
            for(int k=0;k<=24;k++){
                double t=k*PI/12+j*.077*age,u=r*cos(t),v=r*sin(t);
                double x=center.x+c*u-.37*s*v,y=center.y+v,z=center.z+s*u+.37*c*v;
                if(k>0&&k%6!=0){
                    int a=i==0?0xcbbf96ff:0xb279eaff;
                    double w=.015+.013*sin(t*4);
                    out.put(px+s*w,py,pz-c*w,a);out.put(px-s*w,py,pz+c*w,a);
                    out.put(x-s*w,y,z+c*w,a);out.put(x+s*w,y,z-c*w,0xe6e1faff);
                }
                if(k%6==2)gem(out,x,y,z,.056,t,i==0?0xf27cff:0x8feaff,235);
                px=x;py=y;pz=z;
            }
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
        boolean simple=ClientPrefs.LOCAL.simple(),steady=ClientPrefs.LOCAL.steady();
        int count=simple?10:20;
        for(int j=1;j<=count;j++){
            double t=j/(double)count,path=sin(t*PI),h=path*(2.5+.32*sin(age*.11+4*t));
            double sway=.14*sin(16*t-age*.18)*path;
            double bx=start.x+dx*t+sway*nx,by=start.y+dy*t+h,bz=start.z+dz*t+sway*nz;
            double pulse=steady?.47:max(0,sin(age*.23+t*PI*6));
            double r=.024+.027*pulse;
            int alpha=(int)((152+96*pulse)*max(0,1-fade*1.1)),color=alpha<<24|tint;
            int highlight=pulse>.84?(alpha<<24)|0xfffdea:color;
            out.put(ax,ay-r,az,color);out.put(bx,by-r,bz,color);
            out.put(bx,by+r,bz,highlight);out.put(ax,ay+r,az,highlight);
            out.put(ax+nx*r,ay,az+nz*r,color);out.put(ax-nx*r,ay,az-nz*r,highlight);
            out.put(bx-nx*r,by,bz-nz*r,highlight);out.put(bx+nx*r,by,bz+nz*r,color);
            if(!simple&&pulse>.88)gem(out,bx,by,bz,.068+(pulse-.88)*.37,age*.11,tint,alpha);
            if(fade>0&&j%2==0)gem(out,bx,by+fade*4,bz,.11*fade,j+fade*6,tint,(int)(253*(1-fade)));
            ax=bx;ay=by;az=bz;
        }
    }
}
