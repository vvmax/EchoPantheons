package dev.echopantheons;

/** Short private confirmations. Ordinals are part of the HUD wire format. */
enum Chime {
    START("start"),SEAL("seal"),WIN("win"),DISMISS("dismiss"),PYLON("pylon"),
    COLLAPSE("shutdown"),DISPERSE("dissolve"),GATE("gate"),TRAVEL("travel"),
    RECOVER("recover"),AWARD("award"),REPAIR("repair"),ENTRY("entry"),TRADE("trade"),
    DISCOVERY("discover"),GARDEN("garden"),OFFER("offer"),
    BLOCK("combat.block"),BREAK("combat.break"),KNOT("combat.knot"),DEFLECT("combat.deflect"),
    ROOT("combat.root"),ICE("combat.snap"),DRUM("combat.drum"),MALLET("combat.hammer"),GLASS("combat.glass"),FLARE("combat.flare"),
    HIGH("combat.drum"),LOW("combat.drum"),
    AXE("relic.perun_axe"),FATE("relic.fate_amulet"),FORGE("relic.forge_ward"),AID("combat.bandage");
    private static final Chime[] INDEX=values();
    static final byte PACKET=3;
    final String key;
    Chime(String id){key=id.indexOf('.')>=0?id:"rite."+id;}
    float pitch(){return this==HIGH?1.31f:this==LOW?.8f:1;}
    byte[] encode(){return new byte[]{PACKET,(byte)ordinal()};}
    static Chime decode(byte[] wire){
        if(wire.length!=2||wire[0]!=PACKET||(wire[1]&255)>=INDEX.length)
            throw new IllegalArgumentException("Invalid chime");
        return INDEX[wire[1]&255];
    }
    void send(Pilgrim p){if(p instanceof Hero)((Hero)p).meter(encode());}
}
