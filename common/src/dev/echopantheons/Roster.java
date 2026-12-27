package dev.echopantheons;

import java.io.*;
import java.util.*;

public final class Roster {
    public static final String DOMAIN="echopantheons";
    public static final Map<String, Kind> ALL;
    static {
        Map<String,Kind> kinds=new LinkedHashMap<>();
        try(BufferedReader in=new BufferedReader(new InputStreamReader(resource("roster.tsv"),"UTF-8"))) {
            for(String line;(line=in.readLine())!=null;) {
                Kind k=new Kind(line.split("\t",-1),kinds.size());
                if(kinds.put(k.id,k)!=null) throw new IOException("Duplicate "+k.id);
            }
        } catch(IOException ex){throw new ExceptionInInitializerError(ex);}
        if(kinds.size()!=73) throw new IllegalStateException("Roster is incomplete");
        ALL=Collections.unmodifiableMap(kinds);
    }
    public static InputStream resource(String name) throws IOException {
        InputStream s=Roster.class.getResourceAsStream("/assets/"+DOMAIN+"/"+name);
        if(s==null) throw new FileNotFoundException(name);
        return s;
    }
    public static final class Kind {
        public final String id,name,rank,temper;
        public final int number,group,hp;
        public final float width,height,speed;
        public final Move[] moves;
        public final boolean elite,chief,flying;
        Kind(String[] a,int index){
            number=index;id=a[0];name=a[1];group=Integer.parseInt(a[2]);rank=a[3];hp=Integer.parseInt(a[4]);
            width=Float.parseFloat(a[5]);height=Float.parseFloat(a[6]);speed=Float.parseFloat(a[7]);temper=a[8];
            chief=rank.equals("chief")||rank.equals("final");
            elite=chief||rank.equals("god")||rank.equals("mini");
            flying=Arrays.asList("northern_raven","sacred_owl","temple_ibis","hitodama","harpy","karasu_tengu","echo_sentry").contains(id);
            String[] defs=a.length==9&&temper.equals("passive")?new String[0]:a[9].split(";");
            moves=new Move[defs.length];
            for(int i=0;i<defs.length;i++)moves[i]=new Move(defs[i]);
        }
        public int phase(double ratio){
            if(rank.equals("final"))return ratio<=.15?4:ratio<=.45?3:ratio<=.75?2:1;
            return chief?(ratio<=.30?3:ratio<=.65?2:1):elite&&ratio<=.5?2:1;
        }
    }
    public static final class Move {
        public final String shape,effect,name;
        public final int wind,recovery,damage;
        public final double reach,width;
        Move(String spec){
            String[] a=spec.split(" ",8);
            wind=Integer.parseInt(a[0]);recovery=Integer.parseInt(a[1]);shape=a[2];
            damage=Integer.parseInt(a[3]);reach=Double.parseDouble(a[4]);width=Double.parseDouble(a[5]);
            effect=a[6];name=a[7];
        }
        public double hammerDistance(double tick){
            return reach*Math.min(18,Math.min(tick+1,36-tick))/18.;
        }
        public int duration(){
            switch(shape){
                case "ring":return (int)Math.ceil(reach/.42);
                case "hammer":return 36;
                case "leap":return 13;
                case "bolt":case "dash":case "wave":return (int)Math.ceil(reach/.85);
                case "combo":case "beats":return 29;
                case "vortex":case "wind":case "half":case "garden":return 80;
                case "gaze":case "orbit":case "storm":case "rails":return 60;
                case "guard":case "parry":case "sweep":return 30;
                case "snake":return 24;
                case "scales":return 60;
                default:return 1;
            }
        }
    }
}
