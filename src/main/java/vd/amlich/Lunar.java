package vd.amlich;

import java.util.HashMap;

/** Vietnamese lunar calendar (Ho Ngoc Duc's algorithm, UTC+7). Days are Julian day numbers. */
public final class Lunar {
    private Lunar() {}

    static final double TZ = 7.0;
    static final String[] CAN = {"Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý"};
    static final String[] CHI = {"Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi"};
    static final String[] TIET_KHI = {"Xuân phân", "Thanh minh", "Cốc vũ", "Lập hạ", "Tiểu mãn", "Mang chủng",
            "Hạ chí", "Tiểu thử", "Đại thử", "Lập thu", "Xử thử", "Bạch lộ", "Thu phân", "Hàn lộ", "Sương giáng",
            "Lập đông", "Tiểu tuyết", "Đại tuyết", "Đông chí", "Tiểu hàn", "Đại hàn", "Lập xuân", "Vũ thủy", "Kinh trập"};
    static final String[] THU = {"Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ Nhật"};

    public static int jdFromDate(int dd, int mm, int yy) {
        int a = (14 - mm) / 12, y = yy + 4800 - a, m = mm + 12 * a - 3;
        return dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045;
    }

    /** {day, month, year} */
    public static int[] jdToDate(int jd) {
        int a = jd + 32044, b = (4 * a + 3) / 146097, c = a - b * 146097 / 4;
        int d = (4 * c + 3) / 1461, e = c - 1461 * d / 4, m = (5 * e + 2) / 153;
        return new int[]{e - (153 * m + 2) / 5 + 1, m + 3 - 12 * (m / 10), b * 100 + d - 4800 + m / 10};
    }

    /** 0 = Monday ... 6 = Sunday */
    public static int dow(int jd) { return jd % 7; }

    static int newMoonDay(int k) {
        double T = k / 1236.85, T2 = T * T, T3 = T2 * T, dr = Math.PI / 180;
        double jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * T2 - 0.000000155 * T3;
        jd1 += 0.00033 * Math.sin((166.56 + 132.87 * T - 0.009173 * T2) * dr);
        double M = 359.2242 + 29.10535608 * k - 0.0000333 * T2 - 0.00000347 * T3;
        double Mpr = 306.0253 + 385.81691806 * k + 0.0107306 * T2 + 0.00001236 * T3;
        double F = 21.2964 + 390.67050646 * k - 0.0016528 * T2 - 0.00000239 * T3;
        double C1 = (0.1734 - 0.000393 * T) * Math.sin(M * dr) + 0.0021 * Math.sin(2 * dr * M);
        C1 = C1 - 0.4068 * Math.sin(Mpr * dr) + 0.0161 * Math.sin(dr * 2 * Mpr);
        C1 = C1 - 0.0004 * Math.sin(dr * 3 * Mpr);
        C1 = C1 + 0.0104 * Math.sin(dr * 2 * F) - 0.0051 * Math.sin(dr * (M + Mpr));
        C1 = C1 - 0.0074 * Math.sin(dr * (M - Mpr)) + 0.0004 * Math.sin(dr * (2 * F + M));
        C1 = C1 - 0.0004 * Math.sin(dr * (2 * F - M)) - 0.0006 * Math.sin(dr * (2 * F + Mpr));
        C1 = C1 + 0.0010 * Math.sin(dr * (2 * F - Mpr)) + 0.0005 * Math.sin(dr * (2 * Mpr + M));
        double deltat = T < -11
                ? 0.001 + 0.000839 * T + 0.0002261 * T2 - 0.00000845 * T3 - 0.000000081 * T * T3
                : -0.000278 + 0.000265 * T + 0.000262 * T2;
        return (int) Math.floor(jd1 + C1 - deltat + 0.5 + TZ / 24);
    }

    /** Sun longitude in radians [0, 2π) at local midnight starting day jdn. */
    static double sunLongitudeRad(double jdn) {
        double T = (jdn - 2451545.5 - TZ / 24) / 36525, T2 = T * T, dr = Math.PI / 180;
        double M = 357.52910 + 35999.05030 * T - 0.0001559 * T2 - 0.00000048 * T * T2;
        double L0 = 280.46645 + 36000.76983 * T + 0.0003032 * T2;
        double DL = (1.914600 - 0.004817 * T - 0.000014 * T2) * Math.sin(dr * M);
        DL = DL + (0.019993 - 0.000101 * T) * Math.sin(dr * 2 * M) + 0.000290 * Math.sin(dr * 3 * M);
        double L = (L0 + DL) * dr;
        return L - Math.PI * 2 * Math.floor(L / (Math.PI * 2));
    }

    static int sunLongitude(int jdn) { return (int) Math.floor(sunLongitudeRad(jdn) / Math.PI * 6); }

    static int lunarMonth11(int yy) {
        int off = jdFromDate(31, 12, yy) - 2415021;
        int k = (int) Math.floor(off / 29.530588853);
        int nm = newMoonDay(k);
        if (sunLongitude(nm) >= 9) nm = newMoonDay(k - 1);
        return nm;
    }

    static int leapMonthOffset(int a11) {
        int k = (int) Math.floor((a11 - 2415021.076998695) / 29.530588853 + 0.5);
        int last, i = 1, arc = sunLongitude(newMoonDay(k + i));
        do {
            last = arc;
            i++;
            arc = sunLongitude(newMoonDay(k + i));
        } while (arc != last && i < 14);
        return i - 1;
    }

    /** Lunar date of one day. */
    public static final class LDate {
        public int day, month, year;
        public boolean leap;
        public int monthLen;      // 29 or 30
        public boolean lastOfYear; // last day of lunar month 12 (Giao thừa)
    }

    private static final HashMap<Integer, LDate> CACHE = new HashMap<>();
    private static final HashMap<Integer, Integer> M11 = new HashMap<>();

    private static int m11(int yy) {
        Integer v = M11.get(yy);
        if (v == null) { v = lunarMonth11(yy); M11.put(yy, v); }
        return v;
    }

    public static LDate of(int jd) {
        LDate c = CACHE.get(jd);
        if (c != null) return c;
        if (CACHE.size() > 4000) CACHE.clear();
        int yy = jdToDate(jd)[2];
        int k = (int) Math.floor((jd - 2415021.076998695) / 29.530588853);
        int monthStart = newMoonDay(k + 1);
        if (monthStart > jd) monthStart = newMoonDay(k);
        else k++;
        int nextStart = newMoonDay(k + 1);
        if (nextStart <= monthStart) nextStart = newMoonDay(k + 2);
        int a11 = m11(yy), b11;
        LDate r = new LDate();
        if (a11 >= monthStart) {
            r.year = yy;
            b11 = a11;
            a11 = m11(yy - 1);
        } else {
            r.year = yy + 1;
            b11 = m11(yy + 1);
        }
        r.day = jd - monthStart + 1;
        r.monthLen = nextStart - monthStart;
        int diff = (int) Math.floor((monthStart - a11) / 29.0);
        r.month = diff + 11;
        if (b11 - a11 > 365) {
            int leapDiff = leapMonthOffset(a11);
            if (diff >= leapDiff) {
                r.month = diff + 10;
                if (diff == leapDiff) r.leap = true;
            }
        }
        if (r.month > 12) r.month -= 12;
        if (r.month >= 11 && diff < 4) r.year -= 1;
        r.lastOfYear = r.month == 12 && !r.leap && r.day == r.monthLen;
        CACHE.put(jd, r);
        return r;
    }

    public static String canChiDay(int jd) { return CAN[(jd + 9) % 10] + " " + CHI[(jd + 1) % 12]; }

    public static String canChiYear(int y) { return CAN[(y + 6) % 10] + " " + CHI[(y + 8) % 12]; }

    public static String canChiMonth(int m, int y) { return CAN[(y * 12 + m + 3) % 10] + " " + CHI[(m + 1) % 12]; }

    public static String tietKhi(int jd) {
        return TIET_KHI[(int) Math.floor(sunLongitudeRad(jd + 1) / Math.PI * 12)];
    }

    /** Holidays / notable days, or null. */
    public static String holiday(int jd) {
        int[] s = jdToDate(jd);
        LDate l = of(jd);
        StringBuilder b = new StringBuilder();
        if (!l.leap) {
            String lh = null;
            switch (l.month * 100 + l.day) {
                case 101: lh = "Tết Nguyên Đán"; break;
                case 102: case 103: lh = "Tết"; break;
                case 115: lh = "Rằm tháng Giêng"; break;
                case 310: lh = "Giỗ Tổ Hùng Vương"; break;
                case 415: lh = "Lễ Phật Đản"; break;
                case 505: lh = "Tết Đoan Ngọ"; break;
                case 715: lh = "Lễ Vu Lan"; break;
                case 815: lh = "Tết Trung Thu"; break;
                case 1223: lh = "Ông Công Ông Táo"; break;
            }
            if (lh != null) b.append(lh);
            if (l.lastOfYear) b.append(b.length() > 0 ? " · " : "").append("Giao thừa");
        }
        String sh = null;
        switch (s[1] * 100 + s[0]) {
            case 101: sh = "Tết Dương lịch"; break;
            case 214: sh = "Lễ Tình nhân"; break;
            case 308: sh = "Quốc tế Phụ nữ"; break;
            case 430: sh = "Giải phóng miền Nam"; break;
            case 501: sh = "Quốc tế Lao động"; break;
            case 601: sh = "Quốc tế Thiếu nhi"; break;
            case 902: sh = "Quốc khánh"; break;
            case 1020: sh = "Phụ nữ Việt Nam"; break;
            case 1120: sh = "Nhà giáo Việt Nam"; break;
            case 1224: sh = "Đêm Giáng sinh"; break;
            case 1225: sh = "Giáng sinh"; break;
        }
        if (sh != null) b.append(b.length() > 0 ? " · " : "").append(sh);
        return b.length() > 0 ? b.toString() : null;
    }

    /** Public day off (red number). */
    public static boolean dayOff(int jd) {
        int[] s = jdToDate(jd);
        int md = s[1] * 100 + s[0];
        if (md == 101 || md == 430 || md == 501 || md == 902) return true;
        LDate l = of(jd);
        if (l.leap) return false;
        int lm = l.month * 100 + l.day;
        return lm == 101 || lm == 102 || lm == 103 || lm == 310 || l.lastOfYear;
    }
}
