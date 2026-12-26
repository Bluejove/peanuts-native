package dev.peanuts.ui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure-Java Simplified Chinese localization engine (zero android.* imports so it runs on the JVM in tests).
 * Loaded from assets/i18n/zh_cn.tsv by {@link ZhCn#install(android.app.Application)}.
 */
public final class ZhCnCore {
    private ZhCnCore() {}

    private static volatile Map<String, String> EXACT = Collections.emptyMap();

    // Fast-path guards: never translate paths, URLs, title IDs, env switches, or technical logs
    private static final Pattern TITLE_ID = Pattern.compile("^[0-9A-Fa-f]{16}$");
    private static final Pattern ENV_KEY = Pattern.compile("^(?:DM|PN|VK|NX|DOTNET)_[A-Z0-9_]+(?:=.*)?$");
    private static final Pattern NUMERIC = Pattern.compile("^[\\d.,+\\-*/:%×x\\s()]+$");
    private static final Pattern PURE_TECH = Pattern.compile("^(?:https?://|content://|file://|/|\\[RED\\]|\\[vk\\]|\\[dm\\]|\\[pack\\]|\\[nxlaunch\\]|0x[0-9a-fA-F]+)");
    private static final Pattern DOT_PREFIX = Pattern.compile("^([●•]\\s+)(.*)$", Pattern.DOTALL);
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s+");

    // Dynamic template patterns
    private static final Pattern P_STEP_OF_PCT = Pattern.compile("^Step\\s+(\\d+)\\s+of\\s+(\\d+),\\s*(\\d+)\\s*%$");
    private static final Pattern P_STEP_OF = Pattern.compile("^Step\\s+(\\d+)\\s+of\\s+(\\d+)$");
    private static final Pattern P_XLATE_PROG = Pattern.compile("^Translating shaders:\\s*([\\d,]+)\\s+of\\s+([\\d,]+)$");
    private static final Pattern P_BUILDING_MODS = Pattern.compile("^Building\\s+(.+?)\\s+with mods$");
    private static final Pattern P_BUILDING_STOPPED = Pattern.compile("^Building\\s+(.+?)\\s+stopped$");
    private static final Pattern P_BUILDING = Pattern.compile("^Building\\s+(.+)$");
    private static final Pattern P_WAITING_BUILD = Pattern.compile("^Waiting to build\\s+(.+)$");
    private static final Pattern P_CHECKING_SHADERS = Pattern.compile("^Checking\\s+(.+?)'s shaders$");
    private static final Pattern P_READY_MODS = Pattern.compile("^(.+?)\\s+is ready to play with mods$");
    private static final Pattern P_READY_PLAY = Pattern.compile("^(.+?)\\s+is ready to play$");
    private static final Pattern P_PAUSED_NAME = Pattern.compile("^Paused:\\s*(.+)$");
    private static final Pattern P_HOSTING = Pattern.compile("^Hosting\\s+(.+)$");
    private static final Pattern P_SHADERS_AGAIN = Pattern.compile("^(.+?): shaders made again from the start$");
    private static final Pattern P_REBUILDING = Pattern.compile("^Rebuilding\\s+(.+)$");
    private static final Pattern P_CHECKING = Pattern.compile("^Checking\\s+(.+)$");
    private static final Pattern P_DOWNLOADING = Pattern.compile("^Downloading\\s+(.+)$");

    private static final Pattern P_WRAP_DEFAULT = Pattern.compile("^(Default|System|Custom|Auto|Off|On)\\s+\\(([^)]+)\\)$");
    private static final Pattern P_UP_TO_FPS = Pattern.compile("^Up to\\s+(\\d+)\\s+fps$");
    private static final Pattern P_SCREEN_RUNS = Pattern.compile("^(\\d+)\\s+fps runs at\\s+(\\d+)\\s+fps on this screen\\.$");
    private static final Pattern P_SCREEN_MAX = Pattern.compile("^This screen shows up to\\s+(\\d+)\\s+fps\\.$");

    private static final Pattern P_COUNT_OF = Pattern.compile("^(\\d+)\\s+of\\s+(\\d+)\\s+(games?|players?|mods?|cheats?|shaders?|files?|folders?|saves?|backups?)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_COUNT_UNIT = Pattern.compile("^([\\d,]+)\\s+(games?|players?|mods?|cheats?|shaders?|files?|folders?|saves?|backups?|errors?|warnings?|rooms?|parts?|DLC)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern P_ROOMS_NEARBY = Pattern.compile("^(\\d+)\\s+rooms? nearby$");
    private static final Pattern P_PLAYED_HM = Pattern.compile("^Played\\s+(\\d+)\\s*h\\s*(\\d+)\\s*(?:m|min)$");
    private static final Pattern P_HM = Pattern.compile("^(\\d+)\\s*h\\s*(\\d+)\\s*(?:m|min)$");
    private static final Pattern P_MIN_AGO = Pattern.compile("^(\\d+)\\s+(minute|hour|day)s? ago$");
    private static final Pattern P_PLAYED_ANY = Pattern.compile("^Played\\s+(.+)$");
    private static final Pattern P_LAST_PLAYED = Pattern.compile("^Last played\\s+(.+)$");
    private static final Pattern P_TODAY_TIME = Pattern.compile("^Today\\s+(\\d{1,2}:\\d{2})$");
    private static final Pattern P_YESTERDAY_TIME = Pattern.compile("^Yesterday\\s+(\\d{1,2}:\\d{2})$");
    private static final Pattern P_TIME_ACROSS = Pattern.compile("^(.+?)\\s+across\\s+(\\d+)\\s+games?$");
    private static final Pattern P_SIZE_PCT = Pattern.compile("^Size\\s+(\\d+)\\s*%$");
    private static final Pattern P_ALL_IN_ADV = Pattern.compile("^All\\s+(\\d+)\\s+in Advanced$");
    private static final Pattern P_TRY_IF = Pattern.compile("^Try this if\\s+(.+)\\.$");
    private static final Pattern P_NOT_IMPORTED = Pattern.compile("^Not imported:\\s*(.+)$");
    private static final Pattern P_IMPORTED_NAME = Pattern.compile("^Imported\\s+(.+)$");
    private static final Pattern P_REMOVED_NAME = Pattern.compile("^Removed\\s+(.+)$");
    private static final Pattern P_DELETED_NAME = Pattern.compile("^Deleted\\s+(.+)$");
    private static final Pattern P_COPIED_TO = Pattern.compile("^Copied to\\s+(.+)$");
    private static final Pattern P_COPIED_INTO = Pattern.compile("^Copied into the app:\\s*(.+)$");
    private static final Pattern P_ADDED_NAME = Pattern.compile("^Added\\s+(.+)$");
    private static final Pattern P_MEM_PLAN = Pattern.compile("^memory\\s+(\\d+)\\s+MB,\\s*free\\s+(\\d+)\\s+MB,\\s*(\\d+)\\s+earlier kills:\\s*(\\d+)\\s+workers,\\s*(\\d+)\\s+translator calls$");
    private static final Pattern P_UPDATE_VER = Pattern.compile("^Update\\s+([0-9][0-9A-Za-z._-]*)$");
    private static final Pattern P_VERSION_VER = Pattern.compile("^Version\\s+([0-9][0-9A-Za-z._-]*)$");
    private static final Pattern P_ROOM_OF = Pattern.compile("^(.+?)'s room$");
    private static final Pattern P_CANT_REACH_ROOM = Pattern.compile("^Couldn't reach\\s+(.+?)'s room$");
    private static final Pattern P_IN_GAME_WHERE = Pattern.compile("^(.+?), on this Wi-Fi$");
    private static final Pattern P_NOW_PREFIX = Pattern.compile("^Now:?\\s+(.+)$");
    private static final Pattern P_OPEN_APP_TAP_PLAY = Pattern.compile("^Open\\s+(.+?)\\s+and tap Play\\.$");
    private static final Pattern P_BUILD_LOG_OF = Pattern.compile("^Build log of\\s+(.+)$");
    private static final Pattern P_SHARE_LOG_OF = Pattern.compile("^Share\\s+(.+?)(?:'s log)?$");
    private static final Pattern P_GAMES_LIMIT = Pattern.compile("^(\\d+)\\s+games?\\s+run with less here\\.$");
    private static final Pattern P_SELFTEST_RUN = Pattern.compile("^Graphics self-test running \\((\\d+) frames, about (\\d+) s\\)$");
    private static final Pattern P_PASS_CODE = Pattern.compile("^PASS \\(return code (\\d+)\\)$");
    private static final Pattern P_FAIL_CODE = Pattern.compile("^FAIL \\(return code (-?\\d+)\\)$");
    private static final Pattern P_GAME_OWN_DRV = Pattern.compile("^This game uses its own GPU driver,\\s*(.+)$");
    private static final Pattern P_BASE_VER = Pattern.compile("^Base\\s+(v\\d+|\\d+(?:\\.\\d+)+)$");
    private static final Pattern P_N_FOUND = Pattern.compile("^(\\d+)\\s+found$");
    private static final Pattern P_ABOUT_MIN = Pattern.compile("^About\\s+(\\d+)\\s+minutes?$");
    private static final Pattern P_ABOUT_MIN_LEFT = Pattern.compile("^About\\s+(\\d+)\\s+minutes?\\s+left$");
    private static final Pattern P_ABOUT_HM = Pattern.compile("^About\\s+(\\d+)\\s+hours?\\s+(\\d+)\\s+minutes?$");
    private static final Pattern P_NEEDS_SPACE_FREE = Pattern.compile("^Needs about\\s+(.+?)\\.\\s+(.+?)\\s+(?:are|is) free there\\.$");
    private static final Pattern P_NEEDS_SPACE_ROUGH = Pattern.compile("^Needs about\\s+(.+?),\\s+a rough estimate\\.$");
    private static final Pattern P_COMPANION_VER = Pattern.compile("^Version\\s+([^,]+),\\s+([^,]+),\\s+(not installed|after the build|installed)$");
    private static final Pattern P_STEP_STOPPED_ERR = Pattern.compile("^(.+?)\\s+stopped on an unexpected error\\.\\s+Tap Retry\\. If it stops again, share the build log with a bug report\\.$");
    private static final Pattern P_MAKING_SHADERS_PROG = Pattern.compile("^Making shaders for this phone:\\s*([\\d,]+)\\s+of\\s+([\\d,]+)$");
    private static final Pattern P_FINDING_SHADERS_PROG = Pattern.compile("^Finding the shaders:\\s*([\\d,]+)\\s+of\\s+([\\d,]+)\\s+files?$");
    // 0.2.3 dynamic templates (.pnk build kits, new in-game menu, power/session, drivers, controls)
    private static final Pattern P_TESTED_ON = Pattern.compile("^Tested on\\s+(.+)$");
    private static final Pattern P_NEEDS_ANY = Pattern.compile("^Needs\\s+(.+)$");
    private static final Pattern P_ALL_TESTS_N = Pattern.compile("^All tests\\s*\\((\\d+)\\)$");
    private static final Pattern P_ALL_TESTS_OF = Pattern.compile("^All tests of\\s+(.+)$");
    private static final Pattern P_PLAYING_FOR = Pattern.compile("^Playing for\\s+(.+)$");
    private static final Pattern P_YOU_PLAYED = Pattern.compile("^You played\\s+(.+)$");
    private static final Pattern P_PLAYED_ON = Pattern.compile("^Played on\\s+(.+)$");
    private static final Pattern P_PLAY_FOR = Pattern.compile("^Play for\\s+(.+)$");
    private static final Pattern P_BUILT_WITHOUT = Pattern.compile("^Built without\\s+([\\d,]+)\\s+of its\\s+([\\d,]+)\\s+shaders$");
    private static final Pattern P_GO_BACK_TO = Pattern.compile("^Go back to\\s+(.+)$");
    private static final Pattern P_UPDATE_TO = Pattern.compile("^Update to\\s+(.+)$");
    private static final Pattern P_SWITCH_SIGNED = Pattern.compile("^Switch to the signed\\s+(.+)$");
    private static final Pattern P_WHATS_NEW_IN = Pattern.compile("^What's new in\\s+(.+)$");
    private static final Pattern P_FIX_READY = Pattern.compile("^A fix for\\s+(.+?)\\s+is ready$");
    private static final Pattern P_NEEDS_SIGNED_KIT = Pattern.compile("^(.+?)\\s+needs a signed kit$");
    private static final Pattern P_JOINED_AGO = Pattern.compile("^Joined\\s+(\\d+)\\s+(min|minute|hour|day)s?\\s+ago$");
    private static final Pattern P_PHONE_GPU = Pattern.compile("^This phone's GPU is\\s+(.+?)\\.\\s+(.+)$");
    private static final Pattern P_LOOK_ADRENO = Pattern.compile("^Look for drivers made for Adreno\\s+(.+?)\\.$");
    private static final Pattern P_OWN_DRIVER_FOR = Pattern.compile("^The phone's own driver for its\\s+(.+?)\\.$");
    private static final Pattern P_NOT_MADE_FOR_GPU = Pattern.compile("^Not made for this phone's\\s+(.+)$");
    private static final Pattern P_MADE_FOR_GPU = Pattern.compile("^It is made for\\s+(.+)$");
    private static final Pattern P_DEF_SETTINGS = Pattern.compile("^Default\\s+\\(Settings:\\s*([^)]+)\\)$");
    private static final Pattern P_DEF_THIS_GAME = Pattern.compile("^Default\\s+\\(this game's:\\s*([^)]+)\\)$");
    private static final Pattern P_AS_IN_SETTINGS = Pattern.compile("^As in Settings:\\s*(.+)$");
    private static final Pattern P_NEW_IN = Pattern.compile("^New in\\s+(.+)$");
    private static final Pattern P_WITH_GAME_VER = Pattern.compile("^With game version\\s+(.+)$");
    private static final Pattern P_NOW_WATTS = Pattern.compile("^Now\\s+(\\d+(?:\\.\\d+)?)\\s*W$");
    private static final Pattern P_TO_LAST = Pattern.compile("^To last another\\s+(.+)$");
    private static final Pattern P_NO_GAME_MATCH = Pattern.compile("^No game matches [“\"](.+)[”\"]$");
    private static final Pattern P_CHEATS_FOR = Pattern.compile("^Cheats for\\s+(.+)$");
    private static final Pattern P_NO_CHEATS_FOR = Pattern.compile("^No cheats for\\s+(.+)$");
    private static final Pattern P_PRESS_BTN_FOR = Pattern.compile("^Press the button(?: you want)? for\\s+(.+)$");
    private static final Pattern P_TURBO_PRESS = Pattern.compile("^Turbo:\\s*press\\s+(.+)$");
    private static final Pattern P_HOLD_BTN_FOR = Pattern.compile("^Hold the button for\\s+(.+)$");
    private static final Pattern P_READY_IN = Pattern.compile("^Ready,\\s*in\\s+(.+)$");
    private static final Pattern P_BUILT_WITH = Pattern.compile("^Built with\\s+(.+)$");
    private static final Pattern P_MIN_ONLY = Pattern.compile("^(\\d+)\\s*min$");

    /** Loads a UTF-8 TSV dictionary (English\tChinese). Safe to call once at app startup or in tests. */
    public static int load(InputStream in) throws IOException {
        Map<String, String> map = new HashMap<>(2048);
        try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                int tab = line.indexOf('\t');
                if (tab <= 0 || tab >= line.length() - 1) continue;
                String k = unescape(line.substring(0, tab));
                String v = unescape(line.substring(tab + 1));
                if (!k.isEmpty() && !v.isEmpty()) map.put(k, v);
            }
        }
        EXACT = Collections.unmodifiableMap(map);
        return map.size();
    }

    public static int size() { return EXACT.size(); }

    /** Returns true if the text already contains CJK Unified Ideographs. */
    public static boolean hasCjk(CharSequence s) {
        if (s == null) return false;
        for (int i = 0, n = s.length(); i < n; i++) {
            char c = s.charAt(i);
            if ((c >= 0x4E00 && c <= 0x9FFF) || (c >= 0x3400 && c <= 0x4DBF) || (c >= 0x3000 && c <= 0x303F)) {
                return true;
            }
        }
        return false;
    }

    /** Returns true if the string looks like technical data/log/path that must never be translated. */
    public static boolean isTechnical(String s) {
        if (s == null || s.isEmpty() || s.length() > 1200) return true;
        if (TITLE_ID.matcher(s).matches()) return true;
        if (ENV_KEY.matcher(s).matches()) return true;
        if (NUMERIC.matcher(s).matches()) return true;
        if (PURE_TECH.matcher(s).find()) return true;
        return false;
    }

    /** Translates a plain English UI string into Simplified Chinese; returns input unchanged if no match. */
    public static String tr(String raw) {
        if (raw == null || raw.isEmpty()) return raw;
        if (hasCjk(raw)) return raw;

        // Preserve leading and trailing whitespace
        int start = 0, end = raw.length();
        while (start < end && Character.isWhitespace(raw.charAt(start))) start++;
        while (end > start && Character.isWhitespace(raw.charAt(end - 1))) end--;
        if (start >= end) return raw;

        String lead = raw.substring(0, start);
        String tail = raw.substring(end);
        String core = raw.substring(start, end);

        // Preserve status dot prefix ("●  Ready")
        Matcher dot = DOT_PREFIX.matcher(core);
        if (dot.matches()) {
            String inner = dot.group(2);
            String t = trCore(inner);
            return t == inner ? raw : lead + dot.group(1) + t + tail;
        }

        String t = trCore(core);
        return t == core ? raw : lead + t + tail;
    }

    private static String trCore(String s) {
        if (isTechnical(s)) return s;

        // 1. Exact lookup
        String hit = EXACT.get(s);
        if (hit != null) return hit;

        // 2. Trailing ellipsis or colon lookup
        if (s.endsWith("…")) {
            String base = s.substring(0, s.length() - 1).trim();
            String b = EXACT.get(base);
            if (b != null) return b + "…";
        } else if (s.endsWith("...")) {
            String base = s.substring(0, s.length() - 3).trim();
            String b = EXACT.get(base);
            if (b != null) return b + "…";
        } else if (s.endsWith(":")) {
            String base = s.substring(0, s.length() - 1).trim();
            String b = EXACT.get(base);
            if (b != null) return b + "：";
        }

        // 3. Collapsed whitespace exact lookup
        if (s.indexOf('\n') < 0 && s.contains("  ")) {
            String norm = MULTI_SPACE.matcher(s).replaceAll(" ");
            hit = EXACT.get(norm);
            if (hit != null) return hit;
        }

        // 4. Multi-line string: translate line by line
        if (s.indexOf('\n') >= 0) {
            String[] lines = s.split("\n", -1);
            boolean any = false;
            StringBuilder sb = new StringBuilder(s.length());
            for (int i = 0; i < lines.length; i++) {
                if (i > 0) sb.append('\n');
                String trLine = tr(lines[i]);
                if (!trLine.equals(lines[i])) any = true;
                sb.append(trLine);
            }
            return any ? sb.toString() : s;
        }

        // 5. Dynamic regex templates
        String dyn = trDynamic(s);
        if (dyn != null) return dyn;

        // 6. Key: Value split (translate key and value when key is known)
        int colon = s.indexOf(": ");
        if (colon > 0 && colon < s.length() - 2) {
            String key = s.substring(0, colon);
            String val = s.substring(colon + 2);
            String trKey = EXACT.get(key);
            if (trKey != null) {
                return trKey + "：" + tr(val);
            }
        }

        // 7. Inline separators (" · " or " — ")
        for (String sep : new String[] {" · ", " — "}) {
            if (s.contains(sep)) {
                String[] parts = s.split(Pattern.quote(sep), -1);
                boolean any = false;
                StringBuilder sb = new StringBuilder(s.length());
                for (int i = 0; i < parts.length; i++) {
                    if (i > 0) sb.append(sep);
                    String tp = tr(parts[i]);
                    if (!tp.equals(parts[i])) any = true;
                    sb.append(tp);
                }
                if (any) return sb.toString();
            }
        }

        return s;
    }

    private static String unitZh(String u) {
        String l = u.toLowerCase(java.util.Locale.ROOT);
        if (l.startsWith("game")) return "款游戏";
        if (l.startsWith("player")) return "名玩家";
        if (l.startsWith("mod")) return "个模组";
        if (l.startsWith("cheat")) return "项金手指";
        if (l.startsWith("shader")) return "个着色器";
        if (l.startsWith("file")) return "个文件";
        if (l.startsWith("folder")) return "个文件夹";
        if (l.startsWith("save")) return "个存档";
        if (l.startsWith("backup")) return "个备份";
        if (l.startsWith("error")) return "个错误";
        if (l.startsWith("warning")) return "个警告";
        if (l.startsWith("room")) return "个房间";
        if (l.startsWith("part")) return "个部分";
        if (l.equals("dlc")) return "个 DLC";
        return u;
    }

    private static String trDynamic(String s) {
        Matcher m;
        if ((m = P_STEP_OF_PCT.matcher(s)).matches())
            return "第 " + m.group(1) + "/" + m.group(2) + " 步，" + m.group(3) + "%";
        if ((m = P_STEP_OF.matcher(s)).matches())
            return "第 " + m.group(1) + "/" + m.group(2) + " 步";
        if ((m = P_XLATE_PROG.matcher(s)).matches())
            return "正在转译着色器：" + m.group(1) + " / " + m.group(2);
        if ((m = P_READY_MODS.matcher(s)).matches())
            return m.group(1) + "（含模组）已就绪，可游玩";
        if ((m = P_READY_PLAY.matcher(s)).matches())
            return m.group(1) + " 已就绪，可游玩";
        if ((m = P_BUILDING_MODS.matcher(s)).matches())
            return "正在构建 " + m.group(1) + "（含模组）";
        if ((m = P_BUILDING_STOPPED.matcher(s)).matches())
            return m.group(1) + " 构建已停止";
        if ((m = P_BUILDING.matcher(s)).matches())
            return "正在构建 " + m.group(1);
        if ((m = P_WAITING_BUILD.matcher(s)).matches())
            return "等待构建 " + m.group(1);
        if ((m = P_CHECKING_SHADERS.matcher(s)).matches())
            return "正在检查 " + m.group(1) + " 的着色器";
        if ((m = P_SHADERS_AGAIN.matcher(s)).matches())
            return m.group(1) + "：着色器已重新构建";
        if ((m = P_PAUSED_NAME.matcher(s)).matches())
            return "已暂停：" + tr(m.group(1));
        if ((m = P_HOSTING.matcher(s)).matches())
            return "正在创建房间：" + m.group(1);
        if ((m = P_REBUILDING.matcher(s)).matches())
            return "正在重新构建 " + m.group(1);
        if ((m = P_DOWNLOADING.matcher(s)).matches())
            return "正在下载 " + tr(m.group(1));
        if ((m = P_CHECKING.matcher(s)).matches())
            return "正在检查 " + tr(m.group(1));
        if ((m = P_DEF_SETTINGS.matcher(s)).matches())
            return "默认（全局设置：" + tr(m.group(1)) + "）";
        if ((m = P_DEF_THIS_GAME.matcher(s)).matches())
            return "默认（本游戏：" + tr(m.group(1)) + "）";
        if ((m = P_WRAP_DEFAULT.matcher(s)).matches()) {
            String outer = trCore(m.group(1));
            String inner = trCore(m.group(2));
            return outer + "（" + inner + "）";
        }
        if ((m = P_UP_TO_FPS.matcher(s)).matches())
            return "最高 " + m.group(1) + " fps";
        if ((m = P_SCREEN_RUNS.matcher(s)).matches())
            return m.group(1) + " fps 在当前屏幕上以 " + m.group(2) + " fps 运行。";
        if ((m = P_SCREEN_MAX.matcher(s)).matches())
            return "当前屏幕最高支持 " + m.group(1) + " fps。";
        if ((m = P_COUNT_OF.matcher(s)).matches())
            return m.group(1) + " / " + m.group(2) + " " + unitZh(m.group(3));
        if ((m = P_ROOMS_NEARBY.matcher(s)).matches())
            return "附近有 " + m.group(1) + " 个房间";
        if ((m = P_COUNT_UNIT.matcher(s)).matches())
            return m.group(1) + " " + unitZh(m.group(2));
        if ((m = P_PLAYED_HM.matcher(s)).matches())
            return "已游玩 " + m.group(1) + " 小时 " + m.group(2) + " 分钟";
        if ((m = P_TIME_ACROSS.matcher(s)).matches())
            return tr(m.group(1)) + "（共 " + m.group(2) + " 款游戏）";
        if ((m = P_HM.matcher(s)).matches())
            return m.group(1) + " 小时 " + m.group(2) + " 分钟";
        if ((m = P_MIN_AGO.matcher(s)).matches()) {
            String u = m.group(2).equals("minute") ? "分钟" : m.group(2).equals("hour") ? "小时" : "天";
            return m.group(1) + " " + u + "前";
        }
        if ((m = P_TODAY_TIME.matcher(s)).matches())
            return "今天 " + m.group(1);
        if ((m = P_YESTERDAY_TIME.matcher(s)).matches())
            return "昨天 " + m.group(1);
        if ((m = P_PLAYED_ON.matcher(s)).matches())
            return "游玩于 " + m.group(1);
        if ((m = P_PLAYED_ANY.matcher(s)).matches())
            return "已游玩 " + tr(m.group(1));
        if ((m = P_LAST_PLAYED.matcher(s)).matches())
            return "上次游玩 " + tr(m.group(1));
        if ((m = P_SIZE_PCT.matcher(s)).matches())
            return "大小 " + m.group(1) + "%";
        if ((m = P_ALL_IN_ADV.matcher(s)).matches())
            return "在高级设置中查看全部 " + m.group(1) + " 项";
        if ((m = P_TRY_IF.matcher(s)).matches())
            return "适用场景：" + m.group(1) + "。";
        if ((m = P_NOT_IMPORTED.matcher(s)).matches())
            return "未导入：" + m.group(1);
        if ((m = P_IMPORTED_NAME.matcher(s)).matches())
            return "已导入 " + m.group(1);
        if ((m = P_REMOVED_NAME.matcher(s)).matches())
            return "已移除 " + m.group(1);
        if ((m = P_DELETED_NAME.matcher(s)).matches())
            return "已删除 " + m.group(1);
        if ((m = P_COPIED_INTO.matcher(s)).matches())
            return "已复制到应用内：" + m.group(1);
        if ((m = P_COPIED_TO.matcher(s)).matches())
            return "已复制到 " + m.group(1);
        if ((m = P_ADDED_NAME.matcher(s)).matches())
            return "已添加 " + m.group(1);
        if ((m = P_MEM_PLAN.matcher(s)).matches())
            return "内存 " + m.group(1) + " MB，可用 " + m.group(2) + " MB，历史被杀 " + m.group(3)
                    + " 次：" + m.group(4) + " 个工作进程，" + m.group(5) + " 个转译并发";
        if ((m = P_UPDATE_VER.matcher(s)).matches())
            return "更新 " + m.group(1);
        if ((m = P_VERSION_VER.matcher(s)).matches())
            return "版本 " + m.group(1);
        if ((m = P_CANT_REACH_ROOM.matcher(s)).matches())
            return "无法连接到 " + m.group(1) + " 的房间";
        if ((m = P_ROOM_OF.matcher(s)).matches())
            return m.group(1) + " 的房间";
        if ((m = P_IN_GAME_WHERE.matcher(s)).matches())
            return m.group(1) + "（当前 Wi-Fi）";
        if ((m = P_OPEN_APP_TAP_PLAY.matcher(s)).matches())
            return "打开 " + m.group(1) + " 并点击「开始游戏」。";
        if ((m = P_BUILD_LOG_OF.matcher(s)).matches())
            return m.group(1) + " 的构建日志";
        if ((m = P_NOW_WATTS.matcher(s)).matches())
            return "当前 " + m.group(1) + " W";
        if ((m = P_NOW_PREFIX.matcher(s)).matches()) {
            String inner = tr(m.group(1));
            if (!inner.equals(m.group(1))) return "当前：" + inner;
        }
        if ((m = P_SHARE_LOG_OF.matcher(s)).matches() && s.endsWith("'s log"))
            return "分享 " + m.group(1) + " 的日志";
        if ((m = P_GAMES_LIMIT.matcher(s)).matches())
            return "有 " + m.group(1) + " 款游戏在此设备上功能受限。";
        if ((m = P_SELFTEST_RUN.matcher(s)).matches())
            return "图形自检运行中（共 " + m.group(1) + " 帧，约 " + m.group(2) + " 秒）";
        if ((m = P_PASS_CODE.matcher(s)).matches())
            return "通过（返回码 " + m.group(1) + "）";
        if ((m = P_FAIL_CODE.matcher(s)).matches())
            return "失败（返回码 " + m.group(1) + "）";
        if ((m = P_GAME_OWN_DRV.matcher(s)).matches())
            return "该游戏使用独立 GPU 驱动：" + m.group(1);
        if ((m = P_BASE_VER.matcher(s)).matches())
            return "本体 " + m.group(1);
        if ((m = P_N_FOUND.matcher(s)).matches())
            return "找到 " + m.group(1) + " 个";
        if ((m = P_ABOUT_MIN.matcher(s)).matches())
            return "约 " + m.group(1) + " 分钟";
        if ((m = P_ABOUT_MIN_LEFT.matcher(s)).matches())
            return "剩余约 " + m.group(1) + " 分钟";
        if ((m = P_ABOUT_HM.matcher(s)).matches())
            return "约 " + m.group(1) + " 小时 " + m.group(2) + " 分钟";
        if ((m = P_NEEDS_SPACE_FREE.matcher(s)).matches())
            return "约需 " + m.group(1) + "，当前可用 " + m.group(2) + "。";
        if ((m = P_NEEDS_SPACE_ROUGH.matcher(s)).matches())
            return "约需 " + m.group(1) + "（粗略估算）。";
        if ((m = P_COMPANION_VER.matcher(s)).matches()) {
            String st = m.group(3);
            String statusZh = st.equals("not installed") ? "未安装" : st.equals("after the build") ? "构建后安装" : "已安装";
            return "版本 " + m.group(1) + "，" + m.group(2) + "，" + statusZh;
        }
        if ((m = P_STEP_STOPPED_ERR.matcher(s)).matches())
            return tr(m.group(1)) + "遇到意外错误并停止。请点击「重试」；如果再次失败，请分享构建日志反馈问题。";
        if ((m = P_MAKING_SHADERS_PROG.matcher(s)).matches())
            return "正在为本机生成着色器：" + m.group(1) + " / " + m.group(2);
        if ((m = P_FINDING_SHADERS_PROG.matcher(s)).matches())
            return "正在查找着色器：" + m.group(1) + " / " + m.group(2) + " 个文件";
        if ((m = P_TESTED_ON.matcher(s)).matches()) {
            String target = m.group(1);
            return "your GPU".equals(target) ? "已在你的 GPU 上实测" : "已在 " + tr(target) + " 上实测";
        }
        if ((m = P_ALL_TESTS_N.matcher(s)).matches())
            return "全部测试（" + m.group(1) + "）";
        if ((m = P_ALL_TESTS_OF.matcher(s)).matches())
            return m.group(1) + " 的全部测试";
        if ((m = P_PLAYING_FOR.matcher(s)).matches())
            return "已游玩 " + tr(m.group(1));
        if ((m = P_YOU_PLAYED.matcher(s)).matches())
            return "本次游玩 " + tr(m.group(1));
        if ((m = P_PLAY_FOR.matcher(s)).matches())
            return "目标续航 " + tr(m.group(1));
        if ((m = P_BUILT_WITHOUT.matcher(s)).matches())
            return "已构建（缺少 " + m.group(1) + " / " + m.group(2) + " 个着色器）";
        if ((m = P_GO_BACK_TO.matcher(s)).matches())
            return "回退至 " + tr(m.group(1));
        if ((m = P_UPDATE_TO.matcher(s)).matches())
            return "更新至 " + m.group(1);
        if ((m = P_SWITCH_SIGNED.matcher(s)).matches())
            return "切换至官方签名版 " + m.group(1);
        if ((m = P_WHATS_NEW_IN.matcher(s)).matches())
            return m.group(1) + " 更新内容";
        if ((m = P_FIX_READY.matcher(s)).matches())
            return m.group(1) + " 有可用修复";
        if ((m = P_NEEDS_SIGNED_KIT.matcher(s)).matches())
            return m.group(1) + " 需要官方签名套件";
        if ((m = P_JOINED_AGO.matcher(s)).matches()) {
            String u = m.group(2).startsWith("min") ? "分钟" : m.group(2).equals("hour") ? "小时" : "天";
            return m.group(1) + " " + u + "前加入";
        }
        if ((m = P_PHONE_GPU.matcher(s)).matches())
            return "本机 GPU 为 " + m.group(1) + "。" + tr(m.group(2));
        if ((m = P_LOOK_ADRENO.matcher(s)).matches())
            return "请选择适配 Adreno " + m.group(1) + " 的驱动。";
        if ((m = P_OWN_DRIVER_FOR.matcher(s)).matches())
            return "本机 " + m.group(1) + " 的系统自带驱动。";
        if ((m = P_NOT_MADE_FOR_GPU.matcher(s)).matches())
            return "不适用于本机的 " + m.group(1);
        if ((m = P_MADE_FOR_GPU.matcher(s)).matches())
            return "适用于 " + m.group(1);
        if ((m = P_AS_IN_SETTINGS.matcher(s)).matches())
            return "跟随全局设置：" + tr(m.group(1));
        if ((m = P_NEW_IN.matcher(s)).matches())
            return m.group(1) + " 新增";
        if ((m = P_WITH_GAME_VER.matcher(s)).matches())
            return "对应游戏版本 " + m.group(1);
        if ((m = P_TO_LAST.matcher(s)).matches())
            return "预计还可续航 " + tr(m.group(1));
        if ((m = P_NO_GAME_MATCH.matcher(s)).matches())
            return "未找到匹配「" + m.group(1) + "」的游戏";
        if ((m = P_CHEATS_FOR.matcher(s)).matches())
            return m.group(1) + " 的金手指";
        if ((m = P_NO_CHEATS_FOR.matcher(s)).matches())
            return m.group(1) + " 暂无金手指";
        if ((m = P_PRESS_BTN_FOR.matcher(s)).matches())
            return "请按下「" + tr(m.group(1)) + "」对应的按键";
        if ((m = P_TURBO_PRESS.matcher(s)).matches())
            return "连发：" + m.group(1);
        if ((m = P_HOLD_BTN_FOR.matcher(s)).matches())
            return "按住按键 " + m.group(1);
        if ((m = P_READY_IN.matcher(s)).matches())
            return "已就绪，用时 " + tr(m.group(1));
        if ((m = P_BUILT_WITH.matcher(s)).matches())
            return "构建所用：" + tr(m.group(1));
        if ((m = P_NEEDS_ANY.matcher(s)).matches())
            return "需要 " + tr(m.group(1));
        if ((m = P_MIN_ONLY.matcher(s)).matches())
            return m.group(1) + " 分钟";
        return null;
    }

    private static String unescape(String s) {
        if (s.indexOf('\\') < 0) return s;
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                if (n == 'n') sb.append('\n');
                else if (n == 't') sb.append('\t');
                else if (n == '\\') sb.append('\\');
                else { sb.append('\\'); sb.append(n); }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
