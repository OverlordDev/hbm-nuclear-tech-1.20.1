package com.hbm.port.block.collect;

enum CollectType {
    BOBBLEHEAD("bobblehead", 0, "null", "null", null, null, false, "thegadget3_"),
    STRENGTH("bobblehead_strength", 1, "Strength", "Strength", null, "It's essential to give your arguments impact.", false, "vaultboy"),
    PERCEPTION("bobblehead_perception", 2, "Perception", "Perception", null, "Only through observation will you perceive weakness.", false, "vaultboy"),
    ENDURANCE("bobblehead_endurance", 3, "Endurance", "Endurance", null, "Always be ready to take one for the team.", false, "vaultboy"),
    CHARISMA("bobblehead_charisma", 4, "Charisma", "Charisma", null, "Nothing says pizzaz like a winning smile.", false, "vaultboy"),
    INTELLIGENCE("bobblehead_intelligence", 5, "Intelligence", "Intelligence", null, "It takes the smartest individuals to realize$there's always more to learn.", false, "vaultboy"),
    AGILITY("bobblehead_agility", 6, "Agility", "Agility", null, "Never be afraid to dodge the sensitive issues.", false, "vaultboy"),
    LUCK("bobblehead_luck", 7, "Luck", "Luck", null, "There's only one way to give 110%.", false, "vaultboy"),
    BOB("bobblehead_bob", 8, "Robert \"The Bobcat\" Katzinsky", "HbMinecraft", "Hbm's Nuclear Tech Mod", "I know where you live, " + System.getProperty("user.name"), false, "hbm"),
    FRIZZLE("bobblehead_frizzle", 9, "Frooz", "Frooz", "Weapon models", "BLOOD IS FUEL", true, "frizzle"),
    PU238("bobblehead_pu238", 10, "Pu-238", "Pu-238", "Improved Tom impact mechanics", null, false, "pellet"),
    VT("bobblehead_vt", 11, "VT-6/24", "VT-6/24", "Balefire warhead model and general texturework", "You cannot unfuck a horse.", true, "vt"),
    DOC("bobblehead_doc", 12, "The Doctor", "Doctor17PH", "Russian localization, lunar miner", "Perhaps the moon rocks were too expensive", true, "doctor17ph"),
    BLUEHAT("bobblehead_bluehat", 13, "The Blue Hat", "The Blue Hat", "Textures", "payday 2's deagle freeaim champ of the year 2022", true, "thebluehat"),
    PHEO("bobblehead_pheo", 14, "Pheo", "Pheonix", "Deuterium machines, tantalium textures, Reliant Rocket", "RUN TO THE BEDROOM, ON THE SUITCASE ON THE LEFT,$YOU'LL FIND MY FAVORITE AXE", true, "pheo"),
    ADAM29("bobblehead_adam29", 15, "Adam29", "Adam29", "Ethanol, liquid petroleum gas", "You know, nukes are really quite beatiful.$It's like watching a star be born for a split second.", true, "adam29"),
    UFFR("bobblehead_uffr", 16, "UFFR", "UFFR", "All sorts of things from his PR", "fried shrimp", false, "uffr"),
    VAER("bobblehead_vaer", 17, "vaer", "vaer", "ZIRNOX", "taken de family out to the weekend cigarette festival", true, "vaer"),
    NOS("bobblehead_nos", 18, "Dr Nostalgia", "Dr Nostalgia", "SSG and Vortex models", "Take a picture, I'ma pose, paparazzi$I've been drinking, moving like a zombie", true, "nos"),
    DRILLGON("bobblehead_drillgon", 19, "Drillgon200", "Drillgon200", "1.12 Port", null, false, "drillgon200"),
    CIRNO("bobblehead_cirno", 20, "Cirno", "Cirno", "the only multi layered skin i had", "No brain. Head empty.", true, "cirno"),
    MICROWAVE("bobblehead_microwave", 21, "Microwave", "Microwave", "OC Compatibility and massive RBMK/packet optimizations", "they call me the food heater$john optimization", true, "microwave"),
    PEEP("bobblehead_peep", 22, "Peep", "LePeeperSauvage", "Coilgun, Leadburster and Congo Lake models, BDCL QC", "Fluffy ears can't hide in ash, nor snow.", true, "peep"),
    MELLOW("bobblehead_mellow", 23, "MELLOWARPEGGIATION", "Mellow", "NBT Structures, industrial lighting, animation tools", "Make something cool now, ask for permission later.", true, "mellowrpg8"),
    ABEL("bobblehead_abel", 24, "Abel1502", "Abel1502", "Abilities GUI, optimizations and many QoL improvements", "NANTO SUBARASHII", true, "abel"),
    WOLF("bobblehead_wolf", 25, "Wolf", "WolfEclipses", "Multiblock placement overlay, QMAW pages,$and various GUI and QoL Improvements", "I <3 Lappland", true, "wolfeclipses"),
    PLUSHIE("plushie", 0, null, "NONE", null, null, false, null),
    YOMI("plushie_yomi", 1, null, "Yomi", null, "Hi! Can I be your rabbit friend?", false, null),
    NUMBERNINE("plushie_numbernine", 2, null, "Number Nine", null, "None of y'all deserve coal.", false, null),
    HUNDUN("plushie_hundun", 3, null, "Hundun", null, "混沌", false, null),
    DERG("plushie_derg", 4, null, "Dragon", null, "Squeeze him.", false, null);

    final String id, title, label, contribution, inscription, skin;
    final int meta;
    final boolean layers;

    CollectType(String id, int meta, String title, String label, String contribution, String inscription, boolean layers, String skin) {
        this.id = id;
        this.meta = meta;
        this.title = title;
        this.label = label;
        this.contribution = contribution;
        this.inscription = inscription;
        this.layers = layers;
        this.skin = skin;
    }

    boolean plushie() { return skin == null; }
}
