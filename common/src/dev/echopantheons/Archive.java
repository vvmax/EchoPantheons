package dev.echopantheons;

import java.util.*;

/**
 * Owned by the overworld's SavedData, shared by dimensions. Only access on the
 * server thread. Durable character state is keyed by UUID, never player name.
 */
public final class Archive {
    public final Construction builds=new Construction();
    final Passages gates=new Passages();
    final EncounterWatch watch=new EncounterWatch();
    public final Ecology ecology=new Ecology();
    final Regions.Survey survey=new Regions.Survey();
    private final Runnable dirty;
    private final Map<UUID,Profile> people=new HashMap<>();
    private final Map<Point,Site> sites=new HashMap<>();
    private final Map<String,Row> global=new HashMap<>();
    private final Map<Cell,List<Site>> regions=new HashMap<>();
    // Only district records have an entry here. Their four lots are
    // indexed once when loaded or created. No private altars are indexed.
    private final Map<Cell,Row[]> districts=new HashMap<>();
    // Archives belong to the server thread. This lookup object never enters
    // the map. A census reads up to 81 columns per player, usually empty.
    private final Cell probe=new Cell(0,0);
    private static final class Cell {
        int x,z;
        Cell(int x,int z){this.x=x;this.z=z;}
        @Override public int hashCode(){return x*239+z;}
        @Override public boolean equals(Object other){
            return other instanceof Cell&&((Cell)other).x==x&&((Cell)other).z==z;
        }
    }

    public Archive(Runnable dirty){this.dirty=dirty;}
    public Profile profile(UUID id){
        // Hit many times per player and tick. A capturing mapping function
        // allocated even on hits in both profiled JVMs.
        Profile p=people.get(id);
        if(p==null){p=new Profile(dirty);people.put(id,p);}
        return p;
    }
    public Site site(Point p){return sites.get(p);}
    public Site register(Point p){
        return sites.computeIfAbsent(p,k->{
            Site s=new Site(k,dirty);
            // sites.computeIfAbsent already deduplicates positions. Most
            // populated cells have only one shrine.
            regions.computeIfAbsent(new Cell(k.x>>5,k.z>>5),t->new ArrayList<>(1)).add(s);
            return s;
        });
    }
    public void forget(Point p){
        Site site=sites.remove(p);
        if(site==null)return;
        Cell key=new Cell(p.x>>5,p.z>>5);
        List<Site> cell=regions.get(key);
        cell.remove(site);
        if(cell.isEmpty())regions.remove(key);
        dirty.run();
    }
    /** Spatial queries never walk the full list of structures discovered on a server. */
    public List<Site> near(Point p,int radius){
        ArrayList<Site> found=new ArrayList<>();
        long r2=(long)radius*radius;
        for(int x=(p.x-radius)>>5;x<=(p.x+radius)>>5;x++){
            probe.x=x;
            for(int z=(p.z-radius)>>5;z<=(p.z+radius)>>5;z++){
                probe.z=z;
                List<Site> bucket=regions.get(probe);
                if(bucket==null)continue;
                for(int i=0;i<bucket.size();i++){
                    Site s=bucket.get(i);
                    if(s.pos.distanceSq(p)<=r2)found.add(s);
                }
            }
        }
        return found;
    }
    public Row existing(String id){return global.get(id);}
    public Collection<Site> sites(){return sites.values();}
    public Row global(String id){
        Row r=global.get(id);
        if(r==null){
            r=new Row(dirty);
            global.put(id,r);
            indexLot(id,r);
        }
        return r;
    }
    public void remove(String id){
        if(global.remove(id)!=null){indexLot(id,null);dirty.run();}
    }
    private void indexLot(String id,Row row){
        if(!id.startsWith("district."))return;
        String[] parts=id.split("\\.",-1);
        if(parts.length!=3&&parts.length!=4)return;
        int x,z,kind;
        try{
            x=Integer.parseInt(parts[1]);z=Integer.parseInt(parts[2]);
            kind=parts.length==3?4:Integer.parseInt(parts[3]);
        }catch(NumberFormatException ignored){return;}
        if(kind<0||kind>4||parts.length==4&&kind==4)return;
        Cell cell=new Cell(x,z);
        Row[] lots=districts.computeIfAbsent(cell,k->new Row[5]);
        lots[kind]=row;
        if(row==null){
            for(Row r:lots)if(r!=null)return;
            districts.remove(cell);
        }
    }
    Row[] district(int x,int z){
        probe.x=x;probe.z=z;
        return districts.get(probe);
    }
    public Map<String,String> snapshot(){
        Map<String,String> entries=new HashMap<>();
        people.forEach((id,p)->p.write(entries,"p/"+id+"/"));
        sites.forEach((pos,s)->{if(!s.has("trail"))s.write(entries,"s/"+pos+"/");});
        global.forEach((id,g)->g.write(entries,"g/"+id+"/"));
        return entries;
    }
    public void read(Map<String,String> values){
        people.clear();sites.clear();regions.clear();districts.clear();global.clear();gates.reset();watch.clear();ecology.reset();
        builds.reset();survey.reset();
        values.forEach((k,v)->{
            String[] parts=k.split("/",3);
            if(parts.length!=3)return;
            Row row;
            switch(parts[0]){
                case "p":row=profile(UUID.fromString(parts[1]));break;
                case "s":row=register(Point.parse(parts[1]));break;
                case "g":row=global(parts[1]);break;
                default:return;
            }
            row.values.put(parts[2],v);
        });
        for(Site s:sites.values())if(s.named()&&s.active())watch.add(s);
    }

    /** NBT strings have a size limit. Split opaque native item data into ASCII fragments. */
    public static class Row {
        private final Runnable dirty;
        boolean redeeming; // In-flight inventory callback, never serialized.
        private final Map<String,String> values=new HashMap<>();
        Row(Runnable dirty){this.dirty=dirty;}
        public String get(String key){return values.getOrDefault(key,"");}
        public boolean has(String key){return values.containsKey(key);}
        public Set<String> keys(){return Collections.unmodifiableSet(values.keySet());}
        public void set(String key,String value){
            if(value==null||value.isEmpty()){if(values.remove(key)!=null)dirty.run();}
            else if(!value.equals(values.put(key,value)))dirty.run();
        }
        public void set(String key,long value){set(key,value==0?"":Long.toString(value));}
        public void flag(String key,boolean value){set(key,value?1:0);}
        public long time(String key){String v=get(key);return v.isEmpty()?0:Long.parseLong(v);}
        public int number(String key){return (int)time(key);}
        public void add(String key,long n){set(key,Math.addExact(time(key),n));}
        public void write(Map<String,String> out,String prefix){values.forEach((k,v)->out.put(prefix+k,v));}
        public void blob(String key,String text){
            int parts=number(key+"#"),n=0;
            for(int i=0;i<text.length();i+=16000)set(key+"#"+n++,text.substring(i,Math.min(text.length(),i+16000)));
            for(int i=n;i<parts;i++)set(key+"#"+i,"");
            set(key+"#",n);
        }
        public String blob(String key){
            StringBuilder result=new StringBuilder();
            int parts=number(key+"#");
            for(int i=0;i<parts;i++)result.append(get(key+"#"+i));
            return result.toString();
        }
    }

    public static final class Profile extends Row {
        Profile(Runnable r){super(r);}
        Journal session;
        boolean retrieving,movingCharm,settlingDeath;
        Condition effects=new Condition();
        long lastClick=Long.MIN_VALUE;
        long toolPrepared;
        Site toolSite,stormSite;
        long stormUntil;
        Map<String,Integer> toolCost;
        void clearTool(){toolPrepared=0;toolSite=null;toolCost=null;}
        void clearStorm(){stormSite=null;stormUntil=0;}
        void endFlight(){flag("flight",false);flag("aloft",false);}
        public void disconnect(){session=null;effects=new Condition();clearTool();clearStorm();lastClick=Long.MIN_VALUE;}
        public boolean known(String id){return has("lore."+id);}
        public boolean seen(String id){return has("seen."+id);}
        public void observe(String id,int move){
            if(move<1||move>62)return;
            String key="move."+id;long old=time(key),bit=1L<<(move-1);
            if((old&bit)==0)set(key,old|bit);
        }
        public boolean observed(String id,int move){return (time("move."+id)&(1L<<(move-1)))!=0;}
        public boolean defeated(String id){return has("victory."+id);}
        public void discover(String id){flag("lore."+id,true);}
        public void meet(String id){flag("seen."+id,true);}
        public void win(String id){
            meet(id);discover(id);add("victory."+id,1);
            if(id.equals(get("goal")))set("goal","");
        }
        public List<String> parcels(){
            List<String> result=new ArrayList<>();
            for(String key:keys())if(key.startsWith("recovery.shrine."))result.add(get(key));
            Collections.sort(result);return result;
        }
        public boolean collect(Pilgrim p,String tag){
            String[] parts=tag.split("\\|",-1);
            if(retrieving||p.data()!=this||!p.alive()||p.observer()||!Ritual.portable(tag)
                    ||parts.length!=3||!tag.equals(get("recovery."+parts[0])))return false;
            Blueprint scheme=Blueprint.get(parts[1]);
            if(scheme==null||p.world().archive().existing(parts[0])==null)return false;
            retrieving=true;
            try{
                if(p.give(scheme.controller,1,tag)!=1)return false;
                set("recovery."+parts[0],"");
                return true;
            }finally{retrieving=false;}
        }
        public int pending(String key){return number("due."+key);}
        public void owe(String key,int amount){
            if(amount<=0||!Content.ITEMS.containsKey(key)&&!Content.VANILLA.containsKey(key))
                throw new IllegalArgumentException(key);
            add("due."+key,amount);
        }
        public void award(Pilgrim p,String key,int count){
            owe(key,count);
            if(p!=null)claim(p,key);
        }
        public int claim(Pilgrim p,String key){
            int due=pending(key);
            if(due<=0||retrieving||p.data()!=this||!p.alive()||p.observer())return 0;
            int n=Math.min(64,due);
            // Inventory listeners can grant more of the same reward or re-enter this menu.
            retrieving=true;
            try{
                int delivered=p.give(key,n,"");
                if(delivered<0||delivered>n)throw new IllegalStateException("Inventory rejected transfer");
                if(delivered>0)add("due."+key,-delivered);
                return delivered;
            }finally{retrieving=false;}
        }
        public String charm(){return get("amulet");}
        public boolean busy(long now){return time("combat")>now;}
        public long delay(String key,long now){return Math.max(0,time("cd."+key)-now);}
        public void cooldown(String key,long now,int delay){set("cd."+key,now+delay);}
        public void fight(long now){set("combat",now+100);}
    }

    public static final class Site extends Row {
        public final Point pos;
        // A live view of this site's receipt. No world, player or mob references.
        Encounter encounter;
        Site(Point p,Runnable r){super(r);pos=p;}
        public String id(){return get("type");}
        public Content.Rite rite(){return Content.RITES.get(id());}
        public boolean active(){return has("active");}
        public boolean attuned(){return has("seals");}
        public Blueprint scheme(){return Blueprint.get(id());}
        public boolean found(){return has("natural");}
        public boolean named(){return rite()!=null;}
        public void finish(long now,boolean won){
            encounter=null;
            set("active","");set("expires",0);set("arena",0);
            set("ready",now+(won?rite().cooldown():1200));
            if(won)add("clears",1);
            set("sequence",0);set("riddle",0);set("steps",0);set("oath","");set("arranged",0);set("confirm","");
        }
    }
}
