package dev.echopantheons;

import static java.lang.Math.*;
import static dev.echopantheons.Trails.*;
import static dev.echopantheons.Flourish.*;

/** Short attack accents for relics. All geometry is derived on the
 * client from a pair of endpoints and the server tick of activation. */
final class Surge {
    private final Flourish f;
    private final Glyphs.Sink out;
    private final double t,n,x,y,z,dx,dy,dz,len,face,s,c,fade;
    private final int core,edge,dim;
    Surge(Glyphs.Sink out,Flourish f,double t,double len,double angle,int core,int edge,int dim){
        this.f=f;this.out=out;this.t=t;n=t/f.duration;this.len=len;face=angle;
        this.core=core;this.edge=edge;this.dim=dim;fade=min(1,(1-n)*2.4);
        x=f.x;y=f.y;z=f.z;dx=f.a-x;dy=f.b-y;dz=f.c-z;
        s=sin(face);c=cos(face);
    }
    void play(){
        switch(f.kind){
            case THORN:roots();break;
            case WAVE:drum();break;
            case ARC:sector();break;
            case BEAM:
                if(f.key.equals("kusanagi"))water();
                else if(f.key.equals("ares_spear"))lunging();
                else if(f.key.equals("ra_staff"))solar();
                else fork();
                break;
            case DASH:step();break;
            default:break;
        }
    }
    private void roots(){
        boolean wheat=f.key.equals("abundance_bowl");
        if(wheat){
            for(int i=-1;i<=1;i++){
                double h=.41+.84*n-.17*abs(i);
                ray(out,x,y+.05,z,x+.3*i,y+h,z-.11*i,.016,dim);
                gleam(out,x+.3*i,y+h,z-.11*i,.063,i==0?core:edge);
            }
            return;
        }
        // Raise forked roots in alternating directions along the fissure.
        int count=min(14,max(1,(int)(len*1.25)));
        for(int i=1;i<=count;i++){
            double q=i/(double)count,r=sin(PI*min(1,max(0,(n-q*.22)/.78)));
            if(r<.02)continue;
            double sign=(i&1)==0?1:-1,off=sign*.33;
            double a=x+q*dx-s*off,b=y+q*dy-1.42,d=z+q*dz+c*off;
            double u=a-c*.26+s*off*.57,v=b+.67*r,w=d-s*.26-c*off*.57;
            ray(out,a,b,d,u,v,w,.097,tint(0x986039,.84*fade));
            ray(out,u,v,w,a+c*.19,b+r*1.36,d+s*.19,.053,edge);
            ray(out,u,v,w,u+s*.24*sign,b+r*1.06,w-c*.24*sign,.036,dim);
            gleam(out,a+c*.19,b+r*1.36,d+s*.19,.041,core);
        }
    }
    private void drum(){
        // Two concentric beats and eight small forked flashes.
        double r=len*(1-pow(1-n,3));
        ring(out,x,y-1.34,z,r,0,PI*2,.104,edge);
        ring(out,x,y-1.31,z,r*.87,0,PI*2,.26,dim);
        if(n>.2)ring(out,x,y-1.16,z,len*(1-pow(1.25*(1-n),3)),0,PI*2,.046,core);
        if(ClientPrefs.LOCAL.steady())return;
        for(int i=0;i<8;i+=ClientPrefs.LOCAL.simple()?2:1){
            double a=face+i*PI*.25,h=.32+.38*sin(PI*n);
            double ax=x+r*cos(a),az=z+r*sin(a),oy=y-1.33;
            ray(out,ax,oy,az,ax-.26*sin(a),oy+h*.52,az+.26*cos(a),.024,edge);
            ray(out,ax-.26*sin(a),oy+h*.52,az+.26*cos(a),ax,oy+h,az,.022,core);
        }
    }
    private void sector(){
        boolean club=f.key.equals("oni_kanabo"),lion=f.key.equals("lion_blade");
        boolean cold=f.key.equals("hel_staff"),gorgon=f.key.equals("gorgon_charm");
        double degrees=club?100:lion?66:f.key.equals("uas_staff")?70:60;
        double arc=toRadians(degrees),r=len*(.45+.55*(1-pow(1-n,4)));
        if(lion||club){
            for(int i=-1;i<=1;i++){
                double h=y-.51+i*.21;
                double start=face-arc*.5+min(.77,n*n)*arc;
                double end=face-arc*.5+arc*min(1,.53+n*3);
                ring(out,x,h,z,r,start,end-start,.093,edge);
                ring(out,x,h,z,r-.077,start,end-start,.032,core);
                double a=x+r*cos(end),b=z+r*sin(end);
                if(lion)gleam(out,a,h,b,.079,core);
                else for(int j=0;j<4;j++){
                    double q=start+(end-start)*j/4;
                    gleam(out,x+r*cos(q),h-.71+.17*(j%3),z+r*sin(q),.09,edge);
                }
            }
            return;
        }
        int count=gorgon?7:cold?11:13;
        ring(out,x,y-1.26,z,r,face-arc*.5,arc,.08,dim);
        for(int i=0;i<count;i++){
            double a=face-arc*.5+arc*i/(count-1),u=cos(a),w=sin(a);
            double h=y-1.41,d=r*(.71+.28*abs(cos(i*3.71)));
            if(cold){
                // Ice splinters grow from the floor.
                double top=h+(.44+.68*abs(sin(i*1.94)))*sin(PI*n);
                double b=x+u*d,k=z+w*d;
                crystal(b,h,k,b+.28*u,top,k+.28*w,.143,edge,core);
            }else if(gorgon){
                ray(out,x+u*.82,y-.43,z+w*.82,x+u*d,h+.43,z+w*d,.013,dim);
                double b=x+u*d,k=z+w*d;
                for(int j=0;j<3;j++)
                    gleam(out,b,h+.22+.33*j+sin(n*3)*.48,k,.12-j*.03,j==1?edge:tint(0xb19787,fade));
            }else{
                // Stagger the red sand streamers vertically.
                double top=h+1.23*abs(sin(t*.12+i*1.3));
                double b=x+u*d,k=z+w*d;
                ray(out,b,top,k,b-u*.58+w*.14,top+.19,k-w*.58-u*.14,.028,edge);
                gleam(out,b,top,k,.061,i%3==0?core:edge);
            }
        }
    }
    private void crystal(double a,double b,double d,double j,double k,double l,double r,int shade,int top){
        for(int i=0;i<4;i++){
            double ax=r*cos(i*PI*.5),az=r*sin(i*PI*.5);
            out.put(a+ax,b,d+az,shade);out.put(a-az,b,d+ax,shade);
            out.put(j,k,l,top);out.put(j,k,l,top);
        }
    }
    private void along(double q,double w,double h,int color){
        out.put(x+dx*q-w*s,y+dy*q+h,z+dz*q+w*c,color);
    }
    private void water(){
        // The two lips curl away from the center cut. No opaque face at
        // the eye and no geometry ahead of the actual end of the slash.
        if(len<.1)return;
        double from=max(.16,.78*n*n),swell=.38+.61*sin(n*PI);
        for(int sign=-1;sign<=1;sign+=2){
            for(int i=0;i<18;i++){
                double q=from+(1-from)*i/18,b=from+(1-from)*(i+1)/18;
                double a=sin(PI*q),d=sin(PI*b);
                double w=(.23+1.25*a)*sign*swell,k=(.23+1.25*d)*sign*swell;
                double h=-.97+.54*a+.14*sin(q*21-n*8),j=-.97+.54*d+.14*sin(b*21-n*8);
                along(q,w*.71,h-.43,0);along(b,k*.71,j-.43,0);
                along(b,k,j,edge);along(q,w,h,edge);
                along(q,w,h,core);along(b,k,j,core);
                along(b,k*.912,j-.053,dim);along(q,w*.912,h-.053,dim);
                if(i%3==1)gleam(out,x+dx*q-s*w,y+dy*q+h+.13,z+dz*q+c*w,.05,core);
            }
        }
        ray(out,x+dx*from,y+dy*from-.52,z+dz*from,f.a,f.b-.45,f.c,.023,edge);
    }
    private void lunging(){
        // A spearhead with a serrated bronze afterimage.
        double q=.54+.46*min(1,n*4);
        for(int sign=-1;sign<=1;sign+=2){
            for(int i=1;i<=3;i++){
                double point=q-(i-1)*.14,l=point-.23;
                along(point,0,0,core);
                along(l,.24*sign,-.24*sign,dim);
                along(l,.68*sign,-.51*sign,edge);
                along(point-.051,.19*sign,-.09*sign,edge);
            }
        }
        ray(out,x+dx*.17,y+dy*.17-.23,z+dz*.17,x+dx*q,y+dy*q,z+dz*q,.036,core);
    }
    private void solar(){
        if(len<.2)return;
        double from=min(.96,.76/len);
        ray(out,x+dx*from,y+dy*from-.26,z+dz*from,f.a,f.b,f.c,.123,dim);
        ray(out,x+dx*from,y+dy*from-.26,z+dz*from,f.a,f.b,f.c,.043,core);
        for(int j=0;j<4;j++){
            double q=from+(1-from)*((n+j*.23)%1);
            double r=.13+.33*q;
            double a=x+dx*q,b=y+dy*q-.26*(1-q),d=z+dz*q;
            for(int i=0;i<10;i++){
                double p=i*PI/5+t*.06,h=p+.48;
                ray(out,a-s*r*cos(p),b+r*sin(p),d+c*r*cos(p),
                    a-s*r*cos(h),b+r*sin(h),d+c*r*cos(h),.018,j==3?core:edge);
            }
        }
    }
    private void fork(){
        double a=x,b=y,d=z;
        if(ClientPrefs.LOCAL.steady()){ray(out,x,y,z,f.a,f.b,f.c,.053,edge);return;}
        for(int i=1;i<=8;i++){
            double q=i/8.,r=i==8?0:.19;
            double u=x+dx*q+sin(i*71+t*.53)*r,v=y+dy*q+cos(i*13+t*.81)*r,w=z+dz*q+sin(i*97-t*.77)*r;
            ray(out,a,b,d,u,v,w,.11,dim);
            ray(out,a,b,d,u,v,w,.026,core);
            if(i%2==1)gleam(out,u,v,w,.074,edge);
            a=u;b=v;d=w;
        }
    }
    private void step(){
        boolean wind=f.key.equals("tengu_fan")||f.key.equals("wind_knot_amulet")||f.key.equals("feather_ward");
        boolean horn=f.key.equals("horn_ward");
        // Leave the wake behind the player's new position.
        for(int sign=-1;sign<=1;sign+=2){
            double a=x,b=y,d=z;
            for(int i=0;i<=12;i++){
                double q=.86*i/12.0,arc=sin(PI*q);
                double w=(.19+.45*arc)*sign;
                double h=horn?-.78:wind?.13+sign*.16+.17*sin(7*q+t*.24):-.48+.12*cos(q*19+t*.44);
                double j=x+dx*q-s*w,k=y+dy*q+h,l=z+dz*q+c*w;
                if(i!=0){
                    ray(out,a,b,d,j,k,l,.038,edge);
                    ray(out,a,b-.04,d,j,k-.04,l,.081,dim);
                }
                if(i%3==1)gleam(out,j,k+.09,l,.048,core);
                a=j;b=k;d=l;
            }
        }
    }
}
