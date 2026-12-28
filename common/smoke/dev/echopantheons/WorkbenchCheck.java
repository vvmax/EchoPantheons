package dev.echopantheons;

import java.util.Arrays;
import java.util.Set;
import java.util.HashSet;

/** Exercises actual server recipe lookup, including other registered and vanilla recipes. */
abstract class WorkbenchCheck {
    enum Case {
        STANDARD, REVERSED, COLOURED, WORN, REPAIRED, NAMED, ENCHANTED, BOUND, LORE;
        boolean protectedItem(){return this==NAMED||this==ENCHANTED||this==BOUND||this==LORE;}
    }
    static final Set<String> BLANKS=new HashSet<>(Arrays.asList("iron_sword","iron_axe","blank_shield"));
    abstract String craft(String[] grid,Case variant);

    final void run(){
        int total=0,blanks=0;
        for(Content.Recipe r:Content.RECIPES){
            String[] grid=new String[9];
            Arrays.fill(grid,".");
            System.arraycopy(r.slots,0,grid,0,r.slots.length);
            String[] alternate=grid.clone();
            for(int i=0;i<9;i++)alternate[i]=grid[r.shaped?i/3*3+2-i%3:8-i];
            boolean blank=r.ingredients.keySet().stream().anyMatch(BLANKS::contains);
            if(blank)blanks++;
            for(Case c:Case.values()){
                if(c==Case.COLOURED&&!r.ingredients.containsKey("white_wool"))continue;
                if(c!=Case.COLOURED&&c!=Case.STANDARD&&c!=Case.REVERSED&&!blank)continue;
                String expected=c.protectedItem()?"":r.output+" "+r.count;
                String actual=craft(c==Case.REVERSED?alternate:grid,c);
                if(!actual.equals(expected))
                    throw new AssertionError(r.output+" "+c+" "+Arrays.toString(grid)+" expected '"+expected+"', got '"+actual+"'");
                total++;
            }
        }
        if(blanks!=10||Content.RECIPES.size()!=192||total!=451)throw new AssertionError("Wrong number of recipes");
        System.out.println("ECHO_WORKBENCH_PASS "+Content.RECIPES.size()+" recipes, "+blanks+" blanks, "+total+" grids");
    }
}
