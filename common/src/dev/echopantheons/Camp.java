package dev.echopantheons;

import dev.echopantheons.Archive.Profile;
import dev.echopantheons.Archive.Site;

/** The map remembers the most recent site of each kind. Save stable keys,
 * localize the names only when the reader opens the book. */
enum Camp {
    SMITHY(0,0,"dvergr_smith","Кузница гнома","Dwarf's forge",
        "За четыре железных слитка кузнец даст два кольчужных лоскута.",
        "The smith trades two scraps of mail for four iron ingots.","mail_scrap"),
    ROOKERY(0,1,"northern_raven","Вороньи вышки","Raven towers",
        "Проверьте насесты у воды. За семена пшеницы ворон покажет надпись.",
        "Check the perches by the water. Give the raven wheat seeds to find the inscription.","feather"),
    HEARTH(1,0,"domovoy","Изба домового","House of the Domovoy",
        "За две буханки хлеба получите Домовой знак. Примените его на отдельном дубовом идоле у дома.",
        "Trade two loaves for a hearth sign. Use it on a separate Oak Idol at home.","home_token"),
    MILL(1,1,"polevik","Мельница полевика","Polevik's mill",
        "Полевик меняет два семени пшеницы на семя льна. В сундуке у входа тоже есть лён.",
        "Trade two wheat seeds for a flax seed. The entrance chest also holds flax seeds.","flax_seed"),
    CHERRY(2,0,"kodama","Сад кодамы","Kodama garden",
        "Загляните под цветущие ветви. Дух укажет на надпись в обмен на семена пшеницы.",
        "Look under the blossoms. Give the spirit wheat seeds to find an inscription.","wheat_seeds"),
    POOL(2,1,"kappa_scout","Мост над заводью","Pool bridge",
        "Вырастите огурец из семян у входа. За огурец каппа отдаст осколок панциря и поплывёт к чаше.",
        "Grow a cucumber from the seeds by the entrance. The kappa trades it for a shell fragment and guides you to a bowl.","cucumber"),
    SCRIBE(3,0,"temple_ibis","Двор писца","Scribe's court",
        "Ищите ибиса рядом с навесом. Предложите семена пшеницы, чтобы птица показала надпись.",
        "Look for the ibis near the awning. Offer wheat seeds to find the inscription.","feather"),
    SKIFF(3,1,"temple_ibis","Солнечная ладья","Solar barque",
        "Семена пшеницы привлекут ибиса. Держитесь настила, в воде у борта может быть крокодил.",
        "Bring wheat seeds for the ibis. Stay on the deck. A crocodile may lurk alongside the hull.","wheat_seeds"),
    VINEYARD(4,0,"satyr","Беседка сатира","Satyr's arbor",
        "Сатир меняет четыре пшеницы на дорожный паёк. Заберите саженцы оливы из сундука.",
        "Trade four wheat for a travel ration. Pick up olive saplings from the chest.","travel_ration"),
    LIBRARY(4,1,"sacred_owl","Зал совы","Owl's library",
        "Осмотрите книжные полки и капители. Если предложить сове семена пшеницы, она укажет на надпись.",
        "Check the shelves and column capitals. Offer the owl wheat seeds to find the inscription.","feather");

    final int school,type;
    final String host,id,location,item;
    private final String ru,en,ruHint,enHint;
    static final Camp[] ALL=values();
    Camp(int group,int variant,String guide,String russian,String english,String advice,String hint,String icon){
        school=group;type=variant;host=guide;ru=russian;en=english;ruHint=advice;enHint=hint;item=icon;
        id="camp_"+group+"_"+variant;
        location="last."+id;
    }
    static Camp get(int school,int type){
        if(school<0||school>=5||type<0||type>1)throw new IllegalArgumentException(school+" "+type);
        return ALL[2*school+type];
    }
    static Camp at(Site s){
        if(s==null)return null;
        int n=s.number("school"),v=s.number("camp");
        return n>=1&&n<=5&&v>=1&&v<=2?get(n-1,v-1):null;
    }
    static Camp find(String token){
        for(Camp c:ALL)if(c.id.equals(token))return c;
        return null;
    }
    String title(Language lang){return lang.tr(ru,en);}
    String advice(Language lang){return lang.tr(ruHint,enHint);}
    static boolean anytime(String guide){return guide.equals("dvergr_smith")||guide.equals("domovoy");}
    static boolean nocturnal(String guide){return guide.equals("sacred_owl");}
    String arrival(Language lang){
        return anytime(host)?lang.tr("В любое время","Any time"):nocturnal(host)?lang.tr("Ночью","At night"):lang.tr("Днём","Daytime");
    }
    static void remember(Pilgrim p,Site s){
        Profile d=p.data();
        Camp camp=at(s);
        if(camp==null)return;
        if(!d.has("visited."+s.pos))Chime.DISCOVERY.send(p);
        d.flag("visited."+s.pos,true);
        d.set(camp.location,s.pos.toString());
    }
    /** Early builds stored one camp per school. Resolve its variant from the
     * existing ledger, even if the corresponding chunks are not loaded. */
    static void migrate(Pilgrim p){
        Profile d=p.data();
        for(int i=0;i<5;i++){
            String old="last.camp"+i;
            if(!d.has(old))continue;
            Camp camp=at(p.world().archive().site(Point.parse(d.get(old))));
            if(camp==null||camp.school!=i)continue;
            if(!d.has(camp.location))d.set(camp.location,d.get(old));
            d.set(old,"");
        }
    }
}
