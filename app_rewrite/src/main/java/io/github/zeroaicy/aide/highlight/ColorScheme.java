package io.github.zeroaicy.aide.highlight;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * A named set of editor colors. A scheme keeps separate light and dark colors so it can be
 * used with either app theme, plus optional font styles.
 */
public class ColorScheme {

        public static final String DEFAULT_ID = "default";
        public static final String DEFAULT_NAME = "Default";

        private final String id;
        private String name;

        private final Map<String, Integer> lightColors = new HashMap<String, Integer>();
        private final Map<String, Integer> darkColors = new HashMap<String, Integer>();
        private final Map<String, Integer> typefaceStyles = new HashMap<String, Integer>();

        public ColorScheme(String id, String name) {
                this.id = id;
                this.name = name;
        }

        public static ColorScheme createDefault() {
                return new ColorScheme(DEFAULT_ID, DEFAULT_NAME);
        }

        public String getId() {
                return this.id;
        }

        public String getName() {
                return this.name;
        }

        public void setName(String name) {
                this.name = name;
        }

        public boolean isDefault() {
                return DEFAULT_ID.equals(this.id);
        }

        public void setColor(String key, int color, boolean isLight) {
                if (isLight) {
                        this.lightColors.put(key, Integer.valueOf(color));
                } else {
                        this.darkColors.put(key, Integer.valueOf(color));
                }
        }

        public Integer getColor(String key, boolean isLight) {
                return isLight ? this.lightColors.get(key) : this.darkColors.get(key);
        }

        public void removeColors(boolean isLight) {
                if (isLight) {
                        this.lightColors.clear();
                } else {
                        this.darkColors.clear();
                }
        }

        public boolean hasColors(boolean isLight) {
                return !(isLight ? this.lightColors : this.darkColors).isEmpty();
        }

        public void setTypefaceStyle(String key, int typefaceStyle) {
                this.typefaceStyles.put(key, Integer.valueOf(typefaceStyle));
        }

        public Integer getTypefaceStyle(String key) {
                return this.typefaceStyles.get(key);
        }

        public JSONObject toJson() throws JSONException {
                JSONObject json = new JSONObject();
                json.put("id", this.id);
                json.put("name", this.name);
                json.put("light", colorsToJson(this.lightColors));
                json.put("dark", colorsToJson(this.darkColors));
                json.put("typeface", colorsToJson(this.typefaceStyles));
                return json;
        }

        public static ColorScheme fromJson(JSONObject json) throws JSONException {
                ColorScheme scheme = new ColorScheme(json.getString("id"), json.getString("name"));
                readColors(json.optJSONObject("light"), scheme.lightColors);
                readColors(json.optJSONObject("dark"), scheme.darkColors);
                readColors(json.optJSONObject("typeface"), scheme.typefaceStyles);
                return scheme;
        }

        private static JSONObject colorsToJson(Map<String, Integer> colors) throws JSONException {
                JSONObject json = new JSONObject();
                for (Map.Entry<String, Integer> entry : colors.entrySet()) {
                        json.put(entry.getKey(), entry.getValue().intValue());
                }
                return json;
        }

        private static void readColors(JSONObject json, Map<String, Integer> colors) {
                if (json == null) {
                        return;
                }
                Iterator<String> keys = json.keys();
                while (keys.hasNext()) {
                        String key = keys.next();
                        colors.put(key, Integer.valueOf(json.optInt(key)));
                }
        }
}
