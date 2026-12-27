package dev.echopantheons;

import static java.lang.Math.*;
import static dev.echopantheons.Flourish.*;
import static dev.echopantheons.Trails.*;

/** Upright effects in the wearer's facing frame. Wind-ups leave the
 * eye and central field of view clear. Wards travel with their owner. */
final class Emblem {
    private final Glyphs.Sink out;
    private final Flourish f;
    private final int hue,edge,core,dim;
    private final double t,n,u,v,fade;
    Emblem(Glyphs.Sink out,Flourish f,double ticks,double angle,int hue){
        this.out=out;this.f=f;this.hue=hue;
        t=ticks;n=ticks/f.duration;
        u=cos(angle);v=sin(angle);
        fade=f.kind==WIND?.52+.48*n:min(1,(f.duration-t)*.24);
        core=ClientPrefs.LOCAL.steady()?tint(hue,fade*.68):tint(0xfff9c4,fade*.9);
        edge=tint(hue,fade*.77);
        dim=tint(hue,fade*.33);
    }
    void play(boolean inside){
        switch(f.kind){
            case WIND:prepare();break;
            case WARD:ward();break;
            case REBOUND:answer();break;
            case DECOY:
                if(!inside)trick();
                ring(out,f.x,f.y+.045,f.z,.67,t*.1,2*PI,.035,edge);
                break;
            default:break;
        }
    }
    // Local x is across the chest, y up, z forward. A stroke has two
    // planes so the glow is also visible from a bystander's viewpoint.
    private void vertex(double x,double y,double z,int color){
        out.put(f.x+u*z-v*x,f.y+y,f.z+v*z+u*x,color);
    }
    private void stroke(double x,double y,double z,double a,double b,double c,double r,int color){
        ray(out,f.x+u*z-v*x,f.y+y,f.z+v*z+u*x,
            f.x+u*c-v*a,f.y+b,f.z+v*c+u*a,r,color);
    }
    private void jewel(double x,double y,double z,double r,int color){
        gleam(out,f.x+u*z-v*x,f.y+y,f.z+v*z+u*x,r,color);
    }
    private void bow(double x,double y,double z,double w,double h,double begin,double span,int count,
                     double width,int color){
        double p=x+w*cos(begin),q=y+h*sin(begin);
        for(int i=1;i<=count;i++){
            double angle=begin+span*i/count,a=x+w*cos(angle),b=y+h*sin(angle);
            stroke(p,q,z,a,b,z,width,color);
            p=a;q=b;
        }
    }
    private void prepare(){
        double r=.8-.23*n;
        if(f.key.equals("oni_kanabo")){
            for(int i=0;i<8;i++){
                double a=i*PI/4,h=-1.52+.58*((i*.45+n)%1);
                double x=r*cos(a),z=r*sin(a);
                stroke(x,h,z,x*.86,h+.27*n,z*.86,.019,edge);
                jewel(x,h,z,.042,core);
            }
        }else if(f.key.equals("ra_staff")){
            // Solar petals gather on the shoulder away from the crosshair.
            double y=-.69+.22*n;
            for(int i=0;i<10;i++){
                double a=i*PI*.2+n*.78,x=cos(a),h=sin(a);
                stroke(.51+x*.21,y+h*.21,.92,.51+x*.29,y+h*.29,.92,.012,i%2==0?core:edge);
            }
            bow(.51,y,.92,.161,.161,0,PI*2,16,.013,edge);
            jewel(.51,y,.92,.04+.02*n,core);
        }else if(f.key.equals("gungnir")){
            for(int sign=-1;sign<=1;sign+=2){
                double x=sign*(.39-.13*n),z=.53+.22*n,y=-.47+.21*n;
                stroke(x*1.72,y-.1,z-.18,x,y,z,.014,edge);
                stroke(x,y,z,x*1.47,y+.012,z-.29,.011,core);
                for(int i=0;i<3;i++)jewel(x*1.32,y-.06-.1*i,z-i*.11,.013,edge);
            }
        }else{
            for(int i=0;i<3;i++){
                double j=(n*1.64+i*.333)%1;
                ring(out,f.x,f.y-1.42+.28*j,f.z,.42+.53*j,0,2*PI,.079*(1-j),i==0?core:edge);
            }
        }
        for(int i=0;i<4;i++)ring(out,f.x,f.y-1.31,f.z,r,t*.2+i*PI*.5,.86,.036,dim);
    }
    private void ward(){
        double v=.95+.04*sin(.5*t);
        switch(f.key){
            case "oath_blade":
                for(int s=-1;s<=1;s+=2){
                    stroke(-.35*s,.43,.69,.32*s,1.15,.69,.029,edge);
                    stroke(.24*s,.77,.71,.04*s,.6,.71,.023,core);
                }
                jewel(0,.8,.69,.058,core);
                break;
            case "yata_shield":
                for(int i=0;i<8;i++){
                    double a=i*PI/4+t*.04,dx=.39*cos(a),dy=.39*sin(a);
                    stroke(dx*.84,v+dy*.84,.84,dx*1.34,v+dy*1.34,.84,.019,edge);
                    jewel(dx,v+dy,.84,.027,core);
                }
                bow(0,v,.85,.29,.29,0,2*PI,20,.02,edge);
                break;
            case "kappa_shield":
                for(int i=0;i<3;i++){
                    double a=.093*sin(t*.4+i*2);
                    bow(0,.62+.22*i,.74+a,.49,.16,-PI,PI,8,.021,edge);
                    jewel(.439*cos(t*.27+i*3),.43+.22*i,.74+a,.022,core);
                }
                break;
            case "aegis_shield":
                for(int s=-1;s<=1;s+=2){
                    bow(0,v,.89,.41,.178,0,s*PI,10,.019,edge);
                    for(int i=0;i<3;i++)stroke(.33*s,v,.88,.53*s,v+.15+.09*i,.76,.024-i*.004,core);
                }
                jewel(0,v,.9,.075,core);
                break;
            case "moon_mirror":
                bow(0,v,.83,.36,.36,PI*.28,1.44*PI,20,.026,edge);
                bow(.093,v,.83,.283,.306,PI*.36,1.28*PI,13,.013,core);
                jewel(.17,v+.056,.84,.044,core);
                break;
            case "wind_mantle":
                for(int s=-1;s<=1;s+=2)for(int j=0;j<4;j++){
                    double x=s*(.76+.18*j);
                    stroke(.19*s,.77+j*.079,-.21,x,.77+j*.23,-.76,.045,edge);
                    stroke(x,.77+j*.23,-.76,x*1.17,.54+j*.19,-1,.026,core);
                }
                break;
            default:
                for(int i=0;i<6;i++){
                    double a=t*.2+i*PI/3,r=.61+.073*sin(t*.33);
                    double rise=f.key.equals("hades_veil")?1.52*(1-n):.23+n*.39;
                    ring(out,f.x,f.y+rise,f.z,r,a,.77,.044,edge);
                    jewel(r*cos(a),rise,r*sin(a),.037,core);
                }
        }
    }
    private void answer(){
        for(int i=0;i<10;i+=ClientPrefs.LOCAL.simple()?2:1){
            double a=PI*.2*i,dx=cos(a)*(.21+n*.39),dy=sin(a)*(.21+n*.39);
            stroke(dx*.7,dy*.7,n*.39,dx,dy,n*.54,.017,i%2==0?core:edge);
        }
    }
    /** Faceted, hollow mantle. A central slit, two amber eyes and gilded
     * hooked horns keep Loki's decoy distinct from a targetable creature. */
    private void trick(){
        double lift=.04*cos(.18*t),wake=min(1,(1-n)*9);
        int mint=tint(0x24c294,.48*fade),cloth=tint(0x135362,.54*fade);
        int line=tint(0x91ffc8,.76*fade),gold=tint(0xffbb44,.88*fade);
        final int sides=12;
        for(int i=0;i<sides;i++){
            double a=PI*2*i/sides,b=PI*2*(i+1)/sides;
            double ax=sin(a)*wake,bx=sin(b)*wake,az=cos(a),bz=cos(b);
            double beat=.092*cos(4*a+t*.09)+lift;
            boolean bright=i%3==0;
            // Each panel billows at its hem while the shoulders stay level.
            vertex(ax*.32,1.31+lift,az*.22,bright?mint:cloth);
            vertex(bx*.32,1.31+lift,bz*.22,bright?mint:cloth);
            vertex(bx*.52,.24+beat,bz*.48-.16,tint(hue,fade*.12));
            vertex(ax*.52,.19+beat,az*.48-.16,tint(hue,fade*.32));
            stroke(ax*.32,1.31+lift,az*.22,ax*.52,.19+beat,az*.48-.16,.01,bright?line:dim);
            vertex(ax*.196,1.76+lift,az*.164,cloth);
            vertex(bx*.196,1.76+lift,bz*.164,cloth);
            vertex(bx*.26,1.36+lift,bz*.23,mint);
            vertex(ax*.26,1.36+lift,az*.23,mint);
            stroke(ax*.32,1.31+lift,az*.22,bx*.32,1.31+lift,bz*.22,.025,gold);
            stroke(ax*.196,1.76+lift,az*.164,bx*.196,1.76+lift,bz*.164,.016,edge);
        }
        for(int s=-1;s<=1;s+=2){
            stroke(.22*s,1.68+lift,0,.37*s,1.84+lift,.11,.053,gold);
            stroke(.37*s,1.84+lift,.11,.29*s,2.13+lift,.2,.031,gold);
            stroke(.29*s,2.13+lift,.2,.23*s,2.19+lift,.24,.02,core);
            stroke(.05*s,1.53+lift,.23,.15*s,1.57+lift,.19,.021,core);
            stroke(.21*s,1.37+lift,.17,0,1.17+lift,.25,.012,line);
            jewel(.45*s,.53+lift,.12,.038,edge);
        }
        jewel(0,1.19+lift,.26,.061,core);
    }
}
