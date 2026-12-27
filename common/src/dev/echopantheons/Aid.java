package dev.echopantheons;

/** Trial-only first aid. Both participants own their cooldowns, so replacing
 * an item, swapping roles or reconnecting cannot skip the rest period. */
final class Aid {
    static final String ITEM="linen_strip";
    static final int REST=240;
    private static final String KEY="bandage";
    private Aid(){}

    static boolean apply(Hero from,Hero ally){
        if(!from.crouching()||!ITEM.equals(from.hand())||!from.eligible()||from.id().equals(ally.id()))return false;
        long now=from.now();
        Condition action=from.state();
        if(action.nextUse>now||action.pending!=null||action.stone>now)return false;
        action.nextUse=now+4;
        if(!ally.eligible()||from.world().archive()!=ally.world().archive()||
            from.world().dimension()!=ally.world().dimension())return false;
        Encounter fight=Encounter.forPlayer(from);
        if(fight==null||fight.preparing()||fight.record.has("fading")||!fight.accepts(from.id())||
           !fight.accepts(ally.id())||!fight.involved(from)||!fight.involved(ally)||
           !fight.token.equals(ally.data().get("encounter"))){
            from.overlay(from.tr("§7Перевязка доступна участникам одного боя","§7Bandages are for allies fighting in the same trial"));
            return false;
        }
        double x=ally.x()-from.x(),y=ally.y()-from.y(),z=ally.z()-from.z();
        if(x*x+y*y+z*z>9||!Sight.clear(from.world(),from.x(),from.eye(),from.z(),ally.x(),ally.eye(),ally.z(),false)){
            from.overlay(from.tr("§7Подойдите ближе к союзнику","§7Move closer to your ally"));
            return false;
        }
        if(from.precious(from.selected())){
            from.overlay(from.tr("§7Нужна обычная полоса льна","§7Use a plain linen strip"));
            return false;
        }
        long wait=Math.max(from.data().delay(KEY,now),ally.data().delay(KEY,now));
        if(wait>0){
            from.overlay(from.tr("§7Перевязка • ","§7Bandage • ")+Ritual.waitTime(from.lang(),wait));
            return false;
        }
        float before=ally.hp();
        if(!(before>0&&before<ally.maxHp())){
            from.overlay(from.tr("§7Союзник здоров","§7Your ally is at full health"));
            return false;
        }
        // Reserve before calling native heal. Mods can cancel or scale a heal,
        // alter inventory, disconnect a player or re-enter this handler.
        from.delay(KEY,REST);ally.delay(KEY,REST);
        if(!from.consume(ITEM)){
            from.delay(KEY,0);ally.delay(KEY,0);return false;
        }
        ally.heal(4);
        float restored=Math.min(4,ally.hp()-before);
        if(!(restored>0)){
            from.delay(KEY,0);ally.delay(KEY,0);
            from.data().award(from,ITEM,1);
            return false;
        }
        if(fight.living())fight.heal(from.id(),ally.id(),restored);
        Chime.AID.send(from);Chime.AID.send(ally);
        String hp=Float.toString(Math.round(restored*100f)/100f);
        if(hp.endsWith(".0"))hp=hp.substring(0,hp.length()-2);
        from.overlay(from.tr("§aПеревязка • +"+hp.replace('.',',')+" HP","§aBandaged ally • +"+hp+" HP"));
        ally.overlay(ally.tr("§aВас перевязали • +"+hp.replace('.',',')+" HP","§aAlly bandaged you • +"+hp+" HP"));
        return true;
    }
}
