// @name Barrows Helper
// @type plugin
// @version 1.0.0
// @minApi 1.0.0
// @author 2006Scape
// @desc RuneLite-style Barrows Helper with brother kill checklist, dig mound highlights, crypt navigation, prayer hints, and chest tracking.
// @command barrows, bh
// @config alwaysShow|Show Outside Barrows|bool|false
// @config showWorldMarkers|3D World Markers & Path|bool|true
// @config highlightColor|Highlight Color|choice|Cyan|Cyan,Gold,Green

boolean pluginActive = true;
boolean alwaysShow = false;
boolean showWorldMarkers = true;
String highlightColor = "Cyan";

boolean killedAhrim = false;
boolean killedDharok = false;
boolean killedGuthan = false;
boolean killedKaril = false;
boolean killedTorag = false;
boolean killedVerac = false;

String activeBrother = "";
String lastNpcSeen = "";
String curStep1 = "";
String curStep2 = "";
String curHint = "";
int curTargetX = -1;
int curTargetY = -1;
String curTargetObj = "";
String curTargetLabel = "";

int[] questPath = null;
int lastPathPlayerX = -1;
int lastPathPlayerY = -1;
int lastPathTargetX = -1;
int lastPathTargetY = -1;

void onStart(PluginContext ctx) {
    loadConfig(ctx);
    resetRun();
}

void onStop() {
    questPath = null;
}

void onConfigChanged(String key, Object value) {
    if ("alwaysShow".equals(key)) {
        alwaysShow = (value instanceof Boolean) ? ((Boolean) value).booleanValue() : "true".equals(String.valueOf(value));
    } else if ("showWorldMarkers".equals(key)) {
        showWorldMarkers = (value instanceof Boolean) ? ((Boolean) value).booleanValue() : "true".equals(String.valueOf(value));
    } else if ("highlightColor".equals(key)) {
        highlightColor = String.valueOf(value);
    }
}

void loadConfig(PluginContext ctx) {
    alwaysShow = ctx.getConfigBoolean("alwaysShow", false);
    showWorldMarkers = ctx.getConfigBoolean("showWorldMarkers", true);
    highlightColor = ctx.getConfigString("highlightColor", "Cyan");
}

void resetRun() {
    killedAhrim = false;
    killedDharok = false;
    killedGuthan = false;
    killedKaril = false;
    killedTorag = false;
    killedVerac = false;
    activeBrother = "";
    lastNpcSeen = "";
    questPath = null;
}

boolean onCommand(String command, String args) {
    if ("barrows".equalsIgnoreCase(command) || "bh".equalsIgnoreCase(command)) {
        if ("reset".equalsIgnoreCase(args)) {
            resetRun();
            return true;
        }
        pluginActive = !pluginActive;
        return true;
    }
    return false;
}

void onChatMessage(int type, String sender, String message) {
    if (message == null) {
        return;
    }
    String m = message.toLowerCase();
    if (m.contains("teleport to the chest")) {
        killedDharok = true;
    } else if (m.contains("killed") && m.contains("dharok")) {
        killedDharok = true;
    } else if (m.contains("killed") && m.contains("ahrim")) {
        killedAhrim = true;
    } else if (m.contains("killed") && m.contains("guthan")) {
        killedGuthan = true;
    } else if (m.contains("killed") && m.contains("karil")) {
        killedKaril = true;
    } else if (m.contains("killed") && m.contains("torag")) {
        killedTorag = true;
    } else if (m.contains("killed") && m.contains("verac")) {
        killedVerac = true;
    }
}

boolean isInBarrowsArea(PluginContext ctx) {
    int px = ctx.getPlayerX();
    int py = ctx.getPlayerY();
    if (px >= 3520 && px <= 3595 && py >= 3260 && py <= 3320) {
        return true;
    }
    if (px >= 3520 && px <= 3590 && py >= 9665 && py <= 9730) {
        return true;
    }
    return false;
}

void markBrotherKilled(String name) {
    if (name.contains("Ahrim")) {
        killedAhrim = true;
    } else if (name.contains("Dharok")) {
        killedDharok = true;
    } else if (name.contains("Guthan")) {
        killedGuthan = true;
    } else if (name.contains("Karil")) {
        killedKaril = true;
    } else if (name.contains("Torag")) {
        killedTorag = true;
    } else if (name.contains("Verac")) {
        killedVerac = true;
    }
}

String getPrayerForBrother(String name) {
    if (name.contains("Ahrim")) {
        return "Protect from Magic";
    }
    if (name.contains("Karil")) {
        return "Protect from Missiles";
    }
    return "Protect from Melee";
}

void detectBrotherInCombat(PluginContext ctx) {
    String found = "";
    PluginContext.NpcWrapper n1 = ctx.findNearestNpc("Ahrim the Blighted");
    if (n1 != null && n1.getDistance() <= 14) { found = "Ahrim the Blighted"; }
    if (found.isEmpty()) {
        PluginContext.NpcWrapper n2 = ctx.findNearestNpc("Dharok the Wretched");
        if (n2 != null && n2.getDistance() <= 14) { found = "Dharok the Wretched"; }
    }
    if (found.isEmpty()) {
        PluginContext.NpcWrapper n3 = ctx.findNearestNpc("Guthan the Infested");
        if (n3 != null && n3.getDistance() <= 14) { found = "Guthan the Infested"; }
    }
    if (found.isEmpty()) {
        PluginContext.NpcWrapper n4 = ctx.findNearestNpc("Karil the Tainted");
        if (n4 != null && n4.getDistance() <= 14) { found = "Karil the Tainted"; }
    }
    if (found.isEmpty()) {
        PluginContext.NpcWrapper n5 = ctx.findNearestNpc("Torag the Corrupted");
        if (n5 != null && n5.getDistance() <= 14) { found = "Torag the Corrupted"; }
    }
    if (found.isEmpty()) {
        PluginContext.NpcWrapper n6 = ctx.findNearestNpc("Verac the Defiled");
        if (n6 != null && n6.getDistance() <= 14) { found = "Verac the Defiled"; }
    }

    if (!lastNpcSeen.isEmpty() && found.isEmpty()) {
        markBrotherKilled(lastNpcSeen);
    }
    lastNpcSeen = found;
    activeBrother = found;
}

int getKillCount() {
    int kc = 0;
    if (killedAhrim) { kc++; }
    if (killedDharok) { kc++; }
    if (killedGuthan) { kc++; }
    if (killedKaril) { kc++; }
    if (killedTorag) { kc++; }
    if (killedVerac) { kc++; }
    return kc;
}

void setTarget(String step1, String step2, String hint, String obj, String label, int x, int y) {
    curStep1 = step1;
    curStep2 = step2;
    curHint = hint;
    curTargetObj = obj;
    curTargetLabel = label;
    curTargetX = x;
    curTargetY = y;
}

void onGameTick(PluginContext ctx) {
    if (!pluginActive || !ctx.isLoggedIn()) {
        questPath = null;
        return;
    }
    if (!alwaysShow && !isInBarrowsArea(ctx)) {
        questPath = null;
        return;
    }

    detectBrotherInCombat(ctx);

    int px = ctx.getPlayerX();
    int py = ctx.getPlayerY();
    int plane = ctx.getPlane();
    int kc = getKillCount();

    if (!activeBrother.isEmpty()) {
        setTarget("Kill " + activeBrother + "!", "Use " + getPrayerForBrother(activeBrother) + ".", "Combat: Active brother", "", "", -1, -1);
        questPath = null;
        return;
    }

    if (py >= 6400 && plane == 0) {
        setTarget("Open the Barrows Chest!", "Loot your reward, then exit.", "Reward Room (3551,9694)", "Chest", "Barrows Chest", 3551, 9694);
    } else if (py >= 6400 && plane == 3) {
        if (kc >= 5 && px >= 3548 && px <= 3565 && py >= 9710) {
            if (kc == 5) {
                setTarget("Search Dharok's Sarcophagus", "to spawn Dharok!", "Prayer: Protect from Melee", "Sarcophagus", "Spawn Dharok", 3556, 9716);
            } else {
                setTarget("Search Dharok's Sarcophagus", "to teleport to the Chest.", "Ready for Chest", "Sarcophagus", "To Chest", 3556, 9716);
            }
        } else {
            setTarget("Search Sarcophagus if unkilled,", "otherwise climb the Stairs out.", "Crypt (Plane 3)", "Staircase", "Exit Crypt", -1, -1);
        }
    } else {
        if (!killedVerac) {
            setTarget("Dig on Verac's Mound (NW)", "with a Spade.", "Prayer: Protect from Melee", "", "Dig: Verac", 3557, 3297);
        } else if (!killedAhrim) {
            setTarget("Dig on Ahrim's Mound (Center)", "with a Spade.", "Prayer: Protect from Magic", "", "Dig: Ahrim", 3565, 3288);
        } else if (!killedTorag) {
            setTarget("Dig on Torag's Mound (SW)", "with a Spade.", "Prayer: Protect from Melee", "", "Dig: Torag", 3554, 3282);
        } else if (!killedKaril) {
            setTarget("Dig on Karil's Mound (S)", "with a Spade.", "Prayer: Protect from Missiles", "", "Dig: Karil", 3566, 3275);
        } else if (!killedGuthan) {
            setTarget("Dig on Guthan's Mound (SE)", "with a Spade.", "Prayer: Protect from Melee", "", "Dig: Guthan", 3577, 3282);
        } else {
            setTarget("Dig on Dharok's Mound (NE)", "to fight Dharok & enter Chest.", "Prayer: Protect from Melee", "", "Dig: Dharok", 3574, 3297);
        }
    }

    if (!showWorldMarkers || curTargetX <= 0 || curTargetY <= 0) {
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

int getHighlightRgb() {
    if ("Gold".equals(highlightColor)) {
        return 0xFFD700;
    }
    if ("Green".equals(highlightColor)) {
        return 0x55FF55;
    }
    return 0x00E5FF;
}

void drawBrotherLine(PluginGraphics g, String name, boolean killed, int x, int y) {
    if (killed) {
        g.drawString("[x] " + name, x, y, 0x55FF55, true);
    } else {
        g.drawString("[ ] " + name, x, y, 0xFF6060, true);
    }
}

void onRenderOverlay(PluginGraphics g, PluginContext ctx) {
    if (!pluginActive || !ctx.isLoggedIn()) {
        return;
    }
    if (!alwaysShow && !isInBarrowsArea(ctx)) {
        return;
    }

    int rgb = getHighlightRgb();

    if (showWorldMarkers) {
        if (questPath != null) {
            g.drawPathOverlay(questPath, rgb);
        }
        if (!activeBrother.isEmpty()) {
            PluginContext.NpcWrapper npc = ctx.findNearestNpc(activeBrother);
            if (npc != null && npc.getDistance() <= 16) {
                g.drawLootbeam(npc.worldX, npc.worldY, rgb);
                g.drawTileOverlay(npc.worldX, npc.worldY, rgb, activeBrother);
            }
        } else if (!curTargetObj.isEmpty()) {
            PluginContext.SceneObjectWrapper obj = ctx.findNearestObject(curTargetObj);
            if (obj != null && obj.getDistance() <= 16) {
                g.drawTileOverlay(obj.worldX, obj.worldY, rgb, curTargetObj);
            } else if (curTargetX > 0 && curTargetY > 0) {
                g.drawTileOverlay(curTargetX, curTargetY, rgb, curTargetLabel);
            }
        } else if (curTargetX > 0 && curTargetY > 0) {
            g.drawLootbeam(curTargetX, curTargetY, rgb);
            g.drawTileOverlay(curTargetX, curTargetY, rgb, curTargetLabel);
        }
    }

    int panelW = 220;
    int panelH = 148;
    int px = 8;
    int py = 24;
    if (g.getViewportWidth() - 16 < panelW) {
        panelW = g.getViewportWidth() - 16;
    }

    g.drawPanel(px, py, panelW, panelH, 0x1E1A15, 0x4A4035, 195);
    int y = py + 16;
    int innerW = panelW - 14;

    int kc = getKillCount();
    g.drawStringBold("Barrows Helper (" + kc + "/6)", px + 7, y, 0xFF981F, true);
    y += 15;

    if (!curStep1.isEmpty()) {
        g.drawStringTruncated(curStep1, px + 7, y, innerW, 0xFFFFFF, true);
        y += 13;
    }
    if (!curStep2.isEmpty()) {
        g.drawStringTruncated(curStep2, px + 7, y, innerW, 0xFFFFFF, true);
        y += 13;
    }
    if (!curHint.isEmpty()) {
        g.drawStringTruncated(curHint, px + 7, y, innerW, 0x66E0FF, true);
        y += 15;
    }

    int col2 = px + (panelW / 2);
    drawBrotherLine(g, "Verac", killedVerac, px + 7, y);
    drawBrotherLine(g, "Ahrim", killedAhrim, col2, y);
    y += 13;
    drawBrotherLine(g, "Torag", killedTorag, px + 7, y);
    drawBrotherLine(g, "Karil", killedKaril, col2, y);
    y += 13;
    drawBrotherLine(g, "Guthan", killedGuthan, px + 7, y);
    drawBrotherLine(g, "Dharok", killedDharok, col2, y);
    y += 15;
    g.drawStringTruncated("Cmd: ::bh | ::bh reset", px + 7, y, innerW, 0xA09484, true);
}
