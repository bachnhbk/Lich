package vn.lich.s24u;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.CancellationSignal;
import androidx.core.content.ContextCompat;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class WeatherHelper {
    public static class WeatherData {
        public String address = "P. Đức Xuân, T. Thái Nguyên";
        public int temp = 15;
        public int feelsLike = 15;
        public double windSpeed = 1.2;
        public int humidity = 96;
        public int rainChance = 0;
        public int weatherCode = 3;
        public String desc = "Nhiều mây";
        public String todayRange = "15°/17°";
        public int todayMin = 15;
        public int todayMax = 17;
        public String sunrise = "06:29";
        public String sunset = "17:15";
        public String fullJson = "";
        public String[] nextDates = {"18/12", "19/12", "20/12"};
        public String[] nextRanges = {"14°/20°", "13°/17°", "16°/17°"};
        public int[] nextMax = {20, 17, 17};
        public int[] nextCodes = {80, 61, 3};
        public String[] nextHourLabels = {"12:00", "13:00", "14:00", "15:00"};
        public int[] nextHourTemps = {18, 19, 18, 17};
        public int[] nextHourCodes = {2, 3, 3, 3};
    }

    public static WeatherData getCached(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("lich_prefs", Context.MODE_PRIVATE);
        WeatherData d = new WeatherData();
        String rawCached = prefs.getString("address", d.address);
        d.address = ensureAdminPrefix(rawCached);
        d.temp = prefs.getInt("temp", d.temp);
        d.humidity = prefs.getInt("humidity", d.humidity);
        d.rainChance = prefs.getInt("rain_chance", d.rainChance);
        d.weatherCode = prefs.getInt("wcode", d.weatherCode);
        d.desc = prefs.getString("desc", d.desc);
        d.todayRange = prefs.getString("today_range", d.todayRange);
        d.feelsLike = prefs.getInt("feels_like", d.temp);
        d.windSpeed = Double.longBitsToDouble(prefs.getLong("wind_speed", Double.doubleToLongBits(d.windSpeed)));
        d.todayMin = prefs.getInt("today_min", d.todayMin);
        d.todayMax = prefs.getInt("today_max", d.todayMax);
        d.sunrise = prefs.getString("sunrise", d.sunrise);
        d.sunset = prefs.getString("sunset", d.sunset);
        d.fullJson = prefs.getString("weather_full_json", "");
        for (int i = 0; i < 3; i++) {
            d.nextDates[i] = prefs.getString("nd_" + i, d.nextDates[i]);
            d.nextRanges[i] = prefs.getString("nr_" + i, d.nextRanges[i]);
            d.nextMax[i] = prefs.getInt("nmax_" + i, d.nextMax[i]);
            d.nextCodes[i] = prefs.getInt("ncode_" + i, d.nextCodes[i]);
        }
        for (int i = 0; i < 4; i++) {
            d.nextHourLabels[i] = prefs.getString("nhl_" + i, d.nextHourLabels[i]);
            d.nextHourTemps[i] = prefs.getInt("nht_" + i, d.nextHourTemps[i]);
            d.nextHourCodes[i] = prefs.getInt("nhc_" + i, d.nextHourCodes[i]);
        }
        return d;
    }

    private static Location getBestLocation(Context context) {
        boolean hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!hasCoarse && !hasFine) return null;

        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return null;

        Location fresh = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            String[] providers = {
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            };
            for (String provider : providers) {
                try {
                    if (!lm.isProviderEnabled(provider)) continue;
                    final Location[] holder = new Location[1];
                    CountDownLatch latch = new CountDownLatch(1);
                    lm.getCurrentLocation(provider, (CancellationSignal) null, context.getMainExecutor(), loc -> {
                        holder[0] = loc;
                        latch.countDown();
                    });
                    latch.await(provider.equals(LocationManager.GPS_PROVIDER) ? 5 : 4, TimeUnit.SECONDS);
                    if (holder[0] != null) {
                        if (fresh == null) {
                            fresh = holder[0];
                        } else {
                            // Prefer significantly newer or more accurate fix
                            boolean newer = holder[0].getTime() > fresh.getTime() + 60_000L;
                            boolean moreAcc = holder[0].hasAccuracy() && fresh.hasAccuracy()
                                    && holder[0].getAccuracy() + 20f < fresh.getAccuracy();
                            if (newer || moreAcc) fresh = holder[0];
                        }
                        if (fresh.hasAccuracy() && fresh.getAccuracy() <= 150f) break;
                    }
                } catch (Exception ignored) {}
            }
        }
        if (fresh != null) return fresh;

        Location best = null;
        for (String provider : lm.getProviders(true)) {
            try {
                Location loc = lm.getLastKnownLocation(provider);
                if (loc != null && (best == null || loc.getTime() > best.getTime())) {
                    best = loc;
                }
            } catch (SecurityException ignored) {}
        }
        return best;
    }

    private static boolean isThaiNguyenWard(String unitName) {
        if (unitName == null) return false;
        String u = unitName.trim();
        return u.matches("(?i)^(Đức Xuân|Bắc Kạn|Phan Đình Phùng|Quyết Thắng|Gia Sàng|Quan Triều|Tích Lương|Sông Công|Bách Quang|Bá Xuyên|Linh Sơn|Phúc Thuận|Phổ Yên|Vạn Xuân|Trung Thành)$");
    }

    private static String ensureAdminPrefix(String raw) {
        if (raw == null) return "";
        String s = raw.replace("📍", "").trim();
        if (s.isEmpty()) return "";
        s = s.replaceAll("(?i)^phường\\s+", "P. ")
             .replaceAll("(?i)^xã\\s+", "X. ")
             .replaceAll("(?i)^thị trấn\\s+", "TT. ")
             .replaceAll("(?i)^(.+?)\\s+ward(\\s*,.*)?$", "P. $1$2")
             .replaceAll("(?i)^(.+?)\\s+commune(\\s*,.*)?$", "X. $1$2")
             .replaceAll("(?i)^(.+?)\\s+township(\\s*,.*)?$", "TT. $1$2");

        int commaIdx = s.lastIndexOf(',');
        if (commaIdx > 0 && commaIdx < s.length() - 1) {
            String left = s.substring(0, commaIdx).trim();
            String right = s.substring(commaIdx + 1).trim();
            right = right.replaceFirst("(?i)^(tỉnh|thành phố|t\\.|tp\\.)\\s+", "").trim();
            String bareLeft = left.replaceFirst("(?i)^(P\\.|X\\.|TT\\.)\\s+", "").trim();
            if (right.equalsIgnoreCase("Thái Nguyên") || right.equalsIgnoreCase("Bắc Kạn")) {
                if (isThaiNguyenWard(bareLeft)) {
                    left = "P. " + bareLeft;
                } else if (!left.matches("(?i)^(P\\.|X\\.|TT\\.)\\s+.+") && !bareLeft.isEmpty() && !bareLeft.equalsIgnoreCase(right)) {
                    left = "X. " + bareLeft;
                }
            }
            if (right.matches("(?i)^(Hà Nội|Hồ Chí Minh|Đà Nẵng|Hải Phòng|Cần Thơ|Huế)$")) {
                right = "TP. " + right;
            } else if (!right.isEmpty()) {
                right = "T. " + right;
            }
            s = left + ", " + right;
        } else {
            String bare = s.replaceFirst("(?i)^(P\\.|X\\.|TT\\.)\\s+", "").trim();
            if (isThaiNguyenWard(bare)) {
                s = "P. " + bare;
            }
        }
        return s;
    }

    private static boolean isHamletOrVillageSub(String name) {
        if (name == null) return true;
        String t = name.trim();
        return t.isEmpty() || t.matches("(?i)^(thôn|bản|xóm|tổ|khu phố|khu|ấp|buôn|làng|khóm|đội|cụm)\\b.*");
    }

    private static String extractAdminFromFullLine(String full) {
        if (full == null || full.isEmpty()) return "";
        java.util.regex.Matcher mP = java.util.regex.Pattern.compile("(?i)(?:^|[,\\s])phường\\s+([^,]+)").matcher(full);
        if (mP.find()) return "P. " + mP.group(1).trim();
        java.util.regex.Matcher mT = java.util.regex.Pattern.compile("(?i)(?:^|[,\\s])thị trấn\\s+([^,]+)").matcher(full);
        if (mT.find()) return "TT. " + mT.group(1).trim();
        java.util.regex.Matcher mX = java.util.regex.Pattern.compile("(?i)(?:^|[,\\s])xã\\s+([^,]+)").matcher(full);
        if (mX.find()) {
            String cand = mX.group(1).trim();
            if (!isHamletOrVillageSub(cand)) return "X. " + cand;
        }
        return "";
    }

    private static String normalizeAdminUnit(String sub, String fullLine, String admin, boolean defaultCommune) {
        String s = sub != null ? sub.trim() : "";
        String full = fullLine != null ? fullLine : "";
        String adm = admin != null ? admin.trim() : "";

        adm = adm.replaceAll("(?i)^(tỉnh|thành phố|tp\\.?)\\s+", "").trim();

        String fromFull = extractAdminFromFullLine(full);
        if (!fromFull.isEmpty()) {
            s = fromFull;
        } else {
            if (isHamletOrVillageSub(s)) s = "";

            if (s.matches("(?i)^phường\\s+.+")) {
                s = "P. " + s.replaceFirst("(?i)^phường\\s+", "").trim();
            } else if (s.matches("(?i)^xã\\s+.+")) {
                s = "X. " + s.replaceFirst("(?i)^xã\\s+", "").trim();
            } else if (s.matches("(?i)^thị trấn\\s+.+")) {
                s = "TT. " + s.replaceFirst("(?i)^thị trấn\\s+", "").trim();
            } else if (s.matches("(?i)^.+\\s+ward$")) {
                s = "P. " + s.replaceFirst("(?i)\\s+ward$", "").trim();
            } else if (s.matches("(?i)^.+\\s+commune$")) {
                s = "X. " + s.replaceFirst("(?i)\\s+commune$", "").trim();
            } else if (s.matches("(?i)^.+\\s+township$")) {
                s = "TT. " + s.replaceFirst("(?i)\\s+township$", "").trim();
            } else if (!s.isEmpty() && !s.matches("(?i)^(P\\.|X\\.|TT\\.)\\s+.+")) {
                if (defaultCommune && !s.matches("(?i)^(quận|huyện|thị xã|thành phố|tp\\.|tx\\.|q\\.|h\\.)\\s+.+") && !s.equalsIgnoreCase(adm)) {
                    s = "X. " + s;
                }
            }
        }

        if (!s.isEmpty() && !adm.isEmpty() && !s.equalsIgnoreCase(adm)) {
            return ensureAdminPrefix(s + ", " + adm);
        }
        return ensureAdminPrefix(!s.isEmpty() ? s : adm);
    }

    private static String detectPrefixFromNominatim(double lat, double lon, String bareSub) {
        try {
            String urlStr = "https://nominatim.openstreetmap.org/reverse?format=json&addressdetails=1&zoom=14&lat=" + lat + "&lon=" + lon + "&accept-language=vi";
            HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestProperty("User-Agent", "LichS24U/6.5");
            conn.setConnectTimeout(4500);
            conn.setReadTimeout(4500);
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            JSONObject rootObj = new JSONObject(sb.toString());
            JSONObject addr = rootObj.optJSONObject("address");
            String displayName = rootObj.optString("display_name", "");
            String qSub = java.util.regex.Pattern.quote(bareSub.trim());
            if (java.util.regex.Pattern.compile("(?i)(?:^|[,\\s])phường\\s+" + qSub + "(?:$|[,\\s])").matcher(displayName).find()) {
                return "P. ";
            }
            if (java.util.regex.Pattern.compile("(?i)(?:^|[,\\s])thị trấn\\s+" + qSub + "(?:$|[,\\s])").matcher(displayName).find()) {
                return "TT. ";
            }
            if (java.util.regex.Pattern.compile("(?i)(?:^|[,\\s])xã\\s+" + qSub + "(?:$|[,\\s])").matcher(displayName).find()) {
                return "X. ";
            }
            if (addr != null) {
                String suburb = addr.optString("suburb", "").trim();
                String quarter = addr.optString("quarter", "").trim();
                String village = addr.optString("village", "").trim();
                if ((!suburb.isEmpty() && !isHamletOrVillageSub(suburb))
                        || (!quarter.isEmpty() && !isHamletOrVillageSub(quarter))
                        || java.util.regex.Pattern.compile("(?i)(?:^|[,\\s])phường\\s+").matcher(displayName).find()) {
                    return "P. ";
                }
                if (!village.isEmpty() && !isHamletOrVillageSub(village)) {
                    return "X. ";
                }
            }
        } catch (Exception ignored) {}
        return "";
    }

    private static String reverseGeocode(Context context, double lat, double lon) {
        String geoResult = null;
        try {
            Geocoder geocoder = new Geocoder(context, new Locale("vi", "VN"));
            List<Address> list = geocoder.getFromLocation(lat, lon, 3);
            if (list != null && !list.isEmpty()) {
                Address a = list.get(0);
                String admin = a.getAdminArea();
                StringBuilder flSb = new StringBuilder();
                for (Address candA : list) {
                    if (candA.getMaxAddressLineIndex() >= 0 && candA.getAddressLine(0) != null) {
                        if (flSb.length() > 0) flSb.append(" | ");
                        flSb.append(candA.getAddressLine(0));
                    }
                }
                String fullLine = flSb.toString();
                String sub = a.getSubLocality();
                if (isHamletOrVillageSub(sub)) sub = a.getLocality();
                if (isHamletOrVillageSub(sub)) sub = a.getSubAdminArea();

                String fromFull = extractAdminFromFullLine(fullLine);
                boolean hasExplicitPrefix = !fromFull.isEmpty()
                        || (sub != null && sub.matches("(?i)^(phường|xã|thị trấn|quận|huyện|thị xã|thành phố|p\\.|x\\.|tt\\.|tp\\.|tx\\.|q\\.|h\\.)\\b.*"))
                        || (sub != null && sub.matches("(?i)^.+\\s+(ward|commune|township)$"));

                if (!hasExplicitPrefix && sub != null && !isHamletOrVillageSub(sub)) {
                    String detectedPrefix = "";
                    try {
                        Geocoder enGeo = new Geocoder(context, Locale.US);
                        List<Address> enList = enGeo.getFromLocation(lat, lon, 3);
                        if (enList != null && !enList.isEmpty()) {
                            Address ea = enList.get(0);
                            String enFull = (ea.getMaxAddressLineIndex() >= 0 ? ea.getAddressLine(0) : "")
                                    + " " + (ea.getSubLocality() != null ? ea.getSubLocality() : "")
                                    + " " + (ea.getLocality() != null ? ea.getLocality() : "");
                            if (enFull.matches("(?i).*\\bward\\b.*")) detectedPrefix = "P. ";
                            else if (enFull.matches("(?i).*\\btownship\\b.*")) detectedPrefix = "TT. ";
                            else if (enFull.matches("(?i).*\\bcommune\\b.*")) detectedPrefix = "X. ";
                        }
                    } catch (Exception ignored) {}

                    if (detectedPrefix.isEmpty()) {
                        detectedPrefix = detectPrefixFromNominatim(lat, lon, sub);
                    }
                    if (!detectedPrefix.isEmpty()) {
                        sub = detectedPrefix + sub.trim();
                        hasExplicitPrefix = true;
                    }
                }

                boolean likelyCommune = (!hasExplicitPrefix && sub != null && !isHamletOrVillageSub(sub)
                    && !sub.matches("(?i)^(phường|thị trấn|quận|huyện|thị xã|thành phố|p\\.|x\\.|tt\\.|tp\\.|tx\\.|q\\.|h\\.)\\b.*")
                    && (admin == null || !sub.equalsIgnoreCase(admin.replaceAll("(?i)^(tỉnh|thành phố)\\s+", "").trim())));
                geoResult = normalizeAdminUnit(sub, fullLine, admin, likelyCommune);
                if (geoResult != null && !geoResult.isEmpty()) {
                    return geoResult;
                }
            }
        } catch (Exception ignored) {}

        try {
            String urlStr = "https://nominatim.openstreetmap.org/reverse?format=json&addressdetails=1&zoom=14&lat=" + lat + "&lon=" + lon + "&accept-language=vi";
            HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestProperty("User-Agent", "LichS24U/6.5");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            JSONObject rootObj = new JSONObject(sb.toString());
            JSONObject addr = rootObj.optJSONObject("address");
            String displayName = rootObj.optString("display_name", "");
            if (addr != null) {
                boolean isVillage = false;
                String sub = addr.optString("suburb", "");
                if (isHamletOrVillageSub(sub)) sub = addr.optString("quarter", "");
                if (isHamletOrVillageSub(sub)) {
                    sub = addr.optString("village", "");
                    if (!isHamletOrVillageSub(sub)) isVillage = true;
                }
                if (isHamletOrVillageSub(sub)) sub = addr.optString("town", "");
                if (isHamletOrVillageSub(sub)) {
                    sub = addr.optString("municipality", "");
                    if (!isHamletOrVillageSub(sub)) isVillage = true;
                }
                if (isHamletOrVillageSub(sub)) sub = addr.optString("city_district", "");
                if (isHamletOrVillageSub(sub)) sub = addr.optString("county", "");

                String city = addr.optString("state", addr.optString("city", addr.optString("province", "")));
                String nomResult = normalizeAdminUnit(sub, displayName, city, isVillage);
                if (nomResult != null && !nomResult.isEmpty()) {
                    return nomResult;
                }
            }
        } catch (Exception ignored) {}

        return geoResult;
    }

    public static WeatherData fetchAndCache(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("lich_prefs", Context.MODE_PRIVATE);
        WeatherData data = getCached(context);
        double lat = Double.longBitsToDouble(prefs.getLong("last_lat", Double.doubleToLongBits(22.583)));
        double lon = Double.longBitsToDouble(prefs.getLong("last_lon", Double.doubleToLongBits(105.750)));

        try {
            Location best = getBestLocation(context);
            if (best != null) {
                lat = best.getLatitude();
                lon = best.getLongitude();
                String addr = reverseGeocode(context, lat, lon);
                if (addr != null && !addr.trim().isEmpty()) {
                    data.address = addr;
                }
            }

            String urlStr = "https://api.open-meteo.com/v1/forecast?latitude=" + lat
                    + "&longitude=" + lon
                    + "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m"
                    + "&hourly=temperature_2m,precipitation_probability,weather_code"
                    + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset"
                    + "&cell_selection=nearest&timezone=Asia%2FHo_Chi_Minh&forecast_days=7";
            HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();

            JSONObject json = new JSONObject(sb.toString());
            JSONObject cur = json.getJSONObject("current");
            data.temp = (int) Math.round(cur.getDouble("temperature_2m"));
            data.feelsLike = (int) Math.round(cur.optDouble("apparent_temperature", data.temp));
            data.windSpeed = Math.round(cur.optDouble("wind_speed_10m", 1.2) * 10.0) / 10.0;
            data.humidity = (int) Math.round(cur.optDouble("relative_humidity_2m", 80.0));
            data.weatherCode = cur.optInt("weather_code", 3);
            data.desc = weatherDesc(data.weatherCode);

            JSONArray hourlyArr = new JSONArray();
            JSONObject hourly = json.optJSONObject("hourly");
            if (hourly != null) {
                JSONArray hTimes = hourly.optJSONArray("time");
                JSONArray hTemps = hourly.optJSONArray("temperature_2m");
                JSONArray hPops = hourly.optJSONArray("precipitation_probability");
                JSONArray hCodes = hourly.optJSONArray("weather_code");
                java.util.Calendar nowCal = java.util.Calendar.getInstance();
                String todayPrefix = String.format(Locale.US, "%04d-%02d-%02dT%02d",
                    nowCal.get(java.util.Calendar.YEAR),
                    nowCal.get(java.util.Calendar.MONTH) + 1,
                    nowCal.get(java.util.Calendar.DAY_OF_MONTH),
                    nowCal.get(java.util.Calendar.HOUR_OF_DAY));
                int startIdx = 0;
                if (hTimes != null) {
                    for (int i = 0; i < hTimes.length(); i++) {
                        if (hTimes.getString(i).compareTo(todayPrefix) >= 0) {
                            startIdx = i;
                            break;
                        }
                    }
                    for (int i = startIdx; i < Math.min(startIdx + 12, hTimes.length()); i++) {
                        JSONObject ho = new JSONObject();
                        String ts = hTimes.getString(i);
                        String timeStr = ts.length() >= 16 ? ts.substring(11, 16) : ts;
                        ho.put("time", timeStr);
                        ho.put("temp", hTemps != null ? (int) Math.round(hTemps.optDouble(i, data.temp)) : data.temp);
                        ho.put("pop", hPops != null ? hPops.optInt(i, 0) : 0);
                        int hc = hCodes != null ? hCodes.optInt(i, data.weatherCode) : data.weatherCode;
                        ho.put("code", hc);
                        ho.put("emoji", weatherEmojiForHour(hc, timeStr));
                        hourlyArr.put(ho);
                    }
                    for (int k = 0; k < 4 && k < hourlyArr.length(); k++) {
                        JSONObject hk = hourlyArr.optJSONObject(k);
                        if (hk != null) {
                            data.nextHourLabels[k] = hk.optString("time", data.nextHourLabels[k]);
                            data.nextHourTemps[k] = hk.optInt("temp", data.temp);
                            data.nextHourCodes[k] = hk.optInt("code", data.weatherCode);
                            if (k == 0) {
                                data.rainChance = hk.optInt("pop", 0);
                            }
                        }
                    }
                }
            }

            JSONArray dailyArr = new JSONArray();
            JSONObject daily = json.optJSONObject("daily");
            if (daily != null) {
                JSONArray times = daily.optJSONArray("time");
                JSONArray tmax = daily.optJSONArray("temperature_2m_max");
                JSONArray tmin = daily.optJSONArray("temperature_2m_min");
                JSONArray dPops = daily.optJSONArray("precipitation_probability_max");
                JSONArray wcodes = daily.optJSONArray("weather_code");
                JSONArray sunrises = daily.optJSONArray("sunrise");
                JSONArray sunsets = daily.optJSONArray("sunset");
                if (times != null && tmax != null && tmin != null && times.length() > 0) {
                    int tlo0 = (int) Math.round(tmin.getDouble(0));
                    int thi0 = (int) Math.round(tmax.getDouble(0));
                    data.todayMin = tlo0;
                    data.todayMax = thi0;
                    data.todayRange = tlo0 + "°/" + thi0 + "°";
                    if (sunrises != null && sunrises.length() > 0) {
                        String sr = sunrises.optString(0, "");
                        if (sr.length() >= 16) data.sunrise = sr.substring(11, 16);
                    }
                    if (sunsets != null && sunsets.length() > 0) {
                        String ss = sunsets.optString(0, "");
                        if (ss.length() >= 16) data.sunset = ss.substring(11, 16);
                    }

                    for (int i = 0; i < Math.min(7, times.length()); i++) {
                        String[] parts = times.getString(i).split("-");
                        String dStr = (parts.length == 3) ? (parts[2] + "/" + parts[1]) : times.getString(i);
                        int lo = (int) Math.round(tmin.getDouble(i));
                        int hi = (int) Math.round(tmax.getDouble(i));
                        int pop = dPops != null ? dPops.optInt(i, 0) : 0;
                        int dc = (wcodes != null && i < wcodes.length()) ? wcodes.optInt(i, 3) : 3;
                        JSONObject doObj = new JSONObject();
                        doObj.put("date", dStr);
                        doObj.put("min", lo);
                        doObj.put("max", hi);
                        doObj.put("pop", pop);
                        doObj.put("code", dc);
                        doObj.put("emoji", weatherEmoji(dc));
                        dailyArr.put(doObj);
                    }

                    for (int i = 1; i <= 3 && i < times.length(); i++) {
                        String[] parts = times.getString(i).split("-");
                        if (parts.length == 3) {
                            data.nextDates[i - 1] = parts[2] + "/" + parts[1];
                        }
                        int lo = (int) Math.round(tmin.getDouble(i));
                        int hi = (int) Math.round(tmax.getDouble(i));
                        data.nextRanges[i - 1] = lo + "°/" + hi + "°";
                        data.nextMax[i - 1] = hi;
                        if (wcodes != null && i < wcodes.length()) {
                            data.nextCodes[i - 1] = wcodes.optInt(i, 3);
                        }
                    }
                }
            }

            JSONObject fullObj = new JSONObject();
            fullObj.put("hourly", hourlyArr);
            fullObj.put("daily", dailyArr);
            data.fullJson = fullObj.toString();

            SharedPreferences.Editor ed = prefs.edit();
            ed.putLong("last_lat", Double.doubleToLongBits(lat));
            ed.putLong("last_lon", Double.doubleToLongBits(lon));
            ed.putString("address", data.address);
            ed.putInt("temp", data.temp);
            ed.putInt("feels_like", data.feelsLike);
            ed.putLong("wind_speed", Double.doubleToLongBits(data.windSpeed));
            ed.putInt("humidity", data.humidity);
            ed.putInt("rain_chance", data.rainChance);
            ed.putInt("wcode", data.weatherCode);
            ed.putString("desc", data.desc);
            ed.putString("today_range", data.todayRange);
            ed.putInt("today_min", data.todayMin);
            ed.putInt("today_max", data.todayMax);
            ed.putString("sunrise", data.sunrise);
            ed.putString("sunset", data.sunset);
            ed.putString("weather_full_json", data.fullJson);
            for (int i = 0; i < 3; i++) {
                ed.putString("nd_" + i, data.nextDates[i]);
                ed.putString("nr_" + i, data.nextRanges[i]);
                ed.putInt("nmax_" + i, data.nextMax[i]);
                ed.putInt("ncode_" + i, data.nextCodes[i]);
            }
            for (int i = 0; i < 4; i++) {
                ed.putString("nhl_" + i, data.nextHourLabels[i]);
                ed.putInt("nht_" + i, data.nextHourTemps[i]);
                ed.putInt("nhc_" + i, data.nextHourCodes[i]);
            }
            ed.putLong("weather_updated_at", System.currentTimeMillis());
            ed.apply();
        } catch (Exception ignored) {
        }
        return data;
    }

    public static String weatherDesc(int code) {
        if (code == 0) return "Trời quang";
        if (code <= 3) return "Nhiều mây";
        if (code <= 48) return "Sương mù";
        if (code <= 67) return "Có mưa";
        if (code >= 95) return "Dông";
        return "Mưa rào";
    }

    public static boolean isNightHour(int hour) {
        return hour >= 18 || hour < 6;
    }

    public static boolean isNightTimeLabel(String hhmm) {
        if (hhmm != null && hhmm.length() >= 2) {
            try {
                int colon = hhmm.indexOf(':');
                String hPart = colon > 0 ? hhmm.substring(0, colon).trim() : hhmm.substring(0, 2).trim();
                return isNightHour(Integer.parseInt(hPart));
            } catch (Exception ignored) {}
        }
        return isNightHour(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY));
    }

    public static String weatherEmoji(int code) {
        return weatherEmoji(code, false);
    }

    public static String weatherEmojiNow(int code) {
        int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        return weatherEmoji(code, isNightHour(h));
    }

    public static String weatherEmojiForHour(int code, String hhmm) {
        return weatherEmoji(code, isNightTimeLabel(hhmm));
    }

    public static String weatherEmoji(int code, boolean isNight) {
        if (isNight) {
            if (code == 0) return "🌙";
            if (code <= 48) return "☁️";
            if (code >= 95) return "⛈️";
            return "🌧️";
        }
        if (code == 0) return "☀️";
        if (code <= 2) return "⛅";
        if (code <= 48) return "☁️";
        if (code <= 67) return "🌧️";
        if (code >= 95) return "⛈️";
        return "🌦️";
    }
}
