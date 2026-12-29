// @id menu-entry-swapper
// @name Menu Entry Swapper
// @type plugin
// @category Utility
// @version 1.8.2
// @minApi 1.0.0
// @author 2006Scape
// @desc Swaps default left-click actions for Bank, Pickpocket, Trade, Travel, Teleport, and custom rules.
// @defaultEnabled true
// @command swap, swapper
// @config swapBank|Swap Bank|bool|true|section:NPC & Object Swaps|desc:Make Bank the default left-click option on bankers and booths.
// @config swapTrade|Swap Trade|bool|true|section:NPC & Object Swaps|desc:Make Trade the default left-click option on shopkeepers.
// @config swapPickpocket|Swap Pickpocket|bool|true|section:NPC & Object Swaps|desc:Make Pickpocket the default left-click option on pickpocketable NPCs.
// @config pickpocketMinHp|Pickpocket Safe HP|int|0|0|99|section:NPC & Object Swaps|desc:Disable Pickpocket swap when HP is at or below this value (0 = off).
// @config swapTravel|Swap Travel|bool|true|section:NPC & Object Swaps|desc:Make Travel/Pay-fare the default left-click on charter and ferry NPCs.
// @config swapCollect|Swap Collect|bool|true|section:NPC & Object Swaps|desc:Make Collect the default left-click option when available.
// @config swapPay|Swap Pay|bool|true|section:NPC & Object Swaps|desc:Make Pay the default left-click option on farming/toll NPCs.
// @config swapAttack|Swap Attack|bool|false|section:NPC & Object Swaps|desc:Prioritize Attack over Talk-to on applicable NPCs.
// @config swapCheck|Swap Check|bool|false|section:NPC & Object Swaps|desc:Make Check the default left-click option when available.
// @config swapReset|Swap Reset|bool|false|section:NPC & Object Swaps|desc:Make Reset the default left-click option on traps and objects.
// @config swapClimb|Swap Climb|choice|Off|Off,Climb-up,Climb-down|section:NPC & Object Swaps|desc:Choose default left-click action on ladders and stairs.|tips:Keep default climb behavior;Prioritize Climb-up on ladders and stairs;Prioritize Climb-down on ladders and stairs
// @config swapTeleport|Swap Teleport|bool|false|section:Item Swaps|desc:Make Teleport the default left-click on teleport jewelry and items.
// @config swapBury|Swap Bury|bool|false|section:Item Swaps|desc:Prioritize Bury/Scatter on bones when swapping.
// @config swapEmpty|Swap Empty|bool|false|section:Item Swaps|desc:Make Empty the default left-click on fillable containers.
// @config swapWear|Swap Wear/Equip|bool|false|section:Item Swaps|desc:Make Wear/Wield the default left-click on equippable items.
// @config swapCast|Swap Cast|bool|false|section:Item Swaps|desc:Make Cast the default left-click option when available.
// @config shiftSwapDrop|Shift-Click Drop|bool|false|section:Modifier Clicks|desc:Hold Shift to swap inventory left-click to Drop.
// @config shiftWalkHere|Shift-Click Walk Here|bool|false|section:Modifier Clicks|desc:Hold Shift to force Walk here as the left-click action.
// @config ctrlWalkHere|Ctrl-Click Walk Here|bool|false|section:Modifier Clicks|desc:Hold Ctrl to force Walk here as the left-click action.
// @config altWalkHere|Alt-Click Walk Here|bool|false|section:Modifier Clicks|desc:Hold Alt to force Walk here as the left-click action.
// @config showRightClickSwap|Show Right-Click Swap Option|bool|false|section:Custom Rules|desc:Add quick Swap Left-Click entries to right-click menus.
// @config rightClickScope|Right-Click Swap Scope|choice|Target|Target,Any (*)|section:Custom Rules|desc:Scope for rules added via the right-click menu.|tips:Apply swap only to this specific NPC/object/item;Apply swap globally to any target with that option
// @config customRules|Custom Rules|string||section:Custom Rules|desc:Comma-separated custom swap rules (format: option:target).

boolean swapBank = true;
boolean swapTrade = true;
boolean swapPickpocket = true;
boolean swapTravel = true;
boolean swapTeleport = false;
boolean swapCollect = true;
boolean swapPay = true;
boolean swapBury = false;
boolean swapEmpty = false;
boolean swapWear = false;
boolean swapAttack = false;
boolean swapCast = false;
boolean swapCheck = false;
boolean swapReset = false;
String swapClimb = "Off";
int pickpocketMinHp = 0;
boolean shiftSwapDrop = false;
boolean shiftWalkHere = false;
boolean ctrlWalkHere = false;
boolean altWalkHere = false;
boolean showRightClickSwap = false;
String rightClickScope = "Target";
int SYNTH_SWAP_ACTION_ID = 1999;
int SYNTH_REMOVE_ACTION_ID = 1998;
String pendingSwapRule = "";
String pendingRemoveRule = "";
String customRules = "";
List parsedRuleActions = new ArrayList();
List parsedRuleTargets = new ArrayList();
List parsedRuleStrings = new ArrayList();

void rebuildRuleCache() {
    parsedRuleActions = new ArrayList();
    parsedRuleTargets = new ArrayList();
    parsedRuleStrings = new ArrayList();
    if (customRules == null || customRules.trim().isEmpty()) {
        return;
    }
    for (Object ruleObj : customRules.split(",")) {
        String rule = (ruleObj + "").trim();
        if (rule.isEmpty()) continue;
        parsedRuleStrings.add(rule);
        List parts = rule.split(":");
        if (parts.size() >= 2) {
            String action = (parts[0] + "").trim();
            String target = (parts[1] + "").trim();
            if (!action.isEmpty() && !target.isEmpty()) {
                parsedRuleActions.add(action);
                parsedRuleTargets.add(target);
            }
        }
    }
}

boolean toBool(Object val) {
    return val != null && "true".equalsIgnoreCase(val + "");
}

void onStart(PluginContext c) {
    ctx = c;
    rebuildRuleCache();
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
    } else if ("swapTeleport".equals(key)) {
        swapTeleport = toBool(value);
    } else if ("swapCollect".equals(key)) {
        swapCollect = toBool(value);
    } else if ("swapPay".equals(key)) {
        swapPay = toBool(value);
    } else if ("swapBury".equals(key)) {
        swapBury = toBool(value);
    } else if ("swapEmpty".equals(key)) {
        swapEmpty = toBool(value);
    } else if ("swapWear".equals(key)) {
        swapWear = toBool(value);
    } else if ("swapAttack".equals(key)) {
        swapAttack = toBool(value);
    } else if ("swapCast".equals(key)) {
        swapCast = toBool(value);
    } else if ("swapCheck".equals(key)) {
        swapCheck = toBool(value);
    } else if ("swapReset".equals(key)) {
        swapReset = toBool(value);
    } else if ("swapClimb".equals(key)) {
        swapClimb = value == null ? "Off" : value + "";
    } else if ("pickpocketMinHp".equals(key)) {
        pickpocketMinHp = value == null ? 0 : Math.max(0, Math.min(99, value.intValue()));
    } else if ("shiftSwapDrop".equals(key)) {
        shiftSwapDrop = toBool(value);
    } else if ("shiftWalkHere".equals(key)) {
        shiftWalkHere = toBool(value);
    } else if ("ctrlWalkHere".equals(key)) {
        ctrlWalkHere = toBool(value);
    } else if ("altWalkHere".equals(key)) {
        altWalkHere = toBool(value);
    } else if ("showRightClickSwap".equals(key)) {
        showRightClickSwap = toBool(value);
    } else if ("rightClickScope".equals(key)) {
        rightClickScope = value == null ? "Target" : value + "";
    } else if ("customRules".equals(key)) {
        customRules = value == null ? "" : value + "";
        rebuildRuleCache();
    }
}

boolean promoteEntry(List entries, String action, String target) {
    int foundIdx = -1;
    int size = entries.size();
    for (int i = 0; i < size; i++) {
        MenuEntry e = entries[i];
        if (e != null && e.matches(action, target)) {
            foundIdx = i;
            break;
        }
    }
    if (foundIdx != -1 && foundIdx != size - 1) {
        MenuEntry targetEntry = entries.remove(foundIdx);
        entries.add(targetEntry);
        return true;
    }
    return false;
}

List getRuleList() {
    List rules = new ArrayList();
    if (customRules == null || customRules.trim().isEmpty()) {
        return rules;
    }
    for (Object ruleObj : customRules.split(",")) {
        String r = (ruleObj + "").trim();
        if (!r.isEmpty()) {
            rules.add(r);
        }
    }
    return rules;
}

String joinRules(List rules) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < rules.size(); i++) {
        if (i > 0) sb.append(",");
        sb.append(rules[i] + "");
    }
    return sb.toString();
}

String stripCombatLevel(String target) {
    if (target == null) return "";
    String t = target.trim();
    int idx = t.indexOf("(level-");
    if (idx > 0) {
        return t.substring(0, idx).trim();
    }
    return t;
}

String getPresetConflict(String rule) {
    if (rule == null) return "";
    List parts = rule.split(":");
    if (parts.size() < 1) return "";
    String act = (parts[0] + "").trim().toLowerCase();
    if (swapBank && ("bank".equals(act) || "open".equals(act))) return "swapBank";
    if (swapPickpocket && "pickpocket".equals(act)) return "swapPickpocket";
    if (swapTrade && "trade".equals(act)) return "swapTrade";
    if (swapCollect && "collect".equals(act)) return "swapCollect";
    if (swapPay && "pay".equals(act)) return "swapPay";
    if (swapBury && "bury".equals(act)) return "swapBury";
    if (swapEmpty && "empty".equals(act)) return "swapEmpty";
    if (swapWear && ("wear".equals(act) || "equip".equals(act) || "wield".equals(act))) return "swapWear";
    if (swapAttack && "attack".equals(act)) return "swapAttack";
    if (swapCast && "cast".equals(act)) return "swapCast";
    if (swapCheck && "check".equals(act)) return "swapCheck";
    if (swapReset && "reset".equals(act)) return "swapReset";
    if (!"Off".equals(swapClimb) && swapClimb.equalsIgnoreCase(act)) return "swapClimb";
    if (swapTravel && ("pay-fare".equals(act) || "travel".equals(act) || "charter".equals(act))) return "swapTravel";
    if (swapTeleport && "teleport".equals(act)) return "swapTeleport";
    return "";
}

void onPreMenuRender(PluginContext c, List entries) {
    if (entries == null || entries.size() <= 1) return;

    if (ctrlWalkHere && c != null && c.isCtrlDown()) {
        if (promoteEntry(entries, "Walk here", "*")) return;
    }

    if (altWalkHere && c != null && c.isAltDown()) {
        if (promoteEntry(entries, "Walk here", "*")) return;
    }

    if (shiftSwapDrop && c != null && c.isShiftDown()) {
        if (promoteEntry(entries, "Drop", "*")) return;
    }

    if (shiftWalkHere && c != null && c.isShiftDown()) {
        if (promoteEntry(entries, "Walk here", "*")) return;
    }

    if (parsedRuleActions != null && !parsedRuleActions.isEmpty()) {
        int ruleCount = parsedRuleActions.size();
        for (int ri = 0; ri < ruleCount; ri++) {
            String action = parsedRuleActions[ri] + "";
            String target = parsedRuleTargets[ri] + "";
            if (promoteEntry(entries, action, target)) return;
        }
    }

    if (swapBank) {
        if (promoteEntry(entries, "Bank", "*") || promoteEntry(entries, "Open", "Bank")) {
            return;
        }
    }

    if (swapPickpocket) {
        boolean safeHp = true;
        if (pickpocketMinHp > 0 && c != null && c.isLoggedIn()) {
            int hp = c.getPlayerHp();
            if (hp > 0 && hp <= pickpocketMinHp) {
                safeHp = false;
            }
        }
        if (safeHp && promoteEntry(entries, "Pickpocket", "*")) {
            return;
        }
    }

    if (swapTrade) {
        if (promoteEntry(entries, "Trade", "*")) {
            return;
        }
    }

    if (swapCollect) {
        if (promoteEntry(entries, "Collect", "*")) {
            return;
        }
    }

    if (swapPay) {
        if (promoteEntry(entries, "Pay", "*")) {
            return;
        }
    }

    if (swapBury) {
        if (promoteEntry(entries, "Bury", "*")) {
            return;
        }
    }

    if (swapEmpty) {
        if (promoteEntry(entries, "Empty", "*")) {
            return;
        }
    }

    if (swapWear) {
        if (promoteEntry(entries, "Wear", "*")
                || promoteEntry(entries, "Equip", "*")
                || promoteEntry(entries, "Wield", "*")) {
            return;
        }
    }

    if (swapAttack) {
        if (promoteEntry(entries, "Attack", "*")) {
            return;
        }
    }

    if (swapCast) {
        if (promoteEntry(entries, "Cast", "*")) {
            return;
        }
    }

    if (swapCheck) {
        if (promoteEntry(entries, "Check", "*")) {
            return;
        }
    }

    if (swapReset) {
        if (promoteEntry(entries, "Reset", "*")) {
            return;
        }
    }

    if (!"Off".equals(swapClimb)) {
        if (promoteEntry(entries, swapClimb, "*")) {
            return;
        }
    }

    if (swapTravel) {
        if (promoteEntry(entries, "Pay-fare", "*")
                || promoteEntry(entries, "Travel", "*")
                || promoteEntry(entries, "Charter", "*")) {
            return;
        }
    }

    if (swapTeleport) {
        if (promoteEntry(entries, "Teleport", "*")) {
            return;
        }
    }

    if (showRightClickSwap && entries.size() >= 2) {
        MenuEntry top = entries[entries.size() - 1];
        if (top != null && top.getActionId() != SYNTH_SWAP_ACTION_ID && top.getActionId() != SYNTH_REMOVE_ACTION_ID) {
            String act = top.getAction();
            String tgt = stripCombatLevel(top.getTarget());
            if (act != null && !act.isEmpty() && !"Walk".equalsIgnoreCase(act) && !"Cancel".equalsIgnoreCase(act)) {
                String cleanTarget = "Any (*)".equals(rightClickScope) || tgt.isEmpty() ? "*" : tgt;
                String candidate = act + ":" + cleanTarget;
                boolean hasRule = false;
                for (Object r : parsedRuleStrings) {
                    if ((r + "").equalsIgnoreCase(candidate)) {
                        hasRule = true;
                        break;
                    }
                }
                if (hasRule) {
                    pendingRemoveRule = candidate;
                    entries.add(0, new MenuEntry("Remove swap: " + act + " " + cleanTarget, SYNTH_REMOVE_ACTION_ID, 0, 0, 0));
                } else {
                    pendingSwapRule = candidate;
                    entries.add(0, new MenuEntry("Swap left-click: " + act + " " + cleanTarget, SYNTH_SWAP_ACTION_ID, 0, 0, 0));
                }
            }
        }
    }
}

boolean onMenuAction(MenuEntry entry) {
    if (entry != null && entry.getActionId() == SYNTH_REMOVE_ACTION_ID) {
        if (pendingRemoveRule != null && !pendingRemoveRule.isEmpty()) {
            List rules = getRuleList();
            for (int i = rules.size() - 1; i >= 0; i--) {
                if ((rules[i] + "").equalsIgnoreCase(pendingRemoveRule)) {
                    rules.remove(i);
                }
            }
            customRules = joinRules(rules);
            rebuildRuleCache();
            if (ctx != null) {
                ctx.setPluginConfig("Menu Entry Swapper", "customRules", customRules);
                ctx.sendClientMessage("Removed swap rule: " + pendingRemoveRule);
            }
            pendingRemoveRule = "";
        }
        return false;
    }
    if (entry != null && entry.getActionId() == SYNTH_SWAP_ACTION_ID) {
        if (pendingSwapRule != null && !pendingSwapRule.isEmpty()) {
            List rules = getRuleList();
            boolean exists = false;
            for (Object r : rules) {
                if ((r + "").equalsIgnoreCase(pendingSwapRule)) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                rules.add(pendingSwapRule);
                customRules = joinRules(rules);
                rebuildRuleCache();
                if (ctx != null) {
                    ctx.setPluginConfig("Menu Entry Swapper", "customRules", customRules);
                    ctx.sendClientMessage("Saved swap rule: " + pendingSwapRule);
                }
            } else if (ctx != null) {
                ctx.sendClientMessage("Swap rule already exists: " + pendingSwapRule);
            }
            pendingSwapRule = "";
        }
        return false;
    }
    return true;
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
            List parts = newRule.split(":");
            if (parts.size() < 2 || (parts[0] + "").trim().isEmpty() || (parts[1] + "").trim().isEmpty()) {
                if (ctx != null) {
                    ctx.sendClientMessage("Invalid rule. Usage: ::swap add <Action>:<Target> (use * as wildcard)");
                }
                return true;
            }
            String normalized = (parts[0] + "").trim() + ":" + (parts[1] + "").trim();
            List rules = getRuleList();
            boolean exists = false;
            for (Object r : rules) {
                if ((r + "").equalsIgnoreCase(normalized)) {
                    exists = true;
                    break;
                }
            }
            if (exists) {
                if (ctx != null) {
                    ctx.sendClientMessage("Rule already exists: " + normalized);
                }
            } else {
                rules.add(normalized);
                customRules = joinRules(rules);
                rebuildRuleCache();
                if (ctx != null) {
                    ctx.setPluginConfig("Menu Entry Swapper", "customRules", customRules);
                    String conflict = getPresetConflict(normalized);
                    if (!conflict.isEmpty()) {
                        ctx.sendClientMessage("Added swap rule: " + normalized + " (note: overlaps enabled " + conflict + ")");
                    } else {
                        ctx.sendClientMessage("Added swap rule: " + normalized);
                    }
                }
            }
            return true;
        } else if (lower.startsWith("remove ") || lower.startsWith("del ")) {
            int sp = cleanArgs.indexOf(" ");
            String target = cleanArgs.substring(sp + 1).trim();
            List rules = getRuleList();
            int removeIdx = -1;
            int asNum = -1;
            try {
                asNum = Integer.parseInt(target);
            } catch (Exception ignored) {
            }
            if (asNum >= 1 && asNum <= rules.size()) {
                removeIdx = asNum - 1;
            } else {
                for (int i = 0; i < rules.size(); i++) {
                    if ((rules[i] + "").equalsIgnoreCase(target)) {
                        removeIdx = i;
                        break;
                    }
                }
            }
            if (removeIdx != -1) {
                String removed = rules.remove(removeIdx) + "";
                customRules = joinRules(rules);
                rebuildRuleCache();
                if (ctx != null) {
                    ctx.setPluginConfig("Menu Entry Swapper", "customRules", customRules);
                    ctx.sendClientMessage("Removed swap rule: " + removed);
                }
            } else if (ctx != null) {
                ctx.sendClientMessage("Rule not found: " + target);
            }
            return true;
        } else if ("list".equals(lower)) {
            List rules = getRuleList();
            if (ctx != null) {
                if (rules.isEmpty()) {
                    ctx.sendClientMessage("No custom swap rules.");
                } else {
                    ctx.sendClientMessage("Custom Swap Rules:");
                    for (int i = 0; i < rules.size(); i++) {
                        String ruleStr = rules[i] + "";
                        String conflict = getPresetConflict(ruleStr);
                        if (!conflict.isEmpty()) {
                            ctx.sendClientMessage("  " + (i + 1) + ". " + ruleStr + " [conflicts with " + conflict + "]");
                        } else {
                            ctx.sendClientMessage("  " + (i + 1) + ". " + ruleStr);
                        }
                    }
                }
            }
            return true;
        } else if ("clear".equals(lower)) {
            customRules = "";
            rebuildRuleCache();
            if (ctx != null) {
                ctx.setPluginConfig("Menu Entry Swapper", "customRules", customRules);
                ctx.sendClientMessage("Custom swap rules cleared.");
            }
            return true;
        } else {
            if (ctx != null) {
                ctx.sendClientMessage("Menu Swapper Rules: " + (customRules.isEmpty() ? "(none)" : customRules));
                ctx.sendClientMessage("Usage: ::swap add <Action>:<Target> | list | remove <#|rule> | clear");
            }
            return true;
        }
    }
    return false;
}
