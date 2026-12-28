package dev.echopantheons;

import java.util.*;

class SandboxWorld implements Realm {
    static final Point CENTER=new Point(8,70,8);
    final Map<Point,String> blocks=new HashMap<>();
    final Map<Point,Integer> states=new HashMap<>();
    final List<Pilgrim> players=new ArrayList<>();
    final Archive archive=new Archive(()->{});
    boolean storm,rain,roof,fail,changed;
    boolean interworld;
    int clock,level=2,alive,attempts,reads;
    long now=800;
    Runnable onSpawn=()->{};
    public Archive archive(){return archive;}
    public Rules rules(){return Rules.DEFAULT;}
    public long now(){return now;}
    public long clock(){return clock;}
    public int difficulty(){return level;}
    public int dimension(){return interworld?1:0;}
    public boolean raining(){return rain;}
    public boolean thunder(){return storm;}
    public boolean sky(Point p){return !roof;}
    public boolean solid(Point p){return !Arrays.asList("air","water","unloaded").contains(at(p));}
    public List<Pilgrim> players(){return players;}
    public String block(int x,int y,int z){
        reads++;
        return blocks.getOrDefault(new Point(x,y,z),y<CENTER.y?"stone":"air");
    }
    public int mode(int x,int y,int z){return states.getOrDefault(new Point(x,y,z),0);}
    public boolean set(int x,int y,int z,String id,int mode){
        Point key=new Point(x,y,z);
        blocks.put(key,id);
        states.put(key,mode);
        return true;
    }
    public boolean canArrive(Roster.Kind kind,Point feet){
        double r=kind.width*.5+.3;
        for(Pilgrim p:players)if(p.alive()&&!p.observer()&&Math.abs(p.x()-feet.x-.5)<r&&Math.abs(p.z()-feet.z-.5)<r&&
                feet.y+.04<p.y()+1.8&&feet.y+.04+kind.height>p.y())return false;
        return true;
    }
    public Arrival summon(Archive.Site altar,Point spawn,UUID encounter,Pilgrim p){
        attempts++;
        if(fail)return null;
        alive++;onSpawn.run();
        return ()->alive--;
    }
    static void check(boolean valid,String message){if(!valid)throw new AssertionError(message);}
    Guest guest(){
        Guest p=new Guest(this);
        players.add(p);
        return p;
    }
    static class Guest extends Hero {
        Language language=Language.RU;
        public Language lang(){return language;}
        boolean using,keep,wet,midair;
        int xp,food=10;
        int[] armor=new int[5];
        float life=20;
        double delta,vx,vy,vz,lx,ly,lz=1;
        HashMap<String,Integer> buffs=new HashMap<>();
        public double lookX(){return lx;}
        public double lookY(){return ly;}
        public double lookZ(){return lz;}
        public double eye(){return y()+1.62;}
        public double vx(){return vx;}
        public double vy(){return vy;}
        public double vz(){return vz;}
        public boolean grounded(){return !midair;}
        public boolean wet(){return wet;}
        public boolean holdingGuard(){return using;}
        public void lower(){using=false;}
        public int armor(int school){return armor[school];}
        public float hp(){return life;}
        public void hp(float n){life=n;}
        public void heal(float n){life=Math.min(20,life+n);}
        boolean fed(){return food>=20;}
        public void hunger(int n){food=Math.min(20,food+n);}
        public void medicine(String id,int ticks,int strength){buffs.put(id,ticks);}
        public void speed(double adjustment){delta=adjustment;}
        public void motion(double x,double y,double z,boolean brace){vx=x;vy=y;vz=z;}
        public boolean moveTo(double x,double y,double z){
            if(!clear(x,y,z))return false;
            position=new Point((int)Math.floor(x),(int)Math.floor(y),(int)Math.floor(z));return true;
        }
        public boolean clear(double x,double y,double z){
            Point at=new Point((int)Math.floor(x),(int)Math.floor(y),(int)Math.floor(z));
            return world.loaded(at)&&!world.solid(at)&&!world.solid(at.plus(0,1,0));
        }
        public boolean damageBy(Battle.Fighter from,float amount,boolean magic){
            Protection.Attack hit=from==null?new Protection.Attack():new Protection.Attack(from.x(),from.z());
            hit.magic=magic;life-=Protection.reduce(this,hit,amount);
            return true;
        }
        public void overlay(String text){inbox.add(text);}
        final ArrayList<Target> targets=new ArrayList<>();
        final ArrayList<Flourish> fx=new ArrayList<>();
        List<Target> targets(double x,double y,double z,double range,boolean shots){
            ArrayList<Target> results=new ArrayList<>();
            for(Target t:targets)if((shots||!t.projectile)&&t.gap(x,y,z)<=range+2)results.add(t);
            return results;
        }
        void show(Flourish f){fx.add(f);}
        final List<Meter> updates=new ArrayList<>();
        final List<Chime> chimes=new ArrayList<>();
        final List<byte[]> pointers=new ArrayList<>();
        void meter(byte[] message){
            if(message[0]==Chime.PACKET)chimes.add(Chime.decode(message));
            else if(message[0]==Hints.PACKET||message[0]==Directions.PACKET)pointers.add(message);
            else updates.add(Meter.decode(message));
        }
        boolean cultivate(Point q){
            return Garden.grow(world,world.at(q),q.x,q.y,q.z,true);
        }
        void mend(int slot,int amount){wear[slot]=Math.max(0,wear[slot]-amount);}
        public boolean keep(){return keep;}
        public int xp(){return xp;}
        public void xp(int n){xp+=n;}
        public void tick(int n){
            for(int i=0;i<n;i++){world.now++;state().tick(this);}
        }
        SandboxWorld world;
        final UUID id=UUID.randomUUID();
        final String[] items=new String[36],tags=new String[36];
        final int[] counts=new int[36],wear=new int[36];
        final boolean[] named=new boolean[36];
        Object heldCopy(){return Arrays.asList(hand(),amount(selected),tag(),wear(selected),named[selected]);}
        boolean stillHolding(Object copy){return heldCopy().equals(copy);}
        final List<String> inbox=new ArrayList<>();
        Point position=CENTER.offset(0,2);
        int selected;
        boolean creative,observer,dead,crouch,denied;
        Guest(SandboxWorld w){world=w;Arrays.fill(tags,"");Arrays.fill(items,"");}
        public Realm world(){return world;}
        public UUID id(){return id;}
        public boolean creative(){return creative;}
        public boolean crouching(){return crouch;}
        public boolean observer(){return observer;}
        public boolean alive(){return !dead;}
        public double x(){return position.x+.5;}
        public double y(){return position.y;}
        public double z(){return position.z+.5;}
        public void notice(String t){inbox.add(t);}
        Page page;
        public void display(Page packet){page=Page.decode(packet.encode());}
        public boolean allowed(Point p){return !denied;}
        public int selected(){return selected;}
        public String key(int slot){return counts[slot]==0?"":items[slot];}
        public String tag(int slot){return tags[slot];}
        public void tag(int slot,String v){tags[slot]=v;}
        public boolean precious(int slot){return named[slot]||!tags[slot].isEmpty();}
        public int amount(int slot){return counts[slot];}
        public int wear(int slot){return wear[slot];}
        public void damage(int slot,int n){wear[slot]+=n;}
        protected void take(int i,int n){
            check(n>0&&n<=counts[i],"Invalid withdrawal");
            if((counts[i]-=n)==0){items[i]="";tags[i]="";wear[i]=0;named[i]=false;}
        }
        public int give(String id,int n,String tag){
            int left=n;
            int max=Content.ITEMS.containsKey(id)&&Content.ITEMS.get(id).unique()?1:64;
            for(int i=0;i<36&&left>0;i++)if(counts[i]==0||items[i].equals(id)&&tags[i].equals(tag)&&!named[i]){
                items[i]=id;tags[i]=tag;
                int add=Math.min(left,max-counts[i]);left-=add;counts[i]+=add;
            }
            return n-left;
        }
        public void supply(Map<String,Integer> cost){cost.forEach((item,n)->check(give(item,n,"")==n,item));}
        public void hold(String id){
            for(int i=0;i<36;i++)if(key(i).equals(id)){selected=i;return;}
            if(id.isEmpty()||give(id,1,"")==0)throw new AssertionError("No hand slot "+id);
            hold(id);
        }
        protected boolean recover(String data,int slot){
            if(counts[slot]!=0||!data.contains("|"))return false;
            int n=data.indexOf('|');
            items[slot]=data.substring(0,n);tags[slot]=data.substring(n+1);counts[slot]=1;
            return true;
        }
        protected String encode(int slot){return items[slot]+"|"+tags[slot];}
        protected boolean restore(String data,int damage,String tag,boolean drop){
            return give(data.split("\\|")[0],1,tag)==1;
        }
    }
}
