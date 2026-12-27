package dev.echopantheons;

import static java.lang.Math.*;

/** The two games differ in armor and knockback. Invoke their normal damage
 * pipeline once, then apply only the motion described by this particular move. */
final class Impacts {
    private Impacts(){}
    static void strike(Battle.Fighter from,Hero victim,Cue cast,double dx,double dz,int power){
        if(victim==null||!victim.eligible()||cast==null)return;
        Realm w=victim.world();
        Condition active=victim.state();
        active.shove=1;active.braced=active.negated=false;
        float value=(float)(power*w.rules().damage(cast.kind,w.difficulty()));
        if(cast.has(Cue.ENRAGED)||from.raid()!=null&&from.raid().furious(w.now()))value*=1.2f;
        if(value>0&&(!victim.damageBy(from,value,cast.magic())||active.negated||!victim.alive()))return;
        if(!victim.ready("rescued"))return;
        long now=victim.now();
        double scale=active.shove;
        String shape=cast.move.shape;
        if(shape.equals("axe")&&cast.magic()||shape.equals("rod"))return;
        String effect=cast.move.effect;
        if(shape.equals("grove")&&cast.magic())effect="magic";
        if(shape.equals("refraction")&&cast.has(Cue.ECHO))effect="fire";
        switch(effect){
            case "gale":victim.push(dx*.38*scale,.19*scale,dz*.38*scale);break;
            case "lift":victim.push(dx*.12*scale,.45*scale,dz*.12*scale);break;
            case "side":case "push":victim.push(dx*.61*scale,.19*scale,dz*.61*scale);break;
            case "pull":victim.push(-dx*.55*scale,.08*scale,-dz*.55*scale);break;
            case "drain":
                // A bite can catch several players. The upyr feeds once
                // per successful leap, even across a mid-cast save.
                if(!cast.gone(0)){cast.breakAt(0);from.healSelf(min(1,value));}
                break;
            case "mud":active.slow=now+40;break;
            case "venom":victim.medicine("poison",cast.kind.id.equals("medusa")?60:50,0);break;
            case "blind":
                if(cast.kind.group!=3){victim.medicine("blind",32,0);break;}
            case "veil":active.sand(victim,cast.kind.id.equals("sphinx_guardian")?60:80);break;
            case "grip":active.root(victim,20,victim.tr("Челюсти • два удара освобождают","Jaws • strike twice to break free"));break;
            case "bind":case "root":active.root(victim,cast.kind.group==5||cast.kind.id.equals("tyr")?16:cast.move.shape.equals("roots")||cast.kind.id.equals("embalmed_guardian")?20:24);break;
            case "frost":active.frost(victim,cast.kind.id.equals("frost_wight")||cast.kind.id.equals("yuki_onna")?40:60);break;
            case "fire":
                if(active.heat<=now){active.lastHeat=now;active.cover=0;}
                active.heat=now+(cast.kind.group==5||cast.kind.id.equals("poludnitsa")?61:81);break;
            default:break;
        }
    }
}
