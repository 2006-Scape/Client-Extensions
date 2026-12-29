// @id skilling-helper
// @name Skilling Helper
// @type plugin
// @category Skilling
// @version 1.2.6
// @minApi 1.0.0
// @author 2006Scape
// @desc Highlights nearby Fishing, Mining, and Woodcutting spots with live XP/hr, gather counts, idle alerts, and full-inventory warnings.
// @defaultEnabled false
// @command skill, skilling
// @config mode|Skill Mode|choice|Auto|Auto,Woodcutting,Mining,Fishing|section:General|desc:Choose which gathering skill to track and highlight.|tips:Automatically detect skill from your actions;Highlight trees and track Woodcutting;Highlight rocks and track Mining;Highlight fishing spots and track Fishing
// @config maxHighlights|Max Spot Highlights|int|6|1|16|section:General|desc:Maximum number of nearby resource spots highlighted at once.
// @config maxDistance|Scan Distance (tiles)|int|8|4|16|section:General|desc:Search radius in tiles for nearby resource spots.
// @config idleAlert|Idle Alert (chat)|bool|true|section:Alerts|desc:Send a chat message when you stop skilling for too long.
// @config idleTicks|Idle Alert Delay (ticks)|int|4|1|20|section:Alerts|desc:Number of idle game ticks before triggering an idle alert.
// @config fullInvAlert|Full Inventory Alert|bool|true|section:Alerts|desc:Warn in chat when your inventory becomes full.
// @config showWorldHighlights|Highlight Resource Spots|bool|true|section:Display|desc:Draw 3D highlights around nearby trees, rocks, or fishing spots.
// @config showMinimapDots|Show Minimap Dots|bool|true|section:Display|desc:Show colored dots for nearby resource spots on the minimap.
// @config showOverlay|Show Stats Overlay|bool|true|section:Display|desc:Display live XP/hr and gather count overlay panel.
// @config panelPosition|Overlay Position|choice|Bottom Left|Top Left,Top Right,Bottom Left|section:Display|desc:Default corner anchor for the Skilling Helper overlay.|tips:Anchor overlay to the top-left corner;Anchor overlay to the top-right corner;Anchor overlay to the bottom-left corner
// @config highlightColor|Highlight Color|choice|Cyan|Cyan,Gold,Green|section:Display|desc:Color used for resource highlights and minimap dots.|tips:Cool cyan highlight;Warm gold highlight;Bright green highlight

String mode = "Auto";
boolean showWorldHighlights = true;
boolean showMinimapDots = true;
boolean showOverlay = true;
boolean idleAlert = true;
int idleTicks = 4;
boolean fullInvAlert = true;
int maxHighlights = 6;
int maxDistance = 8;
String panelPosition = "Bottom Left";
String highlightColor = "Cyan";

int SKILL_WOODCUTTING = 8;
int SKILL_FISHING = 10;
int SKILL_MINING = 14;

String detectedSkill = "";
boolean wasWorking = false;
boolean idleAlertSent = false;
boolean fullInvAlertSent = false;
int idleCounter = 0;

int xpGainedWc = 0;
int xpGainedFish = 0;
int xpGainedMine = 0;
long sessionStartMs = 0L;

int gatheredWc = 0;
int gatheredFish = 0;
int gatheredMine = 0;

boolean invTracked = false;
boolean invDirty = true;
int lastLogCount = 0;
int lastOreCount = 0;
int lastFishCount = 0;
long lastWcActivityMs = 0L;
long lastMineActivityMs = 0L;
long lastFishActivityMs = 0L;
long lastInterfaceOpenMs = 0L;

int scanTickCounter = 0;
long lastScanMs = 0L;
long lastPanelMs = 0L;
long lastTickCheckMs = 0L;
long idleSinceMs = 0L;
int lastScanX = -1;
int lastScanY = -1;
String lastScanSkill = "";
boolean forceScan = true;
int cachedRgb = 0x00E5FF;
List cachedSpots = null;
Object cachedPanelRows = null;
String lastPanelKey = "";

boolean toBool(Object val) {
    return val != null && "true".equalsIgnoreCase(val + "");
}

int toInt(Object val, int fallback) {
    return val == null ? fallback : val.intValue();
}

int getHighlightRgb() {
    if ("Gold".equals(highlightColor)) return 0xFFD700;
    if ("Green".equals(highlightColor)) return 0x55FF55;
    return 0x00E5FF;
}

void resetSession(PluginContext c) {
    gatheredWc = 0;
    gatheredFish = 0;
    gatheredMine = 0;
    xpGainedWc = 0;
    xpGainedFish = 0;
    xpGainedMine = 0;
    sessionStartMs = 0L;
    idleCounter = 0;
    idleSinceMs = 0L;
    idleAlertSent = false;
    fullInvAlertSent = false;
    invTracked = false;
    invDirty = true;
    lastWcActivityMs = 0L;
    lastMineActivityMs = 0L;
    lastFishActivityMs = 0L;
    lastInterfaceOpenMs = 0L;
    cachedPanelRows = null;
    lastPanelKey = "";
}

void onStart(PluginContext c) {
    ctx = c;
    cachedRgb = getHighlightRgb();
    resetSession(c);
}

void onStop(PluginContext c) {
    cachedSpots = null;
    cachedPanelRows = null;
    lastPanelKey = "";
}

void onLogout() {
    detectedSkill = "";
    wasWorking = false;
    idleSinceMs = 0L;
    idleAlertSent = false;
    fullInvAlertSent = false;
    idleCounter = 0;
    gatheredWc = 0;
    gatheredFish = 0;
    gatheredMine = 0;
    xpGainedWc = 0;
    xpGainedFish = 0;
    xpGainedMine = 0;
    sessionStartMs = 0L;
    invTracked = false;
    invDirty = true;
    lastLogCount = 0;
    lastOreCount = 0;
    lastFishCount = 0;
    lastWcActivityMs = 0L;
    lastMineActivityMs = 0L;
    lastFishActivityMs = 0L;
    lastInterfaceOpenMs = 0L;
    cachedSpots = null;
    cachedPanelRows = null;
    lastPanelKey = "";
    lastScanSkill = "";
}

void onDisconnect(PluginContext c) {
    onLogout();
}

void onConfigChanged(String key, Object value) {
    if ("mode".equals(key)) {
        mode = value == null ? "Auto" : value + "";
    } else if ("showWorldHighlights".equals(key)) {
        showWorldHighlights = toBool(value);
    } else if ("showMinimapDots".equals(key)) {
        showMinimapDots = toBool(value);
    } else if ("showOverlay".equals(key)) {
        showOverlay = toBool(value);
    } else if ("idleAlert".equals(key)) {
        idleAlert = toBool(value);
    } else if ("idleTicks".equals(key)) {
        idleTicks = Math.max(1, Math.min(20, toInt(value, 4)));
    } else if ("fullInvAlert".equals(key)) {
        fullInvAlert = toBool(value);
    } else if ("maxHighlights".equals(key)) {
        maxHighlights = Math.max(1, Math.min(16, toInt(value, 6)));
    } else if ("maxDistance".equals(key)) {
        maxDistance = Math.max(4, Math.min(16, toInt(value, 8)));
    } else if ("panelPosition".equals(key)) {
        panelPosition = value == null ? "Top Left" : value + "";
    } else if ("highlightColor".equals(key)) {
        highlightColor = value == null ? "Cyan" : value + "";
        cachedRgb = getHighlightRgb();
    }
    scanTickCounter = 0;
    forceScan = true;
    lastPanelMs = 0L;
}

String getActiveSkill() {
    if (!"Auto".equals(mode)) {
        return mode;
    }
    return detectedSkill;
}

boolean isWoodcuttingObject(String nameLower) {
    if (nameLower.isEmpty() || nameLower.contains("stump")) return false;
    return nameLower.contains("tree")
            || nameLower.contains("oak")
            || nameLower.contains("willow")
            || nameLower.contains("maple")
            || nameLower.contains("yew")
            || nameLower.contains("magic");
}

boolean isMiningObject(String nameLower) {
    if (nameLower.isEmpty()) return false;
    return nameLower.contains("rocks")
            || nameLower.contains("ore")
            || nameLower.contains("copper")
            || nameLower.contains("tin")
            || nameLower.contains("iron")
            || nameLower.contains("coal")
            || nameLower.contains("mithril")
            || nameLower.contains("adamant")
            || nameLower.contains("runite")
            || nameLower.contains("gold")
            || nameLower.contains("silver")
            || nameLower.contains("clay");
}

String getSkillForAnim(int animId) {
    if (animId == 879 || animId == 877 || animId == 875 || animId == 873
            || animId == 871 || animId == 869 || animId == 867
            || animId == 2846 || animId == 10251) {
        return "Woodcutting";
    }
    if (animId == 624 || animId == 625 || animId == 626
            || animId == 627 || animId == 628 || animId == 629) {
        return "Mining";
    }
    if (animId == 618 || animId == 619 || animId == 620
            || animId == 621 || animId == 622) {
        return "Fishing";
    }
    return "";
}

boolean isWoodcuttingItemId(int id) {
    return id == 1511 || id == 1521 || id == 1519 || id == 1517 || id == 1515 || id == 1513
            || id == 2862 || id == 6332 || id == 6333 || id == 771 || id == 3239;
}

boolean isMiningItemId(int id) {
    return id == 434 || id == 436 || id == 438 || id == 440 || id == 442 || id == 444
            || id == 447 || id == 449 || id == 451 || id == 453 || id == 668
            || id == 1436 || id == 7936
            || id == 6971 || id == 6973 || id == 6975 || id == 6977 || id == 6979 || id == 6981 || id == 6983
            || id == 1617 || id == 1619 || id == 1621 || id == 1623 || id == 1625 || id == 1627 || id == 1629;
}

boolean isFishingItemId(int id) {
    return id == 317 || id == 321 || id == 327 || id == 345 || id == 353
            || id == 335 || id == 331 || id == 341 || id == 363 || id == 349
            || id == 359 || id == 371 || id == 377 || id == 7944 || id == 383
            || id == 389 || id == 395;
}

void markSkillActivity(String skill, long now) {
    if ("Woodcutting".equals(skill)) {
        lastWcActivityMs = now;
    } else if ("Mining".equals(skill)) {
        lastMineActivityMs = now;
    } else if ("Fishing".equals(skill)) {
        lastFishActivityMs = now;
    } else {
        return;
    }
    detectedSkill = skill;
    wasWorking = true;
    idleCounter = 0;
    idleSinceMs = 0L;
    idleAlertSent = false;
    if (sessionStartMs == 0L) {
        sessionStartMs = now;
    }
}

int[] countResourceItems(PluginContext c) {
    int logs = 0;
    int ores = 0;
    int fish = 0;
    List items = c.getInventoryItems();
    if (items != null) {
        for (Object obj : items) {
            PluginContext.InventoryItemWrapper item = obj;
            if (item == null || item.amount != 1) continue;
            if (isWoodcuttingItemId(item.id)) {
                logs++;
            } else if (isMiningItemId(item.id)) {
                ores++;
            } else if (isFishingItemId(item.id)) {
                fish++;
            }
        }
    }
    return new int[]{logs, ores, fish};
}

void processInventoryDelta(PluginContext c, long now) {
    boolean blockedUi = c.getOpenInterfaceId() != -1 || c.isBankOpen() || c.isShopOpen() || c.isTradeOpen();
    if (blockedUi) {
        lastInterfaceOpenMs = now;
    }
    String curAnimSkill = getSkillForAnim(c.getPlayerAnim());
    if (!curAnimSkill.isEmpty()) {
        markSkillActivity(curAnimSkill, now);
    }
    int[] counts = countResourceItems(c);
    int curLogs = counts[0];
    int curOres = counts[1];
    int curFish = counts[2];
    if (!invTracked || blockedUi || (now - lastInterfaceOpenMs) < 1000L) {
        lastLogCount = curLogs;
        lastOreCount = curOres;
        lastFishCount = curFish;
        invTracked = true;
        invDirty = false;
        return;
    }
    int dLogs = curLogs - lastLogCount;
    int dOres = curOres - lastOreCount;
    int dFish = curFish - lastFishCount;
    lastLogCount = curLogs;
    lastOreCount = curOres;
    lastFishCount = curFish;
    invDirty = false;

    if (dLogs > 0 && dLogs <= 2 && (now - lastWcActivityMs) <= 4500L) {
        if (sessionStartMs == 0L) sessionStartMs = now;
        gatheredWc += dLogs;
        detectedSkill = "Woodcutting";
        wasWorking = true;
        idleCounter = 0;
        idleSinceMs = 0L;
        idleAlertSent = false;
        lastPanelMs = 0L;
        forceScan = true;
    }
    if (dOres > 0 && dOres <= 2 && (now - lastMineActivityMs) <= 4500L) {
        if (sessionStartMs == 0L) sessionStartMs = now;
        gatheredMine += dOres;
        detectedSkill = "Mining";
        wasWorking = true;
        idleCounter = 0;
        idleSinceMs = 0L;
        idleAlertSent = false;
        lastPanelMs = 0L;
        forceScan = true;
    }
    if (dFish > 0 && dFish <= 2 && (now - lastFishActivityMs) <= 4500L) {
        if (sessionStartMs == 0L) sessionStartMs = now;
        gatheredFish += dFish;
        detectedSkill = "Fishing";
        wasWorking = true;
        idleCounter = 0;
        idleSinceMs = 0L;
        idleAlertSent = false;
        lastPanelMs = 0L;
    }
}

void onXpGained(PluginContext c, int skillId, int deltaXp) {
    if (deltaXp <= 0) return;
    long now = System.currentTimeMillis();
    if (skillId == SKILL_WOODCUTTING) {
        markSkillActivity("Woodcutting", now);
        xpGainedWc += deltaXp;
        lastPanelMs = 0L;
    } else if (skillId == SKILL_FISHING) {
        markSkillActivity("Fishing", now);
        xpGainedFish += deltaXp;
        lastPanelMs = 0L;
    } else if (skillId == SKILL_MINING) {
        markSkillActivity("Mining", now);
        xpGainedMine += deltaXp;
        lastPanelMs = 0L;
    }
}

void onAnimationChanged(PluginContext c, int animId) {
    String skill = getSkillForAnim(animId);
    if (!skill.isEmpty()) {
        markSkillActivity(skill, System.currentTimeMillis());
        lastPanelMs = 0L;
    } else if (animId > 0) {
        idleCounter = 0;
        idleSinceMs = 0L;
        idleAlertSent = false;
    }
}

void onInterfaceOpened(PluginContext c, int interfaceId) {
    lastInterfaceOpenMs = System.currentTimeMillis();
    invDirty = true;
}

void onInterfaceClosed(PluginContext c, int interfaceId) {
    lastInterfaceOpenMs = System.currentTimeMillis();
    invDirty = true;
}

void onObjectDespawned(PluginContext c, int worldX, int worldY, int plane, int type) {
    if (c == null || !c.isLoggedIn()) return;
    if (Math.abs(worldX - c.getPlayerX()) <= maxDistance && Math.abs(worldY - c.getPlayerY()) <= maxDistance) {
        lastScanMs = 0L;
    }
}

void onObjectSpawned(PluginContext c, int objectId, int worldX, int worldY, int plane, int type) {
    if (c == null || !c.isLoggedIn()) return;
    if (Math.abs(worldX - c.getPlayerX()) <= maxDistance && Math.abs(worldY - c.getPlayerY()) <= maxDistance) {
        lastScanMs = 0L;
    }
}

void onNpcSpawned(PluginContext c, PluginContext.NpcWrapper npc) {
    String skill = getActiveSkill();
    if ("Fishing".equals(skill) || "Auto".equals(mode)) {
        forceScan = true;
        lastScanMs = 0L;
    }
}

void onNpcDespawned(PluginContext c, int npcIndex, int npcId) {
    String skill = getActiveSkill();
    if ("Fishing".equals(skill) || "Auto".equals(mode)) {
        forceScan = true;
        lastScanMs = 0L;
    }
}

void onNpcChanged(PluginContext c, int npcIndex, int oldNpcId, int newNpcId) {
    String skill = getActiveSkill();
    if ("Fishing".equals(skill) || "Auto".equals(mode)) {
        forceScan = true;
        lastScanMs = 0L;
    }
}

void onInventoryChanged(PluginContext c, int slot, int oldId, int oldAmount, int newId, int newAmount) {
    invDirty = true;
    lastPanelMs = 0L;
    if (c == null || !c.isLoggedIn()) return;
    String skill = getActiveSkill();
    if (c.isInventoryFull()) {
        if (fullInvAlert && !fullInvAlertSent && !skill.isEmpty()) {
            fullInvAlertSent = true;
            c.sendClientMessage("[Skilling] Your inventory is full!");
        }
    } else {
        fullInvAlertSent = false;
    }
}

void onLevelUp(PluginContext c, int skillId, int oldLevel, int newLevel) {
    if (c == null || !c.isLoggedIn()) return;
    if (skillId == SKILL_WOODCUTTING) {
        c.sendClientMessage("[Skilling] Level up! Woodcutting is now " + newLevel + "!");
        lastPanelMs = 0L;
    } else if (skillId == SKILL_FISHING) {
        c.sendClientMessage("[Skilling] Level up! Fishing is now " + newLevel + "!");
        lastPanelMs = 0L;
    } else if (skillId == SKILL_MINING) {
        c.sendClientMessage("[Skilling] Level up! Mining is now " + newLevel + "!");
        lastPanelMs = 0L;
    }
}

void onPlaneChanged(PluginContext c, int oldPlane, int newPlane) {
    forceScan = true;
    lastScanMs = 0L;
}

void onPlayerMoved(PluginContext c, int oldX, int oldY, int newX, int newY, int plane) {
    if (lastScanX < 0 || Math.abs(newX - lastScanX) >= 4 || Math.abs(newY - lastScanY) >= 4) {
        forceScan = true;
    }
}

void onSystemUpdate(PluginContext c, int ticksRemaining) {
    if (c != null && ticksRemaining > 0) {
        int secs = (ticksRemaining * 6) / 10;
        c.sendClientMessage("[Skilling] System update in ~" + secs + "s!");
    }
}

String formatRate(int count, long elapsedMs) {
    if (count <= 0 || elapsedMs < 5000L) return "0/hr";
    long perHr = ((long) count * 3600000L) / elapsedMs;
    if (perHr >= 1000000L) {
        long tenths = perHr / 100000L;
        return (tenths / 10L) + "." + (tenths % 10L) + "m/hr";
    }
    if (perHr >= 10000L) {
        return (perHr / 1000L) + "k/hr";
    }
    return perHr + "/hr";
}

void sortSpotsByDist(List spots) {
    int n = spots.size();
    for (int i = 1; i < n; i++) {
        Map key = spots[i];
        int keyDist = key["dist"].intValue();
        int j = i - 1;
        while (j >= 0 && spots[j]["dist"].intValue() > keyDist) {
            spots[j + 1] = spots[j];
            j--;
        }
        spots[j + 1] = key;
    }
}

void rebuildSpots(PluginContext c, String skill) {
    if ((!showWorldHighlights && !showMinimapDots) || skill.isEmpty()) {
        cachedSpots = null;
        return;
    }
    List found = new ArrayList();
    if ("Fishing".equals(skill)) {
        List npcs = c.getNpcs();
        if (npcs != null) {
            for (Object obj : npcs) {
                PluginContext.NpcWrapper npc = obj;
                if (npc == null || npc.name == null) continue;
                if (npc.getDistance() > maxDistance) continue;
                String nl = npc.name.toLowerCase();
                if (nl.contains("fishing spot")) {
                    Map m = new HashMap();
                    m["x"] = npc.worldX;
                    m["y"] = npc.worldY;
                    m["w"] = 1;
                    m["h"] = 1;
                    m["dist"] = npc.getDistance();
                    m["label"] = npc.name;
                    found.add(m);
                }
            }
        }
    } else {
        List objs = c.getInteractiveObjects(maxDistance);
        if (objs != null) {
            boolean wantWc = "Woodcutting".equals(skill);
            for (Object obj : objs) {
                PluginContext.SceneObjectWrapper so = obj;
                if (so == null || so.category != 5 || so.name == null) continue;
                if (so.getDistance() > maxDistance) break;
                String nl = so.name.toLowerCase();
                boolean match = wantWc ? isWoodcuttingObject(nl) : isMiningObject(nl);
                if (match) {
                    Map m = new HashMap();
                    m["x"] = so.worldX;
                    m["y"] = so.worldY;
                    m["w"] = so.sizeX;
                    m["h"] = so.sizeY;
                    m["dist"] = so.getDistance();
                    m["label"] = so.name;
                    found.add(m);
                    if (found.size() >= maxHighlights) break;
                }
            }
        }
    }
    if (found.size() > 1) {
        sortSpotsByDist(found);
    }
    if (found.size() > maxHighlights) {
        List trimmed = new ArrayList();
        for (int i = 0; i < maxHighlights; i++) {
            trimmed.add(found[i]);
        }
        found = trimmed;
    }
    cachedSpots = found;
}

void rebuildPanelRows(PluginContext c, String skill) {
    if (!showOverlay || skill.isEmpty()) {
        cachedPanelRows = null;
        return;
    }
    int xpGained = 0;
    int gathered = 0;
    String noun = "Caught";
    if ("Woodcutting".equals(skill)) {
        xpGained = xpGainedWc;
        gathered = gatheredWc;
        noun = "Logs";
    } else if ("Mining".equals(skill)) {
        xpGained = xpGainedMine;
        gathered = gatheredMine;
        noun = "Ores";
    } else {
        xpGained = xpGainedFish;
        gathered = gatheredFish;
        noun = "Fish";
    }

    long elapsed = (sessionStartMs == 0L) ? 0L : Math.max(1L, System.currentTimeMillis() - sessionStartMs);
    int invCount = c.getInventoryCount();
    boolean invFull = c.isInventoryFull();

    String status = invFull ? "INV FULL" : (c.isPlayerIdle() ? "Idle" : "Active");
    int statusCol = invFull ? 0xFF4444 : (c.isPlayerIdle() ? 0xFFCC44 : 0x55FF55);
    String line1 = noun + ": " + gathered + " (" + formatRate(gathered, elapsed) + ")";
    String line2 = "XP: +" + xpGained + " (" + formatRate(xpGained, elapsed) + ")";
    String invText = "Inventory: " + invCount + "/28";
    String panelKey = skill + "|" + cachedRgb + "|" + status + "|" + statusCol + "|" + line1 + "|" + line2 + "|" + invText + "|" + invFull;
    if (cachedPanelRows != null && panelKey.equals(lastPanelKey)) {
        return;
    }

    List rows = c.createList();
    Map header = c.createMap();
    header.put("text", skill);
    header.put("color", cachedRgb);
    header.put("bold", true);
    header.put("rightText", status);
    header.put("rightColor", statusCol);
    header.put("rightReserve", 60);
    rows.add(header);

    rows.add(line1);
    rows.add(line2);

    Map invRow = c.createMap();
    invRow.put("text", invText);
    invRow.put("color", invFull ? 0xFF4444 : 0xD0D0D0);
    rows.add(invRow);

    cachedPanelRows = rows;
    lastPanelKey = panelKey;
}

void onGameTick(PluginContext c) {
    if (c == null || !c.isLoggedIn()) {
        cachedSpots = null;
        cachedPanelRows = null;
        return;
    }

    long now = System.currentTimeMillis();
    if (!forceScan && !invDirty && (now - lastTickCheckMs) < 250L) {
        return;
    }
    lastTickCheckMs = now;

    String curAnimSkill = getSkillForAnim(c.getPlayerAnim());
    if (!curAnimSkill.isEmpty()) {
        markSkillActivity(curAnimSkill, now);
    }
    if (c.getOpenInterfaceId() != -1 || c.isBankOpen() || c.isShopOpen() || c.isTradeOpen()) {
        lastInterfaceOpenMs = now;
        invDirty = true;
    }
    if (!invTracked || invDirty) {
        processInventoryDelta(c, now);
    }

    String skill = getActiveSkill();

    if (c.isInventoryFull()) {
        if (fullInvAlert && !fullInvAlertSent && !skill.isEmpty()) {
            fullInvAlertSent = true;
            c.sendClientMessage("[Skilling] Your inventory is full!");
        }
    } else {
        fullInvAlertSent = false;
    }

    if (!skill.isEmpty() && wasWorking) {
        if (c.isPlayerIdle()) {
            if (idleSinceMs == 0L) {
                idleSinceMs = now;
            }
            if (idleAlert && !idleAlertSent && (now - idleSinceMs) >= ((long) idleTicks * 600L)) {
                idleAlertSent = true;
                c.sendClientMessage("[Skilling] You are now idle (" + skill + ").");
            }
        } else {
            idleSinceMs = 0L;
            idleCounter = 0;
            idleAlertSent = false;
        }
    }

    int px = c.getPlayerX();
    int py = c.getPlayerY();
    boolean movedFar = lastScanX < 0 || Math.abs(px - lastScanX) >= 4 || Math.abs(py - lastScanY) >= 4;
    boolean skillChanged = !skill.equals(lastScanSkill);
    long scanInterval = "Fishing".equals(skill) ? 3000L : 8000L;
    if (forceScan || cachedSpots == null || skillChanged || movedFar || (now - lastScanMs) >= scanInterval) {
        forceScan = false;
        lastScanMs = now;
        lastScanX = px;
        lastScanY = py;
        lastScanSkill = skill;
        rebuildSpots(c, skill);
    }

    if (cachedPanelRows == null || skillChanged || (now - lastPanelMs) >= 500L) {
        lastPanelMs = now;
        rebuildPanelRows(c, skill);
    }
}

void onRenderOverlay(PluginContext c, PluginGraphics g) {
    if (c == null || g == null || !c.isLoggedIn()) return;
    String skill = getActiveSkill();
    if (skill.isEmpty()) return;

    if (showWorldHighlights && cachedSpots != null) {
        for (Object obj : cachedSpots) {
            Map m = obj;
            if (m == null || m["x"] == null || m["y"] == null) continue;
            int sx = m["x"].intValue();
            int sy = m["y"].intValue();
            int sw = m["w"] != null ? m["w"].intValue() : 1;
            int sh = m["h"] != null ? m["h"].intValue() : 1;
            g.drawTileFill(sx, sy, sw, sh, cachedRgb, 48, cachedRgb);
            g.drawTileOverlay(sx, sy, sw, sh, cachedRgb, m["label"] + "");
        }
    }

    if (showOverlay && cachedPanelRows != null) {
        g.drawOverlayPanel(panelPosition, 200, "Skilling Helper", cachedPanelRows);
    }
}

void onRenderMinimap(PluginContext c, PluginGraphics g) {
    if (!showMinimapDots || c == null || g == null || !c.isLoggedIn()) return;
    if (cachedSpots == null || cachedSpots.isEmpty()) return;
    for (Object obj : cachedSpots) {
        Map m = obj;
        if (m == null || m["x"] == null || m["y"] == null) continue;
        g.drawMinimapDot(m["x"].intValue(), m["y"].intValue(), cachedRgb);
    }
}

boolean onCommand(String command, String args) {
    if (!"skill".equalsIgnoreCase(command) && !"skilling".equalsIgnoreCase(command)) {
        return false;
    }
    String arg = args == null ? "" : args.trim().toLowerCase();
    if ("reset".equals(arg)) {
        resetSession(ctx);
        if (ctx != null) ctx.sendClientMessage("[Skilling] Session stats reset.");
        return true;
    }
    if ("wc".equals(arg) || "woodcutting".equals(arg)) {
        mode = "Woodcutting";
        forceScan = true;
        lastPanelMs = 0L;
        if (ctx != null) ctx.sendClientMessage("[Skilling] Mode: Woodcutting");
        return true;
    }
    if ("mine".equals(arg) || "mining".equals(arg)) {
        mode = "Mining";
        forceScan = true;
        lastPanelMs = 0L;
        if (ctx != null) ctx.sendClientMessage("[Skilling] Mode: Mining");
        return true;
    }
    if ("fish".equals(arg) || "fishing".equals(arg)) {
        mode = "Fishing";
        forceScan = true;
        lastPanelMs = 0L;
        if (ctx != null) ctx.sendClientMessage("[Skilling] Mode: Fishing");
        return true;
    }
    if ("auto".equals(arg)) {
        mode = "Auto";
        forceScan = true;
        lastPanelMs = 0L;
        if (ctx != null) ctx.sendClientMessage("[Skilling] Mode: Auto");
        return true;
    }
    showOverlay = !showOverlay;
    if (ctx != null) {
        ctx.sendClientMessage("[Skilling] Overlay: " + (showOverlay ? "ON" : "OFF") + " (use ::skill wc|mining|fish|auto|reset)");
    }
    return true;
}
