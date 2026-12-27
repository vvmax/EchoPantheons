package dev.echopantheons;

import java.io.DataInputStream;
import java.io.IOException;
import static java.lang.Math.*;

/** The two edges of an implement at quarter-tick intervals. Generated
 * offline from the same quantized keys as the in-game armature. No tick
 * listener, entity history, random particles or extra network state. */
final class BladeTrail {
    private static final int MID=14, COLUMNS=6;
    private static final float LENGTH=9;
    final int impact;
    private final int tint,bone;
    private final float tipX,tipY,tipZ;
    private final float[] samples=new float[COLUMNS*(MID*2+1)];

    BladeTrail(DataInputStream in,int bones)throws IOException{
        impact=in.readShort();tint=in.readInt();bone=in.readUnsignedByte();
        if(bone>=bones||(tint>>>24)!=0)throw new IOException("Invalid blade index / color");
        tipX=in.readShort()*31f/8192;tipY=-in.readShort()*31f/8192;tipZ=-in.readShort()*31f/8192;
        for(int i=0;i<samples.length;i++)samples[i]=in.readShort()/8192f;
    }
    boolean active(float t){return abs(t-impact)<MID*.25f;}

    private double read(float row,int col){
        int lo=min((int)row,2*MID-1),i=lo*COLUMNS+col;
        return samples[i]+(samples[i+COLUMNS]-samples[i])*(row-lo);
    }
    void tip(Motion at,Mesh m,Mesh.Pose p,float yaw){
        Corona.at(at,m.bones.get(bone),p,m.scale,yaw,tipX,tipY,tipZ);
    }
    void draw(Mesh m,Mesh.Pose pose,float yaw,float tick,Glyphs.Sink out){
        // Apply the live wrist correction once. This keeps the leading
        // vertex on the weapon even during a flinch or a change in buoyancy.
        Motion pin=new Motion();
        tip(pin,m,pose,yaw);
        float head=MID+4*(tick-impact);
        double angle=toRadians(180-yaw),scale=31*m.scale;
        double c=-cos(angle)*scale,s=sin(angle)*scale;
        double x=pin.x,y=pin.y,z=pin.z;
        double u=read(head,0),v=read(head,1),w=read(head,2);
        double ox=x-c*u+s*w,oy=y-v*scale,oz=z-c*w-s*u;
        double dx=0,dy=0,dz=0;
        boolean steady=ClientPrefs.LOCAL.steady(),light=ClientPrefs.LOCAL.simple();
        double fade=min(1,(2*MID-head)/8.);
        double f=0;
        float last=max(0,head-LENGTH);
        for(float t=head;;t=max(last,previous(t)-(light?1:0))){
            double a=read(t,0),b=read(t,1),d=read(t,2);
            double j=ox+c*a-s*d,k=oy+b*scale,l=oz+c*d+s*a;
            double r=read(t,3)-a,h=read(t,4)-b,g=read(t,5)-d;
            double q=max(0,1-(head-t)/LENGTH);
            double width=(.24+.76*q)*fade;
            double ex=(c*r-s*g)*width,ey=h*scale*width,ez=(c*g+s*r)*width;
            double power=q*min(1,t/5.)*fade*(steady?.58:1);
            if(t<head){
                // Soft inner falloff, a saturated middle and a thin glint.
                int base=(int)(117*f)<<24|tint,tail=(int)(117*power)<<24|tint;
                out.put(x+dx,y+dy,z+dz,tint);
                out.put(x,y,z,base);
                out.put(j,k,l,tail);
                out.put(j+ex,k+ey,l+ez,tint);
                int color=steady?tint:0xfff9df;
                int hot=(int)(207*f)<<24|color,cold=(int)(207*power)<<24|color;
                out.put(x,y,z,hot);
                out.put(x+dx*.078,y+dy*.078,z+dz*.078,hot);
                out.put(j+ex*.078,k+ey*.078,l+ez*.078,cold);
                out.put(j,k,l,cold);
            }
            if(t<=last)break;
            x=j;y=k;z=l;dx=ex;dy=ey;dz=ez;f=power;
        }
    }
    private static float previous(float t){return (float)ceil(t)-1;}
}
