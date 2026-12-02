// @id menu-entry-swapper
// @name Menu Entry Swapper
// @type plugin
// @version 1.0.0
// @minApi 1.0.0
// @author 2006Scape
// @desc Swaps default left-click actions for Bank, Pickpocket, Trade, and custom rules.
// @defaultEnabled true
// @command swap, swapper
// @config swapBank|Swap Bank|bool|true
// @config swapTrade|Swap Trade|bool|true
// @config swapPickpocket|Swap Pickpocket|bool|true
// @config swapTravel|Swap Travel|bool|true
// @config customRules|Custom Rules|string|

boolean swapBank = true;
boolean swapTrade = true;
boolean swapPickpocket = true;
boolean swapTravel = true;
String customRules = "";

boolean toBool(Object val) {
    if (val == null) {
        return false;
    }
    return "true".equalsIgnoreCase(val + "");
}

void onStart(PluginContext c) {
    ctx = c;
}

void onConfigChanged(String key, Object value) {
    if ("swapBank".equals(key)) {
        swapBank = toBool(value);
    } else if ("swapTrade".equals(key)) {
        swapTrade = toBool(value);
    } else if ("swapPickpocket".equals(key)) {
        swapPickpocket = toBool(value);
    } else if ("swapTravel".equals(key)) {
        swapTravel = toBool(value);
    } else if ("customRules".equals(key)) {
        if (value == null) {
            customRules = "";
        } else {
            customRules = value + "";
        }
    }
}

boolean promoteEntry(List entries, String action, String target) {
    int foundIdx = -1;
    int i = 0;
    int size = entries.size();
    while (i < size && foundIdx == -1) {
        MenuEntry e = entries.get(i);
        if (e.matches(action, target)) {
            foundIdx = i;
        }
        i++;
    }
    if (foundIdx != -1 && foundIdx != size - 1) {
        MenuEntry targetEntry = entries.remove(foundIdx);
        entries.add(targetEntry);
        return true;
    }
    return false;
}

void onPreMenuRender(PluginContext c, List entries) {
    if (entries == null || entries.size() <= 1) {
        return;
    }

    if (customRules != null && !customRules.trim().isEmpty()) {
        List rules = customRules.split(",");
        int i = 0;
        while (i < rules.size()) {
            String rule = (rules.get(i) + "").trim();
            List parts = rule.split(":");
            if (parts.size() >= 2) {
                String action = (parts.get(0) + "").trim();
                String target = (parts.get(1) + "").trim();
                if (promoteEntry(entries, action, target)) {
                    return;
                }
            }
            i++;
        }
    }

    if (swapBank) {
        if (promoteEntry(entries, "Bank", "*") || promoteEntry(entries, "Open", "Bank")) {
            return;
        }
    }

    if (swapPickpocket) {
        if (promoteEntry(entries, "Pickpocket", "*")) {
            return;
        }
    }

    if (swapTrade) {
        if (promoteEntry(entries, "Trade", "*")) {
            return;
        }
    }

    if (swapTravel) {
        if (promoteEntry(entries, "Pay-fare", "*")
                || promoteEntry(entries, "Travel", "*")
                || promoteEntry(entries, "Charter", "*")
                || promoteEntry(entries, "Teleport", "*")) {
            return;
        }
    }
}

boolean onCommand(String command, String args) {
    if ("swap".equalsIgnoreCase(command) || "swapper".equalsIgnoreCase(command)) {
        String cleanArgs = "";
        if (args != null) {
            cleanArgs = args.trim();
        }
        String lower = cleanArgs.toLowerCase();
        if (lower.startsWith("add ")) {
            String newRule = cleanArgs.substring(4).trim();
            if (!newRule.isEmpty()) {
                if (customRules != null && !customRules.isEmpty()) {
                    customRules = customRules + "," + newRule;
                } else {
                    customRules = newRule;
                }
                if (ctx != null) {
                    ctx.sendClientMessage("Added swap rule: " + newRule);
                }
            }
            return true;
        } else if ("clear".equals(lower)) {
            customRules = "";
            if (ctx != null) {
                ctx.sendClientMessage("Custom swap rules cleared.");
            }
            return true;
        } else {
            if (ctx != null) {
                ctx.sendClientMessage("Menu Swapper Rules: " + customRules);
                ctx.sendClientMessage("Usage: ::swap add <Action>:<Target> or ::swap clear");
            }
            return true;
        }
    }
    return false;
}
