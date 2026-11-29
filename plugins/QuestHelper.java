// @name Quest Helper
// @type plugin
// @version 1.2.6
// @minApi 1.0.0
// @author 2006Scape
// @desc RuneLite-style Quest Helper with live step tracking, item checklists, 3D NPC/object/tile highlights, pathing, and dialogue hints.
// @command qh, questhelper
// @config selectedQuest|Active Quest|choice|Auto (In Progress)|Auto (In Progress),Cook's Assistant,Sheep Shearer,Restless Ghost,Romeo & Juliet,Rune Mysteries,Doric's Quest,Imp Catcher,Witch's Potion,Vampyre Slayer,Pirate's Treasure,Black Knights' Fortress,The Knight's Sword,Shield of Arrav,Gertrude's Cat,Druidic Ritual,Lost City
// @config showWorldMarkers|3D World Markers & Path|bool|true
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

String curQuestName = "Cook's Assistant";
String curStatusText = "Not Started";
int curStatusColor = 0xFF6666;
String curStepLine1 = "Talk to the Cook in Lumbridge";
String curStepLine2 = "Castle kitchen to start.";
String curStepLine3 = "";
String curDialogueHint = "";
String curTargetNpc = "";
String curTargetObj = "";
String curTargetItem = "";
String curTargetLabel = "";
int curTargetX = -1;
int curTargetY = -1;
int curTargetPlane = 0;

int reqCount = 0;
String reqName1 = "";
boolean reqHave1 = false;
String reqName2 = "";
boolean reqHave2 = false;
String reqName3 = "";
boolean reqHave3 = false;
String reqName4 = "";
boolean reqHave4 = false;

Object questPath = null;
int lastPathPlayerX = -1;
int lastPathPlayerY = -1;
int lastPathTargetX = -1;
int lastPathTargetY = -1;

void onStart(PluginContext ctx) {
    overlayVisible = true;
    lastPathPlayerX = -1;
    updateQuestStep(ctx);
}

void onStop(PluginContext ctx) {
    overlayVisible = false;
    questPath = null;
}

boolean toBool(Object val) {
    if (val == null) {
        return false;
    }
    String s = val + "";
    return "true".equalsIgnoreCase(s);
}

void onConfigChanged(String key, Object value) {
    if ("selectedQuest".equals(key)) {
        selectedQuest = value + "";
        lastPathTargetX = -1;
    } else if ("showWorldMarkers".equals(key)) {
        showWorldMarkers = toBool(value);
    } else if ("showNpcHighlight".equals(key)) {
        showNpcHighlight = toBool(value);
    } else if ("showObjectHighlight".equals(key)) {
        showObjectHighlight = toBool(value);
    } else if ("showItemChecklist".equals(key)) {
        showItemChecklist = toBool(value);
    } else if ("showDialogueHints".equals(key)) {
        showDialogueHints = toBool(value);
    } else if ("panelPosition".equals(key)) {
        panelPosition = value + "";
    } else if ("highlightColor".equals(key)) {
        highlightColor = value + "";
    } else if ("chatCommands".equals(key)) {
        chatCommands = toBool(value);
    }
}

boolean onCommand(PluginContext ctx, String cmd, String[] args) {
    if (!chatCommands) {
        return false;
    }
    if ("qh".equals(cmd) || "questhelper".equals(cmd)) {
        if (args != null) {
            String arg = "";
            if (args.length > 0) {
                arg = (args[0] + "").trim();
            }
            if ("off".equalsIgnoreCase(arg) || "hide".equalsIgnoreCase(arg)) {
                overlayVisible = false;
                ctx.sendClientMessage("Quest Helper overlay hidden. Type ::qh show to restore.");
                return true;
            }
            if ("on".equalsIgnoreCase(arg) || "show".equalsIgnoreCase(arg)) {
                overlayVisible = true;
                lastPathPlayerX = -1;
                updateQuestStep(ctx);
                ctx.sendClientMessage("Quest Helper overlay shown.");
                return true;
            }
            if ("auto".equalsIgnoreCase(arg)) {
                selectedQuest = "Auto (In Progress)";
                overlayVisible = true;
                lastPathTargetX = -1;
                updateQuestStep(ctx);
                ctx.sendClientMessage("Quest Helper set to Auto.");
                return true;
            }
            if (!arg.isEmpty()) {
                selectedQuest = matchQuestName(arg);
                overlayVisible = true;
                lastPathTargetX = -1;
                updateQuestStep(ctx);
                ctx.sendClientMessage("Quest Helper tracking: " + selectedQuest);
                return true;
            }
        }
        overlayVisible = !overlayVisible;
        if (overlayVisible) {
            lastPathPlayerX = -1;
            updateQuestStep(ctx);
            ctx.sendClientMessage("Quest Helper overlay: ON");
        } else {
            ctx.sendClientMessage("Quest Helper overlay: OFF");
        }
        return true;
    }
    return false;
}

String journalDruidic = "";

void onGameTick(PluginContext ctx) {
    if (ctx == null || !ctx.isLoggedIn() || !overlayVisible) {
        return;
    }
    readJournalIfOpen(ctx);
    updateQuestStep(ctx);
    updateQuestPath(ctx);
}

void readJournalIfOpen(PluginContext ctx) {
    if (ctx.getOpenInterfaceId() != 8134) {
        return;
    }
    String title = ctx.getWidgetText(8144);
    if (title == null || title.isEmpty()) {
        return;
    }
    String body = "";
    int wid = 8145;
    while (wid <= 8195) {
        String line = ctx.getWidgetText(wid);
        if (line != null && !line.isEmpty()) {
            body += line.toLowerCase() + " ";
        }
        wid++;
    }
    if (title.toLowerCase().contains("druidic")) {
        journalDruidic = body;
    }
}

void updateQuestPath(PluginContext ctx) {
    if (!showWorldMarkers || curTargetX <= 0 || curTargetY <= 0) {
        questPath = null;
        return;
    }
    int px = ctx.getPlayerX();
    int py = ctx.getPlayerY();
    if (curTargetPlane != ctx.getPlane()) {
        questPath = null;
        return;
    }
    boolean playerUnder = (py >= 6400);
    boolean targetUnder = (curTargetY >= 6400);
    if (playerUnder != targetUnder) {
        questPath = null;
        return;
    }
    if (px == lastPathPlayerX && py == lastPathPlayerY && curTargetX == lastPathTargetX && curTargetY == lastPathTargetY) {
        return;
    }
    lastPathPlayerX = px;
    lastPathPlayerY = py;
    lastPathTargetX = curTargetX;
    lastPathTargetY = curTargetY;
    questPath = ctx.findPath(curTargetX, curTargetY, 64, true);
}

int getQuestState(PluginContext ctx, int widgetId) {
    String txt = ctx.getWidgetText(widgetId);
    if (txt != null) {
        if (txt.startsWith("@gre@")) {
            return 2;
        }
        if (txt.startsWith("@yel@")) {
            return 1;
        }
    }
    int col = ctx.getWidgetColor(widgetId);
    if (col >= 32768 && col < 65536) {
        return 2;
    }
    int gb = col;
    if (gb >= 8388608) { gb -= 8388608; }
    if (gb >= 4194304) { gb -= 4194304; }
    if (gb >= 2097152) { gb -= 2097152; }
    if (gb >= 1048576) { gb -= 1048576; }
    if (gb >= 524288) { gb -= 524288; }
    if (gb >= 262144) { gb -= 262144; }
    if (gb >= 131072) { gb -= 131072; }
    if (gb >= 65536) { gb -= 65536; }
    if (col >= 8421376 && gb >= 32768) {
        return 1;
    }
    if (widgetId == 7355 && !journalDruidic.isEmpty()) {
        if (journalDruidic.contains("quest complete")) {
            return 2;
        }
        if (journalDruidic.contains("sanfew") || journalDruidic.contains("cauldron") || journalDruidic.contains("spoken to kaqemeex")) {
            return 1;
        }
    }
    return 0;
}

String matchQuestName(String query) {
    String q = query.toLowerCase();
    if (q.contains("cook")) { return "Cook's Assistant"; }
    if (q.contains("sheep")) { return "Sheep Shearer"; }
    if (q.contains("ghost")) { return "Restless Ghost"; }
    if (q.contains("romeo") || q.contains("juliet")) { return "Romeo & Juliet"; }
    if (q.contains("rune")) { return "Rune Mysteries"; }
    if (q.contains("doric")) { return "Doric's Quest"; }
    if (q.contains("imp")) { return "Imp Catcher"; }
    if (q.contains("witch")) { return "Witch's Potion"; }
    if (q.contains("vamp")) { return "Vampyre Slayer"; }
    if (q.contains("pirate")) { return "Pirate's Treasure"; }
    if (q.contains("black") || q.contains("fortress")) { return "Black Knights' Fortress"; }
    if (q.contains("knight") || q.contains("sword")) { return "The Knight's Sword"; }
    if (q.contains("arrav") || q.contains("shield")) { return "Shield of Arrav"; }
    if (q.contains("gertrude") || q.contains("cat")) { return "Gertrude's Cat"; }
    if (q.contains("druid")) { return "Druidic Ritual"; }
    if (q.contains("lost") || q.contains("city")) { return "Lost City"; }
    return "Cook's Assistant";
}

String resolveActiveQuest(PluginContext ctx) {
    if (!"Auto (In Progress)".equals(selectedQuest)) {
        return selectedQuest;
    }
    if (getQuestState(ctx, 7333) == 1) { return "Cook's Assistant"; }
    if (getQuestState(ctx, 7344) == 1) { return "Sheep Shearer"; }
    if (getQuestState(ctx, 7337) == 1) { return "Restless Ghost"; }
    if (getQuestState(ctx, 7343) == 1) { return "Romeo & Juliet"; }
    if (getQuestState(ctx, 7335) == 1) { return "Rune Mysteries"; }
    if (getQuestState(ctx, 7336) == 1) { return "Doric's Quest"; }
    if (getQuestState(ctx, 7340) == 1) { return "Imp Catcher"; }
    if (getQuestState(ctx, 7348) == 1) { return "Witch's Potion"; }
    if (getQuestState(ctx, 7347) == 1) { return "Vampyre Slayer"; }
    if (getQuestState(ctx, 7341) == 1) { return "Pirate's Treasure"; }
    if (getQuestState(ctx, 7332) == 1) { return "Black Knights' Fortress"; }
    if (getQuestState(ctx, 7346) == 1) { return "The Knight's Sword"; }
    if (getQuestState(ctx, 7345) == 1) { return "Shield of Arrav"; }
    if (getQuestState(ctx, 7360) == 1) { return "Gertrude's Cat"; }
    if (getQuestState(ctx, 7355) == 1) { return "Druidic Ritual"; }
    if (getQuestState(ctx, 7367) == 1) { return "Lost City"; }

    if (getQuestState(ctx, 7333) == 0) { return "Cook's Assistant"; }
    if (getQuestState(ctx, 7344) == 0) { return "Sheep Shearer"; }
    if (getQuestState(ctx, 7337) == 0) { return "Restless Ghost"; }
    if (getQuestState(ctx, 7335) == 0) { return "Rune Mysteries"; }
    if (getQuestState(ctx, 7336) == 0) { return "Doric's Quest"; }
    if (getQuestState(ctx, 7340) == 0) { return "Imp Catcher"; }
    if (getQuestState(ctx, 7348) == 0) { return "Witch's Potion"; }
    if (getQuestState(ctx, 7343) == 0) { return "Romeo & Juliet"; }
    if (getQuestState(ctx, 7347) == 0) { return "Vampyre Slayer"; }
    if (getQuestState(ctx, 7341) == 0) { return "Pirate's Treasure"; }
    if (getQuestState(ctx, 7332) == 0) { return "Black Knights' Fortress"; }
    if (getQuestState(ctx, 7346) == 0) { return "The Knight's Sword"; }
    if (getQuestState(ctx, 7345) == 0) { return "Shield of Arrav"; }
    if (getQuestState(ctx, 7360) == 0) { return "Gertrude's Cat"; }
    if (getQuestState(ctx, 7355) == 0) { return "Druidic Ritual"; }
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

void setSteps(String l1, String l2, String l3) {
    curStepLine1 = l1;
    curStepLine2 = l2;
    curStepLine3 = l3;
}

void clearItems() {
    reqCount = 0;
    reqName1 = "";
    reqHave1 = false;
    reqName2 = "";
    reqHave2 = false;
    reqName3 = "";
    reqHave3 = false;
    reqName4 = "";
    reqHave4 = false;
}

void addReqItem(String label, boolean have) {
    reqCount++;
    if (reqCount == 1) {
        reqName1 = label;
        reqHave1 = have;
    } else if (reqCount == 2) {
        reqName2 = label;
        reqHave2 = have;
    } else if (reqCount == 3) {
        reqName3 = label;
        reqHave3 = have;
    } else if (reqCount == 4) {
        reqName4 = label;
        reqHave4 = have;
    }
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
    setSteps("", "", "");
    clearItems();

    if ("Cook's Assistant".equals(curQuestName)) {
        resolveCooksAssistant(ctx);
    } else if ("Sheep Shearer".equals(curQuestName)) {
        resolveSheepShearer(ctx);
    } else if ("Restless Ghost".equals(curQuestName)) {
        resolveRestlessGhost(ctx);
    } else if ("Romeo & Juliet".equals(curQuestName)) {
        resolveRomeoJuliet(ctx);
    } else if ("Rune Mysteries".equals(curQuestName)) {
        resolveRuneMysteries(ctx);
    } else if ("Doric's Quest".equals(curQuestName)) {
        resolveDoricsQuest(ctx);
    } else if ("Imp Catcher".equals(curQuestName)) {
        resolveImpCatcher(ctx);
    } else if ("Witch's Potion".equals(curQuestName)) {
        resolveWitchsPotion(ctx);
    } else if ("Vampyre Slayer".equals(curQuestName)) {
        resolveVampyreSlayer(ctx);
    } else if ("Pirate's Treasure".equals(curQuestName)) {
        resolvePiratesTreasure(ctx);
    } else if ("Black Knights' Fortress".equals(curQuestName)) {
        resolveBlackKnights(ctx);
    } else if ("The Knight's Sword".equals(curQuestName)) {
        resolveKnightsSword(ctx);
    } else if ("Shield of Arrav".equals(curQuestName)) {
        resolveShieldOfArrav(ctx);
    } else if ("Gertrude's Cat".equals(curQuestName)) {
        resolveGertrudesCat(ctx);
    } else if ("Druidic Ritual".equals(curQuestName)) {
        resolveDruidicRitual(ctx);
    } else if ("Lost City".equals(curQuestName)) {
        resolveLostCity(ctx);
    }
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
        setSteps("Quest complete!", "Cook's Assistant is finished.", "");
        return;
    }
    if (st == 0) {
        setSteps("Talk to the Cook in Lumbridge", "Castle kitchen to start.", "");
        curDialogueHint = "[1] What's wrong? -> [1] Yes";
        setTarget("Cook", "", "", "Start Quest", 3207, 3214, 0);
        return;
    }
    if (hasEgg && hasMilk && hasFlour) {
        setSteps("Return to the Cook in Lumbridge", "Kitchen with all 3 ingredients.", "");
        setTarget("Cook", "", "", "Finish Quest", 3207, 3214, 0);
    } else if (!hasEgg) {
        setSteps("Pick up an Egg from the chicken", "coop north of Lumbridge.", "");
        setTarget("", "", "Egg", "Take Egg", 3230, 3297, 0);
    } else if (!hasMilk) {
        setSteps("Bring a Bucket (1925) and milk", "a Dairy cow east of Lumbridge.", "");
        setTarget("", "Dairy cow", "", "Milk Cow", 3253, 3272, 0);
    } else {
        setSteps("Pick Wheat (3161,3296), put in Mill", "hopper, pull lever, and take flour", "with an empty Pot.");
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
        setSteps("Quest complete!", "Sheep Shearer is finished.", "");
        return;
    }
    if (st == 0) {
        setSteps("Talk to Fred the Farmer NW", "of Lumbridge to start.", "");
        curDialogueHint = "[1] I'm looking for a quest.";
        setTarget("Fred the Farmer", "", "", "Start Quest", 3189, 3272, 0);
        return;
    }
    if (wool >= 20) {
        setSteps("Return to Fred the Farmer", "with 20 Balls of wool.", "");
        setTarget("Fred the Farmer", "", "", "Turn in Wool", 3189, 3272, 0);
    } else if (ctx.getInventoryItemCount(1737) + wool >= 20) {
        setSteps("Spin your Wool on the Spinning", "wheel on Lumbridge Castle 1st fl.", "");
        setTarget("", "Spinning wheel", "", "Spin Wool", 3209, 3213, 1);
    } else {
        setSteps("Shear Sheep in Fred's pasture", "until you have 20 Wool.", "");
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
        setSteps("Quest complete!", "Restless Ghost is finished.", "");
        return;
    }
    if (st == 0) {
        setSteps("Talk to Father Aereck in", "Lumbridge Church to start.", "");
        curDialogueHint = "[1] I'm looking for a quest.";
        setTarget("Father Aereck", "", "", "Start Quest", 3243, 3206, 0);
        return;
    }
    if (hasSkull) {
        setSteps("Use the Ghost's skull on the", "Coffin in Lumbridge Graveyard.", "");
        setTarget("", "Coffin", "", "Place Skull", 3250, 3193, 0);
    } else if (hasAmulet) {
        setSteps("Equip Ghostspeak amulet, speak to", "Ghost at Coffin (3250,3193), then", "search Wizards' Tower Altar (3114,9566).");
        setTarget("Restless ghost", "Coffin", "", "Ghost / Skull", 3114, 9566, 0);
    } else {
        setSteps("Talk to Father Urhney in Lumbridge", "Swamp shack for Ghostspeak amulet.", "");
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
        setSteps("Quest complete!", "Romeo & Juliet is finished.", "");
        return;
    }
    if (st == 0) {
        setSteps("Talk to Romeo in Varrock Square", "to start the quest.", "");
        curDialogueHint = "[1] Yes, I'll help you.";
        setTarget("Romeo", "", "", "Start Quest", 3211, 3422, 0);
        return;
    }
    if (hasPotion) {
        setSteps("Give Cadava potion to Juliet", "west of Varrock, then tell Romeo.", "");
        setTarget("Juliet", "", "", "Give Potion", 3158, 3426, 1);
    } else if (hasMsg) {
        setSteps("Deliver Juliet's Message to", "Romeo in Varrock Square.", "");
        setTarget("Romeo", "", "", "Deliver Message", 3211, 3422, 0);
    } else if (hasBerries) {
        setSteps("Talk to Father Lawrence (3254,3483),", "then bring Cadava berries to", "the Apothecary (3195,3403).");
        setTarget("Apothecary", "", "", "Make Potion", 3195, 3403, 0);
    } else {
        setSteps("Talk to Juliet on west Varrock", "balcony (3158,3426,1) and pick", "Cadava berries SE of Varrock.");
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
        setSteps("Quest complete!", "Rune Mysteries is finished.", "");
        return;
    }
    if (st == 0) {
        setSteps("Talk to Duke Horacio on the 1st", "floor of Lumbridge Castle.", "");
        curDialogueHint = "[1] Have you any quests for me?";
        setTarget("Duke Horacio", "", "", "Start Quest", 3210, 3220, 1);
        return;
    }
    if (hasNotes) {
        setSteps("Return the Notes to Sedridor in", "the Wizards' Tower basement.", "");
        setTarget("Sedridor", "", "", "Finish Quest", 3104, 9571, 0);
    } else if (hasPackage) {
        setSteps("Deliver Research package to", "Aubury in Varrock Rune Shop.", "");
        setTarget("Aubury", "", "", "Give Package", 3253, 3401, 0);
    } else {
        setSteps("Bring Air talisman to Sedridor", "in Wizards' Tower basement.", "");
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
        setSteps("Quest complete!", "Doric's Quest is finished.", "");
        return;
    }
    if (clay >= 6 && copper >= 4 && iron >= 2) {
        setSteps("Bring 6 Clay, 4 Copper ore, and", "2 Iron ore to Doric N of Falador.", "");
        curDialogueHint = "[1] I wanted to use your anvils.";
        setTarget("Doric", "", "", "Talk to Doric", 2951, 3451, 0);
    } else {
        setSteps("Talk to Doric N of Falador", "and mine 6 Clay, 4 Copper, 2 Iron.", "");
        curDialogueHint = "[1] I wanted to use your anvils.";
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
        setSteps("Quest complete!", "Imp Catcher is finished.", "");
        return;
    }
    if (r && y && b && w) {
        setSteps("Bring all 4 beads to Wizard", "Mizgog at Wizards' Tower top.", "");
        setTarget("Wizard Mizgog", "", "", "Turn in Beads", 3104, 3163, 2);
    } else {
        setSteps("Kill Imps for 4 beads, then talk", "to Wizard Mizgog at Wizards' Tower.", "");
        setTarget("Wizard Mizgog", "", "", "Wizards' Tower", 3104, 3163, 2);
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
        setSteps("Quest complete!", "Witch's Potion is finished.", "");
        return;
    }
    if (st == 0) {
        setSteps("Talk to Hetty in Rimmington", "to start Witch's Potion.", "");
        curDialogueHint = "[1] I am in search of a quest.";
        setTarget("Hetty", "", "", "Start Quest", 2968, 3205, 0);
        return;
    }
    if (tail && onion && burnt && newt) {
        setSteps("Give ingredients to Hetty, then", "drink from the Cauldron.", "");
        setTarget("Hetty", "Cauldron", "", "Finish Potion", 2968, 3205, 0);
    } else {
        setSteps("Gather Rat's tail, Onion, Burnt", "meat, & Eye of newt (Port Sarim).", "");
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
        setSteps("Quest complete!", "Vampyre Slayer is finished.", "");
        return;
    }
    if (st == 0) {
        setSteps("Talk to Morgan in Draynor", "Village to start.", "");
        curDialogueHint = "[1] Yes, I'll help.";
        setTarget("Morgan", "", "", "Start Quest", 3098, 3268, 0);
        return;
    }
    if (stake && hammer) {
        setSteps("Get Garlic upstairs, enter Draynor", "Manor basement, open Coffin, and", "slay Count Draynor.");
        setTarget("Count Draynor", "Coffin", "", "Slay Count Draynor", 3078, 9770, 0);
    } else {
        setSteps("Buy a Beer (1917) and talk to", "Dr Harlow in Blue Moon Inn.", "");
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
        setSteps("Quest complete!", "Pirate's Treasure is finished.", "");
        return;
    }
    if (st == 0) {
        setSteps("Talk to Redbeard Frank in", "Port Sarim to start.", "");
        curDialogueHint = "[1] I'm in search of treasure.";
        setTarget("Redbeard Frank", "", "", "Start Quest", 3053, 3251, 0);
        return;
    }
    if (msg) {
        setSteps("Bring a Spade to Falador Park", "(2999,3383) and dig!", "");
        setTarget("", "", "", "Dig Treasure", 2999, 3383, 0);
    } else if (key) {
        setSteps("Open Chest upstairs in Varrock", "Blue Moon Inn (3219,3396,1).", "");
        setTarget("", "Chest", "", "Open Chest", 3219, 3396, 1);
    } else if (rum) {
        setSteps("Deliver Karamjan rum to", "Redbeard Frank in Port Sarim.", "");
        setTarget("Redbeard Frank", "", "", "Give Rum", 3053, 3251, 0);
    } else {
        setSteps("Smuggle Karamjan rum in Luthas's", "banana crate (2943,3151), then", "wear White apron at Wydin's shop.");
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
        setSteps("Quest complete!", "Black Knights' Fortress done.", "");
        return;
    }
    if (st == 0) {
        setSteps("Talk to Sir Amik Varze on", "Falador Castle 2nd floor.", "");
        setTarget("Sir Amik Varze", "", "", "Start Quest", 2961, 3339, 2);
        return;
    }
    setSteps("Equip Iron chainbody & Bronze", "med helm, use Cabbage on hole", "in Fortress (3031,3507,1).");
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
        setSteps("Quest complete!", "The Knight's Sword is finished.", "");
        return;
    }
    if (st == 0) {
        setSteps("Talk to the Squire in Falador", "Castle courtyard to start.", "");
        setTarget("Squire", "", "", "Start Quest", 2977, 3342, 0);
        return;
    }
    if (sword) {
        setSteps("Return the Blurite sword to the", "Squire in Falador Castle.", "");
        setTarget("Squire", "", "", "Finish Quest", 2977, 3342, 0);
    } else if (ore && bars >= 2) {
        setSteps("Bring Blurite ore & 2 Iron bars", "to Thurgo at Mudskipper Point.", "");
        setTarget("Thurgo", "", "", "Forge Sword", 2998, 3145, 0);
    } else if (portrait) {
        setSteps("Show Portrait to Thurgo, then", "mine Blurite in Ice Dungeon.", "");
        setTarget("Thurgo", "", "", "Show Portrait", 2998, 3145, 0);
    } else {
        setSteps("Talk to Reldo (3211,3494), give", "Thurgo Redberry pie, & search", "Vyvin's cupboard for Portrait.");
        setTarget("Thurgo", "", "", "Visit Thurgo", 2998, 3145, 0);
    }
}

void resolveShieldOfArrav(PluginContext ctx) {
    int st = getQuestState(ctx, 7345);
    setStatusFromState(st);
    if (st == 2) {
        setSteps("Quest complete!", "Shield of Arrav is finished.", "");
        return;
    }
    if (st == 0) {
        setSteps("Talk to Reldo in Varrock Library", "to read about Shield of Arrav.", "");
        setTarget("Reldo", "", "", "Start Quest", 3211, 3494, 0);
        return;
    }
    setSteps("Join Phoenix or Black Arm Gang,", "combine halves, get Certificate", "from Curator, & give to King Roald.");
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
        setSteps("Quest complete!", "Gertrude's Cat is finished.", "");
        return;
    }
    if (st == 0) {
        setSteps("Talk to Gertrude west of", "Varrock to start.", "");
        setTarget("Gertrude", "", "", "Start Quest", 3151, 3413, 0);
        return;
    }
    setSteps("Talk to Shilop/Wilough in Varrock", "Square, rescue Fluffs at Lumber", "Yard (3308,3510), return to Gertrude.");
    setTarget("Gertrude", "", "", "Gertrude's House", 3151, 3413, 0);
}

void resolveDruidicRitual(PluginContext ctx) {
    int varp = ctx.getVarp(80);
    int st = getQuestState(ctx, 7355);
    if (varp >= 4) {
        st = 2;
    } else if (varp > 0 && st == 0) {
        st = 1;
    }
    setStatusFromState(st);
    boolean eBeef = ctx.hasInventoryItem(522);
    boolean eRat = ctx.hasInventoryItem(523);
    boolean eBear = ctx.hasInventoryItem(524);
    boolean eChick = ctx.hasInventoryItem(525);
    boolean meatsTurnedIn = (st == 2 || varp >= 3 || journalDruidic.contains("gave sanfew"));
    if (!meatsTurnedIn) {
        addReqItem("Raw/Ench. beef", ctx.hasInventoryItem(2132) || eBeef);
        addReqItem("Raw/Ench. rat meat", ctx.hasInventoryItem(2134) || eRat);
        addReqItem("Raw/Ench. bear meat", ctx.hasInventoryItem(2136) || eBear);
        addReqItem("Raw/Ench. chicken", ctx.hasInventoryItem(2138) || eChick);
    }

    if (st == 2) {
        setSteps("Quest complete!", "Druidic Ritual is finished.", "");
        return;
    }
    if (st == 0) {
        setSteps("Talk to Kaqemeex at the stone", "circle north of Taverley.", "");
        setTarget("Kaqemeex", "", "", "Start Quest", 2925, 3486, 0);
        return;
    }
    int py = ctx.getPlayerY();
    int plane = ctx.getPlane();
    if (varp == 3 || journalDruidic.contains("gave sanfew")) {
        if (plane == 1) {
            setSteps("Climb down the stairs (2898,3428)", "and return to Kaqemeex at the", "stone circle north of Taverley.");
            setTarget("", "Staircase", "", "Go Downstairs", 2898, 3428, 1);
        } else {
            setSteps("Talk to Kaqemeex at the stone", "circle north of Taverley to", "complete the quest.");
            setTarget("Kaqemeex", "", "", "Complete Quest", 2925, 3486, 0);
        }
    } else if (eBeef && eRat && eBear && eChick) {
        if (py >= 6400) {
            setSteps("Climb out of Taverley Dungeon", "(2884,9797) and bring 4 meats", "to Sanfew (2899,3429,1).");
            setTarget("", "Ladder", "", "Exit Dungeon", 2884, 9797, 0);
        } else if (plane == 0) {
            setSteps("Climb the stairs in Taverley", "(2898,3428) and give 4 enchanted", "meats to Sanfew.");
            setTarget("", "Staircase", "", "Go Upstairs", 2898, 3428, 0);
        } else {
            setSteps("Bring 4 enchanted meats to", "Sanfew, then talk to Kaqemeex.", "");
            setTarget("Sanfew", "", "", "Return Meats", 2899, 3429, 1);
        }
    } else if (varp == 2 || journalDruidic.contains("cauldron of thunder")) {
        if (py < 6400) {
            setSteps("Enter Taverley Dungeon via the", "ladder SW of Taverley (2884,3397),", "then dip 4 meats in Cauldron.");
            setTarget("", "Ladder", "", "Taverley Dungeon", 2884, 3397, 0);
        } else {
            setSteps("Dip Raw beef, rat, bear, and", "chicken in Cauldron of Thunder", "in Taverley Dungeon (2893,9831).");
            setTarget("", "Cauldron of Thunder", "", "Enchant Meats", 2893, 9831, 0);
        }
    } else {
        if (plane == 0) {
            setSteps("Climb the stairs in Taverley", "(2898,3428) and talk to Sanfew", "upstairs about the meats.");
            setTarget("", "Staircase", "", "Go Upstairs", 2898, 3428, 0);
        } else {
            setSteps("Talk to Sanfew upstairs in", "Taverley (2899,3429,1) about", "the enchanted meats.");
            setTarget("Sanfew", "", "", "Talk to Sanfew", 2899, 3429, 1);
        }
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
        setSteps("Quest complete!", "Lost City is finished.", "");
        return;
    }
    if (st == 0) {
        setSteps("Talk to Warrior in Lumbridge", "Swamp, then chop Tree (3139,3212)", "to find Shamus.");
        setTarget("Warrior", "", "", "Start Quest", 3151, 3207, 0);
        return;
    }
    if (staff) {
        setSteps("Equip Dramen staff and enter", "the shed in Lumbridge Swamp.", "");
        setTarget("", "Door", "", "Enter Zanaris", 3201, 3169, 0);
    } else {
        setSteps("Go to Entrana (no gear), kill", "Tree Spirit, chop Dramen tree,", "and fletch Dramen staff.");
        setTarget("Shamus", "Dramen tree", "", "Entrana / Zanaris", 3201, 3169, 0);
    }
}

int getHighlightRgb() {
    if ("Gold".equals(highlightColor)) {
        return 0xFFD700;
    }
    if ("Green".equals(highlightColor)) {
        return 0x55FF55;
    }
    return 0x00E5FF;
}

String getDirectionHint(PluginContext ctx, int tx, int ty) {
    int dx = tx - ctx.getPlayerX();
    int dy = ty - ctx.getPlayerY();
    int adx = dx;
    if (adx < 0) { adx = -adx; }
    int ady = dy;
    if (ady < 0) { ady = -ady; }
    int dist = adx;
    if (ady > dist) { dist = ady; }
    String dir = "";
    if (dy > 2) {
        dir += "N";
    } else if (dy < -2) {
        dir += "S";
    }
    if (dx > 2) {
        dir += "E";
    } else if (dx < -2) {
        dir += "W";
    }
    if (dir.isEmpty()) {
        return "Here (" + dist + " tiles)";
    }
    return dist + " tiles " + dir;
}

void drawReqRow(PluginGraphics g, int px, int y, int innerW, String label, boolean have) {
    String prefix = "[ ] ";
    int col = 0xFF6666;
    if (have) {
        prefix = "[OK] ";
        col = 0x55FF55;
    }
    g.drawStringTruncated(prefix + label, px + 10, y, innerW - 6, col, true);
}

void onRenderOverlay(PluginContext ctx, PluginGraphics g) {
    if (ctx == null || g == null || !ctx.isLoggedIn() || !overlayVisible) {
        return;
    }

    int rgb = getHighlightRgb();

    // 1. 3D World Highlights & Debug-Style Path Overlay
    if (showWorldMarkers) {
        if (questPath != null) {
            g.drawPathOverlay(questPath, rgb);
        }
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
            String lbl = curTargetLabel;
            if (lbl.isEmpty()) {
                lbl = curQuestName;
            }
            g.drawTileOverlay(curTargetX, curTargetY, rgb, lbl);
        }
    }

    // 2. Quest Helper Overlay Panel
    int vw = g.getViewportWidth();
    int vh = g.getViewportHeight();
    int panelW = 225;
    if (vw - 20 < panelW) {
        panelW = vw - 20;
    }
    if (panelW < 170) {
        panelW = 170;
    }
    int innerW = panelW - 14;

    int stepRows = 0;
    if (!curStepLine1.isEmpty()) { stepRows++; }
    if (!curStepLine2.isEmpty()) { stepRows++; }
    if (!curStepLine3.isEmpty()) { stepRows++; }

    int hasDlg = 0;
    if (showDialogueHints && !curDialogueHint.isEmpty()) {
        hasDlg = 1;
    }
    int itemRows = 0;
    if (showItemChecklist) {
        itemRows = reqCount;
    }
    int hasTargetRow = 0;
    if (curTargetX > 0 && curTargetY > 0) {
        hasTargetRow = 1;
    }

    int panelH = 42 + (stepRows * 12) + (hasDlg * 14) + (itemRows * 12) + (hasTargetRow * 14) + 8;
    if (itemRows > 0) {
        panelH += 14;
    }

    int px = 8;
    int py = 28;
    if ("Top Right".equals(panelPosition)) {
        px = vw - panelW - 8;
        if (px < 8) { px = 8; }
        py = 28;
    } else if ("Bottom Left".equals(panelPosition)) {
        px = 8;
        py = vh - panelH - 8;
        if (py < 28) { py = 28; }
    }

    g.drawPanel(px, py, panelW, panelH, "Quest Helper");

    int y = py + 33;
    g.drawStringBoldTruncated(curQuestName, px + 7, y, innerW - 68, 0xFFD700, true);
    g.drawRightString(curStatusText, px + panelW - 7, y, curStatusColor);
    y += 14;

    if (!curStepLine1.isEmpty()) {
        g.drawStringTruncated(curStepLine1, px + 7, y, innerW, 0xFFFFFF, true);
        y += 12;
    }
    if (!curStepLine2.isEmpty()) {
        g.drawStringTruncated(curStepLine2, px + 7, y, innerW, 0xFFFFFF, true);
        y += 12;
    }
    if (!curStepLine3.isEmpty()) {
        g.drawStringTruncated(curStepLine3, px + 7, y, innerW, 0xFFFFFF, true);
        y += 12;
    }

    if (hasDlg > 0) {
        y += 2;
        g.drawStringTruncated("Option: " + curDialogueHint, px + 7, y, innerW, 0x66E0FF, true);
        y += 12;
    }

    if (itemRows > 0) {
        y += 3;
        g.drawStringBold("Required Items:", px + 7, y, 0xFFCC66, true);
        y += 12;
        if (reqCount >= 1) { drawReqRow(g, px, y, innerW, reqName1, reqHave1); y += 12; }
        if (reqCount >= 2) { drawReqRow(g, px, y, innerW, reqName2, reqHave2); y += 12; }
        if (reqCount >= 3) { drawReqRow(g, px, y, innerW, reqName3, reqHave3); y += 12; }
        if (reqCount >= 4) { drawReqRow(g, px, y, innerW, reqName4, reqHave4); y += 12; }
    }

    if (hasTargetRow > 0) {
        y += 2;
        String dirStr = getDirectionHint(ctx, curTargetX, curTargetY);
        String planeStr = "";
        if (curTargetPlane != ctx.getPlane()) {
            planeStr = " (Plane " + curTargetPlane + ")";
        }
        g.drawStringTruncated("Go: " + dirStr + planeStr, px + 7, y, innerW, rgb, true);
    }
}
