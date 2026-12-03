// @id status-orbs
// @name Status Orbs
// @type plugin
// @version 1.0.0
// @minApi 1.0.0
// @author 2006Scape
// @desc Displays Hitpoints, Prayer, and Run Energy orbs beside the minimap.
// @defaultEnabled true
// @config showHitpoints|Hitpoints Orb|bool|true
// @config showPrayer|Prayer Orb|bool|true
// @config showRun|Run Energy Orb|bool|true
// @config showIcons|Show Orb Icons|bool|true

boolean showHitpoints = true;
boolean showPrayer = true;
boolean showRun = true;
boolean showIcons = true;

int ORB_X = 2;
int ORB_WIDTH = 44;
int ORB_HEIGHT = 24;
int ORB_RADIUS = 9;

int HP_ORB_Y = 39;
int PRAYER_ORB_Y = 72;
int RUN_ORB_Y = 105;

int SKILL_HITPOINTS = 3;
int SKILL_PRAYER = 5;

int TAB_STATS = 1;
int TAB_PRAYER = 5;

int[] HEART_ICON = new int[] { 0x66, 0xff, 0xff, 0xff, 0x7e, 0x3c, 0x18 };
int[] PRAYER_ICON = new int[] { 0x18, 0x18, 0xff, 0xff, 0x18, 0x18, 0x18 };
int[] RUN_ICON = new int[] { 0x1c, 0x38, 0x7e, 0x0c, 0x18, 0x30, 0x20 };

void onConfigChanged(String key, Object value) {
    if ("showHitpoints".equals(key)) {
        showHitpoints = Boolean.TRUE.equals(value);
    } else if ("showPrayer".equals(key)) {
        showPrayer = Boolean.TRUE.equals(value);
    } else if ("showRun".equals(key)) {
        showRun = Boolean.TRUE.equals(value);
    } else if ("showIcons".equals(key)) {
        showIcons = Boolean.TRUE.equals(value);
    }
}

int getLevelColor(float ratio) {
    if (ratio >= 0.75f) return 0x00ff00;
    if (ratio >= 0.50f) return 0xffff00;
    if (ratio >= 0.25f) return 0xff8000;
    return 0xff0000;
}

void drawOrb(PluginGraphics g, int orbY, int current, int max, int fillColor, boolean activeGlow, int[] iconRows) {
    // Dark stone pill backing
    g.fillRect(ORB_X + 1, orbY + 1, ORB_WIDTH - 2, ORB_HEIGHT - 2, 0x1b1712, 225);
    g.drawHorizontalLine(ORB_X + 1, orbY, ORB_WIDTH - 2, 0x0e0c09);
    g.drawHorizontalLine(ORB_X + 1, orbY + ORB_HEIGHT - 1, ORB_WIDTH - 2, 0x0e0c09);
    g.drawVerticalLine(ORB_X, orbY + 1, ORB_HEIGHT - 2, 0x0e0c09);
    g.drawVerticalLine(ORB_X + ORB_WIDTH - 1, orbY + 1, ORB_HEIGHT - 2, 0x0e0c09);
    g.drawHorizontalLine(ORB_X + 2, orbY + 1, ORB_WIDTH - 4, 0x564c3d);

    int cx = ORB_X + 11;
    int cy = orbY + (ORB_HEIGHT / 2);
    int safeMax = Math.max(1, max);
    int safeCur = Math.max(0, current);
    float ratio = Math.max(0f, Math.min(1f, (float) safeCur / (float) safeMax));
    int fillStartY = cy + ORB_RADIUS - Math.round(ratio * (ORB_RADIUS * 2));

    // Empty orb interior, clipped liquid fill, and rim
    g.fillCircle(cx, cy, ORB_RADIUS, 0x12100d);
    if (safeCur > 0) {
        g.fillCircleClippedY(cx, cy, ORB_RADIUS, fillStartY, fillColor);
    }
    g.drawCircle(cx, cy, ORB_RADIUS + 1, activeGlow ? 0xd8c37a : 0x6e6250);

    // Specular highlight
    g.drawPixel(cx - 4, cy - 5, 0xffffff);
    g.drawPixel(cx - 3, cy - 5, 0xd8d8d8);
    g.drawPixel(cx - 4, cy - 4, 0xd8d8d8);

    // Centered icon
    if (showIcons && iconRows != null) {
        g.drawMonoBitmap(cx - 4, cy - 3, iconRows, 8, 0xf6f2e9, true);
    }

    // Numeric readout
    g.drawCenteredStringShadow(Integer.toString(safeCur), ORB_X + 32, orbY + 16, getLevelColor(ratio));
}

void onRenderMinimap(PluginContext ctx, PluginGraphics g) {
    if (!ctx.isLoggedIn()) return;

    if (showHitpoints) {
        drawOrb(g, HP_ORB_Y, ctx.getSkillLevel(SKILL_HITPOINTS), ctx.getSkillMaxLevel(SKILL_HITPOINTS), 0xb82222, false, HEART_ICON);
    }

    if (showPrayer) {
        boolean prayerActive = ctx.isAnyPrayerActive();
        int fillColor = prayerActive ? 0x2fb6e0 : 0x1d7ea3;
        drawOrb(g, PRAYER_ORB_Y, ctx.getSkillLevel(SKILL_PRAYER), ctx.getSkillMaxLevel(SKILL_PRAYER), fillColor, prayerActive, PRAYER_ICON);
    }

    if (showRun) {
        int energy = Math.max(0, Math.min(100, ctx.getEnergy()));
        boolean running = ctx.isRunEnabled();
        int fillColor = running ? 0xd9a326 : 0x996d1e;
        drawOrb(g, RUN_ORB_Y, energy, 100, fillColor, running, RUN_ICON);
    }
}

boolean hitTest(int localX, int localY, int orbY) {
    return localX >= ORB_X && localX < ORB_X + ORB_WIDTH
        && localY >= orbY && localY < orbY + ORB_HEIGHT;
}

boolean onMinimapClick(PluginContext ctx, int localX, int localY) {
    if (!ctx.isLoggedIn()) return false;

    if (showHitpoints && hitTest(localX, localY, HP_ORB_Y)) {
        ctx.setTab(TAB_STATS);
        return true;
    }

    if (showPrayer && hitTest(localX, localY, PRAYER_ORB_Y)) {
        ctx.setTab(TAB_PRAYER);
        return true;
    }

    if (showRun && hitTest(localX, localY, RUN_ORB_Y)) {
        ctx.toggleRun();
        return true;
    }

    return false;
}
