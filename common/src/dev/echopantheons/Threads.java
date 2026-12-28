package dev.echopantheons;

import static java.lang.Math.*;

/** The outline, number of strands and number of filled bobbins all change
 * on the first cut. The node stays recognizable in monochrome. */
final class Threads {
    private Threads(){}
    static void cord(Glyphs.Sink out,Cue c,double time,double u,double v,double x,double z,double y,boolean cut){
        double ax=c.wx(u,v),az=c.wz(u,v),bx=c.wx(x,z),bz=c.wz(x,z);
        double dx=bx-ax,dz=bz-az,len=hypot(dx,dz);
        if(len<.2)return;
        double nx=dz/len,nz=-dx/len;
        int steps=ClientPrefs.LOCAL.simple()?10:24;
        boolean steady=ClientPrefs.LOCAL.steady();
        for(int s=-1;s<=(cut?-1:1);s+=2){
            double px=ax,pz=az,py=y+s*.105;
            for(int j=1;j<=steps;j++){
                double t=j/(double)steps,amp=.12*sin(t*PI)*sin(time*.071+t*PI*4);
                double hx=ax+t*dx+nx*amp,hz=az+t*dz+nz*amp;
                double hy=y-.41*sin(t*PI)+s*(.105+amp*.5);
                int color=s<0?(j%4==0?0xffffde9b:0xfffa6869):(j%4==0?0xff7a354f:0xffffbe9c);
                double size=!steady&&sin(j*.8+time*.13)>.9?.04:.026;
                out.put(px,py-size,pz,0xff882950);out.put(hx,hy-size,hz,0xff882950);
                out.put(hx,hy+size,hz,color);out.put(px,py+size,pz,color);
                out.put(px+nx*size,py,pz+nz*size,color);out.put(px-nx*size,py,pz-nz*size,color);
                out.put(hx-nx*size,hy,hz-nz*size,color);out.put(hx+nx*size,hy,hz+nz*size,color);
                px=hx;py=hy;pz=hz;
            }
        }
    }
    private static void hex(Glyphs.Sink out,double x,double y,double z,double spin,double height,
                            double bottom,double top,int light,int edge,int dark){
        for(int i=0;i<6;i++){
            double a=spin+i*PI/3,b=a+PI/3;
            double co=cos(a),si=sin(a),cx=cos(b),sx=sin(b);
            int color=i%3==0?edge:i%3==1?light:dark;
            out.put(x+co*bottom,y,z+si*bottom,color);
            out.put(x+co*top,y+height,z+si*top,color);
            out.put(x+cx*top,y+height,z+sx*top,color);
            out.put(x+cx*bottom,y,z+sx*bottom,color);
        }
    }
    static void draw(Glyphs.Sink out,Cue c,double t,double a,double b,double y,double size,boolean cut){
        double x=c.wx(a,b),z=c.wz(a,b),r=size*.71,spin=t*.117;
        y+=sin(t*.19)*.046;
        int gold=0xffffd477,brass=0xffd6753d,bark=0xff56303b;
        int white=0xfffffcdc,glow=cut?0xffffac49:0xff81fff5,dark=cut?0xffbf4227:0xff257f9f;
        hex(out,x,y-r*1.65,z,spin,r*3.3,r*.13,r*.13,gold,brass,bark);
        for(int s=-1;s<=1;s+=2){
            hex(out,x,y+r*s*1.56,z,spin,r*.43*s,r*.28,0,gold,brass,bark);
            hex(out,x,y+r*s*1.09,z,spin,r*.47*s,r*.68,r*.18,gold,brass,bark);
            hex(out,x,y+r*s*.94,z,spin,r*.15*s,r*.74,r*.68,white,gold,bark);
            if(!cut||s<0)for(int j=0;j<4;j++){
                double h=r*(.37+j*.15);
                hex(out,x,y+s*h,z,spin+.02*j,r*.15*s,r*(.77-j*.06),r*(.67-j*.06),
                        j%2==0?0xffff9391:0xffffe0b0,j%2==0?0xffdc3151:0xffff7285,j%2==0?0xff762042:0xffae294f);
            }
            hex(out,x,y+s*r*.35,z,spin,-s*r*.16,r*.82,r*.59,gold,brass,bark);
        }
        hex(out,x,y-r*.19,z,-spin,r*.38,r*.64,r*.64,glow,white,dark);
        for(int i=0;i<(cut?3:6);i++){
            double p=spin+i*PI/(cut?1.5:3),u=x+r*cos(p),v=z+r*sin(p);
            for(int s=-1;s<=1;s+=2)
                hex(out,u,y,v,p,r*.29*s,r*.156,0,white,glow,dark);
        }
    }
}
