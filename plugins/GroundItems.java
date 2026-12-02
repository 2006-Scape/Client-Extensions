// @id ground-items
// @name Ground Items
// @type plugin
// @version 1.0.1
// @minApi 1.0.0
// @author 2006Scape
// @desc RuneLite-style ground item labels, price tiers, lootbeams, and tile collapsing.
// @defaultEnabled true
// @command highlight, hl, unhighlight, unhl, hide, unhide, grounditems, gi
// @config showNames|Show Ground Items|bool|true
// @config highlightedItems|Highlighted Items|string|clue scroll*, *whip, rune *, dragon *, dark bow
// @config hiddenItems|Hidden Items|string|vial, empty vial, ashes, pot, jug, bucket, bones
// @config collapseEntries|Collapse Duplicates|bool|true
// @config showQuantities|Show Quantities|bool|true
// @config showValues|Show Values|bool|true
// @config showLootbeam|Show Lootbeams|bool|true
// @config deprioritizeHidden|Deprioritize Hidden|bool|true
// @config lowValueThreshold|Low Value (Green)|int|1000|0|1000000
// @config mediumValueThreshold|Medium Value (Cyan)|int|10000|0|10000000
// @config highValueThreshold|High Value (Gold)|int|100000|0|100000000
// @config insaneValueThreshold|Insane Value (Orange)|int|1000000|0|2000000000
// @config boxOpacity|Box Opacity|int|100|0|255
// @config textOpacity|Text Opacity|int|200|50|255

boolean showNames = true;
boolean showQuantities = true;
boolean showValues = true;
boolean collapseEntries = true;
boolean showLootbeam = true;
boolean deprioritizeHidden = true;

String highlightedItems = "clue scroll*, *whip, rune *, dragon *, dark bow";
String hiddenItems = "vial, empty vial, ashes, pot, jug, bucket, bones";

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

void invalidateCache() {
    cachedTiles = null;
}

List parsePatternList(String csv) {
    if (csv == null || csv.trim().isEmpty()) {
        return null;
    }
    List patterns = csv.split(",");
    int i = 0;
    while (i < patterns.size()) {
        String pat = (patterns.get(i) + "").trim().toLowerCase();
        patterns.set(i, pat);
        i++;
    }
    return patterns;
}

void refreshPatternCaches() {
    parsedHighlighted = parsePatternList(highlightedItems);
    parsedHidden = parsePatternList(hiddenItems);
}

boolean toBool(Object val) {
    if (val == null) {
        return false;
    }
    return "true".equalsIgnoreCase(val + "");
}

int toInt(Object val, int fallback) {
    if (val == null) {
        return fallback;
    }
    return val.intValue();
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
        if (value == null) {
            highlightedItems = "";
        } else {
            highlightedItems = value + "";
        }
        parsedHighlighted = parsePatternList(highlightedItems);
    } else if ("hiddenItems".equals(key)) {
        if (value == null) {
            hiddenItems = "";
        } else {
            hiddenItems = value + "";
        }
        parsedHidden = parsePatternList(hiddenItems);
    } else if ("collapseEntries".equals(key)) {
        collapseEntries = toBool(value);
    } else if ("showQuantities".equals(key)) {
        showQuantities = toBool(value);
    } else if ("showValues".equals(key)) {
        showValues = toBool(value);
    } else if ("showLootbeam".equals(key)) {
        showLootbeam = toBool(value);
    } else if ("deprioritizeHidden".equals(key)) {
        deprioritizeHidden = toBool(value);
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
    if (text == null || patterns == null || patterns.isEmpty()) {
        return false;
    }
    String cleanText = text.trim().toLowerCase();
    int i = 0;
    while (i < patterns.size()) {
        String pat = patterns.get(i) + "";
        if (!pat.isEmpty() && matchesWildcard(cleanText, pat)) {
            return true;
        }
        i++;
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
    String out = "";
    int len = s.length();
    int i = 0;
    while (i < len) {
        if (i > 0) {
            int rem = len - i;
            int q = Math.floor(rem / 3).intValue();
            if (q * 3 == rem) {
                out = out + ",";
            }
        }
        out = out + s.substring(i, i + 1);
        i++;
    }
    return out;
}

String formatQuantity(int amount) {
    if (amount >= 10000000) {
        return Math.floor(amount / 1000000).intValue() + "m";
    }
    if (amount >= 100000) {
        return Math.floor(amount / 1000).intValue() + "k";
    }
    if (amount >= 1000) {
        return formatWithCommas(amount);
    }
    return amount + "";
}

String formatValue(long value) {
    if (value >= 10000000) {
        return Math.floor(value / 1000000).intValue() + "M gp";
    }
    if (value >= 1000000) {
        int tenths = Math.floor(value / 100000).intValue();
        int whole = Math.floor(tenths / 10).intValue();
        int frac = tenths - (whole * 10);
        return whole + "." + frac + "M gp";
    }
    if (value >= 1000) {
        return Math.floor(value / 1000).intValue() + "k gp";
    }
    return value + " gp";
}

String buildItemLabel(Map item) {
    String label = item.get("name") + "";
    int amount = item.get("amount").intValue();
    long totalValue = item.get("totalValue").longValue();
    if (showQuantities && amount > 1) {
        label = label + " (" + formatQuantity(amount) + ")";
    }
    if (showValues && totalValue > 0) {
        label = label + " [" + formatValue(totalValue) + "]";
    }
    return label;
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
    int i = 1;
    while (i < n) {
        Map key = items.get(i);
        int j = i - 1;
        boolean moving = true;
        while (j >= 0 && moving) {
            Map cur = items.get(j);
            if (!shouldComeBefore(cur, key)) {
                items.set(j + 1, cur);
                j--;
            } else {
                moving = false;
            }
        }
        items.set(j + 1, key);
        i++;
    }
}

void rebuildGroundItemsCache(PluginContext c) {
    if (!showNames || c == null || !c.isLoggedIn()) {
        cachedTiles = null;
        return;
    }

    List rawItems = c.getGroundItems(20);
    if (rawItems == null || rawItems.isEmpty()) {
        cachedTiles = c.createList();
        return;
    }

    List tileKeys = c.createList();
    Map tileItemsMap = c.createMap();
    Map tileXMap = c.createMap();
    Map tileYMap = c.createMap();

    int idx = 0;
    while (idx < rawItems.size()) {
        PluginContext.GroundItemWrapper raw = rawItems.get(idx);
        if (raw.getDistance() <= 20 && !isItemHidden(raw.name)) {
            boolean isHl = isItemHighlighted(raw.name);
            int color = getItemColor(raw.totalValue, isHl);
            String tileKey = raw.worldX + "," + raw.worldY;

            List list = tileItemsMap.get(tileKey);
            if (list == null) {
                list = c.createList();
                tileItemsMap.put(tileKey, list);
                tileKeys.add(tileKey);
                tileXMap.put(tileKey, raw.worldX);
                tileYMap.put(tileKey, raw.worldY);
            }

            boolean collapsed = false;
            if (collapseEntries) {
                int j = 0;
                while (j < list.size() && !collapsed) {
                    Map existing = list.get(j);
                    if (existing.get("id").intValue() == raw.id) {
                        int newAmount = existing.get("amount").intValue() + raw.amount;
                        long singleVal = existing.get("singleValue").longValue();
                        long newTotal = singleVal * newAmount;
                        existing.put("amount", newAmount);
                        existing.put("totalValue", newTotal);
                        existing.put("color", getItemColor(newTotal, toBool(existing.get("isHighlighted"))));
                        collapsed = true;
                    }
                    j++;
                }
            }

            if (!collapsed) {
                Map entry = c.createMap();
                entry.put("id", raw.id);
                entry.put("name", raw.name);
                entry.put("amount", raw.amount);
                entry.put("singleValue", raw.value);
                entry.put("totalValue", raw.totalValue);
                entry.put("isHighlighted", isHl);
                entry.put("color", color);
                list.add(entry);
            }
        }
        idx++;
    }

    List builtTiles = c.createList();
    int t = 0;
    while (t < tileKeys.size()) {
        String tileKey = tileKeys.get(t) + "";
        List itemsOnTile = tileItemsMap.get(tileKey);
        if (itemsOnTile != null && !itemsOnTile.isEmpty()) {
            sortTileItems(itemsOnTile);

            Map tileEntry = c.createMap();
            tileEntry.put("x", tileXMap.get(tileKey).intValue());
            tileEntry.put("y", tileYMap.get(tileKey).intValue());

            boolean hasBeam = false;
            int beamColor = 0;
            if (showLootbeam) {
                Map bestItem = itemsOnTile.get(itemsOnTile.size() - 1);
                if (toBool(bestItem.get("isHighlighted")) || bestItem.get("totalValue").longValue() >= highValueThreshold) {
                    hasBeam = true;
                    beamColor = bestItem.get("color").intValue();
                }
            }
            tileEntry.put("hasBeam", hasBeam);
            tileEntry.put("beamColor", beamColor);

            int rowIdx = 0;
            while (rowIdx < itemsOnTile.size()) {
                Map item = itemsOnTile.get(rowIdx);
                int color = item.get("color").intValue();
                long totalValue = item.get("totalValue").longValue();
                boolean isHl = toBool(item.get("isHighlighted"));

                item.put("label", buildItemLabel(item));
                item.put("textW", -1);
                if (isHl || totalValue >= insaneValueThreshold) {
                    item.put("borderColor", color);
                } else if (totalValue >= highValueThreshold) {
                    item.put("borderColor", 0x4a4338);
                } else {
                    item.put("borderColor", -1);
                }
                rowIdx++;
            }

            tileEntry.put("items", itemsOnTile);
            builtTiles.add(tileEntry);
        }
        t++;
    }
    cachedTiles = builtTiles;
}

void onGameTick(PluginContext c) {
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

    int t = 0;
    while (t < cachedTiles.size()) {
        Map tile = cachedTiles.get(t);
        int tileX = tile.get("x").intValue();
        int tileY = tile.get("y").intValue();

        if (toBool(tile.get("hasBeam"))) {
            g.drawLootbeam(tileX, tileY, tile.get("beamColor").intValue());
        }

        List screen = g.worldToScreenList(tileX, tileY, 20);
        if (screen != null) {
            int baseX = screen.get(0).intValue();
            int baseY = screen.get(1).intValue();
            List itemsOnTile = tile.get("items");

            int rowIdx = 0;
            while (rowIdx < itemsOnTile.size()) {
                Map item = itemsOnTile.get(rowIdx);
                int rowY = baseY - (rowIdx * 14);
                int color = item.get("color").intValue();
                int borderColor = item.get("borderColor").intValue();
                String label = item.get("label") + "";

                int textW = item.get("textW").intValue();
                if (textW < 0) {
                    textW = g.getTextWidth(label);
                    item.put("textW", textW);
                }

                int halfW = Math.floor(textW / 2).intValue();
                int boxX = baseX - halfW - 3;
                int boxY = rowY - 11;
                int boxW = textW + 6;
                int boxH = 13;

                if (boxOpacity > 0) {
                    g.fillRect(boxX, boxY, boxW, boxH, 0x000000, boxOpacity);
                }

                if (borderColor != -1) {
                    g.drawRect(boxX, boxY, boxW, boxH, borderColor);
                }

                g.drawCenteredString(label, baseX, rowY - 1, color, textOpacity);
                rowIdx++;
            }
        }
        t++;
    }
}

void onPreMenuRender(PluginContext c, List entries) {
    if (!deprioritizeHidden || entries == null || entries.size() <= 1) {
        return;
    }

    int topIdx = entries.size() - 1;
    MenuEntry top = entries.get(topIdx);

    if ("Take".equalsIgnoreCase(top.getAction())) {
        String targetName = MenuEntry.stripColorTags(top.getTarget());
        if (isItemHidden(targetName)) {
            int walkIdx = -1;
            int i = 0;
            while (i < entries.size() && walkIdx == -1) {
                String clean = MenuEntry.stripColorTags(entries.get(i).getRawText()).toLowerCase();
                if (clean.startsWith("walk here") || clean.startsWith("walk")) {
                    walkIdx = i;
                }
                i++;
            }
            if (walkIdx != -1 && walkIdx != topIdx) {
                MenuEntry walk = entries.remove(walkIdx);
                entries.add(walk);
            }
        }
    }
}

String removePattern(String csv, String target) {
    if (csv == null || target == null) {
        return csv;
    }
    List parts = csv.split(",");
    String out = "";
    String cleanTarget = target.trim();
    int i = 0;
    while (i < parts.size()) {
        String trimmed = (parts.get(i) + "").trim();
        if (!trimmed.equalsIgnoreCase(cleanTarget) && !trimmed.isEmpty()) {
            if (!out.isEmpty()) {
                out = out + ", ";
            }
            out = out + trimmed;
        }
        i++;
    }
    return out;
}

boolean onCommand(String command, String args) {
    String cmd = command.toLowerCase();
    String item = "";
    if (args != null) {
        item = args.trim();
    }

    if ("highlight".equals(cmd) || "hl".equals(cmd)) {
        if (!item.isEmpty()) {
            if (highlightedItems != null && !highlightedItems.isEmpty()) {
                highlightedItems = highlightedItems + ", " + item;
            } else {
                highlightedItems = item;
            }
            parsedHighlighted = parsePatternList(highlightedItems);
            invalidateCache();
            if (ctx != null) {
                ctx.sendClientMessage("Added to ground item highlights: " + item);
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
                ctx.sendClientMessage("Removed from ground item highlights: " + item);
            }
        }
        return true;
    }

    if ("hide".equals(cmd)) {
        if (!item.isEmpty()) {
            if (hiddenItems != null && !hiddenItems.isEmpty()) {
                hiddenItems = hiddenItems + ", " + item;
            } else {
                hiddenItems = item;
            }
            parsedHidden = parsePatternList(hiddenItems);
            invalidateCache();
            if (ctx != null) {
                ctx.sendClientMessage("Added to hidden ground items: " + item);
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
