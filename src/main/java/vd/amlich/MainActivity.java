package vd.amlich;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;

public class MainActivity extends Activity {
    private CalView cal;
    private CalView.Theme t;
    private TextView segSolar, segLunar;
    private TextView subtitle;
    private TextView title, dSolar, dLunar, dCanChi, dHoliday, dBig;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (getActionBar() != null) getActionBar().hide();
        boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        t = CalView.Theme.of(dark);
        Window w = getWindow();
        w.setStatusBarColor(t.bg);
        w.setNavigationBarColor(t.panel);
        if (!dark) {
            w.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(t.bg);

        // Title bar: month (tap = pick a date) + "Hôm nay".
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(16), dp(10), dp(10), dp(6));
        title = text(21, t.text, true);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        subtitle = text(13, t.sub, false);
        LinearLayout tbox = new LinearLayout(this);
        tbox.setOrientation(LinearLayout.VERTICAL);
        tbox.addView(title);
        tbox.addView(subtitle);
        tbox.setOnClickListener(v -> pickDate());
        bar.addView(tbox, new LinearLayout.LayoutParams(0, -2, 1));

        // Lịch Dương / Âm switch: decides how months are framed.
        LinearLayout seg = new LinearLayout(this);
        GradientDrawable segBg = new GradientDrawable();
        segBg.setCornerRadius(dp(18));
        segBg.setStroke(dp(1), t.sub);
        seg.setBackground(segBg);
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        segSolar = segItem("Dương");
        segLunar = segItem("Âm");
        segSolar.setOnClickListener(v -> setMode(false));
        segLunar.setOnClickListener(v -> setMode(true));
        seg.addView(segSolar);
        seg.addView(segLunar);
        LinearLayout.LayoutParams segLp = new LinearLayout.LayoutParams(-2, -2);
        segLp.rightMargin = dp(8);
        bar.addView(seg, segLp);
        TextView today = text(14, t.accent, true);
        today.setText("Hôm nay");
        today.setPadding(dp(14), dp(8), dp(14), dp(8));
        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(dp(18));
        pill.setStroke(dp(1), t.accent);
        today.setBackground(pill);
        today.setOnClickListener(v -> goToday(true));
        bar.addView(today);
        root.addView(bar);

        // Weekday header.
        LinearLayout head = new LinearLayout(this);
        head.setPadding(0, dp(4), 0, dp(6));
        String[] names = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
        for (int i = 0; i < 7; i++) {
            TextView h = text(13, i == 6 ? t.red : t.sub, true);
            h.setText(names[i]);
            h.setGravity(Gravity.CENTER);
            head.addView(h, new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(head);

        cal = new CalView(this, t);
        root.addView(cal, new LinearLayout.LayoutParams(-1, 0, 1));

        // Detail panel for the selected day.
        LinearLayout panel = new LinearLayout(this);
        panel.setBackgroundColor(t.panel);
        panel.setPadding(dp(16), dp(12), dp(16), dp(14));
        panel.setGravity(Gravity.CENTER_VERTICAL);
        dBig = text(40, t.accent, true);
        dBig.setGravity(Gravity.CENTER);
        dBig.setMinWidth(dp(64));
        panel.addView(dBig);
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(14), 0, 0, 0);
        dSolar = text(15, t.text, true);
        dLunar = text(15, t.text, false);
        dCanChi = text(13, t.sub, false);
        dHoliday = text(13, t.red, true);
        info.addView(dSolar);
        info.addView(dLunar);
        info.addView(dCanChi);
        info.addView(dHoliday);
        panel.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(panel);

        cal.setListener(new CalView.Listener() {
            @Override public void onFocusMonth(int start) {
                if (cal.isLunarMode()) {
                    Lunar.LDate l = Lunar.of(start);
                    title.setText("Tháng " + l.month + (l.leap ? " nhuận" : ""));
                    subtitle.setText("Âm lịch · năm " + Lunar.canChiYear(l.year));
                } else {
                    int[] s = Lunar.jdToDate(start);
                    title.setText("Tháng " + s[1]);
                    subtitle.setText("Dương lịch · năm " + s[2]);
                }
            }

            @Override public void onSelect(int jd) { showDetail(jd); }
        });
        setContentView(root);
        setMode(getPreferences(MODE_PRIVATE).getBoolean("lunar", false));
        goToday(false);
    }

    @Override protected void onResume() {
        super.onResume();
        cal.setToday(todayJd()); // date may have changed while in background
    }

    private static int todayJd() {
        Calendar c = Calendar.getInstance();
        return Lunar.jdFromDate(c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR));
    }

    private void goToday(boolean animate) {
        int jd = todayJd();
        cal.setToday(jd);
        cal.select(jd);
        cal.scrollToJd(jd, animate);
    }

    private TextView segItem(String label) {
        TextView v = text(14, t.sub, true);
        v.setText(label);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(12), dp(5), dp(12), dp(5));
        return v;
    }

    private void setMode(boolean lunar) {
        cal.setLunarMode(lunar);
        getPreferences(MODE_PRIVATE).edit().putBoolean("lunar", lunar).apply();
        for (TextView v : new TextView[]{segSolar, segLunar}) {
            boolean on = (v == segLunar) == lunar;
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(15));
            bg.setColor(on ? t.accent : 0);
            v.setBackground(bg);
            v.setTextColor(on ? t.bg : t.sub);
        }
    }

    private void pickDate() {
        int[] s = Lunar.jdToDate(cal.getSelected());
        new DatePickerDialog(this, (v, y, m, d) -> {
            int jd = Lunar.jdFromDate(d, m + 1, y);
            cal.select(jd);
            cal.scrollToJd(jd, true);
        }, s[2], s[1] - 1, s[0]).show();
    }

    private void showDetail(int jd) {
        int[] s = Lunar.jdToDate(jd);
        Lunar.LDate l = Lunar.of(jd);
        dBig.setText(Integer.toString(l.day));
        dSolar.setText(Lunar.THU[Lunar.dow(jd)] + ", " + s[0] + "/" + s[1] + "/" + s[2]);
        dLunar.setText("Âm lịch: " + l.day + "/" + l.month + (l.leap ? " (nhuận)" : "")
                + " năm " + Lunar.canChiYear(l.year) + " · tháng " + (l.monthLen == 30 ? "đủ" : "thiếu"));
        dCanChi.setText("Ngày " + Lunar.canChiDay(jd) + " · Tháng " + Lunar.canChiMonth(l.month, l.year)
                + " · Tiết " + Lunar.tietKhi(jd));
        String h = Lunar.holiday(jd);
        dHoliday.setText(h == null ? "" : h);
        dHoliday.setVisibility(h == null ? View.GONE : View.VISIBLE);
    }

    private TextView text(float sp, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
