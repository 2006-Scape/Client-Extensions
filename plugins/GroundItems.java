// @id ground-items
// @name Ground Items
// @type plugin
// @category Utility
// @version 1.6.2
// @minApi 1.0.0
// @author 2006Scape
// @desc RuneLite-style ground item labels, price tiers, lootbeams, and tile collapsing.
// @defaultEnabled true
// @command highlight, hl, unhighlight, unhl, hide, unhide, grounditems, gi
// @config showNames|Show Ground Items|bool|true|section:Display|desc:Toggle floating name labels over items on the ground.
// @config collapseEntries|Collapse Duplicates|bool|true|section:Display|desc:Combine identical items on the same tile into a single stacked label.
// @config showQuantities|Show Quantities|bool|true|section:Display|desc:Display stack sizes next to item names.
// @config showValues|Show Values|bool|true|section:Display|desc:Append item gp value to each ground label.
// @config priceMode|Price Mode|choice|Shop|Shop,High Alch,Both|section:Display|desc:Choose which price source is used for values and tiers.|tips:Use general store shop value;Use High Alchemy value;Show both shop and High Alch values
// @config showMinimapDots|Show Minimap Dots|bool|true|section:Display|desc:Show colored dots for highlighted or valuable items on the minimap.
// @config highlightedItems|Highlighted Items|string|clue scroll*, *whip, rune *, dragon *, dark bow|section:Filtering|desc:Comma-separated item patterns to always highlight (supports * wildcards).
// @config hiddenItems|Hidden Items|string|vial, empty vial, ashes, pot, jug, bucket, bones|section:Filtering|desc:Comma-separated item patterns to hide from labels (supports * wildcards).
// @config deprioritizeHidden|Deprioritize Hidden|bool|true|section:Filtering|desc:Move hidden items below normal options in right-click menus.
// @config altShowHidden|Hold Alt to Reveal Hidden|bool|true|section:Filtering|desc:Temporarily show hidden item labels while holding the Alt key.
// @config minValueToShow|Min Value To Show (gp)|int|0|0|10000000|section:Filtering|desc:Hide non-highlighted items worth less than this amount.
// @config maxDistance|Max Distance|int|20|5|32|section:Filtering|desc:Maximum tile distance from the player to draw ground item labels.
// @config maxItemsPerTile|Max Labels Per Tile|int|8|1|20|section:Filtering|desc:Maximum number of stacked labels drawn on a single tile.
// @config lowValueThreshold|Low Value (Green)|int|1000|0|1000000|section:Value Tiers|desc:Minimum gp value for green low-value highlighting.
// @config mediumValueThreshold|Medium Value (Cyan)|int|10000|0|10000000|section:Value Tiers|desc:Minimum gp value for cyan medium-value highlighting.
// @config highValueThreshold|High Value (Gold)|int|100000|0|100000000|section:Value Tiers|desc:Minimum gp value for gold high-value highlighting.
// @config insaneValueThreshold|Insane Value (Orange)|int|1000000|0|2000000000|section:Value Tiers|desc:Minimum gp value for orange insane-value highlighting.
// @config showLootbeam|Show Lootbeams|bool|true|section:Lootbeams|desc:Draw a vertical light pillar above rare or valuable drops.
// @config lootbeamMode|Lootbeam Mode|choice|Both|Both,Highlighted Only,Value Only|section:Lootbeams|desc:Control which items trigger lootbeams.|tips:Show lootbeams for highlighted items and high-value tiers;Only show lootbeams for items in Highlighted Items;Only show lootbeams for items meeting value thresholds
// @config highlightColor|Highlight Color|choice|Magenta|Magenta,Cyan,Gold,Pink,Red|section:Lootbeams|desc:Color used for manually highlighted items and lootbeams.|tips:Bright magenta highlight;Cool cyan highlight;Warm gold highlight;Soft pink highlight;High-contrast red highlight
// @config showDespawnTimers|Show Despawn Timers|bool|true|section:Timers|desc:Display remaining seconds before a ground item disappears.
// @config despawnTimerMinValue|Timer Min Value (gp)|int|0|0|10000000|section:Timers|desc:Only show despawn timers for items worth at least this amount.
// @config boxOpacity|Box Opacity|int|100|0|255|section:Appearance|desc:Background opacity behind ground item text labels (0-255).
// @config textOpacity|Text Opacity|int|200|50|255|section:Appearance|desc:Foreground opacity of ground item text labels (50-255).

boolean showNames = true;
boolean showQuantities = true;
boolean showValues = true;
String priceMode = "Shop";
boolean showDespawnTimers = true;
int despawnTimerMinValue = 0;
boolean collapseEntries = true;
boolean showLootbeam = true;
String lootbeamMode = "Both";
String highlightColor = "Magenta";
boolean showMinimapDots = true;
boolean deprioritizeHidden = true;
boolean altShowHidden = true;
boolean lastAltState = false;

String highlightedItems = "clue scroll*, *whip, rune *, dragon *, dark bow";
String hiddenItems = "vial, empty vial, ashes, pot, jug, bucket, bones";

int minValueToShow = 0;
int maxDistance = 20;
int maxItemsPerTile = 8;

int lowValueThreshold = 1000;
int mediumValueThreshold = 10000;
int highValueThreshold = 100000;
int insaneValueThreshold = 1000000;

int boxOpacity = 100;
int textOpacity = 200;

int COLOR_HIGHLIGHT = 0xdc00ff;
int COLOR_INSANE    = 0xff9810;
int COLOR_HIGH      = 0xffd700;
int COLOR_MEDIUM    = 0x00ffff;
int COLOR_LOW       = 0x66ff66;
int COLOR_COMMON    = 0xffffff;

List parsedHighlighted = null;
List parsedHidden = null;
List cachedTiles = null;
long lastCacheMs = 0;
long lastGroundSig = 0;
boolean hasValidSig = false;
int lastBuildX = -9999;
int lastBuildY = -9999;
Map spawnTimesMs = new HashMap();
long DESPAWN_MS = 180000L;

void invalidateCache() {
    cachedTiles = null;
    lastCacheMs = 0;
    hasValidSig = false;
}

List parsePatternList(String csv) {
    if (csv == null || csv.trim().isEmpty()) return null;
    List patterns = csv.split(",");
    for (int i = 0; i < patterns.size(); i++) {
        patterns[i] = (patterns[i] + "").trim().toLowerCase();
    }
    return patterns;
}

void refreshPatternCaches() {
    parsedHighlighted = parsePatternList(highlightedItems);
    parsedHidden = parsePatternList(hiddenItems);
}

boolean toBool(Object val) {
    return val != null && "true".equalsIgnoreCase(val + "");
}

int toInt(Object val, int fallback) {
    return val == null ? fallback : val.intValue();
}

void onStart(PluginContext c) {
    ctx = c;
    refreshPatternCaches();
    invalidateCache();
}

void onConfigChanged(String key, Object value) {
    if ("showNames".equals(key)) {
        showNames = toBool(value);
    } else if ("highlightedItems".equals(key)) {
        highlightedItems = value == null ? "" : value + "";
        parsedHighlighted = parsePatternList(highlightedItems);
    } else if ("hiddenItems".equals(key)) {
        hiddenItems = value == null ? "" : value + "";
        parsedHidden = parsePatternList(hiddenItems);
    } else if ("collapseEntries".equals(key)) {
        collapseEntries = toBool(value);
    } else if ("showQuantities".equals(key)) {
        showQuantities = toBool(value);
    } else if ("showValues".equals(key)) {
        showValues = toBool(value);
    } else if ("priceMode".equals(key)) {
        priceMode = value == null ? "Shop" : value + "";
    } else if ("showDespawnTimers".equals(key)) {
        showDespawnTimers = toBool(value);
    } else if ("despawnTimerMinValue".equals(key)) {
        despawnTimerMinValue = Math.max(0, toInt(value, 0));
    } else if ("showLootbeam".equals(key)) {
        showLootbeam = toBool(value);
    } else if ("lootbeamMode".equals(key)) {
        lootbeamMode = value == null ? "Both" : value + "";
    } else if ("highlightColor".equals(key)) {
        highlightColor = value == null ? "Magenta" : value + "";
        if ("Cyan".equals(highlightColor)) COLOR_HIGHLIGHT = 0x00ffff;
        else if ("Gold".equals(highlightColor)) COLOR_HIGHLIGHT = 0xffd700;
        else if ("Pink".equals(highlightColor)) COLOR_HIGHLIGHT = 0xff66cc;
        else if ("Red".equals(highlightColor)) COLOR_HIGHLIGHT = 0xff4444;
        else COLOR_HIGHLIGHT = 0xdc00ff;
    } else if ("showMinimapDots".equals(key)) {
        showMinimapDots = toBool(value);
    } else if ("deprioritizeHidden".equals(key)) {
        deprioritizeHidden = toBool(value);
    } else if ("altShowHidden".equals(key)) {
        altShowHidden = toBool(value);
    } else if ("minValueToShow".equals(key)) {
        minValueToShow = Math.max(0, toInt(value, 0));
    } else if ("maxDistance".equals(key)) {
        maxDistance = Math.max(5, Math.min(32, toInt(value, 20)));
    } else if ("maxItemsPerTile".equals(key)) {
        maxItemsPerTile = Math.max(1, Math.min(20, toInt(value, 8)));
    } else if ("lowValueThreshold".equals(key)) {
        lowValueThreshold = toInt(value, 1000);
    } else if ("mediumValueThreshold".equals(key)) {
        mediumValueThreshold = toInt(value, 10000);
    } else if ("highValueThreshold".equals(key)) {
        highValueThreshold = toInt(value, 100000);
    } else if ("insaneValueThreshold".equals(key)) {
        insaneValueThreshold = toInt(value, 1000000);
    } else if ("boxOpacity".equals(key)) {
        boxOpacity = Math.max(0, Math.min(255, toInt(value, 100)));
    } else if ("textOpacity".equals(key)) {
        textOpacity = Math.max(50, Math.min(255, toInt(value, 200)));
    }
    invalidateCache();
}

boolean matchesWildcard(String text, String pattern) {
    if ("*".equals(pattern)) {
        return true;
    }
    if (pattern.startsWith("*") && pattern.endsWith("*")) {
        if (pattern.length() <= 2) {
            return true;
        }
        String mid = pattern.substring(1, pattern.length() - 1);
        return text.contains(mid);
    }
    if (pattern.startsWith("*")) {
        return text.endsWith(pattern.substring(1));
    }
    if (pattern.endsWith("*")) {
        return text.startsWith(pattern.substring(0, pattern.length() - 1));
    }
    return text.equals(pattern);
}

boolean matchesAnyPatternList(String text, List patterns) {
    if (text == null || patterns == null || patterns.isEmpty()) return false;
    String cleanText = text.trim().toLowerCase();
    for (Object p : patterns) {
        String pat = p + "";
        if (!pat.isEmpty() && matchesWildcard(cleanText, pat)) return true;
    }
    return false;
}

boolean isItemHighlighted(String name) {
    if (parsedHighlighted == null && highlightedItems != null && !highlightedItems.trim().isEmpty()) {
        parsedHighlighted = parsePatternList(highlightedItems);
    }
    return matchesAnyPatternList(name, parsedHighlighted);
}

boolean isItemHidden(String name) {
    if (parsedHidden == null && hiddenItems != null && !hiddenItems.trim().isEmpty()) {
        parsedHidden = parsePatternList(hiddenItems);
    }
    return matchesAnyPatternList(name, parsedHidden);
}

int getItemColor(long totalValue, boolean isHighlighted) {
    if (isHighlighted) {
        return COLOR_HIGHLIGHT;
    }
    if (totalValue >= insaneValueThreshold) {
        return COLOR_INSANE;
    }
    if (totalValue >= highValueThreshold) {
        return COLOR_HIGH;
    }
    if (totalValue >= mediumValueThreshold) {
        return COLOR_MEDIUM;
    }
    if (totalValue >= lowValueThreshold) {
        return COLOR_LOW;
    }
    return COLOR_COMMON;
}

String formatWithCommas(int amount) {
    String s = amount + "";
    StringBuilder out = new StringBuilder();
    int len = s.length();
    for (int i = 0; i < len; i++) {
        if (i > 0 && (len - i) % 3 == 0) out.append(",");
        out.append(s[i]);
    }
    return out.toString();
}

String formatQuantity(int amount) {
    if (amount >= 10000000) {
        return (amount / 1000000) + "m";
    }
    if (amount >= 100000) {
        return (amount / 1000) + "k";
    }
    if (amount >= 1000) {
        return formatWithCommas(amount);
    }
    return amount + "";
}

String formatValue(long value) {
    if (value >= 10000000L) {
        return (value / 1000000L) + "M gp";
    }
    if (value >= 1000000L) {
        long tenths = value / 100000L;
        long whole = tenths / 10L;
        long frac = tenths % 10L;
        return whole + "." + frac + "M gp";
    }
    if (value >= 1000L) {
        return (value / 1000L) + "k gp";
    }
    return value + " gp";
}

String formatRemaining(long remainMs) {
    if (remainMs <= 0L) {
        return "";
    }
    int secs = (remainMs / 1000L).intValue();
    if (secs >= 60) {
        int mins = (secs / 60).intValue();
        int rsec = secs - (mins * 60);
        return mins + "m" + (rsec < 10 ? "0" : "") + rsec + "s";
    }
    return secs + "s";
}

String buildItemLabel(Map item) {
    StringBuilder label = new StringBuilder(item["name"] + "");
    int amount = item["amount"].intValue();
    long totalValue = item["totalValue"].longValue();
    long totalAlch = item["totalAlch"] == null ? 0L : item["totalAlch"].longValue();
    if (showQuantities && amount > 1) {
        label.append(" (").append(formatQuantity(amount)).append(")");
    }
    if (showValues) {
        if ("High Alch".equals(priceMode)) {
            if (totalAlch > 0L) {
                label.append(" [HA ").append(formatValue(totalAlch)).append("]");
            }
        } else if ("Both".equals(priceMode)) {
            if (totalValue > 0L && totalAlch > 0L) {
                label.append(" [").append(formatValue(totalValue)).append(" | HA ").append(formatValue(totalAlch)).append("]");
            } else if (totalValue > 0L) {
                label.append(" [").append(formatValue(totalValue)).append("]");
            }
        } else if (totalValue > 0L) {
            label.append(" [").append(formatValue(totalValue)).append("]");
        }
    }
    if (showDespawnTimers) {
        String timerStr = item["timerStr"] == null ? "" : (item["timerStr"] + "");
        if (!timerStr.isEmpty()) {
            label.append(" ").append(timerStr);
        }
    }
    return label.toString();
}

void onGroundItemSpawned(PluginContext.GroundItemWrapper item) {
    if (item == null) return;
    String key = item.id + ":" + item.worldX + ":" + item.worldY + ":" + item.plane;
    spawnTimesMs[key] = System.currentTimeMillis();
    hasValidSig = false;
}

void onPlayerMoved(PluginContext c, int oldX, int oldY, int newX, int newY, int plane) {
    if (Math.abs(newX - lastBuildX) >= 2 || Math.abs(newY - lastBuildY) >= 2) {
        hasValidSig = false;
    }
}

void onDisconnect(PluginContext c) {
    cachedTiles = null;
    spawnTimesMs = new HashMap();
    hasValidSig = false;
    lastCacheMs = 0;
    lastAltState = false;
    lastBuildX = -9999;
    lastBuildY = -9999;
}

void onGroundItemDespawned(PluginContext c, int itemId, int worldX, int worldY, int plane) {
    String key = itemId + ":" + worldX + ":" + worldY + ":" + plane;
    spawnTimesMs.remove(key);
    hasValidSig = false;
}

void onGroundItemQuantityChanged(PluginContext c, int itemId, int oldAmount, int newAmount, int worldX, int worldY, int plane) {
    String key = itemId + ":" + worldX + ":" + worldY + ":" + plane;
    spawnTimesMs[key] = System.currentTimeMillis();
    hasValidSig = false;
}

void onPlaneChanged(PluginContext c, int oldPlane, int newPlane) {
    invalidateCache();
}

void onRegionChanged(PluginContext c, int regionX, int regionY) {
    invalidateCache();
}

boolean shouldComeBefore(Map a, Map b) {
    boolean hlA = toBool(a.get("isHighlighted"));
    boolean hlB = toBool(b.get("isHighlighted"));
    if (hlA != hlB) {
        return !hlA;
    }
    return a.get("totalValue").longValue() <= b.get("totalValue").longValue();
}

void sortTileItems(List items) {
    int n = items.size();
    for (int i = 1; i < n; i++) {
        Map key = items[i];
        int j = i - 1;
        while (j >= 0) {
            Map cur = items[j];
            if (shouldComeBefore(cur, key)) break;
            items[j + 1] = cur;
            j--;
        }
        items[j + 1] = key;
    }
}

void rebuildGroundItemsCache(PluginContext c) {
    if (!showNames || c == null || !c.isLoggedIn()) {
        cachedTiles = null;
        hasValidSig = false;
        return;
    }

    List rawItems = c.getGroundItems(maxDistance);
    if (rawItems == null || rawItems.isEmpty()) {
        cachedTiles = new ArrayList();
        lastGroundSig = c.getGroundItemsSignature(maxDistance);
        lastBuildX = c.getPlayerX();
        lastBuildY = c.getPlayerY();
        hasValidSig = true;
        lastCacheMs = System.currentTimeMillis();
        return;
    }

    List tileKeys = new ArrayList();
    Map tileItemsMap = new HashMap();
    Map tileXMap = new HashMap();
    Map tileYMap = new HashMap();

    long nowMs = System.currentTimeMillis();
    boolean revealHidden = altShowHidden && c.isAltDown();
    Map activeSpawnKeys = new HashMap();
    for (Object rawObj : rawItems) {
        PluginContext.GroundItemWrapper raw = rawObj;
        if (raw.getDistance() > maxDistance) continue;
        boolean hidden = isItemHidden(raw.name);
        if (hidden && !revealHidden) continue;

        boolean isHl = isItemHighlighted(raw.name);
        long sortValue = "High Alch".equals(priceMode) ? raw.totalHighAlchValue : raw.totalValue;
        if (!hidden && !isHl && minValueToShow > 0 && sortValue < minValueToShow) continue;
        int color = hidden ? 0x888888 : getItemColor(sortValue, isHl);
        String tileKey = raw.worldX + "," + raw.worldY;
        String spawnKey = raw.id + ":" + raw.worldX + ":" + raw.worldY + ":" + raw.plane;
        activeSpawnKeys[spawnKey] = true;
        String timerStr = "";
        if (showDespawnTimers && (isHl || sortValue >= despawnTimerMinValue)) {
            Object stObj = spawnTimesMs[spawnKey];
            long stMs = stObj == null ? nowMs : stObj.longValue();
            if (stObj == null) {
                spawnTimesMs[spawnKey] = nowMs;
            }
            long rem = DESPAWN_MS - (nowMs - stMs);
            if (rem > 0L) {
                timerStr = formatRemaining(rem);
            }
        }

        List list = tileItemsMap[tileKey];
        if (list == null) {
            list = new ArrayList();
            tileItemsMap[tileKey] = list;
            tileKeys.add(tileKey);
            tileXMap[tileKey] = raw.worldX;
            tileYMap[tileKey] = raw.worldY;
        }

        boolean collapsed = false;
        if (collapseEntries) {
            for (Object exObj : list) {
                Map existing = exObj;
                if (existing["id"].intValue() == raw.id) {
                    int newAmount = existing["amount"].intValue() + raw.amount;
                    long singleVal = existing["singleValue"].longValue();
                    long newTotal = singleVal * newAmount;
                    long singleAlch = existing["singleAlch"].longValue();
                    long newAlchTotal = singleAlch * newAmount;
                    existing["amount"] = newAmount;
                    existing["totalValue"] = newTotal;
                    existing["totalAlch"] = newAlchTotal;
                    long effVal = "High Alch".equals(priceMode) ? newAlchTotal : newTotal;
                    existing["color"] = getItemColor(effVal, toBool(existing["isHighlighted"]));
                    collapsed = true;
                    break;
                }
            }
        }

        if (!collapsed) {
            Map entry = new HashMap();
            entry["id"] = raw.id;
            entry["name"] = raw.name;
            entry["amount"] = raw.amount;
            entry["singleValue"] = raw.value;
            entry["totalValue"] = raw.totalValue;
            entry["singleAlch"] = raw.highAlchValue;
            entry["totalAlch"] = raw.totalHighAlchValue;
            entry["isHighlighted"] = isHl;
            entry["color"] = color;
            entry["timerStr"] = timerStr;
            list.add(entry);
        }
    }

    List builtTiles = new ArrayList();
    for (Object tkObj : tileKeys) {
        String tileKey = tkObj + "";
        List itemsOnTile = tileItemsMap[tileKey];
        if (itemsOnTile == null || itemsOnTile.isEmpty()) continue;

        sortTileItems(itemsOnTile);

        int hiddenOverflow = 0;
        if (itemsOnTile.size() > maxItemsPerTile) {
            int dropCount = itemsOnTile.size() - maxItemsPerTile;
            List trimmed = new ArrayList();
            for (int ti = dropCount; ti < itemsOnTile.size(); ti++) {
                trimmed.add(itemsOnTile[ti]);
            }
            itemsOnTile = trimmed;
            hiddenOverflow = dropCount;
        }

        Map tileEntry = new HashMap();
        tileEntry["x"] = tileXMap[tileKey].intValue();
        tileEntry["y"] = tileYMap[tileKey].intValue();

        boolean hasBeam = false;
        int beamColor = 0;
        if (showLootbeam) {
            Map bestItem = itemsOnTile[itemsOnTile.size() - 1];
            boolean bestHl = toBool(bestItem["isHighlighted"]);
            boolean bestVal = bestItem["totalValue"].longValue() >= highValueThreshold;
            boolean wantBeam = false;
            if ("Highlighted Only".equals(lootbeamMode)) {
                wantBeam = bestHl;
            } else if ("Value Only".equals(lootbeamMode)) {
                wantBeam = bestVal;
            } else {
                wantBeam = bestHl || bestVal;
            }
            if (wantBeam) {
                hasBeam = true;
                beamColor = bestItem["color"].intValue();
            }
        }
        tileEntry["hasBeam"] = hasBeam;
        tileEntry["beamColor"] = beamColor;

        for (Object itemObj : itemsOnTile) {
            Map item = itemObj;
            int color = item["color"].intValue();
            long totalValue = item["totalValue"].longValue();
            boolean isHl = toBool(item["isHighlighted"]);

            item["label"] = buildItemLabel(item);
            item["textW"] = -1;
            item["borderColor"] = (isHl || totalValue >= insaneValueThreshold)
                    ? color
                    : (totalValue >= highValueThreshold ? 0x4a4338 : -1);
        }

        if (hiddenOverflow > 0) {
            Map overflowRow = new HashMap();
            overflowRow["label"] = "+" + hiddenOverflow + " more";
            overflowRow["color"] = 0xb0b0b0;
            overflowRow["textW"] = -1;
            overflowRow["borderColor"] = -1;
            List withOverflow = new ArrayList();
            withOverflow.add(overflowRow);
            for (Object itemObj : itemsOnTile) {
                withOverflow.add(itemObj);
            }
            itemsOnTile = withOverflow;
        }

        tileEntry["items"] = itemsOnTile;
        builtTiles.add(tileEntry);
    }
    if (spawnTimesMs.size() > activeSpawnKeys.size()) {
        Map prunedSpawnTimes = new HashMap();
        for (Object k : activeSpawnKeys.keySet()) {
            Object v = spawnTimesMs[k];
            if (v != null) {
                prunedSpawnTimes[k] = v;
            }
        }
        spawnTimesMs = prunedSpawnTimes;
    }
    cachedTiles = builtTiles;
    lastGroundSig = c.getGroundItemsSignature(maxDistance);
    lastBuildX = c.getPlayerX();
    lastBuildY = c.getPlayerY();
    hasValidSig = true;
    lastCacheMs = System.currentTimeMillis();
}

void onGameTick(PluginContext c) {
    if (!showNames || c == null || !c.isLoggedIn()) {
        cachedTiles = null;
        hasValidSig = false;
        return;
    }
    boolean altNow = altShowHidden && c.isAltDown();
    if (altNow != lastAltState) {
        lastAltState = altNow;
        rebuildGroundItemsCache(c);
        return;
    }
    long now = System.currentTimeMillis();
    if (hasValidSig && cachedTiles != null) {
        boolean needTimerTick = showDespawnTimers && !cachedTiles.isEmpty();
        if (!needTimerTick && (now - lastCacheMs) < 2000L) {
            return;
        }
        if (needTimerTick && (now - lastCacheMs) < 1000L) {
            return;
        }
        long sig = c.getGroundItemsSignature(maxDistance);
        if (sig == lastGroundSig && !needTimerTick) {
            lastCacheMs = now;
            return;
        }
    }
    lastCacheMs = now;
    rebuildGroundItemsCache(c);
}

void onRenderOverlay(PluginContext c, PluginGraphics g) {
    if (!showNames || c == null || !c.isLoggedIn()) {
        return;
    }

    if (cachedTiles == null) {
        rebuildGroundItemsCache(c);
    }
    if (cachedTiles == null || cachedTiles.isEmpty()) {
        return;
    }

    g.drawTileLabelBatches(cachedTiles, boxOpacity, textOpacity);
}

void onRenderMinimap(PluginContext c, PluginGraphics g) {
    if (!showNames || !showMinimapDots || c == null || g == null || !c.isLoggedIn()) {
        return;
    }
    if (cachedTiles == null || cachedTiles.isEmpty()) {
        return;
    }
    for (Object tileObj : cachedTiles) {
        Map tile = tileObj;
        if (tile == null || !toBool(tile["hasBeam"])) continue;
        g.drawMinimapDot(tile["x"].intValue(), tile["y"].intValue(), tile["beamColor"].intValue());
    }
}

void onPreMenuRender(PluginContext c, List entries) {
    if (!deprioritizeHidden || entries == null || entries.size() <= 1) {
        return;
    }

    int topIdx = entries.size() - 1;
    MenuEntry top = entries.get(topIdx);
    if (top == null) {
        return;
    }

    if ("Take".equalsIgnoreCase(top.getAction())) {
        String targetName = MenuEntry.stripColorTags(top.getTarget());
        if (isItemHidden(targetName)) {
            int bestTakeIdx = -1;
            int walkIdx = -1;
            for (int i = topIdx - 1; i >= 0; i--) {
                MenuEntry e = entries[i];
                if (e == null) continue;
                String act = e.getAction();
                if ("Take".equalsIgnoreCase(act)) {
                    String candName = MenuEntry.stripColorTags(e.getTarget());
                    if (!isItemHidden(candName) && bestTakeIdx == -1) {
                        bestTakeIdx = i;
                    }
                } else if (walkIdx == -1) {
                    String clean = MenuEntry.stripColorTags(e.getRawText()).toLowerCase();
                    if (clean.startsWith("walk here") || clean.startsWith("walk")) {
                        walkIdx = i;
                    }
                }
            }
            int promoteIdx = bestTakeIdx != -1 ? bestTakeIdx : walkIdx;
            if (promoteIdx != -1 && promoteIdx != topIdx) {
                MenuEntry promoted = entries.remove(promoteIdx);
                entries.add(promoted);
            }
        }
    }
}

boolean containsPattern(String csv, String target) {
    if (csv == null || target == null) return false;
    String cleanTarget = target.trim();
    for (Object part : csv.split(",")) {
        if ((part + "").trim().equalsIgnoreCase(cleanTarget)) {
            return true;
        }
    }
    return false;
}

String removePattern(String csv, String target) {
    if (csv == null || target == null) return csv;
    List parts = csv.split(",");
    StringBuilder out = new StringBuilder();
    String cleanTarget = target.trim();
    for (Object part : parts) {
        String trimmed = (part + "").trim();
        if (!trimmed.equalsIgnoreCase(cleanTarget) && !trimmed.isEmpty()) {
            if (out.length() > 0) out.append(", ");
            out.append(trimmed);
        }
    }
    return out.toString();
}

boolean onCommand(String command, String args) {
    String cmd = command.toLowerCase();
    String item = args == null ? "" : args.trim();

    if ("highlight".equals(cmd) || "hl".equals(cmd)) {
        if ("list".equalsIgnoreCase(item)) {
            if (ctx != null) {
                ctx.sendClientMessage("Highlighted: [" + highlightedItems + "]");
            }
            return true;
        }
        if ("clear".equalsIgnoreCase(item)) {
            highlightedItems = "";
            parsedHighlighted = parsePatternList(highlightedItems);
            invalidateCache();
            if (ctx != null) {
                ctx.setPluginConfig("Ground Items", "highlightedItems", "");
                ctx.sendClientMessage("Cleared ground item highlights.");
            }
            return true;
        }
        if (!item.isEmpty()) {
            if (!containsPattern(highlightedItems, item)) {
                if (highlightedItems != null && !highlightedItems.isEmpty()) {
                    highlightedItems = highlightedItems + ", " + item;
                } else {
                    highlightedItems = item;
                }
                parsedHighlighted = parsePatternList(highlightedItems);
                invalidateCache();
                if (ctx != null) {
                    ctx.setPluginConfig("Ground Items", "highlightedItems", highlightedItems);
                    ctx.sendClientMessage("Added to ground item highlights: " + item);
                }
            } else if (ctx != null) {
                ctx.sendClientMessage("Already highlighted: " + item);
            }
        } else if (ctx != null) {
            ctx.sendClientMessage("Usage: ::highlight <item name or pattern>");
        }
        return true;
    }

    if ("unhighlight".equals(cmd) || "unhl".equals(cmd)) {
        if (!item.isEmpty()) {
            highlightedItems = removePattern(highlightedItems, item);
            parsedHighlighted = parsePatternList(highlightedItems);
            invalidateCache();
            if (ctx != null) {
                ctx.setPluginConfig("Ground Items", "highlightedItems", highlightedItems);
                ctx.sendClientMessage("Removed from ground item highlights: " + item);
            }
        }
        return true;
    }

    if ("hide".equals(cmd)) {
        if ("list".equalsIgnoreCase(item)) {
            if (ctx != null) {
                ctx.sendClientMessage("Hidden: [" + hiddenItems + "]");
            }
            return true;
        }
        if ("clear".equalsIgnoreCase(item)) {
            hiddenItems = "";
            parsedHidden = parsePatternList(hiddenItems);
            invalidateCache();
            if (ctx != null) {
                ctx.setPluginConfig("Ground Items", "hiddenItems", "");
                ctx.sendClientMessage("Cleared hidden ground items.");
            }
            return true;
        }
        if (!item.isEmpty()) {
            if (!containsPattern(hiddenItems, item)) {
                if (hiddenItems != null && !hiddenItems.isEmpty()) {
                    hiddenItems = hiddenItems + ", " + item;
                } else {
                    hiddenItems = item;
                }
                parsedHidden = parsePatternList(hiddenItems);
                invalidateCache();
                if (ctx != null) {
                    ctx.setPluginConfig("Ground Items", "hiddenItems", hiddenItems);
                    ctx.sendClientMessage("Added to hidden ground items: " + item);
                }
            } else if (ctx != null) {
                ctx.sendClientMessage("Already hidden: " + item);
            }
        } else if (ctx != null) {
            ctx.sendClientMessage("Usage: ::hide <item name or pattern>");
        }
        return true;
    }

    if ("unhide".equals(cmd)) {
        if (!item.isEmpty()) {
            hiddenItems = removePattern(hiddenItems, item);
            parsedHidden = parsePatternList(hiddenItems);
            invalidateCache();
            if (ctx != null) {
                ctx.setPluginConfig("Ground Items", "hiddenItems", hiddenItems);
                ctx.sendClientMessage("Removed from hidden ground items: " + item);
            }
        }
        return true;
    }

    if ("grounditems".equals(cmd) || "gi".equals(cmd)) {
        if (ctx != null) {
            ctx.sendClientMessage("Ground Items Config: [Highlighted: " + highlightedItems + "]");
            ctx.sendClientMessage("Hidden: [" + hiddenItems + "]");
            ctx.sendClientMessage("Tiers: Low=" + lowValueThreshold + "gp, Med=" + mediumValueThreshold + "gp, High=" + highValueThreshold + "gp, Insane=" + insaneValueThreshold + "gp");
        }
        return true;
    }

    return false;
}
