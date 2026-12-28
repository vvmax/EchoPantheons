package dev.echopantheons;

import static java.lang.Math.*;

/** Local ornaments attached to moving objects. World-space combat cues
 * have independent rendering and are never inferred from these effects. */
final class Ribbons {
    private Ribbons(){}
    static boolean visible(Mesh.Pose p){
        return p.frame!=null&&p.frame.trail!=null||ornaments(p);
    }
    private static boolean ornaments(Mesh.Pose p){
        if(Corona.visible(p))return true;
        if(p.cue==null)return false;
        switch(p.id){
            case "athena":case "medusa":return p.shape.equals("gaze")&&p.strike>=-18;
            case "zeus":return p.shape.equals("fork")&&p.strike>=-11;
            case "mokosh":return p.strike<0||p.shape.equals("spindle")&&!p.cue.gone(0);
            case "perun":return p.shape.equals("rod")||p.shape.equals("axe")||p.shape.equals("oak");
            case "anubis":return p.shape.equals("scales")&&p.strike>=-36
                    ||p.shape.equals("rays")&&p.strike>=-12;
            case "ra":return p.shape.equals("rays")&&p.strike>=-12
                    ||p.shape.equals("night")&&p.cue.special>=0&&p.cue.special<p.cue.marks&&!p.cue.gone(p.cue.special);
            case "embalmed_guardian":return p.shape.equals("line")&&p.strike>=-9;
            case "amaterasu":return p.shape.equals("reflect")&&!p.cue.gone(6)
                    &&p.cue.special>=0&&p.cue.special<p.cue.marks;
            case "kappa_elder":return p.shape.equals("line")&&p.strike>=-7;
            case "tsukuyomi":return p.shape.equals("echo")&&p.strike>=-15;
            case "dazhbog":return p.shape.equals("sweep")&&p.strike>=-5;
            default:return false;
        }
    }
    static void draw(Mesh m,Mesh.Pose p,float yaw,double x,double y,double z,Glyphs.Sink out){
        if(p.frame!=null&&p.frame.trail!=null){
            p.frame.trail.draw(m,p,yaw,p.frame.tick,out);
            if(!ornaments(p))return;
        }
        if(Corona.visible(p)){
            Corona.draw(m,p,yaw,x,y,z,out);
            return;
        }
        Cue c=p.cue;
        Motion a=new Motion(),b=new Motion();
        double tick=p.strike;
        if(p.shape.equals("gaze")){
            // Keep the glare on the Gorgon's actual eyes, on Athena's
            // shield as well as on Medusa's face. The cone stays on the floor.
            boolean shield=p.id.equals("athena");
            double flare=min(1,(tick+18)/16)*(.77+.21*cos(.49*tick));
            for(int s=-1;s<=1;s+=2){
                if(shield)pin(a,m,p,yaw,"glare",s*1.61,.48,6.11,51);
                else pin(a,m,p,yaw,"head",s*3.17,5.37,6.17,51);
                double l=.32*flare;
                b.x=a.x+(c.dx*.51-c.dz*.86*s)*l;b.z=a.z+(c.dz*.51+c.dx*.86*s)*l;
                b.y=a.y+.038*flare;
                strand(out,a.x,a.y,a.z,b.x,b.y,b.z,.048*flare,0x7759f49c);
                strand(out,a.x,a.y,a.z,b.x,b.y,b.z,.019*flare,0xfffcf174);
                strand(out,a.x,a.y-.081*flare,a.z,a.x,a.y+.081*flare,a.z,.019*flare,0xfffffcdc);
            }
        }else if(p.id.equals("zeus")){
            pin(a,m,p,yaw,"weapon",3.34*1.16,23.14*1.16,0,52);
            double charge=min(1,(tick+11)/10);
            for(int i=0;i<c.marks;i++){
                double v=c.v[i],u=min(1,c.u[i]);
                b.x=c.wx(u,v)-x;b.z=c.wz(u,v)-z;b.y=c.floor-y+.75;
                lightning(out,a,b,(int)tick/2+i,charge);
                if(tick> -2){
                    Motion end=new Motion();
                    end.x=c.wx(c.u[i],v)-x;end.z=c.wz(c.u[i],v)-z;end.y=c.floor-y+.85;
                    lightning(out,b,end,(int)tick+11*i,tick<0?.45:1.55);
                }
            }
        }else if(p.id.equals("embalmed_guardian")){
            // Linen unspools in three distinct strips from the mummy's hand.
            pin(a,m,p,yaw,"loose_wrap_1",0,0,0,47);
            double distance=min(1,(tick+9)/9);
            for(int i=-1;i<=1;i++){
                double dx=a.x,dy=a.y,dz=a.z;
                for(int j=1;j<=20;j++){
                    double f=j*.05,wave=sin(j*.73-tick)*sin(PI*f);
                    double u=max(.9,c.move.reach*distance*distance),v=.19*i+.12*wave;
                    double vx=dx+(c.wx(u,v)-x-dx)/(21-j),vz=dz+(c.wz(u,v)-z-dz)/(21-j);
                    double vy=a.y+(c.floor-y+.67-a.y)*f+.18*wave+.11*sin(j*.91+i*4)*i;
                    double width=.071-.044*f;
                    int tint=(j+i*2)%7==0?0xffffaf39:i==0?0xffffeed2:0xffe6c795;
                    strand(out,dx,dy,dz,vx,vy,vz,width,tint);
                    dx=vx;dy=vy;dz=vz;
                }
            }
        }else if(p.shape.equals("rays")){
            if(p.id.equals("ra"))pin(a,m,p,yaw,"sun_orb",0,4.43,2.1,61);
            else pin(a,m,p,yaw,"ankh",0,4.64,0,54);
            for(int i=-1;i<=1;i++){
                b.x=c.wx(.18,i*4)-x;b.z=c.wz(.18,i*4)-z;b.y=c.floor-y+1.24;
                silk(out,a,b,tick,.082,0xdafb8c33,0xfffff699);
            }
        }else if(p.id.equals("anubis")){
            pin(a,m,p,yaw,"ankh",0,4.64,0,54);
            pin(b,m,p,yaw,"balance_arm",0,0,4.3,54);
            silk(out,a,b,tick,.19,0xcc53aebb,0xfffcfdb2);
        }else if(p.id.equals("ra")){
            pin(a,m,p,yaw,"sun_orb",0,4.43,2.11,61);
            b.x=c.wx(c.u[c.special],c.v[c.special])-x;
            b.z=c.wz(c.u[c.special],c.v[c.special])-z;
            b.y=c.floor-y+1.24;
            silk(out,a,b,-tick,.26,0xcc3f27a9,0xcac894ff);
        }else if(p.id.equals("mokosh")){
            pin(a,m,p,yaw,"weapon",0,4.4,0,53);
            pin(b,m,p,yaw,"bobbin",0,2,0,53);
            silk(out,a,b,tick,.063,0xffff5c34,0xffffda8b);
            if(p.shape.equals("spindle")&&c.marks>0&&!c.gone(0)){
                b.x=c.wx(c.u[0],c.v[0])-x;
                b.z=c.wz(c.u[0],c.v[0])-z;
                b.y=c.floor-y+1.35;
                silk(out,a,b,tick,.16,0xffa52f46,0xfffbc68a);
            }
        }else if(p.id.equals("perun")){
            pin(a,m,p,yaw,"weapon",0,12.61,1.96,51);
            pin(b,m,p,yaw,"oak",-16.6,27.79,-6.6,51);
            double charge=min(1,max(.1,(tick+c.wind)/(double)c.wind));
            lightning(out,a,b,(int)(tick*.69),charge);
            if(p.shape.equals("axe")&&tick>=-2&&tick<=20){
                pin(b,m,p,yaw,"weapon",-13.16,19.83,0,51);
                a.x=c.wx(3,0)-x;a.z=c.wz(3,0)-z;a.y=c.floor-y+.09;
                lightning(out,b,a,(int)tick,.71+.29*cos(tick*.314));
            }
        }else if(p.id.equals("amaterasu")){
            pin(a,m,p,yaw,"shield",0,0,4.87,51);
            b.x=c.wx(c.u[c.special],c.v[c.special])-x;
            b.z=c.wz(c.u[c.special],c.v[c.special])-z;
            b.y=c.floor-y+1.23;
            strand(out,a.x,a.y,a.z,b.x,b.y,b.z,.078+.013*sin(tick*.33),0x6fff7147);
            silk(out,a,b,tick,.016,0xffffbf56,0xfffffadc);
        }else if(p.id.equals("tsukuyomi")){
            pin(a,m,p,yaw,"weapon",0,12.4,0,53);
            int i=max(0,(int)((tick+15)/20));
            if(i<c.marks&&tick<i*20+5){
                b.x=c.wx(c.u[i],c.v[i])-x;
                b.z=c.wz(c.u[i],c.v[i])-z;
                b.y=c.floor-y+1.67;
                silk(out,a,b,tick,-.44,0x897957fb,0xbcecd8ff);
            }
        }else if(p.id.equals("kappa_elder")){
            pin(a,m,p,yaw,"jaw",0,1.3,4.85,35);
            double distance=.12+c.move.reach*min(1,pow((tick+7)/7,4));
            b.x=c.wx(distance,0)-x;b.z=c.wz(distance,0)-z;b.y=c.floor-y+.75;
            silk(out,a,b,tick,-.19,0xff48a3f6,0xffccfcff);
            if(tick> -5)strand(out,a.x,a.y,a.z,b.x,b.y,b.z,.106,0x779befff);
        }else if(p.id.equals("dazhbog")){
            pin(a,m,p,yaw,"shield",0,0,4.24,51);
            double angle=c.heading()+PI*.5*(Pattern.progress(tick,c.duration)-.5);
            double extent=c.move.reach*min(1,(tick+5)/5);
            b.x=c.x-x+cos(angle)*extent;b.z=c.z-z+sin(angle)*extent;b.y=c.floor-y+.45;
            silk(out,a,b,tick,.028,0xddf79f29,0xfffff8bf);
        }
    }
    static void pin(Motion dst,Mesh m,Mesh.Pose p,float yaw,String bone,
                    double x,double y,double z,double units){
        double s=31/units;
        Corona.at(dst,m.nodes.get(bone),p,m.scale,yaw,x*s,-y*s,-z*s);
    }
    private static void silk(Glyphs.Sink out,Motion a,Motion b,double tick,double sag,int line,int light){
        int steps=sag<.05?32:16;
        if(ClientPrefs.LOCAL.simple())steps/=2;
        if(ClientPrefs.LOCAL.steady())tick=0;
        double x=a.x,y=a.y,z=a.z;
        for(int i=1;i<=steps;i++){
            double t=i/(double)steps;
            double vx=a.x+(b.x-a.x)*t,vz=a.z+(b.z-a.z)*t;
            double vy=a.y+(b.y-a.y)*t-sag*sin(PI*t)*(1+.3*sin(tick*.75+t*14));
            int color=sin(i*1.41-tick*.62)>.19?light:line;
            strand(out,x,y,z,vx,vy,vz,sag<.05?.039:.023,color);
            x=vx;y=vy;z=vz;
        }
    }
    private static void lightning(Glyphs.Sink out,Motion a,Motion b,int tick,double power){
        double x=a.x,y=a.y,z=a.z;
        int count=ClientPrefs.LOCAL.simple()?7:13;
        boolean steady=ClientPrefs.LOCAL.steady();
        if(steady){tick=0;power=.75;}
        for(int i=1;i<=count;i++){
            double t=i/(double)count,w=sin(t*PI)*power*.19;
            double vx=a.x+(b.x-a.x)*t+w*cos(i*13.9+tick);
            double vz=a.z+(b.z-a.z)*t+w*sin(i*10.1+tick);
            double vy=a.y+(b.y-a.y)*t+w*sin(i*19.5+tick);
            strand(out,x,y,z,vx,vy,vz,.041*power,0xa833aeff);
            strand(out,x,y,z,vx,vy,vz,.021*power,steady?0xb190d4ff:0xffe6ffff);
            x=vx;y=vy;z=vz;
        }
    }
    static void strand(Glyphs.Sink out,double x,double y,double z,double u,double v,double w,double r,int tint){
        out.put(x,y-r,z,tint);out.put(u,v-r,w,tint);
        out.put(u,v+r,w,tint);out.put(x,y+r,z,tint);
        double a=abs(x-u)>abs(z-w)?0:r,b=a==0?r:0;
        out.put(x+a,y,z+b,tint);out.put(u+a,v,w+b,tint);
        out.put(u-a,v,w-b,tint);out.put(x-a,y,z-b,tint);
    }
}
