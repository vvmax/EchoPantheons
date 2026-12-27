package dev.echopantheons;

import dev.echopantheons.Archive.Profile;
import java.nio.ByteBuffer;
import java.util.HashSet;
import java.util.Set;

/** A cosmetic is a profile flag. Never insert an item into an equipment slot.
 * Only clients tracking the wearer and the wearer need the six-byte update. */
final class Honors {
    static final byte PACKET=2;
    static final String NAME="Венец пяти небес";
    private static final Set<Integer> visible=new HashSet<>();
    private Honors(){}
    static boolean worn(Profile p){return p.has("heavens")&&p.has("wear.heavens");}
    static String toggle(Pilgrim p){
        if(!p.alive()||p.observer()||!p.data().has("heavens"))return p.tr("Венец пока недоступен.","Diadem not yet unlocked.");
        boolean show=!worn(p.data());
        p.data().flag("wear.heavens",show);
        p.honor(show);
        return show?p.tr("Венец надет. Посмотрите на себя от третьего лица.","Diadem equipped. Switch to third person for a look."):p.tr("Венец скрыт.","Diadem hidden.");
    }
    static byte[] encode(int id,boolean active){
        return ByteBuffer.allocate(6).put(PACKET).putInt(id).put((byte)(active?1:0)).array();
    }
    // Called on the client thread. Stop-tracking, logout and hiding the
    // cosmetic all remove the entry. Renderers don't retain player entities.
    static void receive(byte[] data){
        if(data.length!=6||data[0]!=PACKET||(data[5]&~1)!=0)throw new IllegalArgumentException("Invalid cosmetic update");
        int id=ByteBuffer.wrap(data,1,4).getInt();
        if(data[5]==1)visible.add(id);else visible.remove(id);
    }
    static void clear(){visible.clear();}
    static boolean shows(int id){return visible.contains(id);}
    static float lift(String helmet,float age){
        float base;
        switch(helmet){
            case "":base=0;break;
            case "greek_helmet":base=4.4f;break;
            case "japanese_helmet":case "slavic_helmet":case "egyptian_helmet":base=2.1f;break;
            default:base=1.15f;
        }
        return base+.17f*(float)Math.sin(age*.075);
    }
}
