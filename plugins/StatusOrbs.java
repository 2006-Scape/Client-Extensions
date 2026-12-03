// @id status-orbs
// @name Status Orbs
// @type plugin
// @version 1.0.4
// @minApi 1.0.0
// @author 2006Scape
// @desc Displays OSRS-style Hitpoints, Prayer, Run Energy, and Special Attack orbs around the minimap.
// @defaultEnabled true
// @config showHitpoints|Hitpoints Orb|bool|true
// @config showPrayer|Prayer Orb|bool|true
// @config showRun|Run Energy Orb|bool|true
// @config showSpecial|Special Attack Orb|bool|true
// @config showIcons|Show Orb Icons|bool|true

boolean showHitpoints = true;
boolean showPrayer = true;
boolean showRun = true;
boolean showSpecial = true;
boolean showIcons = true;

int ORB_RADIUS = 10;
int BADGE_WIDTH = 23;
int BADGE_HEIGHT = 16;

// Left-side orbs hugging the outer minimap bezel (avoiding minimap terrain)
int HP_CX = 23;
int HP_CY = 49;

int PRAYER_CX = 21;
int PRAYER_CY = 83;

int RUN_CX = 31;
int RUN_CY = 123;

// Bottom-right orb hugging the outer minimap bezel
int SPEC_CX = 142;
int SPEC_CY = 123;

int SKILL_HITPOINTS = 3;
int SKILL_PRAYER = 5;

int TAB_COMBAT = 0;
int TAB_STATS = 1;
int TAB_PRAYER = 5;

String HEART_ICON = "0110001100,1111011110,1111111110,1111111110,1111111110,0111111100,0011111000,0001110000,0000100000";
String PRAYER_ICON = "0000100000,0000100000,0001110000,0011111000,1111111110,0011111000,0001110000,0000100000,0000100000";
String RUN_ICON = "0001110000,0001110000,0011100000,0011110000,0011111100,0111111110,0111001111,0000001111";
String SPEC_ICON = "1100000011,1110000111,0111001110,0011111100,0001111000,0011111100,0111001110,1100000011,1000000001";

void onConfigChanged(String key, Object value) {
    if ("showHitpoints".equals(key)) {
        showHitpoints = Boolean.TRUE.equals(value);
    } else if ("showPrayer".equals(key)) {
        showPrayer = Boolean.TRUE.equals(value);
    } else if ("showRun".equals(key)) {
        showRun = Boolean.TRUE.equals(value);
    } else if ("showSpecial".equals(key)) {
        showSpecial = Boolean.TRUE.equals(value);
    } else if ("showIcons".equals(key)) {
        showIcons = Boolean.TRUE.equals(value);
    }
}

int getLevelColor(int pct) {
    if (pct >= 75) return 0x00ff00;
    if (pct >= 50) return 0xffff00;
    if (pct >= 25) return 0xff8000;
    return 0xff0000;
}

void drawOrb(
    PluginGraphics g,
    int cx,
    int cy,
    boolean badgeOnLeft,
    int current,
    int max,
    int fillColor,
    boolean activeGlow,
    String iconRows,
    int iconColor
) {
    int badgeX = 0;
    int textX = 0;
    if (badgeOnLeft) {
        badgeX = (cx - ORB_RADIUS) - (BADGE_WIDTH - 5);
        if (badgeX < 0) badgeX = 0;
        textX = badgeX + 9;
    } else {
        badgeX = (cx + ORB_RADIUS) - 5;
        if (badgeX + BADGE_WIDTH > 172) badgeX = 172 - BADGE_WIDTH;
        textX = (badgeX + BADGE_WIDTH) - 9;
    }
    int badgeY = cy - (BADGE_HEIGHT / 2);

    // OSRS-style stone pill badge behind the orb side
    g.fillRect(badgeX + 1, badgeY + 1, BADGE_WIDTH - 2, BADGE_HEIGHT - 2, 0x453e34, 240);
    g.drawHorizontalLine(badgeX + 1, badgeY, BADGE_WIDTH - 2, 0x16130f);
    g.drawHorizontalLine(badgeX + 1, badgeY + BADGE_HEIGHT - 1, BADGE_WIDTH - 2, 0x16130f);
    g.drawVerticalLine(badgeX, badgeY + 1, BADGE_HEIGHT - 2, 0x16130f);
    g.drawVerticalLine(badgeX + BADGE_WIDTH - 1, badgeY + 1, BADGE_HEIGHT - 2, 0x16130f);
    g.drawHorizontalLine(badgeX + 2, badgeY + 1, BADGE_WIDTH - 4, 0x736958);
    g.drawHorizontalLine(badgeX + 2, badgeY + BADGE_HEIGHT - 2, BADGE_WIDTH - 4, 0x2b261f);

    int safeMax = Math.max(1, max);
    int safeCur = Math.max(0, current);
    int pct = (safeCur * 100) / safeMax;
    if (pct > 100) pct = 100;
    int fillHeight = (safeCur * (ORB_RADIUS * 2)) / safeMax;
    if (fillHeight > ORB_RADIUS * 2) fillHeight = ORB_RADIUS * 2;
    int fillStartY = (cy + ORB_RADIUS) - fillHeight;

    int rimColor = 0x7a705f;
    if (activeGlow) rimColor = 0xe8d07c;

    // Outer dark ring, stone bezel ring, inner dark background, clipped liquid fill
    g.drawCircle(cx, cy, ORB_RADIUS + 2, 0x16130f);
    g.drawCircle(cx, cy, ORB_RADIUS + 1, rimColor);
    g.fillCircle(cx, cy, ORB_RADIUS, 0x151310);
    if (safeCur > 0 && fillHeight > 0) {
        g.fillCircleClippedY(cx, cy, ORB_RADIUS, fillStartY, fillColor);
    }

    // Subtle glossy highlight
    g.drawPixel(cx - 5, cy - 5, 0xeeeae2);
    g.drawPixel(cx - 4, cy - 6, 0xcbc4b8);

    // Centered 10px icon
    if (showIcons && iconRows != null) {
        g.drawMonoBitmap(cx - 5, cy - 4, iconRows, iconColor, true);
    }

    // Numeric value inside the badge
    int textY = badgeY + 12;
    g.drawCenteredStringShadow("" + safeCur, textX, textY, getLevelColor(pct));
}

void onRenderMinimap(PluginContext ctx, PluginGraphics g) {
    if (!ctx.isLoggedIn()) return;

    if (showHitpoints) {
        drawOrb(g, HP_CX, HP_CY, true, ctx.getSkillLevel(SKILL_HITPOINTS), ctx.getSkillMaxLevel(SKILL_HITPOINTS), 0x8d1414, false, HEART_ICON, 0xe82a2a);
    }

    if (showPrayer) {
        boolean prayerActive = ctx.isAnyPrayerActive();
        int fillColor = 0x2286aa;
        if (prayerActive) fillColor = 0x36c0ec;
        drawOrb(g, PRAYER_CX, PRAYER_CY, true, ctx.getSkillLevel(SKILL_PRAYER), ctx.getSkillMaxLevel(SKILL_PRAYER), fillColor, prayerActive, PRAYER_ICON, 0xf6faff);
    }

    if (showRun) {
        int energy = Math.max(0, Math.min(100, ctx.getEnergy()));
        boolean running = ctx.isRunEnabled();
        int fillColor = 0xa07018;
        if (running) fillColor = 0xd8a024;
        drawOrb(g, RUN_CX, RUN_CY, true, energy, 100, fillColor, running, RUN_ICON, 0xf6d44e);
    }

    if (showSpecial) {
        int spec = Math.max(0, Math.min(100, ctx.getSpecialEnergy()));
        boolean specActive = ctx.isSpecialAttackActive();
        int fillColor = 0x228890;
        if (specActive) fillColor = 0x34bcc8;
        drawOrb(g, SPEC_CX, SPEC_CY, false, spec, 100, fillColor, specActive, SPEC_ICON, 0xeaf2f6);
    }
}

boolean hitTest(int localX, int localY, int cx, int cy, boolean badgeOnLeft) {
    int badgeX = 0;
    if (badgeOnLeft) {
        badgeX = (cx - ORB_RADIUS) - (BADGE_WIDTH - 5);
        if (badgeX < 0) badgeX = 0;
    } else {
        badgeX = (cx + ORB_RADIUS) - 5;
        if (badgeX + BADGE_WIDTH > 172) badgeX = 172 - BADGE_WIDTH;
    }
    int left = Math.min(badgeX, (cx - ORB_RADIUS) - 2);
    int right = Math.max(badgeX + BADGE_WIDTH, (cx + ORB_RADIUS) + 2);
    int top = (cy - ORB_RADIUS) - 2;
    int bottom = (cy + ORB_RADIUS) + 2;
    return localX >= left && localX <= right && localY >= top && localY <= bottom;
}

boolean onMinimapClick(PluginContext ctx, int localX, int localY) {
    if (!ctx.isLoggedIn()) return false;

    if (showHitpoints && hitTest(localX, localY, HP_CX, HP_CY, true)) {
        ctx.setTab(TAB_STATS);
        return true;
    }

    if (showPrayer && hitTest(localX, localY, PRAYER_CX, PRAYER_CY, true)) {
        ctx.setTab(TAB_PRAYER);
        return true;
    }

    if (showRun && hitTest(localX, localY, RUN_CX, RUN_CY, true)) {
        ctx.toggleRun();
        return true;
    }

    if (showSpecial && hitTest(localX, localY, SPEC_CX, SPEC_CY, false)) {
        if (!ctx.toggleSpecialAttack()) {
            ctx.setTab(TAB_COMBAT);
        }
        return true;
    }

    return false;
}
