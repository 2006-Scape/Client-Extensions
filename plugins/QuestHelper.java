// @name Quest Helper
// @type plugin
// @version 1.1.0
// @minApi 1.0.0
// @author 2006Scape
// @desc RuneLite-style Quest Helper with live step tracking, item checklists, 3D NPC/object/tile highlights, and dialogue hints.
// @command qh, questhelper
// @config selectedQuest|Active Quest|choice|Auto (In Progress)|Auto (In Progress),Cook's Assistant,Sheep Shearer,Restless Ghost,Romeo & Juliet,Rune Mysteries,Doric's Quest,Imp Catcher,Witch's Potion,Vampyre Slayer,Pirate's Treasure,Black Knights' Fortress,The Knight's Sword,Shield of Arrav,Gertrude's Cat,Druidic Ritual,Lost City
// @config showWorldMarkers|3D World Markers|bool|true
// @config showNpcHighlight|Highlight Target NPC|bool|true
// @config showObjectHighlight|Highlight Target Object|bool|true
// @config showItemChecklist|Show Item Checklist|bool|true
// @config showDialogueHints|Show Dialogue Hints|bool|true
// @config panelPosition|Overlay Position|choice|Top Left|Top Left,Top Right,Bottom Left
// @config highlightColor|Highlight Color|choice|Cyan|Cyan,Gold,Green

String selectedQuest = "Auto (In Progress)";
boolean showWorldMarkers = true;
boolean showNpcHighlight = true;
boolean showObjectHighlight = true;
boolean showItemChecklist = true;
boolean showDialogueHints = true;
String panelPosition = "Top Left";
String highlightColor = "Cyan";
boolean chatCommands = true;
boolean overlayVisible = true;

// Resolved state updated each game tick for fast 60 FPS overlay rendering
String curQuestName = "Cook's Assistant";
String curStatusText = "Not Started";
int curStatusColor = 0xFF5555;
String curStepText = "Talk to the Cook in Lumbridge Castle kitchen.";
String curDialogueHint = "";
String curTargetNpc = "";
String curTargetObj = "";
String curTargetItem = "";
String curTargetLabel = "";
int curTargetX = -1;
int curTargetY = -1;
int curTargetPlane = 0;

// Item checklist lists (parallel arrays)
List itemNames = new ArrayList();
List itemHave = new ArrayList();

// Tracked journal hints & chat milestones
String lastJournalQuest = "";
String lastJournalBody = "";
boolean spokeToFatherAereck = false;
boolean spokeToFatherUrhney = false;
boolean spokeToJuliet = false;
boolean deliveredJulietMsg = false;
boolean spokeToLawerence = false;
boolean spokeToSedridor = false;
boolean spokeToAubury = false;
boolean spokeToMorgan = false;
boolean spokeToHarlow = false;
boolean spokeToFrank = false;
boolean packedRumCrate = false;
boolean spokeToReldo = false;
boolean spokeToThurgo = false;
boolean gaveThurgoOre = false;
boolean spokeToGertrude = false;
boolean spokeToBoy = false;
boolean spokeToKaqemeex = false;
boolean spokeToSanfew = false;
boolean dippedMeats = false;
boolean spokeToWarrior = false;
boolean foundShamus = false;

void onStart(PluginContext ctx) {
    overlayVisible = true;
    updateQuestStep(ctx);
}

void onStop(PluginContext ctx) {
    overlayVisible = false;
}

void onConfigChanged(String key, Object value) {
    if ("selectedQuest".equals(key)) selectedQuest = String.valueOf(value);
    else if ("showWorldMarkers".equals(key)) showWorldMarkers = Boolean.parseBoolean(String.valueOf(value));
    else if ("showNpcHighlight".equals(key)) showNpcHighlight = Boolean.parseBoolean(String.valueOf(value));
    else if ("showObjectHighlight".equals(key)) showObjectHighlight = Boolean.parseBoolean(String.valueOf(value));
    else if ("showItemChecklist".equals(key)) showItemChecklist = Boolean.parseBoolean(String.valueOf(value));
    else if ("showDialogueHints".equals(key)) showDialogueHints = Boolean.parseBoolean(String.valueOf(value));
    else if ("panelPosition".equals(key)) panelPosition = String.valueOf(value);
    else if ("highlightColor".equals(key)) highlightColor = String.valueOf(value);
    else if ("chatCommands".equals(key)) chatCommands = Boolean.parseBoolean(String.valueOf(value));
}

boolean onCommand(PluginContext ctx, String cmd, String[] args) {
    if (!chatCommands) return false;
    if ("qh".equals(cmd) || "questhelper".equals(cmd)) {
        if (args != null && args.length > 0) {
            String arg = String.join(" ", args).trim();
            if ("off".equalsIgnoreCase(arg) || "hide".equalsIgnoreCase(arg)) {
                overlayVisible = false;
                ctx.sendClientMessage("Quest Helper overlay hidden. Type ::qh show to restore.");
                return true;
            }
            if ("on".equalsIgnoreCase(arg) || "show".equalsIgnoreCase(arg)) {
                overlayVisible = true;
                updateQuestStep(ctx);
                ctx.sendClientMessage("Quest Helper overlay shown.");
                return true;
            }
            if ("auto".equalsIgnoreCase(arg)) {
                selectedQuest = "Auto (In Progress)";
                overlayVisible = true;
                updateQuestStep(ctx);
                ctx.sendClientMessage("Quest Helper set to Auto.");
                return true;
            }
            selectedQuest = matchQuestName(arg);
            overlayVisible = true;
            updateQuestStep(ctx);
            ctx.sendClientMessage("Quest Helper tracking: " + selectedQuest);
            return true;
        }
        overlayVisible = !overlayVisible;
        if (overlayVisible) updateQuestStep(ctx);
        ctx.sendClientMessage("Quest Helper overlay: " + (overlayVisible ? "ON" : "OFF"));
        return true;
    }
    return false;
}

void onChatMessage(PluginContext ctx, int type, String sender, String msg) {
    if (msg == null) return;
    String low = msg.toLowerCase();
    if (low.contains("father urhney") || low.contains("ghostspeak")) spokeToFatherUrhney = true;
    if (low.contains("research package")) spokeToSedridor = true;
    if (low.contains("notes")) spokeToAubury = true;
    if (low.contains("karamjan rum") && low.contains("crate")) packedRumCrate = true;
    if (low.contains("shamus") || low.contains("leprechaun")) foundShamus = true;
    if (low.contains("enchanted") && low.contains("cauldron")) dippedMeats = true;
}

void onGameTick(PluginContext ctx) {
    if (ctx == null || !ctx.isLoggedIn() || !overlayVisible) return;
    readJournalIfOpen(ctx);
    updateQuestStep(ctx);
}

void readJournalIfOpen(PluginContext ctx) {
    if (ctx.getGame().openInterfaceID != 8134) return;
    String title = stripTags(ctx.getWidgetText(8144));
    if (title == null || title.isEmpty()) return;
    StringBuilder sb = new StringBuilder();
    int wid = 8145;
    while (wid <= 8195) {
        String line = stripTags(ctx.getWidgetText(wid));
        if (line != null && !line.isEmpty()) {
            sb.append(line.toLowerCase()).append(" ");
        }
        wid++;
    }
    lastJournalQuest = title.toLowerCase();
    lastJournalBody = sb.toString();
}

String stripTags(String s) {
    if (s == null) return "";
    String out = s.replace("@gre@", "").replace("@yel@", "").replace("@red@", "").replace("@dre@", "").replace("@blu@", "").replace("@str@", "").replace("@bla@", "").replace("@whi@", "");
    return out.trim();
}

int getQuestState(PluginContext ctx, int widgetId) {
    String txt = ctx.getWidgetText(widgetId);
    if (txt == null || txt.isEmpty()) return 0;
    if (txt.startsWith("@gre@")) return 2;
    if (txt.startsWith("@yel@")) return 1;
    return 0;
}

String matchQuestName(String query) {
    String q = query.toLowerCase();
    if (q.contains("cook")) return "Cook's Assistant";
    if (q.contains("sheep")) return "Sheep Shearer";
    if (q.contains("ghost")) return "Restless Ghost";
    if (q.contains("romeo") || q.contains("juliet")) return "Romeo & Juliet";
    if (q.contains("rune")) return "Rune Mysteries";
    if (q.contains("doric")) return "Doric's Quest";
    if (q.contains("imp")) return "Imp Catcher";
    if (q.contains("witch")) return "Witch's Potion";
    if (q.contains("vamp")) return "Vampyre Slayer";
    if (q.contains("pirate")) return "Pirate's Treasure";
    if (q.contains("black") || q.contains("fortress")) return "Black Knights' Fortress";
    if (q.contains("knight") || q.contains("sword")) return "The Knight's Sword";
    if (q.contains("arrav") || q.contains("shield")) return "Shield of Arrav";
    if (q.contains("gertrude") || q.contains("cat")) return "Gertrude's Cat";
    if (q.contains("druid")) return "Druidic Ritual";
    if (q.contains("lost") || q.contains("city")) return "Lost City";
    return "Cook's Assistant";
}

String resolveActiveQuest(PluginContext ctx) {
    if (!"Auto (In Progress)".equals(selectedQuest)) {
        return selectedQuest;
    }
    if (getQuestState(ctx, 7333) == 1) return "Cook's Assistant";
    if (getQuestState(ctx, 7344) == 1) return "Sheep Shearer";
    if (getQuestState(ctx, 7337) == 1) return "Restless Ghost";
    if (getQuestState(ctx, 7343) == 1) return "Romeo & Juliet";
    if (getQuestState(ctx, 7335) == 1) return "Rune Mysteries";
    if (getQuestState(ctx, 7336) == 1) return "Doric's Quest";
    if (getQuestState(ctx, 7340) == 1) return "Imp Catcher";
    if (getQuestState(ctx, 7348) == 1) return "Witch's Potion";
    if (getQuestState(ctx, 7347) == 1) return "Vampyre Slayer";
    if (getQuestState(ctx, 7341) == 1) return "Pirate's Treasure";
    if (getQuestState(ctx, 7332) == 1) return "Black Knights' Fortress";
    if (getQuestState(ctx, 7346) == 1) return "The Knight's Sword";
    if (getQuestState(ctx, 7345) == 1) return "Shield of Arrav";
    if (getQuestState(ctx, 7360) == 1) return "Gertrude's Cat";
    if (getQuestState(ctx, 7355) == 1) return "Druidic Ritual";
    if (getQuestState(ctx, 7367) == 1) return "Lost City";

    if (getQuestState(ctx, 7333) == 0) return "Cook's Assistant";
    if (getQuestState(ctx, 7344) == 0) return "Sheep Shearer";
    if (getQuestState(ctx, 7337) == 0) return "Restless Ghost";
    if (getQuestState(ctx, 7335) == 0) return "Rune Mysteries";
    if (getQuestState(ctx, 7336) == 0) return "Doric's Quest";
    if (getQuestState(ctx, 7340) == 0) return "Imp Catcher";
    if (getQuestState(ctx, 7348) == 0) return "Witch's Potion";
    if (getQuestState(ctx, 7343) == 0) return "Romeo & Juliet";
    if (getQuestState(ctx, 7347) == 0) return "Vampyre Slayer";
    if (getQuestState(ctx, 7341) == 0) return "Pirate's Treasure";
    if (getQuestState(ctx, 7332) == 0) return "Black Knights' Fortress";
    if (getQuestState(ctx, 7346) == 0) return "The Knight's Sword";
    if (getQuestState(ctx, 7345) == 0) return "Shield of Arrav";
    if (getQuestState(ctx, 7360) == 0) return "Gertrude's Cat";
    if (getQuestState(ctx, 7355) == 0) return "Druidic Ritual";
    return "Lost City";
}

void setTarget(String npc, String obj, String item, String label, int x, int y, int plane) {
    curTargetNpc = npc;
    curTargetObj = obj;
    curTargetItem = item;
    curTargetLabel = label;
    curTargetX = x;
    curTargetY = y;
    curTargetPlane = plane;
}

void addReqItem(String label, boolean have) {
    itemNames.add(label);
    itemHave.add(have);
}

void setStatusFromState(int state) {
    if (state == 2) {
        curStatusText = "Complete";
        curStatusColor = 0x55FF55;
    } else if (state == 1) {
        curStatusText = "In Progress";
        curStatusColor = 0xFFFF55;
    } else {
        curStatusText = "Not Started";
        curStatusColor = 0xFF6666;
    }
}

void updateQuestStep(PluginContext ctx) {
    curQuestName = resolveActiveQuest(ctx);
    curDialogueHint = "";
    setTarget("", "", "", "", -1, -1, 0);
    itemNames.clear();
    itemHave.clear();

    if ("Cook's Assistant".equals(curQuestName)) resolveCooksAssistant(ctx);
    else if ("Sheep Shearer".equals(curQuestName)) resolveSheepShearer(ctx);
    else if ("Restless Ghost".equals(curQuestName)) resolveRestlessGhost(ctx);
    else if ("Romeo & Juliet".equals(curQuestName)) resolveRomeoJuliet(ctx);
    else if ("Rune Mysteries".equals(curQuestName)) resolveRuneMysteries(ctx);
    else if ("Doric's Quest".equals(curQuestName)) resolveDoricsQuest(ctx);
    else if ("Imp Catcher".equals(curQuestName)) resolveImpCatcher(ctx);
    else if ("Witch's Potion".equals(curQuestName)) resolveWitchsPotion(ctx);
    else if ("Vampyre Slayer".equals(curQuestName)) resolveVampyreSlayer(ctx);
    else if ("Pirate's Treasure".equals(curQuestName)) resolvePiratesTreasure(ctx);
    else if ("Black Knights' Fortress".equals(curQuestName)) resolveBlackKnights(ctx);
    else if ("The Knight's Sword".equals(curQuestName)) resolveKnightsSword(ctx);
    else if ("Shield of Arrav".equals(curQuestName)) resolveShieldOfArrav(ctx);
    else if ("Gertrude's Cat".equals(curQuestName)) resolveGertrudesCat(ctx);
    else if ("Druidic Ritual".equals(curQuestName)) resolveDruidicRitual(ctx);
    else if ("Lost City".equals(curQuestName)) resolveLostCity(ctx);
}

void resolveCooksAssistant(PluginContext ctx) {
    int st = getQuestState(ctx, 7333);
    setStatusFromState(st);
    boolean hasEgg = ctx.hasInventoryItem(1944);
    boolean hasMilk = ctx.hasInventoryItem(1927);
    boolean hasFlour = ctx.hasInventoryItem(1933);
    addReqItem("Egg", hasEgg);
    addReqItem("Bucket of milk", hasMilk);
    addReqItem("Pot of flour", hasFlour);

    if (st == 2) {
        curStepText = "Quest complete! Cook's Assistant is finished.";
        return;
    }
    if (st == 0) {
        curStepText = "Talk to the Cook in Lumbridge Castle kitchen to start.";
        curDialogueHint = "[1] What's wrong? -> [1] Yes, I'll help";
        setTarget("Cook", "", "", "Start Quest", 3207, 3214, 0);
        return;
    }
    if (hasEgg && hasMilk && hasFlour) {
        curStepText = "Return to the Cook in Lumbridge Kitchen with all 3 ingredients.";
        setTarget("Cook", "", "", "Finish Quest", 3207, 3214, 0);
    } else if (!hasEgg) {
        curStepText = "Pick up an Egg from the chicken coop north of Lumbridge.";
        setTarget("", "", "Egg", "Take Egg", 3230, 3297, 0);
    } else if (!hasMilk) {
        curStepText = "Bring a Bucket (1925) and milk a Dairy cow east of Lumbridge.";
        setTarget("", "Dairy cow", "", "Milk Cow", 3253, 3272, 0);
    } else {
        curStepText = "Pick Wheat (3161,3296), put in Hopper at Mill top floor, pull Lever, and take flour with a Pot.";
        setTarget("", "Wheat", "", "Gather Flour", 3166, 3306, 0);
    }
}

void resolveSheepShearer(PluginContext ctx) {
    int st = getQuestState(ctx, 7344);
    setStatusFromState(st);
    int wool = ctx.getInventoryItemCount(1759);
    boolean hasShears = ctx.hasInventoryItem(1735);
    addReqItem("Shears", hasShears);
    addReqItem("Ball of wool (" + wool + "/20)", wool >= 20);

    if (st == 2) {
        curStepText = "Quest complete! Sheep Shearer is finished.";
        return;
    }
    if (st == 0) {
        curStepText = "Talk to Fred the Farmer at his farm north-west of Lumbridge.";
        curDialogueHint = "[1] I'm looking for a quest.";
        setTarget("Fred the Farmer", "", "", "Start Quest", 3189, 3272, 0);
        return;
    }
    if (wool >= 20) {
        curStepText = "Return to Fred the Farmer with 20 Balls of wool.";
        setTarget("Fred the Farmer", "", "", "Turn in Wool", 3189, 3272, 0);
    } else if (ctx.getInventoryItemCount(1737) + wool >= 20) {
        curStepText = "Spin your Wool into Balls of wool on the Spinning wheel on Lumbridge Castle 1st floor.";
        setTarget("", "Spinning wheel", "", "Spin Wool", 3209, 3213, 1);
    } else {
        curStepText = "Shear Sheep in Fred's pasture using Shears until you have 20 Wool.";
        setTarget("Sheep", "", "", "Shear Sheep", 3201, 3266, 0);
    }
}

void resolveRestlessGhost(PluginContext ctx) {
    int st = getQuestState(ctx, 7337);
    setStatusFromState(st);
    boolean hasAmulet = ctx.hasInventoryItem(552);
    boolean hasSkull = ctx.hasInventoryItem(553);
    addReqItem("Ghostspeak amulet", hasAmulet);
    addReqItem("Ghost's skull", hasSkull);

    if (st == 2) {
        curStepText = "Quest complete! Restless Ghost is finished.";
        return;
    }
    if (st == 0) {
        curStepText = "Talk to Father Aereck in Lumbridge Church.";
        curDialogueHint = "[1] I'm looking for a quest.";
        setTarget("Father Aereck", "", "", "Start Quest", 3243, 3206, 0);
        return;
    }
    if (hasSkull) {
        curStepText = "Use the Ghost's skull on the Coffin in Lumbridge Graveyard.";
        setTarget("", "Coffin", "", "Place Skull", 3250, 3193, 0);
    } else if (hasAmulet) {
        curStepText = "Equip Ghostspeak amulet, open Coffin (3250,3193) to speak to the Ghost, then search the Altar in Wizards' Tower basement (3114,9566) for the Skull.";
        setTarget("Restless ghost", "Coffin", "", "Ghost / Skull", 3114, 9566, 0);
    } else {
        curStepText = "Talk to Father Urhney in the Lumbridge Swamp shack for the Ghostspeak amulet.";
        curDialogueHint = "[2] Father Aereck sent me.";
        setTarget("Father Urhney", "", "", "Get Amulet", 3147, 3175, 0);
    }
}

void resolveRomeoJuliet(PluginContext ctx) {
    int st = getQuestState(ctx, 7343);
    setStatusFromState(st);
    boolean hasMsg = ctx.hasInventoryItem(755);
    boolean hasBerries = ctx.hasInventoryItem(753);
    boolean hasPotion = ctx.hasInventoryItem(756);
    addReqItem("Cadava berries", hasBerries);
    addReqItem("Message", hasMsg);
    addReqItem("Cadava potion", hasPotion);

    if (st == 2) {
        curStepText = "Quest complete! Romeo & Juliet is finished.";
        return;
    }
    if (st == 0) {
        curStepText = "Talk to Romeo in Varrock Square.";
        curDialogueHint = "[1] Yes, I'll help you.";
        setTarget("Romeo", "", "", "Start Quest", 3211, 3422, 0);
        return;
    }
    if (hasPotion) {
        curStepText = "Give the Cadava potion to Juliet on her balcony west of Varrock, then talk to Romeo.";
        setTarget("Juliet", "", "", "Give Potion", 3158, 3426, 1);
    } else if (hasMsg) {
        curStepText = "Deliver Juliet's Message to Romeo in Varrock Square.";
        setTarget("Romeo", "", "", "Deliver Message", 3211, 3422, 0);
    } else if (hasBerries) {
        curStepText = "Talk to Father Lawrence in Varrock Church (3254,3483), then bring Cadava berries to the Apothecary (3195,3403).";
        setTarget("Apothecary", "", "", "Make Potion", 3195, 3403, 0);
    } else {
        curStepText = "Talk to Juliet upstairs on the west Varrock balcony (3158,3426), and pick Cadava berries SE of Varrock (3268,3368).";
        setTarget("Juliet", "", "", "Talk to Juliet", 3158, 3426, 1);
    }
}

void resolveRuneMysteries(PluginContext ctx) {
    int st = getQuestState(ctx, 7335);
    setStatusFromState(st);
    boolean hasTalisman = ctx.hasInventoryItem(1438);
    boolean hasPackage = ctx.hasInventoryItem(290);
    boolean hasNotes = ctx.hasInventoryItem(291);
    addReqItem("Air talisman", hasTalisman);
    addReqItem("Research package", hasPackage);
    addReqItem("Notes", hasNotes);

    if (st == 2) {
        curStepText = "Quest complete! Rune Mysteries is finished.";
        return;
    }
    if (st == 0) {
        curStepText = "Talk to Duke Horacio on the 1st floor of Lumbridge Castle.";
        curDialogueHint = "[1] Have you any quests for me?";
        setTarget("Duke Horacio", "", "", "Start Quest", 3210, 3220, 1);
        return;
    }
    if (hasNotes) {
        curStepText = "Return the Notes to Sedridor in the Wizards' Tower basement.";
        setTarget("Sedridor", "", "", "Finish Quest", 3104, 9571, 0);
    } else if (hasPackage) {
        curStepText = "Deliver the Research package to Aubury in Varrock's Rune Shop.";
        setTarget("Aubury", "", "", "Give Package", 3253, 3401, 0);
    } else {
        curStepText = "Bring the Air talisman to Sedridor in the Wizards' Tower basement (ladder at 3104,3162).";
        setTarget("Sedridor", "", "", "Talk to Sedridor", 3104, 9571, 0);
    }
}

void resolveDoricsQuest(PluginContext ctx) {
    int st = getQuestState(ctx, 7336);
    setStatusFromState(st);
    int clay = ctx.getInventoryItemCount(434);
    int copper = ctx.getInventoryItemCount(436);
    int iron = ctx.getInventoryItemCount(440);
    addReqItem("Clay (" + clay + "/6)", clay >= 6);
    addReqItem("Copper ore (" + copper + "/4)", copper >= 4);
    addReqItem("Iron ore (" + iron + "/2)", iron >= 2);

    if (st == 2) {
        curStepText = "Quest complete! Doric's Quest is finished.";
        return;
    }
    if (clay >= 6 && copper >= 4 && iron >= 2) {
        curStepText = "Bring the 6 Clay, 4 Copper ore, and 2 Iron ore to Doric north of Falador.";
        curDialogueHint = "[1] I wanted to use your anvils.";
        setTarget("Doric", "", "", "Talk to Doric", 2951, 3451, 0);
    } else {
        curStepText = "Mine 6 Clay, 4 Copper ore, and 2 Iron ore (Dwarven Mine or Rimmington/Varrock mines), then talk to Doric.";
        setTarget("Doric", "", "", "Doric's Hut", 2951, 3451, 0);
    }
}

void resolveImpCatcher(PluginContext ctx) {
    int st = getQuestState(ctx, 7340);
    setStatusFromState(st);
    boolean r = ctx.hasInventoryItem(1470);
    boolean y = ctx.hasInventoryItem(1472);
    boolean b = ctx.hasInventoryItem(1474);
    boolean w = ctx.hasInventoryItem(1476);
    addReqItem("Red bead", r);
    addReqItem("Yellow bead", y);
    addReqItem("Black bead", b);
    addReqItem("White bead", w);

    if (st == 2) {
        curStepText = "Quest complete! Imp Catcher is finished.";
        return;
    }
    if (r && y && b && w) {
        curStepText = "Bring all 4 beads to Wizard Mizgog at the top of Wizards' Tower (plane 2).";
        setTarget("Wizard Mizgog", "", "", "Turn in Beads", 3104, 3163, 2);
    } else {
        curStepText = "Kill Imps to collect Red, Yellow, Black, and White beads, then bring them to Wizard Mizgog.";
        setTarget("Imp", "", "", "Hunt Imps", 3104, 3163, 0);
    }
}

void resolveWitchsPotion(PluginContext ctx) {
    int st = getQuestState(ctx, 7348);
    setStatusFromState(st);
    boolean tail = ctx.hasInventoryItem(300);
    boolean onion = ctx.hasInventoryItem(1957);
    boolean burnt = ctx.hasInventoryItem(2146);
    boolean newt = ctx.hasInventoryItem(221);
    addReqItem("Rat's tail", tail);
    addReqItem("Onion", onion);
    addReqItem("Burnt meat", burnt);
    addReqItem("Eye of newt", newt);

    if (st == 2) {
        curStepText = "Quest complete! Witch's Potion is finished.";
        return;
    }
    if (st == 0) {
        curStepText = "Talk to Hetty in Rimmington to start Witch's Potion.";
        curDialogueHint = "[1] I am in search of a quest.";
        setTarget("Hetty", "", "", "Start Quest", 2968, 3205, 0);
        return;
    }
    if (tail && onion && burnt && newt) {
        curStepText = "Give the 4 ingredients to Hetty in Rimmington, then drink from the Cauldron.";
        setTarget("Hetty", "Cauldron", "", "Finish Potion", 2968, 3205, 0);
    } else {
        curStepText = "Gather Rat's tail (kill Rat), Onion, Burnt meat, and Eye of newt (Betty's Magic Shop in Port Sarim at 3013,3258).";
        setTarget("Hetty", "", "", "Hetty's House", 2968, 3205, 0);
    }
}

void resolveVampyreSlayer(PluginContext ctx) {
    int st = getQuestState(ctx, 7347);
    setStatusFromState(st);
    boolean stake = ctx.hasInventoryItem(1549);
    boolean hammer = ctx.hasInventoryItem(2347);
    boolean garlic = ctx.hasInventoryItem(1550);
    addReqItem("Stake", stake);
    addReqItem("Hammer", hammer);
    addReqItem("Garlic", garlic);

    if (st == 2) {
        curStepText = "Quest complete! Vampyre Slayer is finished.";
        return;
    }
    if (st == 0) {
        curStepText = "Talk to Morgan in Draynor Village.";
        curDialogueHint = "[1] Yes, I'll help.";
        setTarget("Morgan", "", "", "Start Quest", 3098, 3268, 0);
        return;
    }
    if (stake && hammer) {
        curStepText = "Grab Garlic from Morgan's upstairs cupboard (3096,3269,1), enter Draynor Manor basement, open Coffin (3078,9770), and slay Count Draynor.";
        setTarget("Count Draynor", "Coffin", "", "Slay Count Draynor", 3078, 9770, 0);
    } else {
        curStepText = "Buy a Beer (1917) and talk to Dr Harlow in Varrock's Blue Moon Inn to receive a Stake.";
        setTarget("Dr Harlow", "", "", "Get Stake", 3222, 3397, 0);
    }
}

void resolvePiratesTreasure(PluginContext ctx) {
    int st = getQuestState(ctx, 7341);
    setStatusFromState(st);
    boolean rum = ctx.hasInventoryItem(431);
    boolean key = ctx.hasInventoryItem(432);
    boolean msg = ctx.hasInventoryItem(433);
    boolean apron = ctx.hasInventoryItem(1005);
    boolean spade = ctx.hasInventoryItem(952);
    addReqItem("Karamjan rum", rum);
    addReqItem("White apron", apron);
    addReqItem("Chest key", key);
    addReqItem("Spade", spade);

    if (st == 2) {
        curStepText = "Quest complete! Pirate's Treasure is finished.";
        return;
    }
    if (st == 0) {
        curStepText = "Talk to Redbeard Frank in Port Sarim.";
        curDialogueHint = "[1] I'm in search of treasure.";
        setTarget("Redbeard Frank", "", "", "Start Quest", 3053, 3251, 0);
        return;
    }
    if (msg) {
        curStepText = "Bring a Spade to Falador Park (2999,3383) and dig at the flower patch.";
        setTarget("", "", "", "Dig Treasure", 2999, 3383, 0);
    } else if (key) {
        curStepText = "Use the Chest key on the Chest upstairs in Varrock's Blue Moon Inn (3219,3396,1).";
        setTarget("", "Chest", "", "Open Chest", 3219, 3396, 1);
    } else if (rum) {
        curStepText = "Deliver the Karamjan rum to Redbeard Frank in Port Sarim.";
        setTarget("Redbeard Frank", "", "", "Give Rum", 3053, 3251, 0);
    } else {
        curStepText = "Smuggle Karamjan rum in Luthas's Banana crate on Karamja (2943,3151), then wear a White apron at Wydin's shop (3014,3204) to retrieve it.";
        setTarget("Luthas", "Crate", "", "Smuggle Rum", 2943, 3151, 0);
    }
}

void resolveBlackKnights(PluginContext ctx) {
    int st = getQuestState(ctx, 7332);
    setStatusFromState(st);
    boolean chain = ctx.hasInventoryItem(1101);
    boolean helm = ctx.hasInventoryItem(1139);
    boolean cabbage = ctx.hasInventoryItem(1965);
    addReqItem("Iron chainbody", chain);
    addReqItem("Bronze med helm", helm);
    addReqItem("Cabbage", cabbage);

    if (st == 2) {
        curStepText = "Quest complete! Black Knights' Fortress is finished.";
        return;
    }
    if (st == 0) {
        curStepText = "Talk to Sir Amik Varze on the 2nd floor of Falador Castle.";
        setTarget("Sir Amik Varze", "", "", "Start Quest", 2961, 3339, 2);
        return;
    }
    curStepText = "Equip Iron chainbody & Bronze med helm, enter Black Knights' Fortress (3016,3515), and use Cabbage on the hole above the cauldron (3031,3507,1), then return to Sir Amik Varze.";
    setTarget("", "Hole", "", "Fortress Cauldron", 3031, 3507, 1);
}

void resolveKnightsSword(PluginContext ctx) {
    int st = getQuestState(ctx, 7346);
    setStatusFromState(st);
    boolean pie = ctx.hasInventoryItem(2325);
    boolean portrait = ctx.hasInventoryItem(666);
    boolean ore = ctx.hasInventoryItem(668);
    boolean sword = ctx.hasInventoryItem(667);
    int bars = ctx.getInventoryItemCount(2351);
    addReqItem("Redberry pie", pie);
    addReqItem("Iron bar (" + bars + "/2)", bars >= 2);
    addReqItem("Blurite ore", ore);
    addReqItem("Blurite sword", sword);

    if (st == 2) {
        curStepText = "Quest complete! The Knight's Sword is finished.";
        return;
    }
    if (st == 0) {
        curStepText = "Talk to the Squire in Falador Castle courtyard.";
        setTarget("Squire", "", "", "Start Quest", 2977, 3342, 0);
        return;
    }
    if (sword) {
        curStepText = "Return the Blurite sword to the Squire in Falador Castle courtyard.";
        setTarget("Squire", "", "", "Finish Quest", 2977, 3342, 0);
    } else if (ore && bars >= 2) {
        curStepText = "Bring Blurite ore and 2 Iron bars to Thurgo at Mudskipper Point to forge the Blurite sword.";
        setTarget("Thurgo", "", "", "Forge Sword", 2998, 3145, 0);
    } else if (portrait) {
        curStepText = "Show the Portrait to Thurgo (2998,3145), then mine Blurite ore in Asgarnian Ice Dungeon (3049,9566).";
        setTarget("Thurgo", "", "", "Show Portrait", 2998, 3145, 0);
    } else {
        curStepText = "Talk to Reldo in Varrock Library (3211,3494), give Thurgo a Redberry pie (2998,3145), talk to Squire, and search Vyvin's cupboard (2983,3336,2) for the Portrait.";
        setTarget("Thurgo", "", "", "Visit Thurgo", 2998, 3145, 0);
    }
}

void resolveShieldOfArrav(PluginContext ctx) {
    int st = getQuestState(ctx, 7345);
    setStatusFromState(st);
    if (st == 2) {
        curStepText = "Quest complete! Shield of Arrav is finished.";
        return;
    }
    if (st == 0) {
        curStepText = "Search the Bookcase or talk to Reldo in Varrock Library to read about the Shield of Arrav.";
        setTarget("Reldo", "", "", "Start Quest", 3211, 3494, 0);
        return;
    }
    curStepText = "Join either Phoenix Gang (Straven 3247,3381) or Black Arm Gang (Katrine 3185,3385), combine both shield halves, get the Certificate from Curator Haig Halen (3257,3448), and give it to King Roald (3222,3473).";
    setTarget("King Roald", "", "", "Turn in Certificate", 3222, 3473, 0);
}

void resolveGertrudesCat(PluginContext ctx) {
    int st = getQuestState(ctx, 7360);
    setStatusFromState(st);
    boolean milk = ctx.hasInventoryItem(1927);
    boolean sardine = ctx.hasInventoryItem(1552);
    addReqItem("Bucket of milk", milk);
    addReqItem("Seasoned sardine", sardine);

    if (st == 2) {
        curStepText = "Quest complete! Gertrude's Cat is finished.";
        return;
    }
    if (st == 0) {
        curStepText = "Talk to Gertrude in her house west of Varrock.";
        setTarget("Gertrude", "", "", "Start Quest", 3151, 3413, 0);
        return;
    }
    curStepText = "Talk to Shilop/Wilough in Varrock Square (3222,3434), then go to the Lumber Yard (3308,3510) with Milk and Seasoned sardine to rescue Fluffs and her kitten, then return to Gertrude.";
    setTarget("Gertrude", "", "", "Gertrude's House", 3151, 3413, 0);
}

void resolveDruidicRitual(PluginContext ctx) {
    int st = getQuestState(ctx, 7355);
    setStatusFromState(st);
    boolean eBeef = ctx.hasInventoryItem(522);
    boolean eRat = ctx.hasInventoryItem(523);
    boolean eBear = ctx.hasInventoryItem(524);
    boolean eChick = ctx.hasInventoryItem(525);
    addReqItem("Raw/Ench. beef", ctx.hasInventoryItem(2132) || eBeef);
    addReqItem("Raw/Ench. rat meat", ctx.hasInventoryItem(2134) || eRat);
    addReqItem("Raw/Ench. bear meat", ctx.hasInventoryItem(2136) || eBear);
    addReqItem("Raw/Ench. chicken", ctx.hasInventoryItem(2138) || eChick);

    if (st == 2) {
        curStepText = "Quest complete! Druidic Ritual is finished.";
        return;
    }
    if (st == 0) {
        curStepText = "Talk to Kaqemeex at the stone circle north of Taverley.";
        setTarget("Kaqemeex", "", "", "Start Quest", 2925, 3486, 0);
        return;
    }
    if (eBeef && eRat && eBear && eChick) {
        curStepText = "Bring the 4 enchanted meats to Sanfew (2899,3429,1), then talk to Kaqemeex (2925,3486).";
        setTarget("Sanfew", "", "", "Return Meats", 2899, 3429, 1);
    } else {
        curStepText = "Talk to Sanfew upstairs in Taverley (2899,3429,1), then dip Raw beef, rat, bear, and chicken meat in the Cauldron of Thunder in Taverley Dungeon (2893,9831).";
        setTarget("", "Cauldron of Thunder", "", "Enchant Meats", 2893, 9831, 0);
    }
}

void resolveLostCity(PluginContext ctx) {
    int st = getQuestState(ctx, 7367);
    setStatusFromState(st);
    boolean branch = ctx.hasInventoryItem(771);
    boolean staff = ctx.hasInventoryItem(772);
    addReqItem("Dramen branch", branch);
    addReqItem("Dramen staff", staff);

    if (st == 2) {
        curStepText = "Quest complete! Lost City is finished.";
        return;
    }
    if (st == 0) {
        curStepText = "Talk to the Warrior in Lumbridge Swamp (3151,3207), then chop the Tree at (3139,3212) to find Shamus.";
        setTarget("Warrior", "", "", "Start Quest", 3151, 3207, 0);
        return;
    }
    if (staff) {
        curStepText = "Equip your Dramen staff and enter the shed in Lumbridge Swamp to reach Zanaris!";
        setTarget("", "Door", "", "Enter Zanaris", 3201, 3169, 0);
    } else {
        curStepText = "Take a Hatchet & Knife (no weapons/armour) via Monk of Entrana (3048,3236), enter Entrana Dungeon, kill Tree Spirit, chop Dramen tree (2860,9735), fletch Dramen staff.";
        setTarget("Shamus", "Dramen tree", "", "Entrana / Zanaris", 3201, 3169, 0);
    }
}

int getHighlightRgb() {
    if ("Gold".equals(highlightColor)) return 0xFFD700;
    if ("Green".equals(highlightColor)) return 0x55FF55;
    return 0x00E5FF;
}

List wrapText(PluginGraphics g, String text, int maxW) {
    List lines = new ArrayList();
    if (text == null || text.isEmpty()) return lines;
    String[] words = text.split(" ");
    String cur = "";
    int i = 0;
    while (i < words.length) {
        String w = words[i];
        String test = cur.isEmpty() ? w : (cur + " " + w);
        if (g.getTextWidth(test) > maxW && !cur.isEmpty()) {
            lines.add(cur);
            cur = w;
        } else {
            cur = test;
        }
        i++;
    }
    if (!cur.isEmpty()) lines.add(cur);
    return lines;
}

String getDirectionHint(PluginContext ctx, int tx, int ty) {
    int dx = tx - ctx.getPlayerX();
    int dy = ty - ctx.getPlayerY();
    int dist = Math.max(Math.abs(dx), Math.abs(dy));
    String dir = "";
    if (dy > 2) dir += "N";
    else if (dy < -2) dir += "S";
    if (dx > 2) dir += "E";
    else if (dx < -2) dir += "W";
    if (dir.isEmpty()) return "Here (" + dist + " tiles)";
    return dist + " tiles " + dir;
}

void onRenderOverlay(PluginContext ctx, PluginGraphics g) {
    if (ctx == null || g == null || !ctx.isLoggedIn() || !overlayVisible) return;

    int rgb = getHighlightRgb();

    // 1. 3D World Highlights & Directional Guidance
    if (showWorldMarkers) {
        boolean drewEntity = false;
        if (showNpcHighlight && !curTargetNpc.isEmpty()) {
            PluginContext.NpcWrapper npc = ctx.findNearestNpc(curTargetNpc);
            if (npc != null && npc.getDistance() <= 24) {
                g.drawLootbeam(npc.worldX, npc.worldY, rgb);
                g.drawTileOverlay(npc.worldX, npc.worldY, rgb, npc.name);
                drewEntity = true;
            }
        }
        if (showObjectHighlight && !curTargetObj.isEmpty()) {
            PluginContext.SceneObjectWrapper obj = ctx.findNearestObject(curTargetObj);
            if (obj != null && obj.getDistance() <= 24) {
                g.drawTileOverlay(obj.worldX, obj.worldY, rgb, curTargetObj);
                drewEntity = true;
            }
        }
        if (showObjectHighlight && !curTargetItem.isEmpty()) {
            PluginContext.GroundItemWrapper gi = ctx.findNearestGroundItem(curTargetItem);
            if (gi != null && gi.getDistance() <= 24) {
                g.drawLootbeam(gi.worldX, gi.worldY, rgb);
                g.drawTileOverlay(gi.worldX, gi.worldY, rgb, "Take " + gi.name);
                drewEntity = true;
            }
        }
        if (!drewEntity && curTargetX > 0 && curTargetY > 0) {
            String lbl = curTargetLabel.isEmpty() ? curQuestName : curTargetLabel;
            int px = ctx.getPlayerX();
            int py = ctx.getPlayerY();
            int dx = curTargetX - px;
            int dy = curTargetY - py;
            int dist = Math.max(Math.abs(dx), Math.abs(dy));
            int[] targetScreen = g.worldToScreen(curTargetX, curTargetY, 20);
            if (targetScreen != null) {
                g.drawLootbeam(curTargetX, curTargetY, rgb);
                g.drawTileOverlay(curTargetX, curTargetY, rgb, lbl);
            } else if (dist > 3) {
                // Target is off-screen or in another region: draw 3D directional breadcrumbs from player toward target
                double len = Math.sqrt((double) dx * dx + (double) dy * dy);
                if (len > 0.5) {
                    int step = 4;
                    while (step <= 16 && step < dist) {
                        int bx = px + (int) Math.round((dx * step) / len);
                        int by = py + (int) Math.round((dy * step) / len);
                        String bLabel = (step == 4) ? ("-> " + lbl + " (" + dist + ")") : "";
                        g.drawTileOverlay(bx, by, rgb, bLabel);
                        step += 4;
                    }
                }
            }
        }
    }

    // 2. Quest Helper Overlay Panel
    int vw = g.getViewportWidth();
    int vh = g.getViewportHeight();
    int panelW = Math.min(230, Math.max(170, vw - 20));
    int innerW = panelW - 14;

    List stepLines = wrapText(g, curStepText, innerW);
    List dlgLines = (showDialogueHints && !curDialogueHint.isEmpty()) ? wrapText(g, "Dialogue: " + curDialogueHint, innerW) : new ArrayList();

    int itemRows = showItemChecklist ? itemNames.size() : 0;
    int hasTargetRow = (curTargetX > 0 && curTargetY > 0) ? 1 : 0;

    int panelH = 38 + (stepLines.size() * 12) + (dlgLines.size() * 12) + (itemRows * 12) + (hasTargetRow * 14) + 8;
    if (itemRows > 0) panelH += 14;

    int px = 8;
    int py = 8;
    if ("Top Right".equals(panelPosition)) {
        px = Math.max(8, vw - panelW - 8);
        py = 8;
    } else if ("Bottom Left".equals(panelPosition)) {
        px = 8;
        py = Math.max(8, vh - panelH - 8);
    }

    g.drawPanel(px, py, panelW, panelH, "Quest Helper");

    int y = py + 33;
    g.drawStringBoldTruncated(curQuestName, px + 7, y, innerW - 64, 0xFFD700, true);
    g.drawRightString(curStatusText, px + panelW - 7, y, curStatusColor);
    y += 14;

    int i = 0;
    while (i < stepLines.size()) {
        g.drawString(String.valueOf(stepLines.get(i)), px + 7, y, 0xFFFFFF, true);
        y += 12;
        i++;
    }

    if (dlgLines.size() > 0) {
        y += 2;
        int d = 0;
        while (d < dlgLines.size()) {
            g.drawString(String.valueOf(dlgLines.get(d)), px + 7, y, 0x66E0FF, true);
            y += 12;
            d++;
        }
    }

    if (itemRows > 0) {
        y += 3;
        g.drawStringBold("Required Items:", px + 7, y, 0xFFCC66, true);
        y += 12;
        int k = 0;
        while (k < itemRows) {
            boolean ok = Boolean.TRUE.equals(itemHave.get(k));
            String prefix = ok ? "[OK] " : "[ ] ";
            int col = ok ? 0x55FF55 : 0xFF6666;
            g.drawStringTruncated(prefix + String.valueOf(itemNames.get(k)), px + 10, y, innerW - 6, col, true);
            y += 12;
            k++;
        }
    }

    if (hasTargetRow > 0) {
        y += 2;
        String dirStr = getDirectionHint(ctx, curTargetX, curTargetY);
        String planeStr = (curTargetPlane != ctx.getPlane()) ? (" (Plane " + curTargetPlane + ")") : "";
        g.drawStringTruncated("Go: " + dirStr + planeStr, px + 7, y, innerW, rgb, true);
    }
}
