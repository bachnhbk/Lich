package vn.lich.s24u;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.InputStream;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class BlocRenderer {
    private static final String[] PROVERBS = {
        "“Gieo nhân lành, ắt gặt quả ngọt.”",
        "“Gia hòa vạn sự hưng.”",
        "“Có công mài sắt, có ngày nên kim.”",
        "“Một nụ cười bằng mười thang thuốc bổ.”",
        "“Uống nước nhớ nguồn, ăn quả nhớ kẻ trồng cây.”",
        "“Tâm an vạn sự an.”"
    };

    // Determine adjacent National Day holiday (1/9 or 3/9) automatically by year
    public static int getNationalDayAdjacentDay(int year) {
        Calendar sep2 = Calendar.getInstance();
        sep2.set(year, Calendar.SEPTEMBER, 2);
        int dow = sep2.get(Calendar.DAY_OF_WEEK);
        // Sun, Mon, Tue, Wed -> 1/9 (before 2/9); Thu, Fri, Sat -> 3/9 (after 2/9)
        if (dow == Calendar.THURSDAY || dow == Calendar.FRIDAY || dow == Calendar.SATURDAY) {
            return 3;
        }
        return 1;
    }

    public static boolean isRedCalendarDay(Calendar dateCal, LunarCalendar lCal) {
        int d = dateCal.get(Calendar.DAY_OF_MONTH);
        int m = dateCal.get(Calendar.MONTH) + 1;
        int y = dateCal.get(Calendar.YEAR);
        int dow = dateCal.get(Calendar.DAY_OF_WEEK);
        int ld = lCal.lunarDay;
        int lm = lCal.lunarMonth;
        if (dow == Calendar.SUNDAY) return true;
        // Solar Vietnamese holidays (including 27/7, 24/11, and year-adaptive 2-day 2/9)
        int adjSep = getNationalDayAdjacentDay(y);
        if ((d == 1 && m == 1) || (d == 30 && m == 4) || (d == 1 && m == 5)
                || (d == 27 && m == 7) || (m == 9 && (d == 2 || d == adjSep)) || (d == 24 && m == 11)) return true;
        // Lunar Tet: Mùng 1..5 tháng Giêng + Giỗ Tổ Hùng Vương 10/3
        if (!lCal.isLeap && lm == 1 && ld >= 1 && ld <= 5) return true;
        if (!lCal.isLeap && lm == 3 && ld == 10) return true;
        // Automatic Giao thừa (last day of lunar year: 29/12 AL or 30/12 AL depending on year)
        if (lm == 12 && ld >= 29) {
            Calendar nextDay = (Calendar) dateCal.clone();
            nextDay.add(Calendar.DAY_OF_MONTH, 1);
            LunarCalendar nextLunar = LunarCalendar.fromCalendar(nextDay);
            if (!nextLunar.isLeap && nextLunar.lunarMonth == 1 && nextLunar.lunarDay == 1) {
                return true;
            }
        }
        return false;
    }

    public static String getSpecialDayName(Calendar dateCal, LunarCalendar l) {
        int m = dateCal.get(Calendar.MONTH) + 1;
        int d = dateCal.get(Calendar.DAY_OF_MONTH);
        int dow = dateCal.get(Calendar.DAY_OF_WEEK);
        String lunarEv = null;
        if (l != null && !l.isLeap) {
            if (l.lunarMonth == 1 && l.lunarDay == 1) lunarEv = "MÙNG 1 TẾT NGUYÊN ĐÁN";
            else if (l.lunarMonth == 1 && l.lunarDay == 2) lunarEv = "MÙNG 2 TẾT NGUYÊN ĐÁN";
            else if (l.lunarMonth == 1 && l.lunarDay == 3) lunarEv = "MÙNG 3 TẾT NGUYÊN ĐÁN";
            else if (l.lunarMonth == 1 && l.lunarDay == 15) lunarEv = "TẾT NGUYÊN TIÊU (RẰM THÁNG GIÊNG)";
            else if (l.lunarMonth == 3 && l.lunarDay == 3) lunarEv = "TẾT HÀN THỰC (03/03 ÂM LỊCH)";
            else if (l.lunarMonth == 3 && l.lunarDay == 10) lunarEv = "GIỖ TỔ HÙNG VƯƠNG (10/03 ÂM LỊCH)";
            else if (l.lunarMonth == 4 && l.lunarDay == 15) lunarEv = "LỄ PHẬT ĐẢN (RẰM THÁNG TƯ ÂM LỊCH)";
            else if (l.lunarMonth == 5 && l.lunarDay == 5) lunarEv = "TẾT ĐOAN NGỌ (05/05 ÂM LỊCH)";
            else if (l.lunarMonth == 7 && l.lunarDay == 15) lunarEv = "LỄ VU LAN BÁO HIẾU (RẰM THÁNG BẢY ÂM LỊCH)";
            else if (l.lunarMonth == 8 && l.lunarDay == 15) lunarEv = "TẾT TRUNG THU (RẰM THÁNG TÁM ÂM LỊCH)";
            else if (l.lunarMonth == 9 && l.lunarDay == 9) lunarEv = "TẾT TRÙNG CỬU (09/09 ÂM LỊCH)";
            else if (l.lunarMonth == 10 && l.lunarDay == 10) lunarEv = "TẾT CƠM MỚI (10/10 ÂM LỊCH)";
            else if (l.lunarMonth == 12 && l.lunarDay == 23) lunarEv = "ÔNG CÔNG, ÔNG TÁO CHẦU TRỜI (23/12 ÂM LỊCH)";
            else if (l.lunarMonth == 12 && l.lunarDay >= 29) {
                Calendar next = (Calendar) dateCal.clone();
                next.add(Calendar.DAY_OF_MONTH, 1);
                LunarCalendar nextL = LunarCalendar.fromCalendar(next);
                if (!nextL.isLeap && nextL.lunarMonth == 1 && nextL.lunarDay == 1) {
                    lunarEv = "ĐÊM GIAO THỪA (TẤT NIÊN)";
                }
            }
        }

        String solarEv = null;
        if (m == 1 && d == 1) solarEv = "TẾT DƯƠNG LỊCH";
        else if (m == 1 && d == 6) solarEv = "NGÀY TỔNG TUYỂN CỬ ĐẦU TIÊN BẦU QUỐC HỘI VIỆT NAM (06/01/1946)";
        else if (m == 1 && d == 9) solarEv = "NGÀY TRUYỀN THỐNG HỌC SINH, SINH VIÊN VIỆT NAM (09/01/1950)";
        else if (m == 2 && d == 3) solarEv = "NGÀY THÀNH LẬP ĐẢNG CỘNG SẢN VIỆT NAM (03/02/1930)";
        else if (m == 2 && d == 14) solarEv = "NGÀY LỄ TÌNH NHÂN (VALENTINE)";
        else if (m == 2 && d == 27) solarEv = "NGÀY THẦY THUỐC VIỆT NAM (27/02/1955)";
        else if (m == 3 && d == 3) solarEv = "NGÀY TRUYỀN THỐNG BỘ ĐỘI BIÊN PHÒNG (03/03/1959)\nNGÀY BIÊN PHÒNG TOÀN DÂN (03/03/1989)";
        else if (m == 3 && d == 8) solarEv = "NGÀY QUỐC TẾ PHỤ NỮ (08/03/1910)";
        else if (m == 3 && d == 20) solarEv = "NGÀY QUỐC TẾ HẠNH PHÚC (20/03/2013)";
        else if (m == 3 && d == 26) solarEv = "NGÀY THÀNH LẬP ĐOÀN TNCS HỒ CHÍ MINH (26/03/1931)";
        else if (m == 3 && d == 27) solarEv = "NGÀY THỂ THAO VIỆT NAM (27/03/1946)";
        else if (m == 3 && d == 28) solarEv = "NGÀY TRUYỀN THỐNG DÂN QUÂN TỰ VỆ (28/03/1935)";
        else if (m == 4 && d == 7) solarEv = "NGÀY SỨC KHỎE THẾ GIỚI (07/04/1948)";
        else if (m == 4 && d == 21) solarEv = "NGÀY SÁCH VÀ VĂN HÓA ĐỌC VIỆT NAM (21/04/2014)";
        else if (m == 4 && d == 22) solarEv = "NGÀY TRÁI ĐẤT (22/04/1970)";
        else if (m == 4 && d == 30) solarEv = "NGÀY GIẢI PHÓNG MIỀN NAM, THỐNG NHẤT ĐẤT NƯỚC (30/04/1975)";
        else if (m == 5 && d == 1) solarEv = "NGÀY QUỐC TẾ LAO ĐỘNG (01/05/1886)";
        else if (m == 5 && d == 7) solarEv = "NGÀY CHIẾN THẮNG ĐIỆN BIÊN PHỦ (07/05/1954)";
        else if (m == 5 && d == 15) solarEv = "NGÀY THÀNH LẬP ĐỘI TNTP HỒ CHÍ MINH (15/05/1941)";
        else if (m == 5 && d == 19) solarEv = "NGÀY SINH CHỦ TỊCH HỒ CHÍ MINH (19/05/1890)";
        else if (m == 6 && d == 1) solarEv = "NGÀY QUỐC TẾ THIẾU NHI (01/06/1950)";
        else if (m == 6 && d == 5) solarEv = "NGÀY BÁC HỒ RA ĐI TÌM ĐƯỜNG CỨU NƯỚC (05/06/1911)\nNGÀY MÔI TRƯỜNG THẾ GIỚI (05/06/1972)";
        else if (m == 6 && d == 21) solarEv = "NGÀY BÁO CHÍ CÁCH MẠNG VIỆT NAM (21/06/1925)";
        else if (m == 6 && d == 28) solarEv = "NGÀY GIA ĐÌNH VIỆT NAM (28/06/2001)";
        else if (m == 7 && d == 11) solarEv = "NGÀY DÂN SỐ THẾ GIỚI (11/07/1987)";
        else if (m == 7 && d == 27) solarEv = "NGÀY THƯƠNG BINH - LIỆT SĨ (27/07/1947)";
        else if (m == 7 && d == 28) solarEv = "NGÀY THÀNH LẬP CÔNG ĐOÀN VIỆT NAM (28/07/1929)";
        else if (m == 8 && d == 19) solarEv = "NGÀY CÁCH MẠNG THÁNG TÁM THÀNH CÔNG (19/08/1945)\nNGÀY TRUYỀN THỐNG CÔNG AN NHÂN DÂN VIỆT NAM (19/08/1945)";
        else if (m == 9 && d == 2) solarEv = "NGÀY QUỐC KHÁNH NƯỚC CHXHCN VIỆT NAM (02/09/1945)";
        else if (m == 9 && d == getNationalDayAdjacentDay(dateCal.get(Calendar.YEAR))) solarEv = "NGHỈ LỄ QUỐC KHÁNH NƯỚC CHXHCN VIỆT NAM (02/09)";
        else if (m == 9 && d == 10) solarEv = "NGÀY THÀNH LẬP MẶT TRẬN TỔ QUỐC VIỆT NAM (10/09/1955)";
        else if (m == 10 && d == 1) solarEv = "NGÀY QUỐC TẾ NGƯỜI CAO TUỔI (01/10/1991)";
        else if (m == 10 && d == 10) solarEv = "NGÀY GIẢI PHÓNG THỦ ĐÔ (10/10/1954)\nNGÀY CHUYỂN ĐỔI SỐ QUỐC GIA (10/10/2022)";
        else if (m == 10 && d == 13) solarEv = "NGÀY DOANH NHÂN VIỆT NAM (13/10/2004)";
        else if (m == 10 && d == 14) solarEv = "NGÀY THÀNH LẬP HỘI NÔNG DÂN VIỆT NAM (14/10/1930)";
        else if (m == 10 && d == 15) solarEv = "NGÀY TRUYỀN THỐNG HỘI LIÊN HIỆP THANH NIÊN VIỆT NAM (15/10/1956)";
        else if (m == 10 && d == 20) solarEv = "NGÀY THÀNH LẬP HỘI LIÊN HIỆP PHỤ NỮ VIỆT NAM (20/10/1930)\nNGÀY PHỤ NỮ VIỆT NAM";
        else if (m == 11 && d == 9) solarEv = "NGÀY PHÁP LUẬT NƯỚC CHXHCN VIỆT NAM (09/11/1946)";
        else if (m == 11 && d == 18) solarEv = "NGÀY TRUYỀN THỐNG MẶT TRẬN TỔ QUỐC VIỆT NAM (18/11/1930)\nNGÀY HỘI ĐẠI ĐOÀN KẾT TOÀN DÂN TỘC";
        else if (m == 11 && d == 20) solarEv = "NGÀY NHÀ GIÁO VIỆT NAM (20/11/1982)";
        else if (m == 11 && d == 23) solarEv = "NGÀY DI SẢN VĂN HÓA VIỆT NAM (23/11/2005)\nNGÀY THÀNH LẬP HỘI CHỮ THẬP ĐỎ VIỆT NAM (23/11/1946)";
        else if (m == 11 && d == 24) solarEv = "NGÀY VĂN HÓA VIỆT NAM (24/11/1946)";
        else if (m == 12 && d == 1) solarEv = "NGÀY THẾ GIỚI PHÒNG CHỐNG AIDS (01/12/1988)";
        else if (m == 12 && d == 6) solarEv = "NGÀY THÀNH LẬP HỘI CỰU CHIẾN BINH VIỆT NAM (06/12/1989)";
        else if (m == 12 && d == 19) solarEv = "NGÀY TOÀN QUỐC KHÁNG CHIẾN (19/12/1946)";
        else if (m == 12 && d == 22) solarEv = "NGÀY THÀNH LẬP QUÂN ĐỘI NHÂN DÂN VIỆT NAM (22/12/1944)\nNGÀY HỘI QUỐC PHÒNG TOÀN DÂN (22/12/1989)";
        else if (m == 12 && d == 24) solarEv = "ĐÊM GIÁNG SINH (NOEL)";
        else if (m == 12 && d == 25) solarEv = "LỄ GIÁNG SINH (NOEL)";
        else if (m == 5 && dow == Calendar.SUNDAY && d >= 8 && d <= 14) solarEv = "NGÀY CỦA MẸ (MOTHER'S DAY)";
        else if (m == 6 && dow == Calendar.SUNDAY && d >= 15 && d <= 21) solarEv = "NGÀY CỦA CHA (FATHER'S DAY)";

        if (lunarEv != null && solarEv != null) {
            String firstSolar = solarEv.contains("\n") ? solarEv.substring(0, solarEv.indexOf("\n")) : solarEv;
            return lunarEv + "\n" + firstSolar;
        }
        return lunarEv != null ? lunarEv : solarEv;
    }

    private static Typeface tfBold() {
        return Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
    }

    private static Typeface tfMedium() {
        return Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
    }

    private static Typeface tfExtraBold() {
        return Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
    }

    private static Typeface tfQuoteItalic() {
        return Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC);
    }

    private static void drawCrispBoldText(Canvas canvas, String text, float x, float y, Paint p, float strokeFactor) {
        Paint.Style oldStyle = p.getStyle();
        float oldWidth = p.getStrokeWidth();
        Paint.Join oldJoin = p.getStrokeJoin();
        Paint.Cap oldCap = p.getStrokeCap();
        if (strokeFactor > 0f) {
            p.setStyle(Paint.Style.FILL_AND_STROKE);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(Math.max(1.0f, p.getTextSize() * strokeFactor));
        } else {
            p.setStyle(Paint.Style.FILL);
        }
        canvas.drawText(text, x, y, p);
        p.setStyle(oldStyle);
        p.setStrokeWidth(oldWidth);
        p.setStrokeJoin(oldJoin);
        p.setStrokeCap(oldCap);
    }

    private static List<String> wrapLines(String text, Paint paint, float maxWidth, int maxLines) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) return lines;
        String[] words = text.split("\\s+");
        StringBuilder current = new StringBuilder();
        for (String w : words) {
            String candidate = current.length() == 0 ? w : current + " " + w;
            if (paint.measureText(candidate) <= maxWidth) {
                current.setLength(0);
                current.append(candidate);
            } else {
                if (current.length() > 0) {
                    lines.add(current.toString());
                    current.setLength(0);
                    current.append(w);
                } else {
                    lines.add(w);
                }
                if (lines.size() >= maxLines) break;
            }
        }
        if (current.length() > 0 && lines.size() < maxLines) {
            lines.add(current.toString());
        }
        return lines;
    }

    private static final Bitmap[] MASCOT_CACHE = new Bitmap[12];
    private static final Bitmap[] YEAR_ART_CACHE = new Bitmap[12];

    private static Bitmap getYearArtworkBitmap(Context context, int year) {
        if (year < 2020 || year > 2031) return null;
        int idx = year - 2020;
        if (YEAR_ART_CACHE[idx] != null && !YEAR_ART_CACHE[idx].isRecycled()) {
            return YEAR_ART_CACHE[idx];
        }
        try (InputStream is = context.getAssets().open("www/years/year_" + year + ".png")) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap bmp = BitmapFactory.decodeStream(is, null, opts);
            if (bmp != null) YEAR_ART_CACHE[idx] = bmp;
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    // 12 mascot-matched metallic palettes: {outlineDark, rimMid, bodyTop, bodyBot}
    private static final int[][] ZODIAC_NUM_PALETTES = {
        {0xFF242838, 0xFF94A3B8, 0xFFF8FAFC, 0xFFCBD5E1}, // 0: Tý (Chuột - Bạch Kim)
        {0xFF451A10, 0xFFB86B3D, 0xFFFFDFC2, 0xFFE3A16B}, // 1: Sửu (Trâu - Đồng Đỏ)
        {0xFF4F180A, 0xFFD9731E, 0xFFFFE1B3, 0xFFF5A342}, // 2: Dần (Hổ - Hổ Phách Cam Lửa)
        {0xFF10362C, 0xFF3DA885, 0xFFD4FFE9, 0xFF7BE0BA}, // 3: Mão (Mèo - Ngọc Bích)
        {0xFF102446, 0xFF3B82C4, 0xFFD6F0FF, 0xFF7CC4FA}, // 4: Thìn (Rồng - Xanh Sapphire)
        {0xFF31144A, 0xFF9656BA, 0xFFF2DEFF, 0xFFC794EB}, // 5: Tỵ (Rắn - Tím Thạch Anh)
        {0xFF480A1C, 0xFFC4821E, 0xFFFFF8DC, 0xFFF2C249}, // 6: Ngọ (Ngựa - Vàng Kim Hoàng Gia)
        {0xFF461614, 0xFFB8862D, 0xFFFFF2CC, 0xFFE5B85C}, // 7: Mùi (Dê - Vàng Đồng Cổ)
        {0xFF4A1810, 0xFFD18A28, 0xFFFFECC2, 0xFFF0B14A}, // 8: Thân (Khỉ - Vàng Hổ Phách)
        {0xFF4E1412, 0xFFD9642C, 0xFFFFDAC2, 0xFFF29258}, // 9: Dậu (Gà - Vàng Cam Đỏ)
        {0xFF4A1820, 0xFFC87862, 0xFFFFE0D4, 0xFFEAA38C}, // 10: Tuất (Chó - Vàng Hồng)
        {0xFF4C1A24, 0xFFD48E72, 0xFFFFEBE0, 0xFFF2B69C}  // 11: Hợi (Lợn - Vàng Đào Ngọc Trai)
    };

    private static Bitmap getMascotBitmap(Context context, int chiIdx) {
        int idx = ((chiIdx % 12) + 12) % 12;
        if (MASCOT_CACHE[idx] != null && !MASCOT_CACHE[idx].isRecycled()) {
            return MASCOT_CACHE[idx];
        }
        try (InputStream is = context.getAssets().open("www/mascots/zodiac_" + idx + ".png")) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap bmp = BitmapFactory.decodeStream(is, null, opts);
            if (bmp != null) MASCOT_CACHE[idx] = bmp;
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    private static void addCalligDigitPath(Path p, char ch, float dx) {
        switch (ch) {
            case '0':
                p.moveTo(dx + 38, 14);
                p.cubicTo(dx + 6, 16, dx - 2, 52, dx + 6, 88);
                p.cubicTo(dx + 12, 114, dx + 42, 118, dx + 60, 100);
                p.cubicTo(dx + 74, 82, dx + 74, 38, dx + 56, 20);
                p.cubicTo(dx + 46, 12, dx + 32, 14, dx + 22, 22);
                break;
            case '1':
                p.moveTo(dx + 14, 34);
                p.cubicTo(dx + 28, 26, dx + 38, 18, dx + 44, 14);
                p.cubicTo(dx + 42, 46, dx + 40, 80, dx + 38, 112);
                p.moveTo(dx + 16, 112);
                p.cubicTo(dx + 32, 108, dx + 48, 114, dx + 62, 110);
                break;
            case '2':
                p.moveTo(dx + 28, 52);
                p.cubicTo(dx + 2, 50, dx + 2, 15, dx + 40, 14);
                p.cubicTo(dx + 72, 13, dx + 74, 48, dx + 46, 72);
                p.cubicTo(dx + 26, 90, dx + 10, 100, dx + 0, 112);
                p.cubicTo(dx + 26, 100, dx + 54, 116, dx + 74, 104);
                break;
            case '3':
                p.moveTo(dx + 10, 28);
                p.cubicTo(dx + 26, 10, dx + 68, 12, dx + 66, 38);
                p.cubicTo(dx + 64, 54, dx + 46, 60, dx + 30, 62);
                p.cubicTo(dx + 56, 62, dx + 74, 78, dx + 68, 100);
                p.cubicTo(dx + 62, 118, dx + 22, 118, dx + 6, 102);
                break;
            case '4':
                p.moveTo(dx + 52, 14);
                p.cubicTo(dx + 34, 40, dx + 18, 64, dx + 4, 82);
                p.lineTo(dx + 72, 82);
                p.moveTo(dx + 54, 16);
                p.cubicTo(dx + 52, 50, dx + 50, 82, dx + 50, 114);
                break;
            case '5':
                p.moveTo(dx + 66, 16);
                p.cubicTo(dx + 46, 14, dx + 26, 16, dx + 16, 18);
                p.lineTo(dx + 10, 56);
                p.cubicTo(dx + 34, 46, dx + 70, 56, dx + 68, 86);
                p.cubicTo(dx + 66, 112, dx + 30, 120, dx + 6, 104);
                break;
            case '6':
                p.moveTo(dx + 64, 14);
                p.cubicTo(dx + 22, 20, dx + 0, 56, dx + 4, 88);
                p.cubicTo(dx + 8, 114, dx + 40, 118, dx + 58, 102);
                p.cubicTo(dx + 74, 86, dx + 68, 58, dx + 44, 54);
                p.cubicTo(dx + 24, 52, dx + 12, 64, dx + 8, 78);
                break;
            case '7':
                p.moveTo(dx + 4, 26);
                p.cubicTo(dx + 24, 12, dx + 52, 20, dx + 72, 16);
                p.cubicTo(dx + 52, 48, dx + 34, 80, dx + 22, 114);
                break;
            case '8':
                p.moveTo(dx + 38, 14);
                p.cubicTo(dx + 8, 14, dx + 6, 46, dx + 36, 60);
                p.cubicTo(dx + 70, 74, dx + 68, 114, dx + 34, 114);
                p.cubicTo(dx + 0, 114, dx + 2, 74, dx + 36, 60);
                p.cubicTo(dx + 66, 46, dx + 64, 14, dx + 38, 14);
                break;
            case '9':
                p.moveTo(dx + 64, 44);
                p.cubicTo(dx + 62, 16, dx + 30, 12, dx + 12, 28);
                p.cubicTo(dx - 2, 44, dx + 6, 70, dx + 30, 72);
                p.cubicTo(dx + 50, 74, dx + 62, 60, dx + 64, 44);
                p.cubicTo(dx + 66, 80, dx + 44, 108, dx + 8, 114);
                break;
            default:
                break;
        }
    }

    private static float drawStylizedYearWithMascot(Context context, Canvas canvas, float startX, float centerY, float textSize, int year, int lunarYear) {
        Bitmap yearBmp = getYearArtworkBitmap(context, year);
        if (yearBmp != null && yearBmp.getHeight() > 0) {
            float h = textSize * 1.32f;
            float w = h * ((float) yearBmp.getWidth() / (float) yearBmp.getHeight());
            float top = centerY - h * 0.5f;
            Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            canvas.drawBitmap(yearBmp, null, new RectF(startX, top, startX + w, top + h), bp);
            return startX + w;
        }
        String yStr = String.valueOf(year);
        int chiIdx = ((lunarYear + 8) % 12 + 12) % 12;
        int[] pal = ZODIAC_NUM_PALETTES[chiIdx];

        float h = textSize * 1.24f;
        float s = h / 128f;
        float w = 368f * s;
        float ox = startX;
        float oy = centerY - h * 0.5f;

        canvas.save();
        canvas.translate(ox, oy);
        canvas.scale(s, s);

        Path p = new Path();
        // 1) First '2' + graceful S-wave bottom tail sweeping into bottom of '0'
        p.moveTo(44, 54);
        p.cubicTo(18, 52, 14, 16, 54, 14);
        p.cubicTo(88, 12, 92, 46, 66, 70);
        p.cubicTo(46, 88, 28, 98, 16, 110);
        p.cubicTo(48, 96, 86, 120, 138, 116);
        p.cubicTo(172, 114, 190, 94, 190, 62);

        // 2) Plump calligraphic oval '0' framing the mascot
        p.moveTo(156, 14);
        p.cubicTo(112, 18, 96, 52, 104, 88);
        p.cubicTo(110, 112, 138, 118, 160, 112);
        p.moveTo(130, 22);
        p.cubicTo(168, 12, 194, 38, 190, 72);
        p.cubicTo(186, 102, 162, 118, 132, 116);

        // 3) Third & fourth digits (supports all years 2000-2099!)
        if (yStr.length() == 4) {
            addCalligDigitPath(p, yStr.charAt(2), 200f);
            addCalligDigitPath(p, yStr.charAt(3), 284f);
        }

        // Plumper calligraphic strokes (3 unified passes: dark outline -> mid rim -> bright metallic core)
        Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
        rp.setStyle(Paint.Style.STROKE);
        rp.setStrokeCap(Paint.Cap.ROUND);
        rp.setStrokeJoin(Paint.Join.ROUND);

        rp.setColor(pal[0]);
        rp.setStrokeWidth(32.5f);
        canvas.drawPath(p, rp);

        rp.setColor(pal[1]);
        rp.setStrokeWidth(26.0f);
        canvas.drawPath(p, rp);

        rp.setShader(new LinearGradient(0, 12, 0, 118,
            new int[]{pal[2], pal[3]}, null, Shader.TileMode.CLAMP));
        rp.setStrokeWidth(19.8f);
        canvas.drawPath(p, rp);

        // Realistic mascot cleanly framed inside the oval '0'
        float cx = 146f, cy = 65f, rx = 31f, ry = 39f;
        Paint medP = new Paint(Paint.ANTI_ALIAS_FLAG);
        medP.setColor(0xFF3E051A);
        canvas.drawOval(new RectF(cx - rx, cy - ry, cx + rx, cy + ry), medP);

        Bitmap bmp = getMascotBitmap(context, chiIdx);
        if (bmp != null) {
            canvas.save();
            Path clip = new Path();
            clip.addOval(new RectF(cx - rx + 1.5f, cy - ry + 1.5f, cx + rx - 1.5f, cy + ry - 1.5f), Path.Direction.CW);
            canvas.clipPath(clip);
            Paint bmpP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            float sz = ry * 0.90f;
            canvas.drawBitmap(bmp, null, new RectF(cx - sz, cy - sz, cx + sz, cy + sz), bmpP);
            canvas.restore();
        }

        canvas.restore();
        return startX + w;
    }

    public static void drawBlocCard(Context context, Canvas canvas, float left, float top, float cardW, float totalH, boolean softBottomFade) {
        StyleConfig cfg = StyleConfig.load(context);
        float opacityFactor = Math.max(0.20f, Math.min(1.0f, cfg.glassOpacity / 100f));

        float stackDepth = totalH * 0.052f;
        float cardH = totalH - stackDepth;
        float radius = cardW * 0.055f;

        // 1. 3 stacked un-torn back paper sheets
        Paint backFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint backStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        backStroke.setStyle(Paint.Style.STROKE);
        backStroke.setStrokeWidth(Math.max(1.2f, cardW * 0.002f));
        backStroke.setColor(Color.argb(Math.round(130 * opacityFactor), 214, 211, 209));

        for (int s = 3; s >= 1; s--) {
            float inset = s * (cardW * 0.012f);
            float yOff = s * (stackDepth / 3f);
            int sheetAlpha = Math.round((205 - s * 28) * opacityFactor);
            backFill.setColor(Color.argb(Math.max(25, sheetAlpha), 250, 245, 238));
            RectF bRect = new RectF(left + inset, top + yOff, left + cardW - inset, top + cardH + yOff);
            canvas.drawRoundRect(bRect, radius, radius, backFill);
            canvas.drawRoundRect(bRect, radius, radius, backStroke);
        }

        // 2. Main Lịch Bloc sheet with user-adjustable glass opacity
        RectF cardRect = new RectF(left, top, left + cardW, top + cardH);
        Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        int aTop = Math.round(252 * Math.max(0.35f, opacityFactor));
        int aMid = Math.round(246 * Math.max(0.32f, opacityFactor));
        int aBot = Math.round((softBottomFade ? 228 : 244) * Math.max(0.28f, opacityFactor));
        cardPaint.setShader(new LinearGradient(0, cardRect.top, 0, cardRect.bottom,
            new int[]{Color.argb(aTop, 255, 252, 247), Color.argb(aMid, 255, 250, 243), Color.argb(aBot, 253, 247, 240)},
            new float[]{0f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(cardRect, radius, radius, cardPaint);

        Paint cardBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
        cardBorder.setStyle(Paint.Style.STROKE);
        cardBorder.setStrokeWidth(Math.max(1.5f, cardW * 0.0028f));
        cardBorder.setColor(Color.argb(Math.round(230 * Math.max(0.45f, opacityFactor)), 255, 255, 255));
        canvas.drawRoundRect(cardRect, radius, radius, cardBorder);

        // 3. Themed header bar
        float headerH = cardH * 0.142f;
        Path headerPath = new Path();
        float[] radii = {radius, radius, radius, radius, 0, 0, 0, 0};
        headerPath.addRoundRect(new RectF(cardRect.left, cardRect.top, cardRect.right, cardRect.top + headerH), radii, Path.Direction.CW);
        int hs = cfg.headerStartColor();
        int he = cfg.headerEndColor();
        int headerAlpha = 250;
        Paint headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        headerPaint.setShader(new LinearGradient(cardRect.left, cardRect.top, cardRect.right, cardRect.top,
            Color.argb(headerAlpha, Color.red(hs), Color.green(hs), Color.blue(hs)),
            Color.argb(headerAlpha, Color.red(he), Color.green(he), Color.blue(he)),
            Shader.TileMode.CLAMP));
        canvas.drawPath(headerPath, headerPaint);

        float rivetY = cardRect.top + headerH * 0.5f;
        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
        tp.setHinting(Paint.HINTING_ON);

        Calendar cal = Calendar.getInstance();
        int day = cal.get(Calendar.DAY_OF_MONTH);
        int month = cal.get(Calendar.MONTH) + 1;
        int year = cal.get(Calendar.YEAR);
        LunarCalendar lunar = LunarCalendar.fromCalendar(cal);
        WeatherHelper.WeatherData weather = WeatherHelper.getCached(context);
        String proverb = PROVERBS[(cal.get(Calendar.DAY_OF_YEAR) + cal.get(Calendar.HOUR_OF_DAY)) % PROVERBS.length];

        // Vietnamese & English month names
        String[] viMonths = {"", "THÁNG GIÊNG", "THÁNG HAI", "THÁNG BA", "THÁNG TƯ", "THÁNG NĂM", "THÁNG SÁU",
            "THÁNG BẢY", "THÁNG TÁM", "THÁNG CHÍN", "THÁNG MƯỜI", "THÁNG MƯỜI MỘT", "THÁNG MƯỜI HAI"};
        String[] enMonths = {"", "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"};
        String mVi = (month >= 1 && month <= 12) ? viMonths[month] : ("THÁNG " + month);
        String mEn = (month >= 1 && month <= 12) ? enMonths[month] : "";

        boolean isRedDay = isRedCalendarDay(cal, lunar);
        int mainDayColor = isRedDay ? Color.parseColor("#C62828") : cfg.accentColor();

        // Header aligned with the 2 columns below (58.5% left | 41.5% right Lunar column):
        // Right tab sits DIRECTLY above the Lunar column (just like reference image)
        float wdTabW = cardW * 0.415f;
        Path wdTabPath = new Path();
        float[] wdRadii = {0, 0, radius, radius, 0, 0, cardW * 0.042f, cardW * 0.042f};
        wdTabPath.addRoundRect(new RectF(cardRect.right - wdTabW, cardRect.top, cardRect.right, cardRect.top + headerH), wdRadii, Path.Direction.CW);
        Paint wdTabPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        wdTabPaint.setColor(isRedDay ? Color.parseColor("#C62828") : Color.argb(82, 255, 255, 255));
        canvas.drawPath(wdTabPath, wdTabPaint);

        tp.setTextAlign(Paint.Align.CENTER);
        tp.setFakeBoldText(false);
        tp.setTypeface(tfExtraBold());
        tp.setColor(Color.WHITE);
        tp.setTextSize(cardW * 0.038f);
        drawCrispBoldText(canvas, lunar.weekdayVi, cardRect.right - wdTabW / 2f, rivetY + tp.getTextSize() * 0.34f, tp, 0.030f);

        // Left header: stylized YEAR with Zodiac Mascot integrated into '0', then Month VI + EN centered
        float hdrStartX = cardRect.left + cardW * 0.032f;
        float afterYrX = drawStylizedYearWithMascot(context, canvas, hdrStartX, rivetY, cardW * 0.060f, year, lunar.lunarYear) + cardW * 0.014f;
        float monthBlockCenterX = (afterYrX + (cardRect.right - wdTabW - cardW * 0.012f)) / 2f;

        tp.setTextAlign(Paint.Align.CENTER);
        tp.setFakeBoldText(false);
        tp.setTypeface(tfExtraBold());
        tp.setColor(Color.WHITE);
        tp.setTextSize(cardW * 0.030f);
        drawCrispBoldText(canvas, mVi, monthBlockCenterX, rivetY - cardH * 0.008f, tp, 0.024f);

        tp.setTypeface(Typeface.create("cursive", Typeface.ITALIC));
        tp.setColor(Color.parseColor("#FEF9C3"));
        tp.setTextSize(cardW * 0.032f);
        canvas.drawText(mEn, monthBlockCenterX, rivetY + tp.getTextSize() * 1.05f, tp);

        // 4. Dashed tear line
        Paint dashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dashPaint.setStyle(Paint.Style.STROKE);
        dashPaint.setStrokeWidth(Math.max(1.2f, cardW * 0.0022f));
        dashPaint.setColor(Color.argb(115, 180, 160, 145));
        dashPaint.setPathEffect(new DashPathEffect(new float[]{cardW * 0.012f, cardW * 0.008f}, 0));
        float tearY = cardRect.top + headerH + cardH * 0.020f;
        canvas.drawLine(cardRect.left + cardW * 0.02f, tearY, cardRect.right - cardW * 0.02f, tearY, dashPaint);

        // 5. Middle section: HUGE Solar Hero (left 58%) + Modern Lunar Pillar (right 42%)
        float bodyTop = tearY + cardH * 0.015f;
        float bodyH = cardH * 0.460f;
        float divX = cardRect.left + cardW * 0.585f;
        float leftCenterX = (cardRect.left + cardW * 0.025f + divX) / 2f;

        // Huge bold Solar day number
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setTypeface(tfExtraBold());
        tp.setFakeBoldText(true);
        tp.setColor(mainDayColor);
        tp.setTextSize(cardW * 0.255f);
        String dayStr2 = String.format(java.util.Locale.US, "%02d", day);
        float solarBaseY = bodyTop + bodyH * 0.67f;
        Rect solarBounds = new Rect();
        tp.getTextBounds(dayStr2, 0, dayStr2.length(), solarBounds);
        float solarTopY = solarBaseY + solarBounds.top;
        drawCrispBoldText(canvas, dayStr2, leftCenterX, solarBaseY, tp, 0.044f);
        tp.setFakeBoldText(false);

        // Mini week strip directly under big solar day (NO "Lịch Xuân Phương Nam"!)
        float stripLeft = cardRect.left + cardW * 0.032f;
        float stripRight = divX - cardW * 0.024f;
        float stripTop = bodyTop + bodyH * 0.77f;
        float stripH = bodyH * 0.20f;
        float stripW = stripRight - stripLeft;
        float edgeW = stripW * 0.142f;
        float midW = (stripW - edgeW * 2f) / 7f;

        Calendar monday = (Calendar) cal.clone();
        monday.setFirstDayOfWeek(Calendar.MONDAY);
        int dow = monday.get(Calendar.DAY_OF_WEEK);
        int offsetToMon = (dow == Calendar.SUNDAY) ? -6 : (Calendar.MONDAY - dow);
        monday.add(Calendar.DAY_OF_MONTH, offsetToMon);
        int weekNum = cal.get(Calendar.WEEK_OF_YEAR);
        int dayOfYear = cal.get(Calendar.DAY_OF_YEAR);

        Paint cellBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        // Box 0: TUẦN <w> (wider pill + auto-fit label)
        RectF wkRect = new RectF(stripLeft, stripTop, stripLeft + edgeW - 1.5f, stripTop + stripH);
        cellBg.setColor(cfg.accentColor());
        canvas.drawRoundRect(wkRect, cardW * 0.008f, cardW * 0.008f, cellBg);
        tp.setColor(Color.WHITE);
        tp.setTypeface(tfBold());
        float wkLblSize = cardW * 0.013f;
        tp.setTextSize(wkLblSize);
        while (tp.measureText("TUẦN") > wkRect.width() * 0.86f && wkLblSize > cardW * 0.008f) {
            wkLblSize -= 0.5f;
            tp.setTextSize(wkLblSize);
        }
        canvas.drawText("TUẦN", wkRect.centerX(), wkRect.top + wkRect.height() * 0.36f, tp);
        tp.setTextSize(cardW * 0.021f);
        drawCrispBoldText(canvas, String.valueOf(weekNum), wkRect.centerX(), wkRect.top + wkRect.height() * 0.80f, tp, 0.022f);

        String[] shortDays = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
        for (int i = 0; i < 7; i++) {
            float cx = stripLeft + edgeW + i * midW;
            RectF dRect = new RectF(cx + 0.5f, stripTop, cx + midW - 1f, stripTop + stripH);
            int dNum = monday.get(Calendar.DAY_OF_MONTH);
            boolean isTodayCell = (monday.get(Calendar.YEAR) == year
                && monday.get(Calendar.MONTH) == cal.get(Calendar.MONTH)
                && dNum == day);
            if (isTodayCell) {
                cellBg.setColor(Color.argb(42, Color.red(cfg.accentColor()), Color.green(cfg.accentColor()), Color.blue(cfg.accentColor())));
                canvas.drawRoundRect(dRect, cardW * 0.008f, cardW * 0.008f, cellBg);
            }
            // Mini weekday header
            tp.setTextSize(cardW * 0.0135f);
            tp.setTypeface(tfBold());
            LunarCalendar cellLunar = LunarCalendar.fromCalendar(monday);
            boolean isCellRed = isRedCalendarDay(monday, cellLunar);
            tp.setColor(isCellRed ? Color.parseColor("#C62828") : (isTodayCell ? mainDayColor : Color.parseColor("#64748B")));
            canvas.drawText(shortDays[i], dRect.centerX(), dRect.top + dRect.height() * 0.36f, tp);
            // Day number
            tp.setTextSize(cardW * 0.020f);
            tp.setColor(isCellRed ? Color.parseColor("#C62828") : (isTodayCell ? mainDayColor : Color.parseColor("#243447")));
            drawCrispBoldText(canvas, String.valueOf(dNum), dRect.centerX(), dRect.top + dRect.height() * 0.80f, tp, isTodayCell ? 0.032f : 0.016f);
            monday.add(Calendar.DAY_OF_MONTH, 1);
        }

        // Box 8: NGÀY <dayOfYear> (wider pill + auto-fit label & number)
        RectF dyRect = new RectF(stripRight - edgeW + 1.5f, stripTop, stripRight, stripTop + stripH);
        cellBg.setColor(Color.parseColor("#0284C7"));
        canvas.drawRoundRect(dyRect, cardW * 0.008f, cardW * 0.008f, cellBg);
        tp.setColor(Color.WHITE);
        tp.setTypeface(tfBold());
        float dyLblSize = cardW * 0.013f;
        tp.setTextSize(dyLblSize);
        while (tp.measureText("NGÀY") > dyRect.width() * 0.86f && dyLblSize > cardW * 0.008f) {
            dyLblSize -= 0.5f;
            tp.setTextSize(dyLblSize);
        }
        canvas.drawText("NGÀY", dyRect.centerX(), dyRect.top + dyRect.height() * 0.36f, tp);
        float dyNumSize = cardW * 0.0185f;
        String dyStr = String.valueOf(dayOfYear);
        tp.setTextSize(dyNumSize);
        while (tp.measureText(dyStr) > dyRect.width() * 0.88f && dyNumSize > cardW * 0.011f) {
            dyNumSize -= 0.5f;
            tp.setTextSize(dyNumSize);
        }
        drawCrispBoldText(canvas, dyStr, dyRect.centerX(), dyRect.top + dyRect.height() * 0.80f, tp, 0.020f);

        // Subtle divider paint kept for weather strip (vertical Solar/Lunar divider removed cleanly)
        Paint divPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        divPaint.setColor(Color.argb(50, 120, 113, 108));
        divPaint.setStrokeWidth(Math.max(1.2f, cardW * 0.002f));

        // Border paint kept for bottom 3 forecast pills
        Paint lunarBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
        lunarBorder.setStyle(Paint.Style.STROKE);
        lunarBorder.setStrokeWidth(Math.max(1.2f, cardW * 0.002f));
        lunarBorder.setColor(Color.argb(105, 217, 179, 130));

        // Right column: exact match to reference image
        // Golden Lunar Day -> soft graceful italic Năm Can Chi -> EQUAL-size THÁNG / NGÀY / GIỜ -> thin gold line -> GIỜ HOÀNG ĐẠO
        float rightCenterX = (divX + (cardRect.right - cardW * 0.024f)) / 2f;
        tp.setTextAlign(Paint.Align.CENTER);

        tp.setColor(Color.parseColor("#CA8A04"));
        tp.setTypeface(tfExtraBold());
        tp.setFakeBoldText(true);
        tp.setTextSize(cardW * 0.112f);
        String lunarDayStr = String.valueOf(lunar.lunarDay);
        Rect lunarBounds = new Rect();
        tp.getTextBounds(lunarDayStr, 0, lunarDayStr.length(), lunarBounds);
        float lunarBaseY = solarTopY - lunarBounds.top;
        drawCrispBoldText(canvas, lunarDayStr, rightCenterX, lunarBaseY, tp, 0.038f);
        tp.setFakeBoldText(false);

        if (cfg.showCanChi) {
            tp.setColor(Color.parseColor("#CA8A04"));
            tp.setTypeface(Typeface.create("cursive", Typeface.ITALIC));
            tp.setTextSize(cardW * 0.030f);
            drawCrispBoldText(canvas, "Năm " + lunar.canChiYear, rightCenterX, bodyTop + bodyH * 0.440f, tp, 0.014f);
        }

        // Equal font size for THÁNG / NGÀY / GIỜ
        float infoSize = cardW * 0.0235f;
        tp.setTypeface(tfBold());
        tp.setTextSize(infoSize);
        tp.setColor(Color.parseColor("#1E293B"));
        String lMonthLabel = (lunar.lunarMonth == 1 ? "THÁNG GIÊNG" : (lunar.lunarMonth == 12 ? "THÁNG CHẠP" : "THÁNG " + lunar.lunarMonth)) + (lunar.isLeap ? " (N)" : "");
        drawCrispBoldText(canvas, lMonthLabel, rightCenterX, bodyTop + bodyH * 0.545f, tp, 0.018f);

        if (cfg.showCanChi) {
            tp.setColor(Color.parseColor("#243447"));
            drawCrispBoldText(canvas, ("NGÀY " + lunar.canChiDay).toUpperCase(), rightCenterX, bodyTop + bodyH * 0.625f, tp, 0.016f);

            // Compute current lunar hour Can-Chi (Giờ đầu ngày Tý)
            String[] chiHourArr = {"TÝ", "SỬU", "DẦN", "MÃO", "THÌN", "TỴ", "NGỌ", "MÙI", "THÂN", "DẬU", "TUẤT", "HỢI"};
            int curH = cal.get(Calendar.HOUR_OF_DAY);
            int curChiIdx = ((curH + 1) / 2) % 12;
            drawCrispBoldText(canvas, "GIỜ " + chiHourArr[curChiIdx], rightCenterX, bodyTop + bodyH * 0.705f, tp, 0.016f);

            // Compact tapered gold spindle divider (thick in center, sharp pointed at both ends)
            float mDivY = bodyTop + bodyH * 0.752f;
            float mHalfW = cardW * 0.115f;
            float mHalfH = Math.max(1.6f, cardW * 0.0032f);
            Path taperPath = new Path();
            taperPath.moveTo(rightCenterX - mHalfW, mDivY);
            taperPath.quadTo(rightCenterX, mDivY - mHalfH, rightCenterX + mHalfW, mDivY);
            taperPath.quadTo(rightCenterX, mDivY + mHalfH, rightCenterX - mHalfW, mDivY);
            taperPath.close();
            Paint miniDiv = new Paint(Paint.ANTI_ALIAS_FLAG);
            miniDiv.setStyle(Paint.Style.FILL);
            miniDiv.setShader(new LinearGradient(
                rightCenterX - mHalfW, mDivY, rightCenterX + mHalfW, mDivY,
                new int[]{Color.argb(30, 202, 138, 4), Color.argb(225, 202, 138, 4), Color.argb(245, 234, 179, 8), Color.argb(225, 202, 138, 4), Color.argb(30, 202, 138, 4)},
                new float[]{0f, 0.28f, 0.5f, 0.72f, 1f},
                Shader.TileMode.CLAMP
            ));
            canvas.drawPath(taperPath, miniDiv);

            tp.setColor(Color.parseColor("#475569"));
            tp.setTypeface(tfBold());
            tp.setTextSize(cardW * 0.0205f);
            drawCrispBoldText(canvas, "GIỜ HOÀNG ĐẠO", rightCenterX, bodyTop + bodyH * 0.825f, tp, 0.016f);

            String[] hdPartsRaw = (lunar.hoangDao != null ? lunar.hoangDao : "").split(",");
            List<String> chiNames = new ArrayList<>();
            for (String p : hdPartsRaw) {
                String t = p.trim();
                int sp = t.indexOf(' ');
                if (sp > 0) t = t.substring(0, sp);
                if (!t.isEmpty()) chiNames.add(t.toUpperCase());
            }
            int half = (chiNames.size() + 1) / 2;
            StringBuilder h1 = new StringBuilder();
            StringBuilder h2 = new StringBuilder();
            for (int i = 0; i < chiNames.size(); i++) {
                StringBuilder tgt = (i < half) ? h1 : h2;
                if (tgt.length() > 0) tgt.append(" • ");
                tgt.append(chiNames.get(i));
            }
            tp.setColor(Color.parseColor("#C62828"));
            tp.setTypeface(tfBold());
            tp.setTextSize(cardW * 0.0215f);
            if (h1.length() > 0) drawCrispBoldText(canvas, h1.toString(), rightCenterX, bodyTop + bodyH * 0.905f, tp, 0.020f);
            if (h2.length() > 0) drawCrispBoldText(canvas, h2.toString(), rightCenterX, bodyTop + bodyH * 0.980f, tp, 0.020f);
        }

        // 6. Proverb strip (dashed divider matching top tear line)
        float provDivY = bodyTop + bodyH + cardH * 0.015f;
        canvas.drawLine(cardRect.left + cardW * 0.025f, provDivY, cardRect.right - cardW * 0.025f, provDivY, dashPaint);

        float provCenterY = provDivY + cardH * 0.070f;
        String specialDay = getSpecialDayName(cal, lunar);
        tp.setTextAlign(Paint.Align.CENTER);
        if (specialDay != null && !specialDay.isEmpty()) {
            tp.setColor(Color.parseColor("#C62828"));
            tp.setTypeface(tfExtraBold());
            tp.setFakeBoldText(true);
            String[] spLines = specialDay.split("\n");
            if (spLines.length >= 2) {
                float spSize = cardW * 0.0245f;
                for (int li = 0; li < 2; li++) {
                    String ln = spLines[li].trim();
                    tp.setTextSize(spSize);
                    while (tp.measureText(ln) > cardW * 0.92f && spSize > cardW * 0.0155f) {
                        spSize -= 0.6f;
                        tp.setTextSize(spSize);
                    }
                }
                tp.setTextSize(spSize);
                drawCrispBoldText(canvas, spLines[0].trim(), cardRect.centerX(), provCenterY - cardH * 0.010f, tp, 0.020f);
                drawCrispBoldText(canvas, spLines[1].trim(), cardRect.centerX(), provCenterY + cardH * 0.036f, tp, 0.020f);
            } else {
                String spText = spLines[0].trim();
                float spSize = cardW * 0.029f;
                tp.setTextSize(spSize);
                while (tp.measureText(spText) > cardW * 0.92f && spSize > cardW * 0.0165f) {
                    spSize -= 0.8f;
                    tp.setTextSize(spSize);
                }
                drawCrispBoldText(canvas, spText, cardRect.centerX(), provCenterY + tp.getTextSize() * 0.35f, tp, 0.022f);
            }
            tp.setFakeBoldText(false);
        } else {
            tp.setColor(Color.parseColor("#5C343A"));
            tp.setTypeface(tfQuoteItalic());
            tp.setFakeBoldText(true);
            float qSize = cardW * 0.032f;
            tp.setTextSize(qSize);
            while (tp.measureText(proverb) > cardW * 0.90f && qSize > cardW * 0.020f) {
                qSize -= 1f;
                tp.setTextSize(qSize);
            }
            drawCrispBoldText(canvas, proverb, cardRect.centerX(), provCenterY + tp.getTextSize() * 0.35f, tp, 0.026f);
            tp.setFakeBoldText(false);
        }

        // 7. Bottom Weather strip (balanced 4 hourly pills matching reference)
        float wDivY = provDivY + cardH * 0.140f;
        canvas.drawLine(cardRect.left + cardW * 0.035f, wDivY, cardRect.right - cardW * 0.035f, wDivY, divPaint);

        float wAreaTop = wDivY + cardH * 0.020f;
        float wAreaH = cardRect.bottom - wAreaTop - cardH * 0.020f;

        // 3 balanced hourly pills on the right (synced with App layout, generous breathing room)
        float boxW = cardW * 0.100f;
        float boxGap = cardW * 0.011f;
        float pillsTotalW = boxW * 3f + boxGap * 2f;
        float startX = cardRect.right - cardW * 0.035f - pillsTotalW;
        float leftMaxW = startX - (cardRect.left + cardW * 0.035f) - cardW * 0.016f;

        // Top-left: Unified crimson #C62828 vector pin + #1E293B location text
        float locX = cardRect.left + cardW * 0.035f;
        float locY = wAreaTop + wAreaH * 0.30f;
        float pinR = cardW * 0.010f;
        float pinCx = locX + pinR;
        float pinCy = locY - pinR * 1.15f;
        Paint pinP = new Paint(Paint.ANTI_ALIAS_FLAG);
        pinP.setColor(Color.parseColor("#C62828"));
        canvas.drawCircle(pinCx, pinCy, pinR, pinP);
        Path pinTip = new Path();
        pinTip.moveTo(pinCx - pinR * 0.85f, pinCy + pinR * 0.35f);
        pinTip.lineTo(pinCx + pinR * 0.85f, pinCy + pinR * 0.35f);
        pinTip.lineTo(pinCx, pinCy + pinR * 1.95f);
        pinTip.close();
        canvas.drawPath(pinTip, pinP);
        pinP.setColor(Color.WHITE);
        canvas.drawCircle(pinCx, pinCy, pinR * 0.36f, pinP);

        float locTextX = locX + pinR * 2.7f;
        tp.setShadowLayer(Math.max(2f, cardW * 0.0022f), 0f, Math.max(1f, cardW * 0.0011f), Color.argb(178, 255, 255, 255));
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setTypeface(tfBold());
        tp.setFakeBoldText(true);
        tp.setColor(Color.parseColor("#0F172A"));
        float locSize = cardW * 0.031f;
        tp.setTextSize(locSize);
        String locText = weather.address.replace("📍", "").trim();
        while (tp.measureText(locText) > (leftMaxW - pinR * 2.7f) && locSize > cardW * 0.020f) {
            locSize -= 0.7f;
            tp.setTextSize(locSize);
        }
        drawCrispBoldText(canvas, locText, locTextX, locY, tp, 0.030f);

        // Bottom-left: Emoji + big bold temp + stacked (desc / range • 💧 humidity%)
        String emoji = WeatherHelper.weatherEmojiNow(weather.weatherCode);
        float tempY = wAreaTop + wAreaH * 0.82f;
        tp.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        tp.setTextSize(cardW * 0.052f);
        canvas.drawText(emoji, locX, tempY - cardW * 0.004f, tp);
        float emojiW = tp.measureText(emoji) + cardW * 0.012f;

        tp.setTypeface(tfExtraBold());
        tp.setFakeBoldText(true);
        tp.setColor(Color.parseColor("#0F172A"));
        tp.setTextSize(cardW * 0.062f);
        String tempStr = weather.temp + "°";
        drawCrispBoldText(canvas, tempStr, locX + emojiW, tempY, tp, 0.044f);
        float tempW = tp.measureText(tempStr) + cardW * 0.018f;
        tp.setFakeBoldText(false);

        float stackX = locX + emojiW + tempW;
        float stackMaxW = Math.max(cardW * 0.12f, startX - stackX - cardW * 0.014f);

        // Top stacked line: desc ("Nhiều mây")
        tp.setTypeface(tfBold());
        tp.setColor(Color.parseColor("#1E293B"));
        float descSz = cardW * 0.028f;
        tp.setTextSize(descSz);
        while (tp.measureText(weather.desc) > stackMaxW && descSz > cardW * 0.018f) {
            descSz -= 0.6f;
            tp.setTextSize(descSz);
        }
        drawCrispBoldText(canvas, weather.desc, stackX, wAreaTop + wAreaH * 0.62f, tp, 0.026f);

        // Bottom stacked line: "9°/19° • 💧 57%"
        tp.setTypeface(tfMedium());
        tp.setColor(Color.parseColor("#475569"));
        float metaSz = cardW * 0.024f;
        tp.setTextSize(metaSz);
        String metaStr = weather.todayRange + " • 💧" + weather.humidity + "% • ☂️" + weather.rainChance + "%";
        while (tp.measureText(metaStr) > stackMaxW && metaSz > cardW * 0.016f) {
            metaSz -= 0.6f;
            tp.setTextSize(metaSz);
        }
        drawCrispBoldText(canvas, metaStr, stackX, wAreaTop + wAreaH * 0.88f, tp, 0.020f);

        // Draw 4 hourly pills (current hour matches theme accent like T3 22; others frosted white/light slate)
        int accC = cfg.accentColor();
        Paint hiFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        hiFill.setColor(Color.argb(38, Color.red(accC), Color.green(accC), Color.blue(accC)));
        Paint hiBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
        hiBorder.setStyle(Paint.Style.STROKE);
        hiBorder.setStrokeWidth(Math.max(1.8f, cardW * 0.0028f));
        hiBorder.setColor(Color.argb(175, Color.red(accC), Color.green(accC), Color.blue(accC)));

        Paint normFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        normFill.setColor(Color.argb(Math.round(215 * Math.max(0.55f, opacityFactor)), 248, 250, 252));
        Paint normBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
        normBorder.setStyle(Paint.Style.STROKE);
        normBorder.setStrokeWidth(Math.max(1.2f, cardW * 0.0018f));
        normBorder.setColor(Color.parseColor("#E2E8F0"));

        tp.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < 3; i++) {
            float bx = startX + i * (boxW + boxGap);
            RectF fRect = new RectF(bx, wAreaTop + wAreaH * 0.04f, bx + boxW, wAreaTop + wAreaH * 0.96f);
            float rad = cardW * 0.020f;
            canvas.drawRoundRect(fRect, rad, rad, i == 0 ? hiFill : normFill);
            canvas.drawRoundRect(fRect, rad, rad, i == 0 ? hiBorder : normBorder);

            tp.setColor(Color.parseColor("#475569"));
            tp.setTypeface(tfMedium());
            tp.setTextSize(cardW * 0.0225f);
            String hourLbl = (weather.nextHourLabels != null && i < weather.nextHourLabels.length) ? weather.nextHourLabels[i] : "--:--";
            int hourTemp = (weather.nextHourTemps != null && i < weather.nextHourTemps.length) ? weather.nextHourTemps[i] : weather.temp;
            int hourCode = (weather.nextHourCodes != null && i < weather.nextHourCodes.length) ? weather.nextHourCodes[i] : weather.weatherCode;
            drawCrispBoldText(canvas, hourLbl, fRect.centerX(), fRect.top + fRect.height() * 0.27f, tp, 0.020f);

            tp.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
            tp.setTextSize(cardW * 0.031f);
            canvas.drawText(WeatherHelper.weatherEmojiForHour(hourCode, hourLbl), fRect.centerX(), fRect.top + fRect.height() * 0.61f, tp);

            tp.setColor(Color.parseColor("#1E293B"));
            tp.setTypeface(tfExtraBold());
            tp.setFakeBoldText(true);
            tp.setTextSize(cardW * 0.0285f);
            drawCrispBoldText(canvas, hourTemp + "°", fRect.centerX(), fRect.top + fRect.height() * 0.90f, tp, 0.040f);
            tp.setFakeBoldText(false);
        }
        tp.clearShadowLayer();
    }
}
