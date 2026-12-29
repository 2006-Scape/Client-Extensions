// @id barrows-helper
// @name Barrows Helper
// @type plugin
// @category Combat
// @version 1.7.2
// @minApi 1.0.0
// @author 2006Scape
// @desc RuneLite-style Barrows Helper with brother kill checklist, dig mound highlights, crypt navigation, prayer hints, and chest tracking.
// @command barrows, bh
// @config alwaysShow|Show Outside Barrows|bool|false|desc:Keep the Barrows Helper overlay visible even outside Barrows.
// @config showWorldMarkers|3D World Markers & Path|bool|true|desc:Draw mound highlights, crypt markers, and navigation paths.
// @config autoResetOnChest|Auto-Reset on Chest Loot|bool|true|desc:Automatically clear brother kill checklist after looting the chest.
// @config panelPosition|Overlay Position|choice|Top Left|Top Left,Top Right,Bottom Left|desc:Default corner anchor for the Barrows Helper overlay.|tips:Anchor overlay to the top-left corner;Anchor overlay to the top-right corner;Anchor overlay to the bottom-left corner
// @config highlightColor|Highlight Color|choice|Cyan|Cyan,Gold,Green|desc:Color used for Barrows mound and crypt highlights.|tips:Cool cyan highlight;Warm gold highlight;Bright green highlight
// @config lowPrayerWarn|Low Prayer Warn|int|15|0|99|desc:Highlight a low Prayer warning when points drop to or below this value.

boolean pluginActive = true;
boolean alwaysShow = false;
boolean showWorldMarkers = true;
boolean autoResetOnChest = true;
String panelPosition = "Top Left";
String highlightColor = "Cyan";
int lowPrayerWarn = 15;

boolean killedAhrim = false;
boolean killedDharok = false;
boolean killedGuthan = false;
boolean killedKaril = false;
boolean killedTorag = false;
boolean killedVerac = false;
int chestsLooted = 0;
int cryptKc = 0;
int cryptPoints = 0;
String puzzleHint = "";

String activeBrother = "";
String lastCryptBrother = "";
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

int cachedRgb = 0x00E5FF;
PluginContext.NpcWrapper cachedNpc = null;
int cachedNpcX = -1;
int cachedNpcY = -1;
int cachedObjX = -1;
int cachedObjY = -1;
int cachedObjW = 1;
int cachedObjH = 1;
Object cachedPanelRows = null;
boolean panelDirty = true;
String lastPanelKey = "";

String[] BROTHER_NAMES = {
    "Ahrim the Blighted",
    "Dharok the Wretched",
    "Guthan the Infested",
    "Karil the Tainted",
    "Torag the Corrupted",
    "Verac the Defiled"
};

void onStart(PluginContext ctx) {
    pluginActive = true;
    cachedRgb = getHighlightRgb();
    if (ctx != null) {
        try {
            chestsLooted = Integer.parseInt(ctx.getPluginData("barrows-helper", "chestsLooted", "0"));
        } catch (Exception ignored) {
            chestsLooted = 0;
        }
    }
    resetRun();
}

void onStop(PluginContext ctx) {
    questPath = null;
    cachedPanelRows = null;
    panelDirty = true;
}

void onDisconnect(PluginContext ctx) {
    questPath = null;
    cachedNpc = null;
    cachedNpcX = -1;
    cachedNpcY = -1;
    cachedObjX = -1;
    cachedObjY = -1;
    cachedPanelRows = null;
    lastPathPlayerX = -1;
    activeBrother = "";
    puzzleHint = "";
    panelDirty = true;
}

void onLogout(PluginContext ctx) {
    onDisconnect(ctx);
}

boolean toBool(Object val) {
    if (val == null) {
        return false;
    }
    String s = val + "";
    return "true".equalsIgnoreCase(s);
}

void onConfigChanged(String key, Object value) {
    if ("alwaysShow".equals(key)) {
        alwaysShow = toBool(value);
    } else if ("showWorldMarkers".equals(key)) {
        showWorldMarkers = toBool(value);
    } else if ("autoResetOnChest".equals(key)) {
        autoResetOnChest = toBool(value);
    } else if ("panelPosition".equals(key)) {
        panelPosition = value + "";
    } else if ("highlightColor".equals(key)) {
        highlightColor = value + "";
        cachedRgb = getHighlightRgb();
    } else if ("lowPrayerWarn".equals(key)) {
        lowPrayerWarn = value == null ? 15 : Math.max(0, Math.min(99, value.intValue()));
    }
    panelDirty = true;
}

void resetRun() {
    killedAhrim = false;
    killedDharok = false;
    killedGuthan = false;
    killedKaril = false;
    killedTorag = false;
    killedVerac = false;
    activeBrother = "";
    lastCryptBrother = "";
    cryptKc = 0;
    cryptPoints = 0;
    puzzleHint = "";
    questPath = null;
    cachedNpc = null;
    cachedNpcX = -1;
    cachedNpcY = -1;
    cachedObjX = -1;
    cachedObjY = -1;
    lastPathPlayerX = -1;
    panelDirty = true;
}

boolean onCommand(String command, String args) {
    if ("barrows".equalsIgnoreCase(command) || "bh".equalsIgnoreCase(command)) {
        String arg = args == null ? "" : args.trim();
        String lower = arg.toLowerCase();
        if ("reset".equals(lower)) {
            resetRun();
            return true;
        }
        if ("done".equals(lower)) {
            chestsLooted++;
            if (ctx != null) {
                ctx.setPluginData("barrows-helper", "chestsLooted", chestsLooted + "");
            }
            resetRun();
            return true;
        }
        if (lower.startsWith("mark ")) {
            String bro = lower.substring(5).trim();
            if (bro.contains("ahrim")) { killedAhrim = true; }
            else if (bro.contains("dharok")) { killedDharok = true; }
            else if (bro.contains("guthan")) { killedGuthan = true; }
            else if (bro.contains("karil")) { killedKaril = true; }
            else if (bro.contains("torag")) { killedTorag = true; }
            else if (bro.contains("verac")) { killedVerac = true; }
            panelDirty = true;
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
        if (!lastCryptBrother.isEmpty()) {
            markBrotherKilled(lastCryptBrother);
        }
    } else if (m.contains("killed") || m.contains("defeated")) {
        if (m.contains("dharok")) {
            killedDharok = true;
        } else if (m.contains("ahrim")) {
            killedAhrim = true;
        } else if (m.contains("guthan")) {
            killedGuthan = true;
        } else if (m.contains("karil")) {
            killedKaril = true;
        } else if (m.contains("torag")) {
            killedTorag = true;
        } else if (m.contains("verac")) {
            killedVerac = true;
        }
    } else if (m.contains("open the chest") || m.contains("barrows chest") || m.contains("you find a")) {
        if (getKillCount() >= 5) {
            chestsLooted++;
            if (ctx != null) {
                ctx.setPluginData("barrows-helper", "chestsLooted", chestsLooted + "");
            }
            if (autoResetOnChest) {
                resetRun();
            }
        }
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
    if (name == null || name.isEmpty()) {
        return;
    }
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

String getBrotherForCryptPos(int px, int py) {
    if (px >= 3548 && px <= 3565 && py >= 9706) { return "Dharok"; }
    if (px >= 3565 && px <= 3582 && py >= 9695 && py <= 9712) { return "Verac"; }
    if (px >= 3548 && px <= 3565 && py >= 9690 && py < 9706) { return "Ahrim"; }
    if (px >= 3565 && px <= 3582 && py >= 9678 && py < 9695) { return "Torag"; }
    if (px >= 3540 && px <= 3558 && py >= 9674 && py < 9690) { return "Karil"; }
    if (px >= 3528 && px <= 3548 && py >= 9696 && py <= 9712) { return "Guthan"; }
    return "";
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

void onNpcDeath(PluginContext ctx, PluginContext.NpcWrapper npc) {
    if (npc == null || npc.name == null) {
        return;
    }
    markBrotherKilled(npc.name);
    if (ctx != null && ctx.isLoggedIn() && isInBarrowsArea(ctx)) {
        String m = npc.name.toLowerCase();
        if (m.contains("giant crypt spider")) {
            cryptKc++;
            cryptPoints += 79;
        } else if (m.contains("giant crypt rat")) {
            cryptKc++;
            cryptPoints += 76;
        } else if (m.contains("skeleton")) {
            cryptKc++;
            cryptPoints += 77;
        } else if (m.contains("crypt spider")) {
            cryptKc++;
            cryptPoints += 56;
        } else if (m.contains("bloodworm")) {
            cryptKc++;
            cryptPoints += 52;
        } else if (m.contains("crypt rat")) {
            cryptKc++;
            cryptPoints += 43;
        }
        rebuildPanelRows(ctx);
    }
}

void onPlaneChanged(PluginContext ctx, int oldPlane, int newPlane) {
    questPath = null;
    lastPathPlayerX = -1;
}

void onInterfaceOpened(PluginContext ctx, int interfaceId) {
    if (ctx != null && ctx.isLoggedIn() && ctx.getPlayerY() >= 6400 && ctx.getPlane() == 0 && interfaceId > 0) {
        String pTxt = ctx.getWidgetText(interfaceId);
        if (pTxt != null && !pTxt.isEmpty()) {
            puzzleHint = "Puzzle open: match the missing shape.";
            rebuildPanelRows(ctx);
        }
    }
}

void onInterfaceClosed(PluginContext ctx, int interfaceId) {
    if (!puzzleHint.isEmpty()) {
        puzzleHint = "";
        if (ctx != null && ctx.isLoggedIn()) {
            rebuildPanelRows(ctx);
        }
    }
}

void onClientShutdown(PluginContext ctx) {
    if (ctx != null) {
        ctx.setPluginData("barrows-helper", "chestsLooted", chestsLooted + "");
    }
}

void detectBrotherInCombat(PluginContext ctx) {
    String found = "";
    int bestDist = 999999;
    cachedNpc = null;
    cachedNpcX = -1;
    cachedNpcY = -1;

    List npcs = ctx.getNpcs();
    if (npcs != null) {
        for (Object npcObj : npcs) {
            PluginContext.NpcWrapper npc = npcObj;
            if (npc == null || npc.name == null) continue;
            int d = npc.getDistance();
            if (d > 16) continue;
            String matchedName = "";
            for (int i = 0; i < BROTHER_NAMES.length; i++) {
                if (BROTHER_NAMES[i].equalsIgnoreCase(npc.name)) {
                    matchedName = BROTHER_NAMES[i];
                    break;
                }
            }
            if (matchedName.isEmpty()) continue;
            if (npc.isDead()) {
                markBrotherKilled(matchedName);
            } else if (d < bestDist) {
                bestDist = d;
                found = matchedName;
                cachedNpc = npc;
                cachedNpcX = npc.worldX;
                cachedNpcY = npc.worldY;
            }
        }
    }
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

String formatBrotherStatus(String name, boolean killed) {
    if (killed) {
        return "[x] " + name;
    }
    return "[ ] " + name;
}

void rebuildPanelRows(PluginContext ctx) {
    int curPray = lowPrayerWarn > 0 ? ctx.getPrayerPoints() : -1;
    int curPrayWarn = (lowPrayerWarn > 0 && curPray <= lowPrayerWarn && curPray >= 0) ? curPray : -1;
    String panelKey = curStep1 + "|" + curStep2 + "|" + curHint
            + "|" + killedAhrim + killedDharok + killedGuthan + killedKaril + killedTorag + killedVerac
            + "|" + chestsLooted + "|" + cryptKc + "|" + cryptPoints
            + "|" + puzzleHint + "|" + curPrayWarn;
    if (cachedPanelRows != null && !panelDirty && panelKey.equals(lastPanelKey)) {
        return;
    }

    java.util.List rows = ctx.createList();
    if (!curStep1.isEmpty()) {
        rows.add(curStep1);
    }
    if (!curStep2.isEmpty()) {
        rows.add(curStep2);
    }
    if (!curHint.isEmpty()) {
        java.util.Map hintRow = ctx.createMap();
        hintRow.put("gap", 2);
        hintRow.put("text", curHint);
        hintRow.put("color", 0x66E0FF);
        rows.add(hintRow);
    }

    java.util.Map r1 = ctx.createMap();
    r1.put("gap", 3);
    r1.put("text", formatBrotherStatus("Verac", killedVerac));
    r1.put("color", killedVerac ? 0x55FF55 : 0xFF6060);
    r1.put("rightText", formatBrotherStatus("Ahrim", killedAhrim));
    r1.put("rightColor", killedAhrim ? 0x55FF55 : 0xFF6060);
    r1.put("rightReserve", 80);
    rows.add(r1);

    java.util.Map r2 = ctx.createMap();
    r2.put("text", formatBrotherStatus("Torag", killedTorag));
    r2.put("color", killedTorag ? 0x55FF55 : 0xFF6060);
    r2.put("rightText", formatBrotherStatus("Karil", killedKaril));
    r2.put("rightColor", killedKaril ? 0x55FF55 : 0xFF6060);
    r2.put("rightReserve", 80);
    rows.add(r2);

    java.util.Map r3 = ctx.createMap();
    r3.put("text", formatBrotherStatus("Guthan", killedGuthan));
    r3.put("color", killedGuthan ? 0x55FF55 : 0xFF6060);
    r3.put("rightText", formatBrotherStatus("Dharok", killedDharok));
    r3.put("rightColor", killedDharok ? 0x55FF55 : 0xFF6060);
    r3.put("rightReserve", 80);
    rows.add(r3);

    if (chestsLooted > 0) {
        java.util.Map chestRow = ctx.createMap();
        chestRow.put("gap", 2);
        chestRow.put("text", "Chests looted: " + chestsLooted);
        chestRow.put("color", 0xFFD700);
        rows.add(chestRow);
    }
    int broPoints = 0;
    if (killedAhrim) { broPoints += 100; }
    if (killedDharok) { broPoints += 117; }
    if (killedGuthan) { broPoints += 117; }
    if (killedKaril) { broPoints += 100; }
    if (killedTorag) { broPoints += 117; }
    if (killedVerac) { broPoints += 117; }
    int rp = Math.min(100, ((broPoints + cryptPoints) * 100) / 1012);
    java.util.Map rpRow = ctx.createMap();
    rpRow.put("text", "Crypt KC: " + cryptKc + " (Est. RP: ~" + rp + "%)");
    rpRow.put("color", rp >= 86 ? 0x55FF55 : 0xD0D0D0);
    rows.add(rpRow);
    if (curPrayWarn >= 0) {
        java.util.Map prayRow = ctx.createMap();
        prayRow.put("text", "LOW PRAYER: " + curPrayWarn + "!");
        prayRow.put("color", 0xFF4444);
        rows.add(prayRow);
    }
    if (!puzzleHint.isEmpty()) {
        java.util.Map pzRow = ctx.createMap();
        pzRow.put("gap", 2);
        pzRow.put("text", puzzleHint);
        pzRow.put("color", 0xFFCC66);
        rows.add(pzRow);
    }
    cachedPanelRows = rows;
    lastPanelKey = panelKey;
    panelDirty = false;
}

void onGameTick(PluginContext ctx) {
    if (!pluginActive || ctx == null || !ctx.isLoggedIn()) {
        questPath = null;
        cachedPanelRows = null;
        return;
    }
    if (!alwaysShow && !isInBarrowsArea(ctx)) {
        questPath = null;
        cachedPanelRows = null;
        return;
    }

    cachedRgb = getHighlightRgb();
    detectBrotherInCombat(ctx);

    int px = ctx.getPlayerX();
    int py = ctx.getPlayerY();
    int plane = ctx.getPlane();
    int kc = getKillCount();

    if (py >= 6400 && plane == 3) {
        String cryptBro = getBrotherForCryptPos(px, py);
        if (!cryptBro.isEmpty()) {
            lastCryptBrother = cryptBro;
        }
    }

    if (py >= 6400 && plane == 0 && ctx.getOpenInterfaceId() > 0) {
        int openId = ctx.getOpenInterfaceId();
        String pTxt = ctx.getWidgetText(openId);
        if (pTxt != null && !pTxt.isEmpty()) {
            puzzleHint = "Puzzle open: match the missing shape.";
        } else {
            puzzleHint = "";
        }
    } else {
        puzzleHint = "";
    }

    if (!activeBrother.isEmpty()) {
        setTarget("Kill " + activeBrother + "!", "Use " + getPrayerForBrother(activeBrother) + ".", "Combat: Active brother", "", "", -1, -1);
        cachedObjX = -1;
        cachedObjY = -1;
        questPath = null;
        rebuildPanelRows(ctx);
        return;
    }

    if (py >= 6400 && plane == 0) {
        setTarget("Open the Barrows Chest!", "Loot your reward, then exit.", "Reward Room (3551,9694)", "Chest", "Barrows Chest", 3551, 9694);
    } else if (py >= 6400 && plane == 3) {
        if (kc >= 5 && !lastCryptBrother.isEmpty()) {
            if (kc == 5) {
                setTarget("Search Sarcophagus", "to spawn final brother!", "Crypt: " + lastCryptBrother, "Sarcophagus", "Spawn Brother", -1, -1);
            } else {
                setTarget("Search Sarcophagus", "to teleport to the Chest.", "Ready for Chest", "Sarcophagus", "To Chest", -1, -1);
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

    cachedObjX = -1;
    cachedObjY = -1;
    cachedObjW = 1;
    cachedObjH = 1;
    if (showWorldMarkers && !curTargetObj.isEmpty()) {
        PluginContext.SceneObjectWrapper obj = ctx.findNearestObject(curTargetObj);
        if (obj != null && obj.getDistance() <= 16) {
            cachedObjX = obj.worldX;
            cachedObjY = obj.worldY;
            cachedObjW = obj.sizeX > 0 ? obj.sizeX : 1;
            cachedObjH = obj.sizeY > 0 ? obj.sizeY : 1;
        }
    }

    rebuildPanelRows(ctx);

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

void onRenderOverlay(PluginContext ctx, PluginGraphics g) {
    if (!pluginActive || ctx == null || g == null || !ctx.isLoggedIn()) {
        return;
    }
    if (!alwaysShow && !isInBarrowsArea(ctx)) {
        return;
    }

    int rgb = cachedRgb;

    if (showWorldMarkers) {
        if (questPath != null) {
            g.drawPathOverlay(questPath, rgb);
        }
        if (cachedNpcX >= 0 && !activeBrother.isEmpty()) {
            if (cachedNpc != null) {
                g.drawNpcHull(cachedNpc, rgb);
            }
            g.drawTileFill(cachedNpcX, cachedNpcY, rgb, 55, rgb);
            g.drawLootbeam(cachedNpcX, cachedNpcY, rgb);
            g.drawTileOverlay(cachedNpcX, cachedNpcY, rgb, activeBrother);
        } else if (cachedObjX >= 0 && !curTargetObj.isEmpty()) {
            g.drawTileFill(cachedObjX, cachedObjY, cachedObjW, cachedObjH, rgb, 55, rgb);
            g.drawTileOverlay(cachedObjX, cachedObjY, cachedObjW, cachedObjH, rgb, curTargetObj);
        } else if (curTargetX > 0 && curTargetY > 0) {
            g.drawTileFill(curTargetX, curTargetY, rgb, 55, rgb);
            g.drawLootbeam(curTargetX, curTargetY, rgb);
            g.drawTileOverlay(curTargetX, curTargetY, rgb, curTargetLabel);
        }
    }

    if (cachedPanelRows != null) {
        int kc = getKillCount();
        g.drawOverlayPanel(panelPosition, 220, "Barrows Helper (" + kc + "/6)", cachedPanelRows);
    }
}

void onRenderMinimap(PluginContext ctx, PluginGraphics g) {
    if (!pluginActive || !showWorldMarkers || ctx == null || g == null || !ctx.isLoggedIn()) {
        return;
    }
    if (!alwaysShow && !isInBarrowsArea(ctx)) {
        return;
    }
    int rgb = cachedRgb;
    if (cachedNpcX >= 0 && !activeBrother.isEmpty()) {
        g.drawMinimapDot(cachedNpcX, cachedNpcY, rgb);
    } else if (cachedObjX >= 0 && !curTargetObj.isEmpty()) {
        g.drawMinimapDot(cachedObjX, cachedObjY, rgb);
    } else if (curTargetX > 0 && curTargetY > 0) {
        g.drawMinimapDot(curTargetX, curTargetY, rgb);
    }
}
