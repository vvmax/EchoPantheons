package dev.echopantheons;

import java.util.Arrays;

/**
 * Diagnostic build only. One clock per transition, no lists or objects on
 * entry/exit. Nested callbacks charge each interval to its innermost scope.
 * In particular, body time never counts the custom AI step a second time.
 */
final class TickParts {
    static final int BODY=0, AI=1, SITES=2, USERS=3, SAVE=4;
    private static final String[] NAMES={"body","ai","sites","users","save"};
    private static final long[] elapsed=new long[NAMES.length];
    private static final int[] stack=new int[32];
    private static int depth;
    private static long changed;
    private static Thread server;

    static String header(){
        StringBuilder text=new StringBuilder();
        for(String name:NAMES)text.append(',').append(name).append("_ns");
        return text.toString();
    }

    static void begin(){
        if(server!=null||depth!=0)throw new AssertionError("Mismatched tick boundaries");
        Arrays.fill(elapsed,0L);
        server=Thread.currentThread();
    }

    static void enter(int section){
        if(Thread.currentThread()!=server)return;
        long now=System.nanoTime();
        if(depth>0)elapsed[stack[depth-1]]+=now-changed;
        stack[depth++]=section;
        changed=now;
    }

    static void leave(){
        if(Thread.currentThread()!=server)return;
        long now=System.nanoTime();
        elapsed[stack[--depth]]+=now-changed;
        changed=now;
    }

    static void finish(long[][] result,int index,long wall){
        if(depth!=0||server!=Thread.currentThread())throw new AssertionError("Incomplete scope");
        server=null;
        if(index<0)return;
        long left=wall;
        for(int i=0;i<elapsed.length;i++){
            left-=elapsed[i];
            result[index][i]=elapsed[i];
        }
        if(left<0||elapsed[USERS]==0)throw new AssertionError("Invalid breakdown");
    }

    static long[][] series(int ticks){return new long[ticks][NAMES.length];}
    static void write(StringBuilder text,long[] row){
        for(long n:row)text.append(',').append(n);
        text.append('\n');
    }
}
