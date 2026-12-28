package dev.echopantheons;

import static java.lang.Math.*;

/** The two marked places are expressed in the same forward / right basis
 * as the attack. Birds separate, bank around their own mark and stoop. */
final class RavenPose {
    final float x,y,z,pitch,yaw,roll,wing,spread;
    private static double ease(double a){a=min(1,max(0,a));return a*a*(3-2*a);}
    RavenPose(Cue c,float time,float age,int i){
        int sign=i==0?1:-1;
        double scale=31/2.8;
        double u=c!=null&&c.marks>i?c.u[i]:6;
        double v=c!=null&&c.marks>i?c.v[i]:-sign*2.7;
        double dive=ease((time+7)/7);
        double flight=ease((time+29)/16);
        double turn=sign*(time+7)*.23;
        double orbit=1.28*(1-dive);
        double approach=u+cos(turn)*orbit;
        double side=v+sin(turn)*orbit;
        double far=approach*flight;
        double width=side*flight-sign*(1-flight)*.84;
        double height=(1-flight)*(i==0?2.45:3.24)+flight*(2.63+.27*sin(turn*2));
        height+=1.17*sin(PI*flight);
        x=(float)(-width*scale);
        z=(float)(-far*scale);
        y=(float)(-scale*(height*(1-dive)+.61*dive));
        double join=atan2(side,approach);
        double bank=turn+sign*PI/2;
        double forward=join+atan2(sin(bank-join),cos(bank-join))*flight;
        yaw=(float)toDegrees(forward+sign*1.3*dive);
        pitch=(float)(13-29*sin(PI*flight)+58*dive);
        roll=(float)(sign*31*flight*(1-dive));
        wing=(float)(43*sin(age*.86+i*2.53)*(1-dive)+32*dive);
        spread=(float)ease((time+30)/4);
    }
}
