package dev.echopantheons;

import dev.echopantheons.RigView.Transform;
import java.util.*;
import static java.lang.Math.*;
import static dev.echopantheons.Flourish.*;

/** Short item-only studies for the Chronicle and offline viewer. The
 * weapon turns about its grip. The flight view tracks its centre, so a
 * 24-block throw still leaves the spearhead large enough to inspect. */
final class Handling {
    final String key,ru,en;
    final int kind,lead,duration,frames;
    static final int PAD=6;
    private static final Map<String,List<Handling>> STUDIES=new HashMap<>();
    private Handling(String id,String ru,String en,int kind,int ticks){
        key=id;this.ru=ru;this.en=en;this.kind=kind;
        lead=kind==DASH?0:Powers.wind(id);
        duration=ticks;
        frames=PAD+lead+duration+12;
        STUDIES.computeIfAbsent(id,k->new ArrayList<>()).add(this);
    }

    static {
        for(String key:Content.HELD.keySet()){
            switch(key){
                case "mjolnir":case "olympian_javelin":case "poseidon_trident":case "gungnir":{
                    int range=key.equals("gungnir")?24:key.equals("mjolnir")?18:20;
                    int out=(int)ceil(range/speed(key));
                    int back=key.equals("mjolnir")||key.equals("poseidon_trident")?(int)ceil(range/1.82):0;
                    new Handling(key,back==0?"Бросок":"Возврат",back==0?"Throw":"Return",FLY,out+back);
                    if(key.equals("poseidon_trident"))new Handling(key,"Рывок","Dash",DASH,10);
                    break;
                }
                case "oath_blade":new Handling(key,"Защита","Parry",WARD,12);break;
                case "moon_mirror":case "kappa_shield":case "aegis_shield":case "yata_shield":
                    new Handling(key,"Отражение","Mirror",WARD,key.equals("kappa_shield")?40:key.equals("yata_shield")?20:16);break;
                case "tengu_fan":case "sobek_spear":new Handling(key,"Рывок","Dash",DASH,10);break;
                case "hel_staff":case "uas_staff":case "oni_kanabo":case "lion_blade":
                    new Handling(key,"Размах","Sweep",ARC,12);break;
                case "thunder_drum":new Handling(key,"Удар","Beat",WAVE,12);break;
                case "veles_staff":new Handling(key,"Корни","Roots",THORN,20);break;
                case "perun_axe":new Handling(key,"Разряд","Spark",BEAM,9);break;
                case "ares_spear":new Handling(key,"Выпад","Lunge",BEAM,11);break;
                case "kusanagi":new Handling(key,"Взмах","Slash",BEAM,11);break;
                case "ra_staff":new Handling(key,"Луч","Beam",BEAM,11);break;
                default:break;
            }
        }
    }

    static List<Handling> of(String key){return STUDIES.getOrDefault(key,Collections.emptyList());}
    Grip sample(int tick){
        int t=tick-PAD;
        if(t<0||t>=lead+duration)return Grip.REST;
        if(t<lead)return Grip.action(key,WIND,t,lead);
        if(kind==FLY)return Grip.REST;
        return Grip.action(key,kind,t-lead,duration);
    }
    void track(int tick,Transform out){
        int t=tick-PAD-lead;
        if(kind!=FLY||t<0||t>duration+5){out.set(0,24,0,0,0,0);return;}
        boolean hammer=key.equals("mjolnir"),back=hammer||key.equals("poseidon_trident");
        int range=hammer?18:key.equals("gungnir")?24:20;
        int split=(int)ceil(range/speed(key));
        double turn=back&&t>split?1+(t-split)/(double)(duration-split):min(1,t*speed(key)/range);
        // Keep the frame on the object, ease the preview into and out of
        // travel, and show both directions of the returning weapon.
        double show=min(1,min((t+1)/2.,(duration+5-t)/5.));
        double reverse=back?max(0,min(1,(t-split+1)/2.)):0;
        double pitch=hammer?720*turn:0;
        double yaw=hammer?0:250*(t>duration?turn*show:turn);
        out.set(0,24,0,pitch,yaw,(84-168*reverse)*show);
    }
}
