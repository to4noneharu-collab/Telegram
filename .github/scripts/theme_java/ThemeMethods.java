    // PG_THEME_PROFILE
    public static JSONObject pgCapture() throws Exception {
        if (previousTheme != null || changingWallpaper || themesDict == null || currentDayTheme == null) {
            return null;
        }
        JSONObject result = new JSONObject();
        result.put("day", currentDayTheme.getKey());
        if (currentNightTheme != null) {
            result.put("night", currentNightTheme.getKey());
        }
        JSONObject accents = new JSONObject();
        for (ThemeInfo info : themesDict.values()) {
            if (info.assetName != null && info.accentBaseColor != 0) {
                accents.put(info.assetName, info.currentAccentId);
            }
        }
        result.put("accents", accents);
        JSONObject walls = new JSONObject();
        SharedPreferences config = ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE);
        for (java.util.Map.Entry<String, ?> entry : config.getAll().entrySet()) {
            if (entry.getKey().endsWith("_owp") && entry.getValue() instanceof String) {
                walls.put(entry.getKey(), entry.getValue());
            }
        }
        result.put("walls", walls);
        result.put("autoType", selectedAutoNightType);
        result.put("autoByLocation", autoNightScheduleByLocation);
        result.put("autoBrightness", (double) autoNightBrighnessThreshold);
        result.put("autoStart", autoNightDayStartTime);
        result.put("autoEnd", autoNightDayEndTime);
        result.put("autoSunrise", autoNightSunriseTime);
        result.put("autoSunset", autoNightSunsetTime);
        result.put("autoCity", autoNightCityName);
        result.put("autoLat", Double.doubleToRawLongBits(autoNightLocationLatitude));
        result.put("autoLon", Double.doubleToRawLongBits(autoNightLocationLongitude));
        if (!SharedConfig.fontSizeIsDefault) {
            result.put("font", SharedConfig.fontSize);
        }
        result.put("radius", SharedConfig.bubbleRadius);
        return result;
    }

    public static void pgRestore(JSONObject profile) throws Exception {
        boolean wasNight = currentTheme == currentNightTheme && currentTheme != currentDayTheme;
        cancelAutoNightThemeCallbacks();

        SharedPreferences config = ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE);
        SharedPreferences.Editor editor = config.edit();
        for (String key : config.getAll().keySet()) {
            if (key.endsWith("_owp")) {
                editor.remove(key);
            }
        }
        JSONObject walls = profile.getJSONObject("walls");
        for (java.util.Iterator<String> it = walls.keys(); it.hasNext(); ) {
            String key = it.next();
            editor.putString(key, walls.getString(key));
        }
        JSONObject accents = profile.getJSONObject("accents");
        for (ThemeInfo info : themesDict.values()) {
            // обнуляем напрямую: setOverrideWallpaper удалил бы файлы обоев
            info.overrideWallpaper = null;
            if (info.themeAccents != null) {
                for (ThemeAccent accent : info.themeAccents) {
                    accent.overrideWallpaper = null;
                }
            }
            if (info.assetName != null && info.accentBaseColor != 0) {
                int fallback = info.firstAccentIsDefault ? DEFALT_THEME_ACCENT_ID : 0;
                int id = accents.optInt(info.assetName, fallback);
                info.currentAccentId = info.themeAccentsMap.get(id) == null ? fallback : id;
                editor.putInt("accent_current_" + info.assetName, info.currentAccentId);
            }
        }
        editor.commit();
        for (ThemeInfo info : themesDict.values()) {
            info.loadWallpapers(config);
            ThemeAccent accent = info.getAccent(false);
            if (accent != null) {
                info.overrideWallpaper = accent.overrideWallpaper;
            }
        }

        ThemeInfo day = themesDict.get(profile.optString("day"));
        if (day != null) {
            currentDayTheme = day;
        }
        ThemeInfo night = themesDict.get(profile.optString("night"));
        if (night != null) {
            currentNightTheme = night;
        }
        selectedAutoNightType = profile.optInt("autoType", selectedAutoNightType);
        autoNightScheduleByLocation = profile.optBoolean("autoByLocation", autoNightScheduleByLocation);
        autoNightBrighnessThreshold = (float) profile.optDouble("autoBrightness", autoNightBrighnessThreshold);
        autoNightDayStartTime = profile.optInt("autoStart", autoNightDayStartTime);
        autoNightDayEndTime = profile.optInt("autoEnd", autoNightDayEndTime);
        autoNightSunriseTime = profile.optInt("autoSunrise", autoNightSunriseTime);
        autoNightSunsetTime = profile.optInt("autoSunset", autoNightSunsetTime);
        autoNightCityName = profile.optString("autoCity", autoNightCityName);
        if (profile.has("autoLat")) {
            autoNightLocationLatitude = Double.longBitsToDouble(profile.getLong("autoLat"));
            autoNightLocationLongitude = Double.longBitsToDouble(profile.getLong("autoLon"));
        }
        saveAutoNightThemeConfig();

        SharedConfig.fontSizeIsDefault = !profile.has("font");
        SharedConfig.fontSize = profile.optInt("font", AndroidUtilities.isTablet() && !AndroidUtilities.isFold() ? 18 : 16);
        SharedConfig.bubbleRadius = profile.optInt("radius", 17);
        SharedPreferences.Editor main = MessagesController.getGlobalMainSettings().edit();
        main.putString("theme", currentDayTheme.getKey());
        main.putInt("bubbleRadius", SharedConfig.bubbleRadius);
        if (SharedConfig.fontSizeIsDefault) {
            main.remove("fons_size");
        } else {
            main.putInt("fons_size", SharedConfig.fontSize);
        }
        main.commit();
        SharedPreferences.Editor last = config.edit().putString("lastDayTheme", currentDayTheme.getKey());
        if (currentNightTheme != null) {
            last.putString("lastDarkTheme", currentNightTheme.getKey());
        }
        last.commit();

        createCommonMessageResources();
        int switchTo = needSwitchToTheme();
        boolean isNight = currentNightTheme != null && (switchTo == 2 || switchTo == 0 && wasNight);
        isInNigthMode = isNight;
        applyTheme(isNight ? currentNightTheme : currentDayTheme, false, false, isNight);
        AndroidUtilities.runOnUIThread(Theme::checkAutoNightThemeConditions);
    }

