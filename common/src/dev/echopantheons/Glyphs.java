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

    // The top symbol remains visible when an incorrect solid block conceals the base.
    private static void symbol(Sink out,int kind,double x,double y,double z,int color){
        switch(kind){
            case Blueprint.CLEAR:
                for(int i=-1;i<=1;i+=2)band(out,x-.18,y,z-.18*i,x+.18,z+.18*i,.067,color);
                break;
            case Blueprint.WATER:
                for(int i=-1;i<=1;i+=2){
                    band(out,x-.23,y,z+.085*i,x,z+.085*i-.07,.047,color);
                    band(out,x,y,z+.085*i-.07,x+.23,z+.085*i,.047,color);
                }
                break;
            case Blueprint.SUPPORT:
                for(int i=-1;i<=1;i+=2){
                    tile(out,x-.18,y,z+.155*i-.025,.36,.05,color);
                    tile(out,x+.155*i-.025,y,z-.13,.05,.26,color);
                }
                break;
            case Blueprint.MARKER:
                tile(out,x-.03,y,z-.21,.06,.42,color);
                tile(out,x-.18,y,z-.03,.36,.06,color);
                break;
            default:
                for(int i=-1;i<=1;i+=2)for(int j=-1;j<=1;j+=2)
                    band(out,x+i*.20,y,z,x,z+j*.20,.042,color);
                if(kind==Blueprint.SEAL)tile(out,x-.056,y,z-.056,.112,.112,color);
        }
    }

    private static void arrow(Sink out,double x,double y,double z,double px,double pz){
        double nx=px-x,nz=pz-z,len=hypot(nx,nz);
        if(len<.01){nx=1;nz=0;len=1;}
        double u=nz/len,v=-nx/len;
        // A stepped chevron faces the viewer even above the smaller drums.
        for(int i=-3;i<=3;i++){
            double a=x+u*.068*i,b=z+v*.068*i,h=y+.068*abs(i);
            out.put(a-u*.034,h,b-v*.034,0xffffac28);
            out.put(a+u*.034,h,b+v*.034,0xffffac28);
            out.put(a+u*.034,h+.136,b+v*.034,0xffffffaa);
            out.put(a-u*.034,h+.136,b-v*.034,0xffffffaa);
        }
    }

    /** Low, hollow corner brackets keep the surface and crosshair visible. */
    static void blueprint(Sink out,Hints.Frame marks,double px,double py,double pz,double time){
        double cycle=ClientPrefs.LOCAL.steady()?0:sin(time*.12);
        boolean contrast=ClientPrefs.LOCAL.contrast();
        for(int n=0;n<marks.cells.size();n++){
            Point p=marks.cells.get(n);
            if(p.distanceSq(px,py,pz)>18*18)continue;
            double x=p.x+.5,y=p.y+.021,z=p.z+.5;
            int kind=marks.symbols[n];
            boolean next=p.equals(marks.step);
            int rgb=(next?0xffce52:Blueprint.INKS[kind])&0xffffff;
            int color=(contrast?0xff000000:0xdf000000)|rgb;
            int top=(contrast?0xec000000:0xb0000000)|rgb;
            tile(out,x-.48,y,z-.48,.96,.96,(contrast?0x55000000:0x35000000)|rgb);
            for(int i=-1;i<=1;i+=2)for(int j=-1;j<=1;j+=2){
                double a=x+i*.46,b=z+j*.46;
                tile(out,a-(i>0?.23:0),y+.008,b-(j>0?.056:0),.23,.056,color);
                tile(out,a-(i>0?.056:0),y+.008,b-(j>0?.23:-.056),.056,.174,color);
                double h=y+.27+cycle*.044;
                out.put(a,y,b,color);out.put(a-.042*i,y,b-.042*j,color);
                out.put(a-.042*i,h,b-.042*j,0x29000000|rgb);out.put(a,h,b,0x29000000|rgb);
            }
            symbol(out,kind,x,y+1.013,z,contrast?0xffffffe9:color);
            if(next)arrow(out,x,y+1.16+.065*cycle,z,px,pz);
            // Connect the footprint to the frame above an obstructed cell.
            for(int i=-1;i<=1;i+=2){
                tile(out,x-.46,y+1,z+i*.44-.014,.92,.028,top);
                tile(out,x+i*.44-.014,y+1,z-.46,.028,.92,top);
                for(int j=-1;j<=1;j+=2){
                    double u=x+i*.44,v=z+j*.44;
                    out.put(u-.014,y,v,0x75000000|rgb);out.put(u+.014,y,v,0x75000000|rgb);
                    out.put(u+.014,y+1,v,0x49000000|rgb);out.put(u-.014,y+1,v,0x49000000|rgb);
                    out.put(u,y,v-.014,0x75000000|rgb);out.put(u,y,v+.014,0x75000000|rgb);
                    out.put(u,y+1,v+.014,0x49000000|rgb);out.put(u,y+1,v-.014,0x49000000|rgb);
                }
            }
        }
    }
}
