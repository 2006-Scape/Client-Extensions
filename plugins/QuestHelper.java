// @id quest-helper
// @name Quest Helper
// @type plugin
// @category Quests
// @version 1.9.4
// @minApi 1.0.0
// @author 2006Scape
// @desc RuneLite-style Quest Helper with live step tracking, item checklists, 3D NPC/object/tile highlights, pathing, and dialogue hints.
// @command qh, questhelper
// @config selectedQuest|Active Quest|choice|Auto (In Progress)|Auto (In Progress),Cook's Assistant,Sheep Shearer,Restless Ghost,Rune Mysteries,Doric's Quest,Imp Catcher,Witch's Potion,Vampyre Slayer,Pirate's Treasure,Black Knights' Fortress,The Knight's Sword,Shield of Arrav,Gertrude's Cat,Druidic Ritual,Lost City|section:General|desc:Choose a quest to guide, or automatically track your active quest.
// @config showItemChecklist|Show Item Checklist|bool|true|section:General|desc:Display required items and mark which ones you carry.
// @config showDialogueHints|Show Dialogue Hints|bool|true|section:General|desc:Highlight the recommended dialogue option during quest conversations.
// @config showWorldMarkers|3D World Markers & Path|bool|true|section:Highlights|desc:Draw tile markers and a path line toward your current quest step.
// @config showNpcHighlight|Highlight Target NPC|bool|true|section:Highlights|desc:Highlight the NPC you need to talk to or fight next.
// @config showObjectHighlight|Highlight Target Object|bool|true|section:Highlights|desc:Highlight the object you need to interact with next.
// @config highlightColor|Highlight Color|choice|Cyan|Cyan,Gold,Green|section:Highlights|desc:Color used for quest world markers, NPCs, and objects.|tips:Cool cyan highlight;Warm gold highlight;Bright green highlight
// @config highlightQuestTab|Highlight Quest Tab|bool|true|section:Interface|desc:Highlight the active quest inside the Quest Journal tab.
// @config jumpOnQuestTabTap|Jump On Quest Tab Tap|bool|true|section:Interface|desc:Switch the active Quest Helper guide when clicking a quest in your journal.
// @config panelPosition|Overlay Position|choice|Top Left|Top Left,Top Right,Bottom Left|section:Interface|desc:Default corner anchor for the Quest Helper overlay panel.|tips:Anchor overlay to the top-left corner;Anchor overlay to the top-right corner;Anchor overlay to the bottom-left corner

String selectedQuest = "Auto (In Progress)";
boolean showWorldMarkers = true;
boolean showNpcHighlight = true;
boolean showObjectHighlight = true;
boolean showItemChecklist = true;
boolean showDialogueHints = true;
boolean highlightQuestTab = true;
boolean jumpOnQuestTabTap = true;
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
PluginContext.NpcWrapper cachedNpc = null;
PluginContext.SceneObjectWrapper cachedObj = null;
PluginContext.GroundItemWrapper cachedGi = null;
int cachedRgb = 0x00E5FF;
int cachedNpcX = -1;
int cachedNpcY = -1;
int cachedNpcSize = 1;
String cachedNpcName = "";
int cachedObjX = -1;
int cachedObjY = -1;
int cachedObjW = 1;
int cachedObjH = 1;
int cachedGiX = -1;
int cachedGiY = -1;
String cachedGiLabel = "";
String cachedFallbackLabel = "";
String cachedDlgLine = "";
String cachedGoLine = "";
String cachedReqText1 = "";
int cachedReqCol1 = 0xFF6666;
String cachedReqText2 = "";
int cachedReqCol2 = 0xFF6666;
String cachedReqText3 = "";
int cachedReqCol3 = 0xFF6666;
String cachedReqText4 = "";
int cachedReqCol4 = 0xFF6666;
Object cachedPanelRows = null;
String lastPanelKey = "";
int tickCounter = 0;
boolean forceRefresh = true;
int cachedCompletedQuests = 0;
List cachedDialogueOpts = null;
boolean dialogueOptsDirty = true;
int[] cachedQuestStates = new int[15];
boolean questStatesInit = false;
List cachedTabBounds = null;
long lastTabBoundsMs = 0L;
int[] ENABLED_QUEST_IDS = { 7333, 7344, 7337, 7335, 7336, 7340, 7348, 7347, 7341, 7332, 7346, 7345, 7360, 7355, 7367 };
String[] ENABLED_QUEST_NAMES = { "Cook's Assistant", "Sheep Shearer", "Restless Ghost", "Rune Mysteries", "Doric's Quest", "Imp Catcher", "Witch's Potion", "Vampyre Slayer", "Pirate's Treasure", "Black Knights' Fortress", "The Knight's Sword", "Shield of Arrav", "Gertrude's Cat", "Druidic Ritual", "Lost City" };

int countCompletedQuests(PluginContext ctx) {
    int done = 0;
    for (int i = 0; i < ENABLED_QUEST_IDS.length; i++) {
        int st = getQuestState(ctx, ENABLED_QUEST_IDS[i]);
        if (i < cachedQuestStates.length) {
            cachedQuestStates[i] = st;
        }
        if (st == 2) {
            done++;
        }
    }
    questStatesInit = true;
    return done;
}

void onStart(PluginContext ctx) {
    overlayVisible = true;
    lastPathPlayerX = -1;
    tickCounter = 0;
    forceRefresh = true;
    updateQuestStep(ctx);
}

void onStop(PluginContext ctx) {
    overlayVisible = false;
    questPath = null;
    cachedNpc = null;
    cachedObj = null;
    cachedGi = null;
    cachedDialogueOpts = null;
    dialogueOptsDirty = true;
    cachedTabBounds = null;
    lastTabBoundsMs = 0L;
}

void onDisconnect(PluginContext ctx) {
    questPath = null;
    cachedNpc = null;
    cachedObj = null;
    cachedGi = null;
    cachedNpcX = -1;
    cachedObjX = -1;
    cachedGiX = -1;
    cachedPanelRows = null;
    lastPanelKey = "";
    cachedDialogueOpts = null;
    dialogueOptsDirty = true;
    cachedTabBounds = null;
    lastTabBoundsMs = 0L;
    questStatesInit = false;
    lastPathPlayerX = -1;
    forceRefresh = true;
}

void onTabChanged(PluginContext ctx, int oldTab, int newTab) {
    cachedTabBounds = null;
    lastTabBoundsMs = 0L;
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
    } else if ("highlightQuestTab".equals(key)) {
        highlightQuestTab = toBool(value);
    } else if ("jumpOnQuestTabTap".equals(key)) {
        jumpOnQuestTabTap = toBool(value);
    } else if ("panelPosition".equals(key)) {
        panelPosition = value + "";
    } else if ("highlightColor".equals(key)) {
        highlightColor = value + "";
        cachedRgb = getHighlightRgb();
    } else if ("chatCommands".equals(key)) {
        chatCommands = toBool(value);
    }
    forceRefresh = true;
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
            if ("list".equalsIgnoreCase(arg)) {
                int done = 0;
                ctx.sendClientMessage("Enabled Quests (15):");
                for (int i = 0; i < ENABLED_QUEST_IDS.length; i++) {
                    int st = getQuestState(ctx, ENABLED_QUEST_IDS[i]);
                    String tag = "[ ] ";
                    if (st == 2) { tag = "[Done] "; done++; }
                    else if (st == 1) { tag = "[Active] "; }
                    ctx.sendClientMessage("  " + tag + ENABLED_QUEST_NAMES[i]);
                }
                ctx.sendClientMessage("Progress: " + done + "/" + ENABLED_QUEST_IDS.length + " complete.");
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

void onVarpChanged(PluginContext ctx, int varpId, int oldValue, int newValue) {
    forceRefresh = true;
}

void onVarbitChanged(PluginContext ctx, int varbitId, int oldValue, int newValue) {
    forceRefresh = true;
}

void onInventoryChanged(PluginContext ctx, int slot, int oldId, int oldAmount, int newId, int newAmount) {
    forceRefresh = true;
}

void onInterfaceTextChanged(PluginContext ctx, int widgetId, String text) {
    cachedDialogueOpts = null;
    dialogueOptsDirty = true;
    if ((widgetId >= 7332 && widgetId <= 7380) || widgetId == 8147 || widgetId == 8148) {
        forceRefresh = true;
    }
}

void onDialogOpened(PluginContext ctx, int dialogId) {
    cachedDialogueOpts = null;
    dialogueOptsDirty = true;
    forceRefresh = true;
}

void onDialogClosed(PluginContext ctx, int dialogId) {
    cachedDialogueOpts = null;
    dialogueOptsDirty = true;
    forceRefresh = true;
}

void onPlaneChanged(PluginContext ctx, int oldPlane, int newPlane) {
    lastPathPlayerX = -1;
    forceRefresh = true;
}

void onPlayerMoved(PluginContext ctx, int oldX, int oldY, int newX, int newY, int plane) {
    if (lastPathPlayerX < 0 || Math.abs(newX - lastPathPlayerX) >= 3 || Math.abs(newY - lastPathPlayerY) >= 3) {
        forceRefresh = true;
    }
}

void onHintArrowChanged(PluginContext ctx, int type, int worldX, int worldY, int entityIndex) {
    forceRefresh = true;
}

void onGameTick(PluginContext ctx) {
    if (ctx == null || !ctx.isLoggedIn() || !overlayVisible) {
        return;
    }
    tickCounter++;
    if (!forceRefresh && cachedPanelRows != null && tickCounter < 15) {
        return;
    }
    tickCounter = 0;
    forceRefresh = false;
    readJournalIfOpen(ctx);
    updateQuestStep(ctx);
    updateQuestPath(ctx);
    updateCachedMarkers(ctx);
}

void updateCachedMarkers(PluginContext ctx) {
    cachedRgb = getHighlightRgb();
    cachedNpc = null;
    cachedObj = null;
    cachedGi = null;
    cachedNpcX = -1;
    cachedNpcSize = 1;
    cachedObjX = -1;
    cachedObjW = 1;
    cachedObjH = 1;
    cachedGiX = -1;
    if (showWorldMarkers) {
        if (showNpcHighlight && !curTargetNpc.isEmpty()) {
            PluginContext.NpcWrapper npc = ctx.findNearestNpc(curTargetNpc);
            if (npc != null && npc.getDistance() <= 24) {
                cachedNpc = npc;
                cachedNpcX = npc.worldX;
                cachedNpcY = npc.worldY;
                cachedNpcSize = npc.size > 0 ? npc.size : 1;
                cachedNpcName = npc.name;
            }
        }
        if (showObjectHighlight && !curTargetObj.isEmpty()) {
            PluginContext.SceneObjectWrapper obj = ctx.findNearestObject(curTargetObj);
            if (obj != null && obj.getDistance() <= 24) {
                cachedObj = obj;
                cachedObjX = obj.worldX;
                cachedObjY = obj.worldY;
                cachedObjW = obj.sizeX > 0 ? obj.sizeX : 1;
                cachedObjH = obj.sizeY > 0 ? obj.sizeY : 1;
            }
        }
        if (showObjectHighlight && !curTargetItem.isEmpty()) {
            PluginContext.GroundItemWrapper gi = ctx.findNearestGroundItem(curTargetItem);
            if (gi != null && gi.getDistance() <= 24) {
                cachedGi = gi;
                cachedGiX = gi.worldX;
                cachedGiY = gi.worldY;
                cachedGiLabel = "Take " + gi.name;
            }
        }
    }
    if (curTargetLabel.isEmpty()) {
        cachedFallbackLabel = curQuestName;
    } else {
        cachedFallbackLabel = curTargetLabel;
    }
    if (!curDialogueHint.isEmpty()) {
        cachedDlgLine = "Option: " + curDialogueHint;
    } else {
        cachedDlgLine = "";
    }
    if (curTargetX > 0 && curTargetY > 0) {
        String planeStr = "";
        if (curTargetPlane != ctx.getPlane()) {
            planeStr = " (Plane " + curTargetPlane + ")";
        }
        cachedGoLine = "Go: " + getDirectionHint(ctx, curTargetX, curTargetY) + planeStr;
    } else {
        cachedGoLine = "";
    }
    if (reqCount >= 1) {
        if (reqHave1) { cachedReqText1 = "[OK] " + reqName1; cachedReqCol1 = 0x55FF55; }
        else { cachedReqText1 = "[ ] " + reqName1; cachedReqCol1 = 0xFF6666; }
    }
    if (reqCount >= 2) {
        if (reqHave2) { cachedReqText2 = "[OK] " + reqName2; cachedReqCol2 = 0x55FF55; }
        else { cachedReqText2 = "[ ] " + reqName2; cachedReqCol2 = 0xFF6666; }
    }
    if (reqCount >= 3) {
        if (reqHave3) { cachedReqText3 = "[OK] " + reqName3; cachedReqCol3 = 0x55FF55; }
        else { cachedReqText3 = "[ ] " + reqName3; cachedReqCol3 = 0xFF6666; }
    }
    if (reqCount >= 4) {
        if (reqHave4) { cachedReqText4 = "[OK] " + reqName4; cachedReqCol4 = 0x55FF55; }
        else { cachedReqText4 = "[ ] " + reqName4; cachedReqCol4 = 0xFF6666; }
    }

    cachedCompletedQuests = countCompletedQuests(ctx);
    boolean showGoRow = curTargetX > 0 && curTargetY > 0;
    String panelKey = curQuestName + "|" + curStatusText + "|" + curStatusColor
            + "|" + curStepLine1 + "|" + curStepLine2 + "|" + curStepLine3
            + "|" + showDialogueHints + "|" + cachedDlgLine
            + "|" + showItemChecklist + "|" + reqCount
            + "|" + cachedReqText1 + "|" + cachedReqCol1
            + "|" + cachedReqText2 + "|" + cachedReqCol2
            + "|" + cachedReqText3 + "|" + cachedReqCol3
            + "|" + cachedReqText4 + "|" + cachedReqCol4
            + "|" + showGoRow + "|" + cachedGoLine + "|" + cachedRgb
            + "|" + cachedCompletedQuests;
    if (cachedPanelRows != null && panelKey.equals(lastPanelKey)) {
        return;
    }

    java.util.List rows = ctx.createList();
    java.util.Map header = ctx.createMap();
    header.put("text", curQuestName);
    header.put("color", 0xFFD700);
    header.put("bold", true);
    header.put("rightReserve", 68);
    header.put("rightText", curStatusText);
    header.put("rightColor", curStatusColor);
    header.put("height", 14);
    rows.add(header);

    if (!curStepLine1.isEmpty()) { rows.add(curStepLine1); }
    if (!curStepLine2.isEmpty()) { rows.add(curStepLine2); }
    if (!curStepLine3.isEmpty()) { rows.add(curStepLine3); }

    if ("Not Started".equals(curStatusText)) {
        String reqLine = getQuestPrereqLine(curQuestName);
        String rewLine = getQuestRewardLine(curQuestName);
        if (!reqLine.isEmpty()) {
            java.util.Map pRow = ctx.createMap();
            pRow.put("gap", 2);
            pRow.put("text", "Req: " + reqLine);
            pRow.put("color", 0xCCCCCC);
            rows.add(pRow);
        }
        if (!rewLine.isEmpty()) {
            java.util.Map rRow = ctx.createMap();
            rRow.put("text", "Reward: " + rewLine);
            rRow.put("color", 0xFFD700);
            rows.add(rRow);
        }
    }

    if (showDialogueHints && !curDialogueHint.isEmpty()) {
        java.util.Map dlg = ctx.createMap();
        dlg.put("gap", 2);
        dlg.put("text", cachedDlgLine);
        dlg.put("color", 0x66E0FF);
        rows.add(dlg);
    }

    if (showItemChecklist && reqCount > 0) {
        java.util.Map reqHdr = ctx.createMap();
        reqHdr.put("gap", 3);
        reqHdr.put("text", "Required Items:");
        reqHdr.put("color", 0xFFCC66);
        reqHdr.put("bold", true);
        rows.add(reqHdr);
        if (reqCount >= 1) {
            java.util.Map r1 = ctx.createMap(); r1.put("text", cachedReqText1); r1.put("color", cachedReqCol1); r1.put("indent", 3); rows.add(r1);
        }
        if (reqCount >= 2) {
            java.util.Map r2 = ctx.createMap(); r2.put("text", cachedReqText2); r2.put("color", cachedReqCol2); r2.put("indent", 3); rows.add(r2);
        }
        if (reqCount >= 3) {
            java.util.Map r3 = ctx.createMap(); r3.put("text", cachedReqText3); r3.put("color", cachedReqCol3); r3.put("indent", 3); rows.add(r3);
        }
        if (reqCount >= 4) {
            java.util.Map r4 = ctx.createMap(); r4.put("text", cachedReqText4); r4.put("color", cachedReqCol4); r4.put("indent", 3); rows.add(r4);
        }
    }

    if (curTargetX > 0 && curTargetY > 0) {
        java.util.Map goRow = ctx.createMap();
        goRow.put("gap", 2);
        goRow.put("text", cachedGoLine);
        goRow.put("color", cachedRgb);
        rows.add(goRow);
    }
    cachedPanelRows = rows;
    lastPanelKey = panelKey;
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
    questPath = ctx.findPath(curTargetX, curTargetY, 64, true, true);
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

int resolveStateWithVarp(PluginContext ctx, int widgetId, int varp, int completeVal) {
    int st = getQuestState(ctx, widgetId);
    if (varp >= completeVal) {
        return 2;
    }
    if (varp > 0 && st == 0) {
        return 1;
    }
    return st;
}

void resolveCooksAssistant(PluginContext ctx) {
    int varp = ctx.getVarp(29);
    int st = resolveStateWithVarp(ctx, 7333, varp, 2);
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
    int plane = ctx.getPlane();
    if (st == 0) {
        if (plane > 0) {
            setSteps("Climb down Lumbridge Castle", "stairs (3204,3207) and talk to", "the Cook in the kitchen.");
            setTarget("", "Staircase", "", "Go Downstairs", 3204, 3207, plane);
        } else {
            setSteps("Talk to the Cook in Lumbridge", "Castle kitchen to start.", "");
            curDialogueHint = "[1] What's wrong? -> [1] Yes";
            setTarget("Cook", "", "", "Start Quest", 3207, 3214, 0);
        }
        return;
    }
    if (hasEgg && hasMilk && hasFlour) {
        if (plane > 0) {
            setSteps("Climb down the stairs and", "bring the ingredients to the", "Cook in Lumbridge kitchen.");
            setTarget("", "Staircase", "", "Go Downstairs", 3204, 3207, plane);
        } else {
            setSteps("Return to the Cook in Lumbridge", "Kitchen (items can also be", "handed in one at a time).");
            setTarget("Cook", "", "", "Give Ingredients", 3207, 3214, 0);
        }
    } else if (!hasEgg) {
        setSteps("Pick up an Egg from the chicken", "farm east across the river.", "");
        setTarget("", "", "Egg", "Take Egg", 3230, 3297, 0);
    } else if (!hasMilk) {
        setSteps("Bring a Bucket (1925) and milk", "a Dairy cow east of the castle.", "");
        setTarget("", "Dairy cow", "", "Milk Cow", 3253, 3272, 0);
    } else {
        setSteps("Pick Wheat (3161,3296), put in Mill", "hopper NW of Lumbridge, pull", "lever, and take flour with Pot.");
        setTarget("", "Wheat", "", "Gather Flour", 3166, 3306, 0);
    }
}

void resolveSheepShearer(PluginContext ctx) {
    int varp = ctx.getVarp(179);
    int st = resolveStateWithVarp(ctx, 7344, varp, 21);
    setStatusFromState(st);
    int wool = ctx.getInventoryItemCount(1759);
    boolean hasShears = ctx.hasInventoryItem(1735);
    addReqItem("Shears", hasShears);
    addReqItem("Ball of wool (" + wool + "/20)", wool >= 20);

    if (st == 2) {
        setSteps("Quest complete!", "Sheep Shearer is finished.", "");
        return;
    }
    int plane = ctx.getPlane();
    if (st == 0) {
        setSteps("Talk to Fred the Farmer NW", "of Lumbridge to start.", "");
        curDialogueHint = "[1] I'm looking for a quest.";
        setTarget("Fred the Farmer", "", "", "Start Quest", 3189, 3272, 0);
        return;
    }
    if (wool >= 20) {
        if (plane > 0) {
            setSteps("Climb down Lumbridge Castle", "stairs (3204,3207) and bring", "20 Balls of wool to Fred.");
            setTarget("", "Staircase", "", "Go Downstairs", 3204, 3207, plane);
        } else {
            setSteps("Return to Fred the Farmer", "with 20 Balls of wool.", "");
            setTarget("Fred the Farmer", "", "", "Turn in Wool", 3189, 3272, 0);
        }
    } else if (ctx.getInventoryItemCount(1737) + wool >= 20) {
        if (plane == 0) {
            setSteps("Climb Lumbridge Castle stairs", "(3204,3207) to spin your Wool", "on the 1st floor.");
            setTarget("", "Staircase", "", "Go Upstairs", 3204, 3207, 0);
        } else {
            setSteps("Spin your Wool on the Spinning", "wheel on Lumbridge Castle 1st fl.", "");
            setTarget("", "Spinning wheel", "", "Spin Wool", 3209, 3213, 1);
        }
    } else {
        setSteps("Shear Sheep in Fred's pasture", "until you have 20 Wool.", "");
        setTarget("Sheep", "", "", "Shear Sheep", 3201, 3266, 0);
    }
}

void resolveRestlessGhost(PluginContext ctx) {
    int varp = ctx.getVarp(107);
    int st = resolveStateWithVarp(ctx, 7337, varp, 5);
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
    int py = ctx.getPlayerY();
    if (varp == 4 || hasSkull) {
        if (py >= 6400) {
            setSteps("Climb the ladder out of", "Wizards' Tower basement", "(3104,9576) to the Graveyard.");
            setTarget("", "Ladder", "", "Exit Basement", 3104, 9576, 0);
        } else {
            setSteps("Use the Ghost's skull on the", "Coffin in Lumbridge Graveyard.", "");
            setTarget("", "Coffin", "", "Place Skull", 3250, 3193, 0);
        }
    } else if (varp == 3) {
        if (py < 6400) {
            setSteps("Enter Wizards' Tower basement", "via the ladder (3104,3162) to", "search the Altar for the skull.");
            setTarget("", "Ladder", "", "Enter Basement", 3104, 3162, 0);
        } else {
            setSteps("Search the Altar in Wizards'", "Tower basement (3114,9566) for", "the Ghost's skull.");
            setTarget("", "Altar", "", "Search Altar", 3114, 9566, 0);
        }
    } else if (varp == 2 || hasAmulet) {
        setSteps("Equip Ghostspeak amulet and", "speak to the Ghost at the", "Coffin in Lumbridge Graveyard.");
        setTarget("Restless ghost", "Coffin", "", "Talk to Ghost", 3250, 3193, 0);
    } else {
        setSteps("Talk to Father Urhney in Lumbridge", "Swamp shack for Ghostspeak amulet.", "");
        curDialogueHint = "[2] Father Aereck sent me.";
        setTarget("Father Urhney", "", "", "Get Amulet", 3147, 3175, 0);
    }
}

void resolveRuneMysteries(PluginContext ctx) {
    int varp = ctx.getVarp(63);
    int st = resolveStateWithVarp(ctx, 7335, varp, 6);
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
    int plane = ctx.getPlane();
    int py = ctx.getPlayerY();
    if (st == 0) {
        if (plane == 0) {
            setSteps("Climb Lumbridge Castle stairs", "(3204,3207) to talk to Duke", "Horacio on the 1st floor.");
            setTarget("", "Staircase", "", "Go Upstairs", 3204, 3207, 0);
        } else {
            setSteps("Talk to Duke Horacio on the 1st", "floor of Lumbridge Castle.", "");
            curDialogueHint = "[1] Have you any quests for me?";
            setTarget("Duke Horacio", "", "", "Start Quest", 3210, 3220, 1);
        }
        return;
    }
    if (varp == 3 || hasNotes) {
        if (py < 6400) {
            setSteps("Enter Wizards' Tower basement", "via the ladder (3104,3162) to", "return Notes to Sedridor.");
            setTarget("", "Ladder", "", "Enter Basement", 3104, 3162, 0);
        } else {
            setSteps("Return the Notes to Sedridor in", "the Wizards' Tower basement.", "");
            setTarget("Sedridor", "", "", "Finish Quest", 3104, 9571, 0);
        }
    } else if (varp == 2 || hasPackage) {
        if (py >= 6400) {
            setSteps("Climb the ladder out of", "Wizards' Tower basement", "(3104,9576) to Varrock.");
            setTarget("", "Ladder", "", "Exit Basement", 3104, 9576, 0);
        } else {
            setSteps("Deliver Research package to", "Aubury in Varrock Rune Shop.", "");
            setTarget("Aubury", "", "", "Give Package", 3253, 3401, 0);
        }
    } else {
        if (plane > 0) {
            setSteps("Climb down Lumbridge Castle", "stairs (3204,3207) and go to", "Wizards' Tower.");
            setTarget("", "Staircase", "", "Go Downstairs", 3204, 3207, plane);
        } else if (py < 6400) {
            setSteps("Enter Wizards' Tower basement", "via the ladder (3104,3162) to", "talk to Sedridor.");
            setTarget("", "Ladder", "", "Enter Basement", 3104, 3162, 0);
        } else {
            setSteps("Bring Air talisman to Sedridor", "in Wizards' Tower basement.", "");
            setTarget("Sedridor", "", "", "Talk to Sedridor", 3104, 9571, 0);
        }
    }
}

void resolveDoricsQuest(PluginContext ctx) {
    int varp = ctx.getVarp(31);
    int st = resolveStateWithVarp(ctx, 7336, varp, 100);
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
    int varp = ctx.getVarp(160);
    int st = resolveStateWithVarp(ctx, 7340, varp, 2);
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
    int plane = ctx.getPlane();
    if (r && y && b && w) {
        if (plane < 2) {
            setSteps("Climb the stairs in Wizards'", "Tower (3104,3160) to the top", "floor for Wizard Mizgog.");
            setTarget("", "Staircase", "", "Go Upstairs", 3104, 3160, plane);
        } else {
            setSteps("Bring all 4 beads to Wizard", "Mizgog at Wizards' Tower top.", "");
            setTarget("Wizard Mizgog", "", "", "Turn in Beads", 3104, 3163, 2);
        }
    } else if (st == 0) {
        if (plane < 2) {
            setSteps("Climb the stairs in Wizards'", "Tower (3104,3160) to talk to", "Wizard Mizgog.");
            setTarget("", "Staircase", "", "Go Upstairs", 3104, 3160, plane);
        } else {
            setSteps("Talk to Wizard Mizgog at", "Wizards' Tower top floor.", "");
            setTarget("Wizard Mizgog", "", "", "Start Quest", 3104, 3163, 2);
        }
    } else {
        setSteps("Kill Imps around Karamja or", "Lumbridge/Falador for 4 beads.", "");
        setTarget("Imp", "", "", "Kill Imps", 3104, 3163, plane);
    }
}

void resolveWitchsPotion(PluginContext ctx) {
    int varp = ctx.getVarp(67);
    int st = resolveStateWithVarp(ctx, 7348, varp, 3);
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
    if (varp == 2) {
        setSteps("Drink from the Cauldron in", "Hetty's house to finish!", "");
        setTarget("", "Cauldron", "", "Drink Cauldron", 2967, 3205, 0);
    } else if (tail && onion && burnt && newt) {
        setSteps("Give the 4 ingredients to", "Hetty in Rimmington.", "");
        setTarget("Hetty", "", "", "Give Ingredients", 2968, 3205, 0);
    } else {
        setSteps("Gather Rat's tail, Onion, Burnt", "meat, & Eye of newt (Port Sarim).", "");
        setTarget("Hetty", "", "", "Hetty's House", 2968, 3205, 0);
    }
}

void resolveVampyreSlayer(PluginContext ctx) {
    int varp = ctx.getVarp(178);
    int st = resolveStateWithVarp(ctx, 7347, varp, 3);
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
    int py = ctx.getPlayerY();
    if (varp == 2 || (stake && hammer)) {
        if (py < 6400) {
            setSteps("Enter Draynor Manor, climb", "down the stairs (3116,3358)", "to Count Draynor's coffin.");
            setTarget("", "Stairs", "", "Enter Basement", 3116, 3358, 0);
        } else {
            setSteps("Open the Coffin (3078,9770)", "and slay Count Draynor!", "");
            setTarget("Count Draynor", "Coffin", "", "Slay Count Draynor", 3078, 9770, 0);
        }
    } else {
        setSteps("Buy a Beer (1917) and talk to", "Dr Harlow in Blue Moon Inn.", "");
        setTarget("Dr Harlow", "", "", "Get Stake", 3222, 3397, 0);
    }
}

void resolvePiratesTreasure(PluginContext ctx) {
    int varp = ctx.getVarp(71);
    int st = resolveStateWithVarp(ctx, 7341, varp, 4);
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
    int plane = ctx.getPlane();
    if (st == 0) {
        setSteps("Talk to Redbeard Frank in", "Port Sarim to start.", "");
        curDialogueHint = "[1] I'm in search of treasure.";
        setTarget("Redbeard Frank", "", "", "Start Quest", 3053, 3251, 0);
        return;
    }
    if (varp == 3 || msg) {
        if (plane > 0) {
            setSteps("Climb down Blue Moon Inn stairs", "(3228,3393) and head to", "Falador Park (2999,3383).");
            setTarget("", "Staircase", "", "Go Downstairs", 3228, 3393, plane);
        } else {
            setSteps("Bring a Spade to Falador Park", "(2999,3383) and dig!", "");
            setTarget("", "", "", "Dig Treasure", 2999, 3383, 0);
        }
    } else if (varp == 2 && key) {
        if (plane == 0) {
            setSteps("Climb the stairs in Varrock", "Blue Moon Inn (3228,3393)", "to open the Chest.");
            setTarget("", "Staircase", "", "Go Upstairs", 3228, 3393, 0);
        } else {
            setSteps("Open Chest upstairs in Varrock", "Blue Moon Inn (3219,3396,1).", "");
            setTarget("", "Chest", "", "Open Chest", 3219, 3396, 1);
        }
    } else if (varp == 2 || rum) {
        setSteps("Deliver Karamjan rum to", "Redbeard Frank in Port Sarim.", "");
        setTarget("Redbeard Frank", "", "", "Give Rum", 3053, 3251, 0);
    } else {
        setSteps("Smuggle Karamjan rum in Luthas's", "banana crate (2943,3151), then", "wear White apron at Wydin's shop.");
        setTarget("Luthas", "Crate", "", "Smuggle Rum", 2943, 3151, 0);
    }
}

void resolveBlackKnights(PluginContext ctx) {
    int varp = ctx.getVarp(130);
    int st = resolveStateWithVarp(ctx, 7332, varp, 4);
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
    int plane = ctx.getPlane();
    if (st == 0) {
        if (plane < 2) {
            setSteps("Climb Falador Castle stairs", "(2955,3339) to the 2nd floor", "and talk to Sir Amik Varze.");
            setTarget("", "Staircase", "", "Go Upstairs", 2955, 3339, plane);
        } else {
            setSteps("Talk to Sir Amik Varze on", "Falador Castle 2nd floor.", "");
            setTarget("Sir Amik Varze", "", "", "Start Quest", 2961, 3339, 2);
        }
        return;
    }
    if (varp == 3) {
        if (plane < 2) {
            setSteps("Climb Falador Castle stairs", "(2955,3339) to return to", "Sir Amik Varze on 2nd floor.");
            setTarget("", "Staircase", "", "Go Upstairs", 2955, 3339, plane);
        } else {
            setSteps("Return to Sir Amik Varze to", "complete the quest.", "");
            setTarget("Sir Amik Varze", "", "", "Complete Quest", 2961, 3339, 2);
        }
    } else if (plane == 0) {
        setSteps("Equip Iron chainbody & Bronze", "med helm, enter Fortress &", "climb stairs (3015,3516).");
        setTarget("", "Staircase", "", "Go Upstairs", 3015, 3516, 0);
    } else {
        setSteps("Use Cabbage on the Hole in", "Black Knights' Fortress", "(3031,3507,1).");
        setTarget("", "Hole", "", "Fortress Cauldron", 3031, 3507, 1);
    }
}

void resolveKnightsSword(PluginContext ctx) {
    int varp = ctx.getVarp(122);
    int st = resolveStateWithVarp(ctx, 7346, varp, 7);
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
    int plane = ctx.getPlane();
    int py = ctx.getPlayerY();
    if (st == 0) {
        setSteps("Talk to the Squire in Falador", "Castle courtyard to start.", "");
        setTarget("Squire", "", "", "Start Quest", 2977, 3342, 0);
        return;
    }
    if (sword) {
        if (py >= 6400) {
            setSteps("Climb the ladder out of Ice", "Dungeon (3009,9550) and return", "the sword to the Squire.");
            setTarget("", "Ladder", "", "Exit Dungeon", 3009, 9550, 0);
        } else {
            setSteps("Return the Blurite sword to the", "Squire in Falador Castle.", "");
            setTarget("Squire", "", "", "Finish Quest", 2977, 3342, 0);
        }
    } else if (varp == 6 && ore && bars >= 2) {
        if (py >= 6400) {
            setSteps("Climb the ladder out of Ice", "Dungeon (3009,9550) and bring", "Blurite & 2 Iron bars to Thurgo.");
            setTarget("", "Ladder", "", "Exit Dungeon", 3009, 9550, 0);
        } else {
            setSteps("Bring Blurite ore & 2 Iron bars", "to Thurgo at Mudskipper Point.", "");
            setTarget("Thurgo", "", "", "Forge Sword", 2998, 3145, 0);
        }
    } else if (varp == 6) {
        if (py < 6400) {
            setSteps("Enter Asgarnian Ice Dungeon", "(3009,3150) to mine Blurite ore.", "");
            setTarget("", "Trapdoor", "", "Ice Dungeon", 3009, 3150, 0);
        } else {
            setSteps("Mine Blurite ore in Asgarnian", "Ice Dungeon (3049,9566).", "");
            setTarget("", "", "", "Mine Blurite", 3049, 9566, 0);
        }
    } else if (varp == 5 || portrait) {
        if (plane > 0) {
            setSteps("Climb down Falador Castle", "stairs (2984,3338) and bring", "Portrait to Thurgo.");
            setTarget("", "Staircase", "", "Go Downstairs", 2984, 3338, plane);
        } else {
            setSteps("Show Sir Vyvin's Portrait to", "Thurgo at Mudskipper Point.", "");
            setTarget("Thurgo", "", "", "Show Portrait", 2998, 3145, 0);
        }
    } else if (varp == 4) {
        if (plane < 2) {
            setSteps("Climb Falador Castle stairs", "(2984,3338) to Sir Vyvin's", "room on the 2nd floor.");
            setTarget("", "Staircase", "", "Go Upstairs", 2984, 3338, plane);
        } else {
            setSteps("Search Sir Vyvin's Cupboard", "(2984,3336,2) for the Portrait.", "");
            setTarget("", "Cupboard", "", "Search Cupboard", 2984, 3336, 2);
        }
    } else if (varp == 3) {
        setSteps("Return to the Squire in Falador", "Castle courtyard about Portrait.", "");
        setTarget("Squire", "", "", "Talk to Squire", 2977, 3342, 0);
    } else if (varp == 2) {
        setSteps("Bring Redberry pie to Thurgo", "at Mudskipper Point (2998,3145).", "");
        setTarget("Thurgo", "", "", "Visit Thurgo", 2998, 3145, 0);
    } else {
        setSteps("Talk to Reldo in Varrock", "Palace Library (3211,3494).", "");
        setTarget("Reldo", "", "", "Talk to Reldo", 3211, 3494, 0);
    }
}

void resolveShieldOfArrav(PluginContext ctx) {
    int varp = ctx.getVarp(145);
    int st = resolveStateWithVarp(ctx, 7345, varp, 7);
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
    if (varp == 6) {
        setSteps("Bring the Certificate to King", "Roald in Varrock Palace.", "");
        setTarget("King Roald", "", "", "Turn in Certificate", 3222, 3473, 0);
    } else if (varp == 5) {
        setSteps("Combine both Shield halves and", "take to Curator Haig Halen at", "Varrock Museum (3257,3447).");
        setTarget("Curator Haig Halen", "", "", "Get Certificate", 3257, 3447, 0);
    } else if (varp == 4) {
        setSteps("Kill Jonny the Beard in Blue", "Moon Inn for Intel Report, then", "search Phoenix chest.");
        setTarget("Jonny the Beard", "", "", "Get Report", 3222, 3397, 0);
    } else if (varp == 3) {
        setSteps("Talk to Straven at Phoenix", "Gang hideout SE of Varrock.", "");
        setTarget("Straven", "", "", "Phoenix Hideout", 3249, 3399, 0);
    } else if (varp == 2) {
        setSteps("Talk to Baraek in Varrock", "Square (3218,3434) about the", "Phoenix Gang.");
        setTarget("Baraek", "", "", "Talk to Baraek", 3218, 3434, 0);
    } else {
        setSteps("Find Shield of Arrav book in", "Varrock Library & talk to Reldo.", "");
        setTarget("Reldo", "", "", "Talk to Reldo", 3211, 3494, 0);
    }
}

void resolveGertrudesCat(PluginContext ctx) {
    int varp = ctx.getVarp(180);
    int st = resolveStateWithVarp(ctx, 7360, varp, 6);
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
    if (varp == 5) {
        setSteps("Return to Gertrude west of", "Varrock to claim your reward!", "");
        setTarget("Gertrude", "", "", "Finish Quest", 3151, 3413, 0);
    } else if (varp == 4) {
        setSteps("Search crates in the Lumber", "Yard (3308,3510) for Fluffs'", "kitten, then return to Fluffs.");
        setTarget("", "Crate", "", "Find Kitten", 3308, 3510, 0);
    } else if (varp == 3) {
        setSteps("Talk to Fluffs at the Lumber", "Yard (3308,3510).", "");
        setTarget("Gertrude's cat", "", "", "Talk to Fluffs", 3308, 3510, 0);
    } else if (varp == 2) {
        setSteps("Feed Fluffs a Seasoned sardine", "at the Lumber Yard (3308,3510).", "");
        setTarget("Gertrude's cat", "", "", "Feed Sardine", 3308, 3510, 0);
    } else {
        setSteps("Talk to Shilop/Wilough in Varrock", "Square, then give Fluffs a Bucket", "of milk at Lumber Yard.");
        setTarget("Gertrude's cat", "", "", "Lumber Yard", 3308, 3510, 0);
    }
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
    int varp = ctx.getVarp(147);
    int st = resolveStateWithVarp(ctx, 7367, varp, 6);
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
        setSteps("Talk to Warrior in Lumbridge", "Swamp to start Lost City.", "");
        setTarget("Warrior", "", "", "Start Quest", 3151, 3207, 0);
        return;
    }
    if (staff) {
        setSteps("Equip Dramen staff and enter", "the shed in Lumbridge Swamp.", "");
        setTarget("", "Door", "", "Enter Zanaris", 3201, 3169, 0);
    } else if (varp >= 2) {
        setSteps("Go to Entrana (no gear), kill", "Tree Spirit, chop Dramen tree,", "and fletch Dramen staff.");
        setTarget("", "Dramen tree", "", "Entrana / Dramen", 2860, 3337, 0);
    } else {
        setSteps("Chop the Tree in Lumbridge", "Swamp (3139,3212) to find Shamus.", "");
        setTarget("Shamus", "Tree", "", "Find Shamus", 3139, 3212, 0);
    }
}

String getQuestPrereqLine(String name) {
    if ("Cook's Assistant".equals(name)) { return "None"; }
    if ("Sheep Shearer".equals(name)) { return "None (Shears)"; }
    if ("Restless Ghost".equals(name)) { return "None"; }
    if ("Rune Mysteries".equals(name)) { return "None"; }
    if ("Doric's Quest".equals(name)) { return "15 Mining (or buy ores)"; }
    if ("Imp Catcher".equals(name)) { return "None (4 beads)"; }
    if ("Witch's Potion".equals(name)) { return "None"; }
    if ("Vampyre Slayer".equals(name)) { return "Combat gear (Lvl 34 vamp)"; }
    if ("Pirate's Treasure".equals(name)) { return "60+ gp, Spade"; }
    if ("Black Knights' Fortress".equals(name)) { return "12 QP, Iron chain, Bronze med"; }
    if ("The Knight's Sword".equals(name)) { return "10 Mining, Redberry pie"; }
    if ("Shield of Arrav".equals(name)) { return "Partner (other gang)"; }
    if ("Gertrude's Cat".equals(name)) { return "100+ gp, Milk, Sardine"; }
    if ("Druidic Ritual".equals(name)) { return "4 raw meats"; }
    if ("Lost City".equals(name)) { return "31 Craft, 36 WC"; }
    return "";
}

String getQuestRewardLine(String name) {
    if ("Cook's Assistant".equals(name)) { return "1 QP, 300 Cooking XP"; }
    if ("Sheep Shearer".equals(name)) { return "1 QP, 150 Crafting XP, 60gp"; }
    if ("Restless Ghost".equals(name)) { return "1 QP, 1,125 Prayer XP"; }
    if ("Rune Mysteries".equals(name)) { return "1 QP, Rune Essence access"; }
    if ("Doric's Quest".equals(name)) { return "1 QP, 1,300 Mining XP, 180gp"; }
    if ("Imp Catcher".equals(name)) { return "1 QP, 875 Magic XP, Amulet"; }
    if ("Witch's Potion".equals(name)) { return "1 QP, 325 Magic XP"; }
    if ("Vampyre Slayer".equals(name)) { return "3 QP, 4,825 Attack XP"; }
    if ("Pirate's Treasure".equals(name)) { return "2 QP, 450gp, Gold ring/Emerald"; }
    if ("Black Knights' Fortress".equals(name)) { return "3 QP, 2,500gp"; }
    if ("The Knight's Sword".equals(name)) { return "1 QP, 12,725 Smithing XP"; }
    if ("Shield of Arrav".equals(name)) { return "1 QP, 600gp"; }
    if ("Gertrude's Cat".equals(name)) { return "1 QP, 1,525 Cooking XP, Kitten"; }
    if ("Druidic Ritual".equals(name)) { return "4 QP, 250 Herblore XP"; }
    if ("Lost City".equals(name)) { return "3 QP, Zanaris & Dragon weapons"; }
    return "";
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

    int rgb = cachedRgb;

    // 1. 3D World Highlights & Debug-Style Path Overlay
    if (showWorldMarkers) {
        if (questPath != null) {
            g.drawPathOverlay(questPath, rgb);
        }
        boolean drewEntity = false;
        if (showNpcHighlight && cachedNpcX >= 0) {
            if (cachedNpc != null) {
                g.drawNpcHull(cachedNpc, rgb);
            }
            g.drawTileFill(cachedNpcX, cachedNpcY, cachedNpcSize, cachedNpcSize, rgb, 50, rgb);
            g.drawLootbeam(cachedNpcX, cachedNpcY, rgb);
            g.drawTileOverlay(cachedNpcX, cachedNpcY, cachedNpcSize, cachedNpcSize, rgb, cachedNpcName);
            drewEntity = true;
        }
        if (showObjectHighlight && cachedObjX >= 0) {
            if (cachedObj != null) {
                g.drawObjectOutline(cachedObj, rgb);
            }
            g.drawTileFill(cachedObjX, cachedObjY, cachedObjW, cachedObjH, rgb, 50, rgb);
            g.drawTileOverlay(cachedObjX, cachedObjY, cachedObjW, cachedObjH, rgb, curTargetObj);
            drewEntity = true;
        }
        if (showObjectHighlight && cachedGiX >= 0) {
            g.drawTileFill(cachedGiX, cachedGiY, rgb, 50, rgb);
            g.drawLootbeam(cachedGiX, cachedGiY, rgb);
            g.drawTileOverlay(cachedGiX, cachedGiY, rgb, cachedGiLabel);
            drewEntity = true;
        }
        if (!drewEntity && curTargetX > 0 && curTargetY > 0) {
            g.drawTileFill(curTargetX, curTargetY, rgb, 50, rgb);
            g.drawTileOverlay(curTargetX, curTargetY, rgb, cachedFallbackLabel);
        }
    }

    // 2. Quest Helper Overlay Panel (rendered in compiled Java)
    if (cachedPanelRows != null) {
        g.drawOverlayPanel(panelPosition, 225, "Quest Helper (" + cachedCompletedQuests + "/15)", cachedPanelRows);
    }
}

void onRenderMinimap(PluginContext ctx, PluginGraphics g) {
    if (ctx == null || g == null || !ctx.isLoggedIn() || !overlayVisible || !showWorldMarkers) {
        return;
    }
    int rgb = cachedRgb;
    if (showNpcHighlight && cachedNpcX >= 0) {
        g.drawMinimapDot(cachedNpcX, cachedNpcY, rgb);
    } else if (showObjectHighlight && cachedObjX >= 0) {
        g.drawMinimapDot(cachedObjX, cachedObjY, rgb);
    } else if (showObjectHighlight && cachedGiX >= 0) {
        g.drawMinimapDot(cachedGiX, cachedGiY, rgb);
    } else if (curTargetX > 0 && curTargetY > 0) {
        g.drawMinimapDot(curTargetX, curTargetY, rgb);
    }
}

void onRenderChatArea(PluginContext ctx, PluginGraphics g) {
    if (ctx == null || g == null || !ctx.isLoggedIn() || !overlayVisible || !showDialogueHints) {
        return;
    }
    if (curDialogueHint == null || curDialogueHint.isEmpty() || !ctx.isDialogueOpen()) {
        cachedDialogueOpts = null;
        dialogueOptsDirty = true;
        return;
    }
    if (dialogueOptsDirty || cachedDialogueOpts == null) {
        cachedDialogueOpts = ctx.getDialogueOptionBounds();
        dialogueOptsDirty = false;
    }
    List opts = cachedDialogueOpts;
    if (opts == null || opts.isEmpty()) {
        return;
    }
    String hintLower = curDialogueHint.toLowerCase();
    int rgb = cachedRgb;
    for (Object obj : opts) {
        Map opt = obj;
        if (opt == null) continue;
        String text = (opt["text"] == null ? "" : opt["text"] + "").toLowerCase();
        if (text.isEmpty()) continue;
        if (text.contains(hintLower) || hintLower.contains(text)) {
            if (opt["x"] == null || opt["y"] == null || opt["w"] == null || opt["h"] == null) continue;
            int ox = opt["x"].intValue();
            int oy = opt["y"].intValue();
            int ow = opt["w"].intValue();
            int oh = opt["h"].intValue();
            g.fillRect(ox, oy, ow, oh, rgb, 45);
            g.drawRect(ox, oy, ow, oh, rgb);
        }
    }
}

void onRenderTabArea(PluginContext ctx, PluginGraphics g, int tabId) {
    if (ctx == null || g == null || !ctx.isLoggedIn() || tabId != 2 || !highlightQuestTab) {
        return;
    }
    if (!questStatesInit) {
        countCompletedQuests(ctx);
    }
    long now = System.currentTimeMillis();
    if (cachedTabBounds == null || (now - lastTabBoundsMs) >= 100L) {
        List refreshed = new ArrayList();
        for (int i = 0; i < ENABLED_QUEST_IDS.length; i++) {
            refreshed.add(ctx.getTabWidgetBounds(ENABLED_QUEST_IDS[i]));
        }
        cachedTabBounds = refreshed;
        lastTabBoundsMs = now;
    }
    int rgb = cachedRgb;
    for (int i = 0; i < ENABLED_QUEST_IDS.length; i++) {
        Map bounds = cachedTabBounds[i];
        if (bounds == null || bounds["x"] == null || bounds["y"] == null || bounds["w"] == null || bounds["h"] == null) {
            continue;
        }
        int bx = bounds["x"].intValue();
        int by = bounds["y"].intValue();
        int bw = bounds["w"].intValue();
        int bh = bounds["h"].intValue();
        boolean isActive = ENABLED_QUEST_NAMES[i].equals(curQuestName) && overlayVisible;
        if (isActive) {
            g.fillRect(Math.max(0, bx - 4), by, Math.min(180, bw + 6), bh, rgb, 45);
            g.drawRect(Math.max(0, bx - 4), by, Math.min(180, bw + 6), bh, rgb);
        }
        int st = i < cachedQuestStates.length ? cachedQuestStates[i] : 0;
        int dotCol = st == 2 ? 0x55FF55 : (st == 1 ? 0xFFFF00 : 0xFF5555);
        g.fillRect(Math.max(0, bx - 3), by + (bh / 2) - 2, 3, 4, dotCol, 220);
    }
}

boolean onMenuAction(MenuEntry entry) {
    if (jumpOnQuestTabTap && entry != null && entry.getActionId() == 315) {
        int wid = entry.getCmd3();
        for (int i = 0; i < ENABLED_QUEST_IDS.length; i++) {
            if (ENABLED_QUEST_IDS[i] == wid) {
                selectedQuest = ENABLED_QUEST_NAMES[i];
                overlayVisible = true;
                lastPathTargetX = -1;
                forceRefresh = true;
                break;
            }
        }
    }
    return true;
}
