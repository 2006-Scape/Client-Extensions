// @id status-orbs
// @name Status Orbs
// @type plugin
// @category Utility
// @version 1.7.2
// @minApi 1.0.0
// @author 2006Scape
// @desc Displays OSRS-style Hitpoints, Prayer, Run Energy, and Special Attack orbs around the minimap.
// @defaultEnabled true
// @config showHitpoints|Hitpoints Orb|bool|true|section:Orbs|desc:Show the Hitpoints status orb beside the minimap.
// @config showPrayer|Prayer Orb|bool|true|section:Orbs|desc:Show the Prayer points orb beside the minimap.
// @config showRun|Run Energy Orb|bool|true|section:Orbs|desc:Show the Run Energy orb beside the minimap (click to toggle run).
// @config showSpecial|Special Attack Orb|bool|true|section:Orbs|desc:Show the Special Attack energy orb beside the minimap.
// @config showIcons|Show Orb Icons|bool|true|section:Orbs|desc:Render skill icons inside each status orb.
// @config showRegenTimer|Show Regen Bars|bool|true|section:Timers & Alerts|desc:Show circular regeneration progress rings on HP and Special orbs.
// @config showRegenSeconds|Show Regen Seconds|bool|false|section:Timers & Alerts|desc:Display numeric seconds until the next HP or Special regen tick.
// @config lowAlertPercent|Low Stat Alert %|int|25|0|50|section:Timers & Alerts|desc:Highlight orbs when a stat drops below this percentage (0 = off).
// @config pulseAlert|Pulse Low/Poisoned HP Orb|bool|true|section:Timers & Alerts|desc:Pulse the Hitpoints orb when HP is low or you are poisoned.
// @config colorBlindMode|Color-Blind Friendly Palette|bool|false|section:Accessibility|desc:Use higher-contrast orb colors for better colorblind visibility.
// @config touchPadding|Touch Hit Padding (px)|int|4|0|10|section:Accessibility|desc:Extra clickable padding around orbs (useful on touchscreens).

boolean showHitpoints = true;
boolean showPrayer = true;
boolean showRun = true;
boolean showSpecial = true;
boolean showIcons = true;
boolean showRegenTimer = true;
boolean showRegenSeconds = false;
int lowAlertPercent = 25;
boolean pulseAlert = true;
boolean colorBlindMode = false;
int touchPadding = 4;
int hpRegenTicks = 0;
int specRegenTicks = 0;
int lastHpVal = -1;
int lastSpecVal = -1;
boolean wasLoggedIn = false;
boolean pulsePhase = false;

void resetRegenState() {
    hpRegenTicks = 0;
    specRegenTicks = 0;
    lastHpVal = -1;
    lastSpecVal = -1;
    pulsePhase = false;
}

void onLogout() {
    wasLoggedIn = false;
    resetRegenState();
}

void onDisconnect(PluginContext ctx) {
    wasLoggedIn = false;
    resetRegenState();
}

void onPlayerDeath(PluginContext ctx) {
    resetRegenState();
}

int ORB_WIDTH = 57;
int ORB_HEIGHT = 34;
int ORB_RADIUS = 11;

// Exact OSRS orb positions in the 249x156 minimap+bezel buffer (origin at x=516, y=4)
int HP_X = 1;
int HP_Y = 43;

int PRAYER_X = 1;
int PRAYER_Y = 77;

int RUN_X = 20;
int RUN_Y = 113;

int SPEC_X = 174;
int SPEC_Y = 113;

int SKILL_HITPOINTS = 3;
int SKILL_PRAYER = 5;

int TAB_COMBAT = 0;
int TAB_STATS = 1;
int TAB_PRAYER = 5;

String FRAME_LEFT = "ADkAIgBxAAAAAAgAAABICAgAeAAAALAQCAjwGBgQ6BgQEPAYEBDoEBAQgAAAAHgIAAAQCAgIQAAAALAICAj/GBgQ/0A4MP9YUED/YFhI/0hAOP8wKCDoEBAIsAgAAP8oIBj/UEg4/0hAMPAgIBjwIBgY/zAwKP9QSED/aFhISAgAAEAQCAi4CAgA/2hgULgQEAh4EAgIEAgIABAIAAAIEBAAgBAICOgYGBD/EBAIeAgICLgQCAjwEBAIgAgIADgQEAj/EAgI/2BQSBAYGAgIKCgo/2hYUEgAAAD/ODAo/yAgGKgICADACAgASBAQCBAYGBjwcGhQ/yAYEP9AOChIGBgQsBAQCDgQCAj/KCgg/3BgUEgQCAjAGBAQ/yAYGDgYEBA4AAAAaAAAAP9QQDgIKCgQiBAQCMAIAAD/ODgouBgYEEAYEBBwGBgQ6CAYGPAoKCDwIBgQECAQEAgoEBAQGAgIcAgICEAgGBDgEBAIiCAYEBAQEAgQAAAAiAgIAGgQEAjoEAgIQAgAAEgQEBCwCAgAeBgQELAAAACACAgI8HBgULgYEBAIEAAAeAgIAAggICCAEBAIeBAQCP9oYEjoIBgQuAgICAgQEBD/AJgAhAGwAAIDBAUGgQcICQoLqwAMDQ4PEIQREhMUCQuoABUWEBEXGIIZGhsXHB0PFB6OAJIBgwAfIBMhGBkiIyQBJSYfJygTERApKooACworBwiPLBQtAgAuLxwwEwQxhwAyAigYMxMViAA0FBM1kRgPEzY3OBwwDjmLADoENTsWNIYADTw9Fw+SNRgSFhMwDj6OAD81EC9AhAA0PBIPQZM2QTUXQhNDkABEEBw4gwALLD0PFkWUNhYPNT+RAEYaIUFHggBIE0kWlzYWPEqSAEsSGEyCACtNNUWYNk6TAE8WMCmBAAEsEhNFmDZQlABRHVIMAAEUGBNFlzZTVJQAJxcYCQABFBgTRZc2U1WUACMSDwMAARQYE0WXNlNWlAAnFxgDAAEUGBNFlzYFlQBXEhgJAAEsGBNFlzZFWJQAThAPAwABWRgTRZg2WpMAW0UdBVyBAF0bGJk2KJMAXjUXX4IAYDYSE5c2EzZhkQBVIjA9CYMAYhMXE5U2ExIQU5EAYzUhBlyEACw1Ej0TkkE1GA8QGASPADkaIRMthQAfKxaBGJESgRg1KSwzNT+NAGEOEQ9kiABlFDaSEwciLioTZjVnT4oAYzwRECyKAGhgkmklgQBqYhaBEDxrTwGEAFtsIjVtDxQCpAA0LxwhEhZuJyMnLU4ZNTAhE2RWpgAfb0EYMB0XEhcSEB0XDwZpqgAMIBRBGIEPGA8FXwlcrQABDAkDgQkDXHD8AA==";
String FRAME_LEFT_GLOW = "ADkAIgB4AAAAAAgAAABIAAAAeAAAALAICAjwIBgQ6CAYEOgYGBCAAAAAEAAAAEAAAACwCAAA/yggGP94aED/sKBY/8i4aP/AsGD/wLBo/8iwaP+QgEj/UEgo6BAQCBAICAiwAAAA/0A4IP+4oGD/gHBI8DAoGPAoIBjwKCgY8CAgGP9YSDD/oJBY/9C4aP+AcEDoEAgIQBAICLgAAAD/WFAw/+DIcP+IeEi4AAAI6BAQEP8YEAh4CAAAuBAICPAYEBDwEBAIgAgIAEgICAA4EBAI/wgICP+omFj/uKhg/0hAKAg4OCj/gHhI/9DAcP8wKCD/ODAo/0hAMP9AODD/MDAg/yAgGKgICADAAAAA/xAQEBAoKBjw6NB4/yAYEP9AOCj/UEg4/0hAOP8gGBhIEBAQsAAACP9gWDj/KCgg/zAwKP9wYED/4NB4wAgICP+wmFj/qJBY/1BIMP/YwHA4AAAAaAAAAP9QQDj/GBAQCFA4KIgAAAD/iIBI/zg4KLggGBBAEBAI/zAoGP/AqGD/EBAIcBgYEOggIBjwUEgoECAQEP+QgFAIKBAQ/4B4QBAYCAjwGBgQcAAAAEAgGBC4GBgQ/7CgYP94cEDgEBAIiCAYEBAQEAjwKCAQiAgIAGgICAj/oJBQ/wCYAIQBsAACAwQFBoEFBwgDCasACgsMDQ4PEIEREhMUFQgWqAAXGBkSExobHB0eHxMgISIjAo4AkgGDACQlJicoHSkDCQEJAQoIKhQRDisDigAWLC0uKo8vFTAxADIzNDU2FxaHADcCBzg5FBeIAAIVOjuRPD0+P0BBNDVCAosAQxcmRBgChgAERUZHPZI7PEhJJjVCSo4AS0w1MzKEAAJFSD1Nkz86Tk9QNgKQAFFSU0GDABYvRj0MSZU/VB8EkQAyHlU2VoIAVzpYDJg/WVqSAFtcE0GCAC1dO0mYP16TAF9gYWKBAAEvSDpJmD9jlABkIWUKAAEVPDpJlz8FZpQACGdcCAABFTw6SZc/BWiUAAMoaQMAARU8OkmXPwVqlAAIEzgDAAEVPDpJlz9rlQBsgSgIAAEvPDpJlz9JbZQAbm9wAwABcTw6SZg/cpMAcwwhdAmBAHVOPJk/B5MAdh93I4IACj9IOpc/OkkkkQBDLTUNCIMABDpHOpQ/gQxPNAWRACxMVQYWhAAvO0hGOpJNOz08GRoXjwAxHjkUCIUAJC0MgTyRSIE8XTMuVSZLjQAxQjVwF4gAMBU/kjouLTIsFERMLSSKACxJNVIvigABCpIsCYEANxcYNVJJCCQBhAAWLC1MOXAVAqQAAjNTVVxgZAgDgQhuHB81VRQXZqYAJCUUEzUhZygTKG8hdw0GA6oACiUHNihpOCgNdCMICa0AAQoIA4EIAwlo/AA=";
String FRAME_RIGHT = "ADkAIgB3AAAAAAgAAABICAgAeAAAALAQCAjwGBgQ6BgQEPAYEBDoEBAQgAAAAHgIAAAQCAgIQAAAALAICAj/GBgQ/0A4MP9YUED/YFhI/0hAOP8wKCDoEBAIsAgAAP8oIBj/UEg4/0hAMPAgIBjwIBgY/zAwKP9QSED/aFhISAgAAEAQCAi4CAgA/2hgULgQEAh4EAgIEAgIABAIAAAIEBAAgBAICOgYGBD/EBAIeAgICDgQEAj/EAgI/2BQSBAYGAgIKCgo/2hYULgQCAjwEBAIgAgIAEAIAADACAgASBAQCBAYGBj/ODAo8HBoUEgAAAD/QEAw/zAwIP8gIBiwCAgASBgYELAQEAjwEAgIuAgICP8gGBj/QDgoOAAAAEgQCAjAGBAQwAgICDgYEBBICAgIiBAQCEAYEBBwCAgI6CAYEJAIAADwKCAYgBgYEIAIAAB4GBgQ/ygoIBAAAACAGBAQ6CAYGHAYEBDgGBAQQAgICLgYGBCICAAAiBAICBAgEBD/IBgQcAgAAGgQEAj/KCAgCCgQELgYEBB4GBAQ/zg4KDgICAiACAgISBAQEKgAAAAIEBAQeAgIAPBwYFAIKCgQgBAQCBAQEAh4EBAI/2hgSAgQAACwAAAAEBgICOgQCAj+AIQBsAACAwQFBoEHCAkKC6sADA0ODxCEERITFAkLqAAVFhARFxiCGRobFxwdDxQepQAfIBMhGBkiIyQBJSYfJygTERApKoYAkQGKACssHC0TBC6HAC8CKBgwExWCAAsKMQcIjjIUMzSIADUcLQ42iwA3BDg5FjoAHhQTOJAYOzw9PguFABUTEQ4/jgBAOBBBQkNEFw+ROBgSExQrgwBFFiETRpAARxAXDhIPExaRPRYbFzhIgwBIEBgEkQBJGh0SDxOVPRMSFiOBAEoOET0BkgBLEhETlj1DOBIUgQADDxIikwBMPQ8Wlz0WGD06AA0QGE2UAE4bmD1DGBNPAQcRUAuUAFETFpg9GBNSAQYRGQGUAFNUFpg9GBNSAQYRGVWUAFZUFpg9GBNSAQYRV5UAWFQWmD0YE1IBWRE4WpQAWxMWmD0YE1wACRIXXZMAXl84mT0YE1IAYBMcKJMAYTgcYkOVPUMTEgdVAAsUHTwCkQBjZIEQOGJDlD0WDzgxggAJDxEFkQBlZh0TEjgWPUOPPUM9Fg8SMmeCAAtBEBgEjwA2GjBULDgSDxORVBsPGBZohAAeMiE4QI0AaQ4RD2o2MRaBGJASGBI4KSNrhQBsE204ZEyKAGVfERAyY4EAaBQ9kRMHIlqHAG4+FoEQX29MAYQAcHEiOHIPFAKDAHM0kWwliwA6LBwhEhZOJyMnM1sZOC0hE3R1pgAfQlQYLR0XEhcSEB0XDwZsqgAMIBRUGIEPGA8FdglVrQABDAkDgQkDVWv/AJYA";
String FRAME_RIGHT_GLOW = "ADkAIgB4AAAAAAgAAABIAAAAeAAAALAICAjwIBgQ6CAYEOgYGBCAAAAAEAAAAEAAAACwCAAA/yggGP94aED/sKBY/8i4aP/AsGD/wLBo/8iwaP+QgEj/UEgo6BAQCBAICAiwAAAA/0A4IP+4oGD/gHBI8DAoGPAoIBjwKCgY8CAgGP9YSDD/oJBY/9C4aP+AcEDoEAgIQBAICLgAAAD/WFAw/+DIcP+IeEi4AAAI6BAQEP8YEAg4EBAI/wgICP+omFj/uKhg/0hAKAg4OCj/gHhI/9DAcHgIAAC4EAgI8BgQEPAQEAiACAgAQAgAAMAAAAD/EBAQECgoGPDo0HhICAAA/zAoIP84MCj/SEAw/0BAMP8wMCD/ICAYsAgIAP/AqGBIEBAQsAAACP9gWDjwCAgIuAgICP8gGBj/QDgo/1BIOP9AODD/SEA4OAAAAMAICAj/sJhY/6CQUP8YEBD/MDAo/9DAaP9oYEB4EAgICBAQEIgAAAD/qJhg/yAgILgIAAj/MCgY/1hQOLAQCAhwAAAAkAgAAIAYGBCACAAAeBgYEP8oKCCAGBAQ6CAgGHAYEBDgGBgQuCAYEIgIAAAQICAQ/xgYEGgAAAj/iIBQCCgoEP+woGD/mIhYeAgICP/YwHD/ODAg/gCEAbAAAgMEBQaBBQcIAwmrAAoLDA0ODxCBERITFBUIFqgAFxgZEhMaGxwdHh8TICEiIwKlACQlJicoHSkDCQEJAQoIKhQRDisDhgCRAYoALC0uLzAXFocAMQIHMjMUF4IAFjQ1NiqONxU4OYgAOi4vOwKLADwXJj0YAgA+FT9AkEFCQ0RFFoUAFyZGO0eOAEhJGUpLTE1OT5FAQVA/FSyDAFEYJzACkABSU1RVUE8/DJFEDFZOQFKDAFIvKBeRACweV1hAP5VEP1AMWYEAPgwSDFqSAFsoXF0MlURMQFAVgQADDRNekwAkX2CYRAxBRAIAYQ4aYpQABz+YRExBP2MBBQ8bCZQAZD8MmERBP2UBBhEcAZQAZmcMmERBP2UBBhEdCZQAaGcMmERBP2UBBhFplQBqZwyYREE/ZQFrDyYKlABsPwyYREE/bQAIgRNbkwBub0CZREE/ZQBiFCAqkwBwJnFMlkRMP1A2CQAWFSEUApEAcktzdIFnTJREDE9ANYIACCIRNpEAdUl2d1BADERMj0RMRAxPUDcsggBuNw4yF48APh5XFC1AUE8/kWdWT0EMOIQAAjZ2JkiNAD47Lw0XRzUMgUGQUEFQQCtZWoUANBQ9SUskigB1TC9TNzGBADgVRJE/NjUkhwAxFxgvU0wIJAGEABY0S0kzDRUCgwABOZE0CYsAAi0gdhNfaQgDgQhsHB8vdhQXbqYAJCUUEy8hEygTKHMhVA0GA6oACiUHMCgiMigNHCMICa0AAQoIA4EIAwla/wCWAA==";

String ICON_HEART = "ABAAEAA4AAAAAAgAEAAIAAAASAAICOgYCAjwIAgIsAgICEgACABIAAAA/0gICP/YKCj/4CAg/6AYGKgQCAj/UBAQ/9ggIP+oGBj/8FhY//iAgP/wcHD/+Dg4/5gYGP9IEBD/6CAg//ggILAYCAgIEAAACAAQEP/4iIj/+JCQ//iYmP/oWFj/6BgY/3AYEHgACAD/GAgI/+AoKP/oQED/gBgYkAAAALAQCAj/8CAg/9gYGP/gGBjACAgI/7AgGDgAAAD/QBAQsAAICPBQEBB4AAAA/3gYGP/4ICjwEAgIsCAICEAAAACUAAGEAAKGAAMEBQaBAAcEBQaEAAgJCgsMDQgODwsQBoIACA4REhMUFRaBFwsYEBkaGwQKHB0eHyAXggsPGCEiAiMLJBElhQsPGCYnACgQKSorhgsXFgiBACwtKYYLKQ4IggAuLxeECw8YDDCEAAgWgReCCykQKIYACDGCCxcQBogAMjM0Cw81igAZECkWB4sANi83jAABN4YA";
String ICON_PRAYER = "ABAAEAA8AAAAACgQGCB4EBggEAAAAOAwOEDweICAeAAAAIAAAAD/iIiQ//j4+OgYICgQCAgI6BAYIP/g4Oj/cHiAcAAAADgIAAD/SEhQ//D4+P+wuMC4CAgQwAAAAP+4wMj/8PD4SAAAAEAAAADwICAo/4CIkP/IyMgoGCAosDA4OP9QWGD/uLjA/+jo6P/Y4ODoMDhAWDhASHAYICjIgICI/7jAwP+AgIiAeHiAaAAAALgAAAj/SFBY/+Do6P+wuLgoAAAA8CAoMP/g6PC4AAAA/yAgKP/o8PD/kJCYiAAAAMAIEBA4AAAA/8DAyIggKCi4SFBYhgABAowAAwQFBosABwgJCguKAAwNCQ4PiQAQERIJExSIAAMVFgkXCREYhAADGRQaGwkSFwkcEQwHAwAdHh8gIQmDEoEJIggjJCUmJ4EJhRKBCRIoKQAqKywILQmCEhcuDgoHL4IAGQcwMQkXCRsyBgOGAAYbCRItCokAAzM0CTU2igA3FgksGYoAOB85K4wAOjs4hQA=";
String ICON_RUN = "ABAAEABBAAAAAAgAAAAYGBAI4CAYCOggGAjoICAQeCAYCP/o0Gj/8OBw//DYcP/w8Hj/iHg4eAAAAPAgGAj/8OB4//jwgP/46Hj/+PiI/4iAQIAAAAD/6NBY//jgWP/42Fj/8NhY//jwYP+IeDD/6Mg4//DQQP/44ED/iHAg/+jIQP/w2ED/+OhI/3hoIBAAAADwKBgI//jYQP/AqDDwUEAQuAgAAEAAAAD/+OBI/7igMP9QQBiAGBAA/+DAQP+AcCB4CAAA/+jQQP/gwDjgEBAA/1hQGFAAAAD/IBgI/8CoOMhYUBhIAAAAgCAYCP+gcBD/qHgQ/7CAGLhoSAgwAAAAcCAYCEAwIACDAIQBiQACA4IEBQaHAAEDBwiBCQoLDIYAAQ0OD4EQERIThgABDRQVFhcYGQyGAAENGoEbGhwdDIYAAQ0eH4EbICEThgAiIx6CGyQlJicohAATHSmDG4EkKissggABBC0khRskIC4vgQABDR6GGzAkMTKBAAEEHiSHGykzNAABNRokhhsfNjc4gQA5OoY7Ojw9PoMAP4cGQJIA";
String ICON_SPEC = "ABAAEABOAAAAAAj4+PhwiIiQOAAAAAgAAABwiJCQ//D4+KhocHBAAAAI/7C4wLhgaHCoaHB4sGhwcEgAAAj/uMDIUDhASEAQEBi4YGBg8LC4wP/AyMi4WFhg//j4+EAAAABAAAAQQBAQEOi4wMj/sLi4/8jQ2KhweIBIMDAoUMCgWEAYGBj/mIBIuFhQMPCwuMhIAAAAqHB4eP+ggED/oIhQCDg4KBAICAi4YFAw/+jIeP+wsJi4WGBw//DYmP+okFAwEBgg6Ki4wPCoqJj/sJA4sHBgODgoKCDwmHhA/6CISP/AyNCgcHBwuMCgWHhgUDioaFg40LigWBAwKBiwYFg4YCAgIOCwmGD/2LhwSMCgWAjQsGD/0LBg//DIaHDowGDw0LBYgNCwYEDQsGB40LBgCJB4UEDIqFh42LBgkAABAogAAwSCAAUGB4YACAkKggAECwYMhAANgQ4PhAAMBgyCAA2BDg2GAAwGDAAQgQ4NiAAMBhESEw2KABQVDhaIABcAGBkaGxwAHR6EAB8gISITIyQGCiUmJ4MAKCkqKxaBACwtLhaEAC8wMTIzADQ1Njc4hAA5Kjo7PAA9Pj9AQUKCAENERUaFAEdFSIMASUpLhQBMTZIA";

int getLevelColor(int pct, boolean boosted) {
    if (colorBlindMode) {
        if (boosted) return 0x56b4e9;
        if (pct >= 75) return 0xffffff;
        if (pct >= 50) return 0xf0e442;
        if (pct >= 25) return 0xe69f00;
        return 0xd55e00;
    }
    if (boosted) return 0x00ffff;
    if (pct >= 75) return 0x00ff00;
    if (pct >= 50) return 0xffff00;
    if (pct >= 25) return 0xff8000;
    return 0xff0000;
}

void onConfigChanged(String key, Object value) {
    if ("showHitpoints".equals(key)) {
        showHitpoints = value != null && "true".equalsIgnoreCase(value + "");
    } else if ("showPrayer".equals(key)) {
        showPrayer = value != null && "true".equalsIgnoreCase(value + "");
    } else if ("showRun".equals(key)) {
        showRun = value != null && "true".equalsIgnoreCase(value + "");
    } else if ("showSpecial".equals(key)) {
        showSpecial = value != null && "true".equalsIgnoreCase(value + "");
    } else if ("showIcons".equals(key)) {
        showIcons = value != null && "true".equalsIgnoreCase(value + "");
    } else if ("showRegenTimer".equals(key)) {
        showRegenTimer = value != null && "true".equalsIgnoreCase(value + "");
    } else if ("showRegenSeconds".equals(key)) {
        showRegenSeconds = value != null && "true".equalsIgnoreCase(value + "");
    } else if ("lowAlertPercent".equals(key)) {
        lowAlertPercent = value == null ? 25 : Math.max(0, Math.min(50, value.intValue()));
    } else if ("pulseAlert".equals(key)) {
        pulseAlert = value != null && "true".equalsIgnoreCase(value + "");
    } else if ("colorBlindMode".equals(key)) {
        colorBlindMode = value != null && "true".equalsIgnoreCase(value + "");
    } else if ("touchPadding".equals(key)) {
        touchPadding = value == null ? 4 : Math.max(0, Math.min(10, value.intValue()));
    }
}

void drawOrb(
    PluginGraphics g,
    int x,
    int y,
    boolean badgeOnLeft,
    int current,
    int max,
    int fillColor,
    boolean activeGlow,
    String iconKey,
    String iconB64
) {
    int cx = x + 15;
    if (badgeOnLeft) {
        cx = x + 41;
    }
    int cy = y + 17;

    int safeMax = Math.max(1, max);
    int safeCur = Math.max(0, current);
    int pct = (safeCur * 100) / safeMax;
    if (pct > 100) pct = 100;
    int fillHeight = (safeCur * (ORB_RADIUS * 2)) / safeMax;
    if (fillHeight > ORB_RADIUS * 2) fillHeight = ORB_RADIUS * 2;
    int fillStartY = (cy + ORB_RADIUS) - fillHeight;

    // 1. Liquid interior (drawn under the frame's transparent circular hole)
    g.fillCircle(cx, cy, ORB_RADIUS, 0x151310);
    if (safeCur > 0 && fillHeight > 0) {
        g.fillCircleClippedY(cx, cy, ORB_RADIUS, fillStartY, fillColor);
    }

    // 2. Shaded 57x34 stone frame sprite
    String frameKey = "orb_l";
    String frameB64 = FRAME_LEFT;
    if (badgeOnLeft) {
        if (activeGlow) {
            frameKey = "orb_lg";
            frameB64 = FRAME_LEFT_GLOW;
        }
    } else {
        frameKey = "orb_r";
        frameB64 = FRAME_RIGHT;
        if (activeGlow) {
            frameKey = "orb_rg";
            frameB64 = FRAME_RIGHT_GLOW;
        }
    }
    g.drawBase64Sprite(frameKey, frameB64, x, y);

    // 3. Anti-aliased 16x16 icon
    if (showIcons && iconB64 != null) {
        g.drawBase64Sprite(iconKey, iconB64, cx - 8, cy - 8);
    }

    // 4. Numeric readout inside the stone recess
    int textX = x + 42;
    if (badgeOnLeft) {
        textX = x + 15;
    }
    int textY = y + 22;
    g.drawCenteredStringShadow("" + safeCur, textX, textY, getLevelColor(pct, safeCur > safeMax));
}

void onServerTick(PluginContext ctx) {
    if (ctx == null || !ctx.isLoggedIn()) {
        if (wasLoggedIn) {
            wasLoggedIn = false;
            resetRegenState();
        }
        return;
    }
    if (!wasLoggedIn) {
        wasLoggedIn = true;
        resetRegenState();
    }
    pulsePhase = !pulsePhase;
    int hp = ctx.getSkillLevel(SKILL_HITPOINTS);
    int maxHp = ctx.getSkillMaxLevel(SKILL_HITPOINTS);
    if (hp <= 0) {
        resetRegenState();
        return;
    }
    if (hp >= maxHp) {
        hpRegenTicks = 0;
    } else {
        if (lastHpVal >= 0 && hp > lastHpVal) {
            hpRegenTicks = 0;
        } else {
            hpRegenTicks++;
            if (hpRegenTicks >= 100) hpRegenTicks = 0;
        }
    }
    lastHpVal = hp;

    int spec = ctx.getSpecialEnergy();
    if (spec >= 100) {
        specRegenTicks = 0;
    } else {
        if (lastSpecVal >= 0 && spec > lastSpecVal) {
            specRegenTicks = 0;
        } else {
            specRegenTicks++;
            if (specRegenTicks >= 50) specRegenTicks = 0;
        }
    }
    lastSpecVal = spec;
}

void drawRegenBar(PluginGraphics g, int cx, int y, int ticks, int period, int rgb) {
    if (!showRegenTimer || period <= 0 || ticks <= 0) return;
    int barW = 18;
    int bx = cx - (barW / 2);
    int by = y + ORB_HEIGHT - 5;
    double frac = (ticks * 1.0) / period;
    g.drawProgressBar(bx, by, barW, 4, frac, rgb, 0x151310, 0x000000);
    if (showRegenSeconds) {
        int remTicks = Math.max(0, period - ticks);
        int remSec = (remTicks * 6) / 10;
        g.drawCenteredStringShadow(remSec + "s", cx, by - 2, rgb);
    }
}

void onRenderMinimapBezel(PluginContext ctx, PluginGraphics g) {
    if (!ctx.isLoggedIn()) return;

    if (showHitpoints) {
        int hp = ctx.getSkillLevel(SKILL_HITPOINTS);
        int maxHp = Math.max(1, ctx.getSkillMaxLevel(SKILL_HITPOINTS));
        if (hp <= 0) {
            resetRegenState();
        }
        int hpPct = (hp * 100) / maxHp;
        boolean poisonedNow = ctx.isPoisoned();
        boolean lowHp = (hp > 0 && lowAlertPercent > 0 && hpPct <= lowAlertPercent);
        boolean alertActive = lowHp || poisonedNow;
        boolean glowNow = alertActive && (!pulseAlert || pulsePhase);
        int fillColor;
        if (poisonedNow) {
            if (colorBlindMode) {
                fillColor = glowNow ? 0xbb6bd9 : 0x8e44ad;
            } else {
                fillColor = glowNow ? 0x44cc44 : 0x2e8b3c;
            }
        } else if (lowHp) {
            if (colorBlindMode) {
                fillColor = glowNow ? 0xff7722 : 0xd55e00;
            } else {
                fillColor = glowNow ? 0xe03030 : 0x9b1818;
            }
        } else {
            fillColor = colorBlindMode ? 0x0072b2 : 0x9b1818;
        }
        drawOrb(g, HP_X, HP_Y, true, hp, maxHp, fillColor, glowNow, "icon_hp", ICON_HEART);
        if (hp < maxHp) {
            int regenCol = colorBlindMode ? 0x56b4e9 : 0x66ff66;
            drawRegenBar(g, HP_X + 41, HP_Y, hpRegenTicks, 100, regenCol);
        }
    }

    if (showPrayer) {
        int pray = ctx.getPrayerPoints();
        int maxPray = Math.max(1, ctx.getMaxPrayerPoints());
        int prayPct = (pray * 100) / maxPray;
        boolean lowPray = (pray > 0 && lowAlertPercent > 0 && prayPct <= lowAlertPercent);
        boolean prayerActive = ctx.isAnyPrayerActive();
        int fillColor = prayerActive ? 0x36c0ec : 0x248ab0;
        if (lowPray && !prayerActive) {
            fillColor = 0x5577cc;
        }
        drawOrb(g, PRAYER_X, PRAYER_Y, true, pray, maxPray, fillColor, prayerActive || lowPray, "icon_pray", ICON_PRAYER);
    }

    if (showRun) {
        int energy = Math.max(0, Math.min(100, ctx.getEnergy()));
        boolean running = ctx.isRunEnabled();
        int fillColor = 0xa07218;
        if (running) fillColor = 0xd49c24;
        drawOrb(g, RUN_X, RUN_Y, true, energy, 100, fillColor, running, "icon_run", ICON_RUN);
    }

    if (showSpecial) {
        int spec = Math.max(0, Math.min(100, ctx.getSpecialEnergy()));
        boolean specActive = ctx.isSpecialAttackActive();
        int fillColor = 0x24848c;
        if (specActive) fillColor = 0x34bcc8;
        drawOrb(g, SPEC_X, SPEC_Y, false, spec, 100, fillColor, specActive, "icon_spec", ICON_SPEC);
        if (spec < 100) {
            drawRegenBar(g, SPEC_X + 15, SPEC_Y, specRegenTicks, 50, 0x34bcc8);
        }
    }
}

boolean hitTest(int bezelX, int bezelY, int x, int y) {
    int pad = touchPadding;
    return bezelX >= x - pad && bezelX < x + ORB_WIDTH + pad && bezelY >= y - pad && bezelY < y + ORB_HEIGHT + pad;
}

boolean onMinimapBezelClick(PluginContext ctx, int bezelX, int bezelY) {
    if (!ctx.isLoggedIn()) return false;

    if (showHitpoints && hitTest(bezelX, bezelY, HP_X, HP_Y)) {
        ctx.setTab(TAB_STATS);
        return true;
    }

    if (showPrayer && hitTest(bezelX, bezelY, PRAYER_X, PRAYER_Y)) {
        ctx.setTab(TAB_PRAYER);
        return true;
    }

    if (showRun && hitTest(bezelX, bezelY, RUN_X, RUN_Y)) {
        ctx.toggleRun();
        return true;
    }

    if (showSpecial && hitTest(bezelX, bezelY, SPEC_X, SPEC_Y)) {
        if (!ctx.toggleSpecialAttack()) {
            ctx.setTab(TAB_COMBAT);
        }
        return true;
    }

    return false;
}
