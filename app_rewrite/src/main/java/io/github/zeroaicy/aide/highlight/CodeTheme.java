package io.github.zeroaicy.aide.highlight;

import android.content.Context;
import android.content.SharedPreferences;
import io.github.zeroaicy.util.ContextUtil;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;

public class CodeTheme {
        public static final int NORMAL = 0; //普通样式
        public static final int BOLD = 1; //字体加粗
        public static final int ITALIC = 2; //斜体
        public static final int BOLD_ITALIC = 3; //字体加粗+斜体

        public static final String CodeThemeName = "CodeThemePreferences";

        private static final String KEY_SCHEMES = "ColorSchemes";
        private static final String KEY_ACTIVE_SCHEME = "ActiveColorScheme";
        private static final String LEGACY_SCHEME_ID = "legacy_custom";

        static SharedPreferences codeThemePreferences;

        private static Context appContext;

        private static final List<ColorScheme> schemes = new ArrayList<ColorScheme>();
        private static ColorScheme activeScheme;

        public static void save(Context context, ColorKind colorKind, boolean isLight) {
                ColorScheme scheme = getActiveScheme();
                if (scheme == null || scheme.isDefault()) {
                        // Editing the built-in defaults turns them into an editable custom scheme.
                        scheme = createScheme(nextSchemeName());
                }
                scheme.setColor(colorKind.key, colorKind.getColor(context, isLight), isLight);
                if (colorKind.hasTypefaceStyle()) {
                        scheme.setTypefaceStyle(colorKind.key, colorKind.getTypefaceStyle());
                }
                persist();
        }

        public static void restore(boolean isLight) {
                ColorScheme scheme = getActiveScheme();
                if (scheme == null) {
                        return;
                }
                if (!scheme.isDefault()) {
                        scheme.removeColors(isLight);
                        persist();
                }
                applyScheme(scheme);
        }

        public static List<ColorScheme> getSchemes() {
                return Collections.unmodifiableList(schemes);
        }

        public static ColorScheme getActiveScheme() {
                if (activeScheme == null) {
                        activeScheme = findScheme(ColorScheme.DEFAULT_ID);
                }
                return activeScheme;
        }

        public static ColorScheme createScheme(String name) {
                ColorScheme scheme = new ColorScheme(UUID.randomUUID().toString(), name);
                if (appContext != null) {
                        for (ColorKind colorKind : colorKindMap.values()) {
                                scheme.setColor(colorKind.key, colorKind.getColor(appContext, true), true);
                                scheme.setColor(colorKind.key, colorKind.getColor(appContext, false), false);
                                if (colorKind.hasTypefaceStyle()) {
                                        scheme.setTypefaceStyle(colorKind.key, colorKind.getTypefaceStyle());
                                }
                        }
                }
                schemes.add(scheme);
                activeScheme = scheme;
                persist();
                applyScheme(scheme);
                return scheme;
        }

        public static boolean setActiveScheme(String id) {
                ColorScheme scheme = findScheme(id);
                if (scheme == null) {
                        return false;
                }
                activeScheme = scheme;
                persist();
                applyScheme(scheme);
                return true;
        }

        public static boolean renameActiveScheme(String name) {
                ColorScheme scheme = getActiveScheme();
                if (scheme == null || scheme.isDefault()) {
                        return false;
                }
                scheme.setName(name);
                persist();
                return true;
        }

        public static boolean deleteActiveScheme() {
                ColorScheme scheme = getActiveScheme();
                if (scheme == null || scheme.isDefault()) {
                        return false;
                }
                schemes.remove(scheme);
                activeScheme = findScheme(ColorScheme.DEFAULT_ID);
                persist();
                applyScheme(activeScheme);
                return true;
        }

        public static void applyScheme(ColorScheme scheme) {
                for (ColorKind colorKind : colorKindMap.values()) {
                        colorKind.restoreDefault(true, true);
                        colorKind.restoreDefault(false, false);
                        if (scheme == null) {
                                continue;
                        }
                        Integer lightColor = scheme.getColor(colorKind.key, true);
                        if (lightColor != null) {
                                colorKind.setCustomColor(lightColor.intValue(), true);
                        }
                        Integer darkColor = scheme.getColor(colorKind.key, false);
                        if (darkColor != null) {
                                colorKind.setCustomColor(darkColor.intValue(), false);
                        }
                        Integer typefaceStyle = scheme.getTypefaceStyle(colorKind.key);
                        if (typefaceStyle != null) {
                                colorKind.setTypefaceStyle(typefaceStyle.intValue());
                        }
                }
        }

        public static void init(Context context) {

                if (!ContextUtil.isMainProcess()) {
                        return;
                }

                if (codeThemePreferences != null) {
                        return;
                }
                appContext = context.getApplicationContext();
                codeThemePreferences = context.getSharedPreferences(CodeThemeName, Context.MODE_PRIVATE);

                loadSchemes();
                applyScheme(getActiveScheme());
        }

        private static void loadSchemes() {
                schemes.clear();
                schemes.add(ColorScheme.createDefault());

                String json = codeThemePreferences.getString(KEY_SCHEMES, null);
                if (json == null) {
                        migrateLegacyCustomColors();
                        return;
                }

                try {
                        JSONArray array = new JSONArray(json);
                        for (int i = 0; i < array.length(); i++) {
                                ColorScheme scheme = ColorScheme.fromJson(array.getJSONObject(i));
                                if (!scheme.isDefault()) {
                                        schemes.add(scheme);
                                }
                        }
                } catch (JSONException e) {
                        schemes.clear();
                        schemes.add(ColorScheme.createDefault());
                }

                ColorScheme scheme = findScheme(codeThemePreferences.getString(KEY_ACTIVE_SCHEME, ColorScheme.DEFAULT_ID));
                activeScheme = scheme == null ? schemes.get(0) : scheme;
        }

        private static void migrateLegacyCustomColors() {
                Map<String, ?> customColorMap = codeThemePreferences.getAll();
                ColorScheme legacyScheme = null;

                for (ColorKind colorKind : colorKindMap.values()) {
                        Object value = customColorMap.get(colorKind.key);
                        if (value instanceof String) {
                                try {
                                        long colorValue = new BigInteger((String) value, 16).longValue();
                                        int[] values = separateLong2int(colorValue);
                                        legacyScheme = ensureLegacyScheme(legacyScheme);
                                        legacyScheme.setColor(colorKind.key, values[0], true);
                                        legacyScheme.setColor(colorKind.key, values[1], false);
                                } catch (NumberFormatException e) {
                                        // Ignore malformed values so a broken entry cannot block startup.
                                }
                        }

                        Object typefaceStyle = customColorMap.get(colorKind.key + "_typefaceStyle");
                        if (typefaceStyle instanceof Integer) {
                                legacyScheme = ensureLegacyScheme(legacyScheme);
                                legacyScheme.setTypefaceStyle(colorKind.key, ((Integer) typefaceStyle).intValue());
                        }
                }

                if (legacyScheme != null) {
                        schemes.add(legacyScheme);
                        activeScheme = legacyScheme;
                        persist();
                        // The legacy keys are now represented by the migrated scheme.
                        SharedPreferences.Editor edit = codeThemePreferences.edit();
                        for (String key : customColorMap.keySet()) {
                                edit.remove(key);
                        }
                        edit.commit();
                        return;
                }

                activeScheme = schemes.get(0);
        }

        private static ColorScheme ensureLegacyScheme(ColorScheme scheme) {
                if (scheme == null) {
                        scheme = new ColorScheme(LEGACY_SCHEME_ID, "Custom");
                }
                return scheme;
        }

        private static void persist() {
                if (codeThemePreferences == null) {
                        return;
                }
                JSONArray array = new JSONArray();
                for (ColorScheme scheme : schemes) {
                        try {
                                array.put(scheme.toJson());
                        } catch (JSONException e) {
                                // Skip a scheme that cannot be encoded rather than losing all schemes.
                        }
                }
                SharedPreferences.Editor edit = codeThemePreferences.edit();
                edit.putString(KEY_SCHEMES, array.toString());
                if (activeScheme != null) {
                        edit.putString(KEY_ACTIVE_SCHEME, activeScheme.getId());
                }
                edit.commit();
        }

        private static ColorScheme findScheme(String id) {
                if (id != null) {
                        for (ColorScheme scheme : schemes) {
                                if (id.equals(scheme.getId())) {
                                        return scheme;
                                }
                        }
                }
                for (ColorScheme scheme : schemes) {
                        if (scheme.isDefault()) {
                                return scheme;
                        }
                }
                return null;
        }

        private static String nextSchemeName() {
                Set<String> names = new HashSet<String>();
                for (ColorScheme scheme : schemes) {
                        names.add(scheme.getName());
                }
                String base = "Custom";
                String name = base;
                int index = 2;
                while (names.contains(name)) {
                        name = base + " " + index;
                        index++;
                }
                return name;
        }

        static Map<String, ColorKind> colorKindMap = new HashMap<String, ColorKind>();
        static {
                init();
        }

        private static void init() {
                if (ContextUtil.isMainProcess()) {
                        // 方便查询
                        for (ColorKind colorKind : ColorKind.values()) {
                                colorKindMap.put(colorKind.key, colorKind);
                        }
                }
        }

        public static ColorKind getColorKind(String key) {
                return CodeTheme.colorKindMap.get(key);
        }
        public static int getColor(String colorKindKey, Context context, boolean isLight) {
                return CodeTheme.colorKindMap.get(colorKindKey).getColor(context, isLight);
        }
        public static int getTypefaceStyle(String colorKindKey) {
                return CodeTheme.colorKindMap.get(colorKindKey).getTypefaceStyle();
        }

        public static long combineInt2Long(int low, int high) {
                return ((long) low & 0xFFFFFFFFL) | (((long) high << 32) & 0xFFFFFFFF00000000L);
        }
        public static int[] separateLong2int(Long val) {
                int[] ret = new int[2];
                ret[0] = (int) (0xFFFFFFFFL & val);
                ret[1] = (int) ((0xFFFFFFFF00000000L & val) >> 32);
                return ret;
        }

}
