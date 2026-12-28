package dev.echopantheons;

import dev.echopantheons.Roster.Kind;

/** Local event IDs. No untrusted string is passed through to the sound manager. */
final class SoundKey {
    private SoundKey(){}
    static String actor(Kind kind,String part){return "entity."+kind.id+"."+part;}
    static String cast(Cue c,boolean tell){
        String tag;
        switch(c.action){
            case Cue.KNIFE:tag="copy";break;
            case Cue.PHASE:tag="shift";break;
            case Cue.MELEE:tag="melee";break;
            default:
                tag=c.move.shape;
                // Two of the jarl's attacks have the same shape. Their
                // names, preparation and sound palettes are different.
                int count=1;
                for(int i=0;i<c.action-1;i++)if(tag.equals(c.kind.moves[i].shape))count++;
                if(count>1)tag+="_"+count;
        }
        return actor(c.kind,(tell?"tell.":"strike.")+tag);
    }
    static String relic(Flourish f){
        switch(f.kind){
            case Flourish.STORM:return "combat.charge";
            case Flourish.BURST:return "combat.hit";
            case Flourish.REBOUND:return "combat.reflect";
            case Flourish.CANCEL:return "combat.cancel";
            case Flourish.STOP:return "combat.hit";
            case Flourish.BACK:return "combat.catch";
            case Flourish.WIND:
                if(f.key.equals("oni_kanabo")||f.key.equals("gungnir")||
                        f.key.equals("thunder_drum")||f.key.equals("ra_staff"))return "relic."+f.key+".tell";
                return "";
            case Flourish.THORN:if(f.key.equals("abundance_bowl"))return "";break;
            case Flourish.BEAM:
                if(f.key.equals("olympian_javelin")||f.key.equals("perun_axe"))return "combat.charge";
                break;
            default:break;
        }
        Content.Def d=Content.ITEMS.get(f.key);
        return d!=null&&d.cooldown>0?"relic."+f.key:"";
    }
}
