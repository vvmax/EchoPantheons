package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;

/** All vertices are in world space. The caller subtracts the double-precision
 * camera position before converting to the game's packed vertex format. */
public final class Glyphs {
    private Glyphs(){}
    public interface Sink {void put(double x,double y,double z,int rgba);}

    static void tile(Sink out,double x,double y,double z,double w,double d,int color){
        out.put(x,y,z,color);out.put(x,y,z+d,color);
        out.put(x+w,y,z+d,color);out.put(x+w,y,z,color);
    }
    static void band(Sink out,double x1,double y,double z1,double x2,double z2,double width,int color){
        double dx=x2-x1,dz=z2-z1;
        double scale=width*.5/max(.0001,sqrt(dx*dx+dz*dz));
        dx*=scale;dz*=scale;
        out.put(x1+dz,y,z1-dx,color);out.put(x1-dz,y,z1+dx,color);
        out.put(x2-dz,y,z2+dx,color);out.put(x2+dz,y,z2-dx,color);
    }

    /** Low, hollow corner brackets keep the surface and crosshair visible. */
    static void blueprint(Sink out,List<Point> marks,double px,double py,double pz,double time){
        double cycle=ClientPrefs.LOCAL.steady()?0:sin(time*.12);
        int color=0xcc78ffdc;
        for(Point p:marks){
            if(p.distanceSq(px,py,pz)>18*18)continue;
            double x=p.x+.5,y=p.y+.021,z=p.z+.5;
            tile(out,x-.48,y,z-.48,.96,.96,0x3541dada);
            for(int i=-1;i<=1;i+=2)for(int j=-1;j<=1;j+=2){
                double a=x+i*.46,b=z+j*.46;
                tile(out,a-(i>0?.23:0),y+.008,b-(j>0?.056:0),.23,.056,color);
                tile(out,a-(i>0?.056:0),y+.008,b-(j>0?.23:-.056),.056,.174,color);
                double h=y+.27+cycle*.044;
                out.put(a,y,b,color);out.put(a-.042*i,y,b-.042*j,color);
                out.put(a-.042*i,h,b-.042*j,0x297fffe8);out.put(a,h,b,0x297fffe8);
            }
            double a=y+.11+.035*cycle;
            for(int i=-1;i<=1;i+=2)for(int j=-1;j<=1;j+=2)
                band(out,x+i*.18,a,z,x,z+j*.18,.042,0xffffda72);
            tile(out,x-.039,a+.001,z-.039,.078,.078,0xffffffe6);
            // Connect the footprint to the frame above an obstructed cell.
            for(int i=-1;i<=1;i+=2){
                tile(out,x-.46,y+1,z+i*.44-.014,.92,.028,0x897affe2);
                tile(out,x+i*.44-.014,y+1,z-.46,.028,.92,0x897affe2);
                for(int j=-1;j<=1;j+=2){
                    double u=x+i*.44,v=z+j*.44;
                    out.put(u-.014,y,v,0x757affe2);out.put(u+.014,y,v,0x757affe2);
                    out.put(u+.014,y+1,v,0x497affe2);out.put(u-.014,y+1,v,0x497affe2);
                    out.put(u,y,v-.014,0x757affe2);out.put(u,y,v+.014,0x757affe2);
                    out.put(u,y+1,v+.014,0x497affe2);out.put(u,y+1,v-.014,0x497affe2);
                }
            }
        }
    }
}
