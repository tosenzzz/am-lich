package vd.amlich;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.OverScroller;

/**
 * Continuous vertical calendar: one row per week (Mon..Sun), scrolled by dragging up/down,
 * so the weeks around a month boundary are always visible together.
 */
public class CalView extends View {
    public interface Listener {
        /** monthStart = first day (jd) of the month in focus, in the current mode. */
        void onFocusMonth(int monthStart);
        void onSelect(int jd);
    }

    // Weeks are numbered jd / 7 (JD 0 is a Monday).
    private final int minWeek = Lunar.jdFromDate(1, 1, 1900) / 7;
    private final int maxWeek = Lunar.jdFromDate(31, 12, 2199) / 7;

    private final OverScroller scroller;
    private final GestureDetector gestures;
    private Listener listener;

    private int rowH = 1, scrollPx = 0;
    private float cellW = 1;
    private int todayJd, selectedJd;
    private int focusKey = -1;
    private boolean laidOut = false;
    private int pendingJd = -1;
    private int anchorJd = -1; // re-applied on resize until the user scrolls

    final Theme t;
    private final Paint pSolar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pLunar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pSmall = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pMark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean lunarMode = false;
    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public CalView(Context ctx, Theme theme) {
        super(ctx);
        t = theme;
        scroller = new OverScroller(ctx);
        pSolar.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        pSmall.setTypeface(Typeface.DEFAULT_BOLD);
        pMark.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        pMark.setTextAlign(Paint.Align.CENTER);
        pLine.setStyle(Paint.Style.STROKE);
        gestures = new GestureDetector(ctx, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) {
                anchorJd = -1;
                scroller.forceFinished(true);
                return true;
            }

            @Override public boolean onScroll(MotionEvent e1, MotionEvent e2, float dx, float dy) {
                setScroll(scrollPx + Math.round(dy));
                return true;
            }

            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                scroller.fling(0, scrollPx, 0, Math.round(-vy), 0, 0, 0, maxScroll());
                postInvalidateOnAnimation();
                return true;
            }

            @Override public boolean onSingleTapUp(MotionEvent e) {
                int row = (int) Math.floor((e.getY() + scrollPx) / (double) rowH);
                int col = Math.min(6, Math.max(0, (int) (e.getX() / cellW)));
                select((minWeek + row) * 7 + col);
                return true;
            }
        });
    }

    public void setListener(Listener l) { listener = l; }

    public void setToday(int jd) {
        todayJd = jd;
        invalidate();
    }

    public int getSelected() { return selectedJd; }

    public boolean isLunarMode() { return lunarMode; }

    /** Frame months by the lunar (true) or solar (false) calendar. */
    public void setLunarMode(boolean on) {
        lunarMode = on;
        focusKey = -1;
        invalidate();
    }

    // ---- Month framing for the current mode -------------------------------------------------

    public int monthStart(int jd) {
        return lunarMode ? jd - Lunar.of(jd).day + 1 : jd - Lunar.jdToDate(jd)[0] + 1;
    }

    private int monthEnd(int start) {
        if (lunarMode) return start + Lunar.of(start).monthLen - 1;
        int[] s = Lunar.jdToDate(start);
        return s[1] == 12 ? Lunar.jdFromDate(1, 1, s[2] + 1) - 1 : Lunar.jdFromDate(1, s[1] + 1, s[2]) - 1;
    }

    private String monthLabel(int start) {
        if (!lunarMode) return Integer.toString(Lunar.jdToDate(start)[1]);
        Lunar.LDate l = Lunar.of(start);
        return l.month + (l.leap ? "N" : "");
    }

    /** Consecutive months always get different indexes. */
    private int monthOrdinal(int start) {
        if (lunarMode) return (int) Math.round(start / 29.530588853);
        int[] s = Lunar.jdToDate(start);
        return s[2] * 12 + s[1];
    }

    public void select(int jd) {
        selectedJd = jd;
        invalidate();
        if (listener != null) listener.onSelect(jd);
    }

    /** Scroll so that the week containing jd sits about a third from the top. */
    public void scrollToJd(int jd, boolean animate) {
        anchorJd = jd;
        if (!laidOut) { pendingJd = jd; return; }
        int target = (jd / 7 - minWeek) * rowH - getHeight() / 3 + rowH / 2;
        target = Math.max(0, Math.min(maxScroll(), target));
        scroller.forceFinished(true);
        if (animate && Math.abs(target - scrollPx) < getHeight() * 6) {
            scroller.startScroll(0, scrollPx, 0, target - scrollPx, 450);
            postInvalidateOnAnimation();
        } else {
            setScroll(target);
        }
    }

    private int maxScroll() { return Math.max(0, (maxWeek - minWeek + 1) * rowH - getHeight()); }

    private void setScroll(int y) {
        scrollPx = Math.max(0, Math.min(maxScroll(), y));
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        int focusJd = anchorJd >= 0 ? anchorJd : laidOut ? centerJd() : -1;
        cellW = w / 7f;
        rowH = Math.max(1, Math.round(cellW * 1.05f));
        pSolar.setTextSize(cellW * 0.30f);
        pLunar.setTextSize(cellW * 0.24f);
        pSmall.setTextSize(cellW * 0.15f);
        pLine.setStrokeWidth(Math.max(2f, cellW * 0.025f));
        laidOut = true;
        pendingJd = -1;
        if (focusJd >= 0) {
            boolean keep = anchorJd >= 0;
            scrollToJd(focusJd, false);
            if (!keep) anchorJd = -1;
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        getParent().requestDisallowInterceptTouchEvent(true);
        return gestures.onTouchEvent(e) || super.onTouchEvent(e);
    }

    @Override public void computeScroll() {
        if (scroller.computeScrollOffset()) {
            setScroll(scroller.getCurrY());
            postInvalidateOnAnimation();
        }
    }

    /** Thursday of the week at the vertical center: decides which month is "in focus". */
    private int centerJd() {
        int row = (int) Math.floor((scrollPx + getHeight() / 3.0) / rowH);
        return (minWeek + row) * 7 + 3;
    }

    @Override protected void onDraw(Canvas c) {
        c.drawColor(t.bg);
        int fStart = monthStart(centerJd());
        if (fStart != focusKey) {
            focusKey = fStart;
            if (listener != null) post(() -> listener.onFocusMonth(fStart));
        }

        int firstRow = scrollPx / rowH;
        int y0 = firstRow * rowH - scrollPx;
        int rows = getHeight() / rowH + 2;
        int firstJd = (minWeek + firstRow) * 7, lastJd = firstJd + rows * 7 - 1;

        // 1. Month backgrounds.
        int[] starts = new int[rows * 7];
        for (int i = 0; i < starts.length; i++) {
            int jd = firstJd + i;
            starts[i] = i > 0 && jd <= monthEnd(starts[i - 1]) ? starts[i - 1] : monthStart(jd);
            float x = (i % 7) * cellW, y = y0 + (i / 7) * rowH;
            pFill.setColor(t.tints[Math.floorMod(monthOrdinal(starts[i]), t.tints.length)]);
            c.drawRect(x, y, x + cellW, y + rowH, pFill);
        }

        // 2. Watermark: big faded month number centered on each month's block of weeks.
        pMark.setColor(t.mark);
        pMark.setTextSize(Math.min(rowH * 2.6f, cellW * 2.8f));
        float half = (pMark.ascent() + pMark.descent()) / 2;
        for (int st = monthStart(firstJd); st <= lastJd; ) {
            int end = monthEnd(st);
            double cy = ((st / 7 + end / 7 + 1) / 2.0 - minWeek) * rowH - scrollPx;
            c.drawText(monthLabel(st), getWidth() / 2f, (float) (cy - half), pMark);
            st = end + 1;
        }

        // 3. Grid, then day contents.
        pLine.setColor(t.grid);
        float sw = pLine.getStrokeWidth();
        pLine.setStrokeWidth(1f);
        for (int r = 0; r < rows; r++) c.drawLine(0, y0 + r * rowH, getWidth(), y0 + r * rowH, pLine);
        pLine.setStrokeWidth(sw);
        for (int i = 0; i < starts.length; i++) {
            int jd = firstJd + i;
            if (jd / 7 > maxWeek) break;
            drawCell(c, jd, i % 7, (i % 7) * cellW, y0 + (i / 7) * rowH);
        }

        // 4. Month boundaries: a stepped line between days of different months.
        pLine.setColor(t.boundary);
        for (int i = 0; i < starts.length; i++) {
            int jd = firstJd + i, col = i % 7;
            float x = col * cellW, top = y0 + (i / 7) * rowH;
            int above = i >= 7 ? starts[i - 7] : monthStart(jd - 7);
            if (above != starts[i]) c.drawLine(x, top, x + cellW, top, pLine);
            if (col > 0 && starts[i - 1] != starts[i]) c.drawLine(x, top, x, top + rowH, pLine);
        }
    }

    private void drawCell(Canvas c, int jd, int col, float x, float y) {
        int[] s = Lunar.jdToDate(jd);
        Lunar.LDate l = Lunar.of(jd);
        float pad = cellW * 0.07f;

        if (jd == todayJd) {
            pFill.setColor(t.todayBg);
            rect.set(x + pad * 0.4f, y + pad * 0.4f, x + cellW - pad * 0.4f, y + rowH - pad * 0.4f);
            c.drawRoundRect(rect, pad * 1.5f, pad * 1.5f, pFill);
        }
        if (jd == selectedJd) {
            pFill.setColor(t.accent);
            pFill.setStyle(Paint.Style.STROKE);
            pFill.setStrokeWidth(cellW * 0.03f);
            rect.set(x + pad * 0.5f, y + pad * 0.5f, x + cellW - pad * 0.5f, y + rowH - pad * 0.5f);
            c.drawRoundRect(rect, pad * 1.5f, pad * 1.5f, pFill);
            pFill.setStyle(Paint.Style.FILL);
        }

        boolean red = col == 6 || Lunar.dayOff(jd);

        // The framing calendar shows the day only (its month is the watermark);
        // the other calendar shows day/month with the month at half size.
        // Solar: top-left, big.
        int sc = jd == todayJd ? t.accent : red ? t.red : t.text;
        float sy = y + pad - pSolar.ascent() * 0.92f;
        drawDayMonth(c, s[0], lunarMode ? "/" + s[1] : "", x + pad, sy, pSolar, cellW * 0.30f, sc, false);

        // Holiday dot: top-right.
        if (Lunar.holiday(jd) != null) {
            pFill.setColor(t.red);
            c.drawCircle(x + cellW - pad * 1.6f, y + pad * 1.6f, cellW * 0.035f, pFill);
        }

        // Lunar: bottom-right.
        boolean special = l.day == 1 || l.day == 15;
        pLunar.setTypeface(special ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        String lm = lunarMode ? "" : "/" + l.month + (l.leap ? "n" : "");
        drawDayMonth(c, l.day, lm, x + cellW - pad, y + rowH - pad - pLunar.descent(), pLunar,
                cellW * 0.24f, special ? t.red : t.sub, true);
    }

    /** Draws the day at full size followed by the month at half size, sharing a baseline. */
    private void drawDayMonth(Canvas c, int day, String month, float x, float base, Paint p,
                              float size, int color, boolean alignRight) {
        String d = Integer.toString(day);
        p.setTextAlign(Paint.Align.LEFT);
        p.setColor(color);
        p.setTextSize(size);
        float dw = p.measureText(d);
        p.setTextSize(size / 2);
        float mw = p.measureText(month);
        float left = alignRight ? x - dw - mw : x;
        p.setTextSize(size);
        c.drawText(d, left, base, p);
        p.setTextSize(size / 2);
        c.drawText(month, left + dw, base, p);
        p.setTextSize(size);
    }

    /** Colors for light / dark mode. */
    public static final class Theme {
        int[] tints;
        int mark, bg, dimBg, text, sub, red, accent, todayBg, boundary, panel, grid;

        static Theme of(boolean dark) {
            Theme t = new Theme();
            if (dark) {
                t.bg = 0xFF121417; t.dimBg = 0xFF0B0C0E; t.text = 0xFFE8EAED; t.sub = 0xFF9AA0A6;
                t.red = 0xFFFF6B6B; t.accent = 0xFF6CB4FF; t.todayBg = 0x336CB4FF; t.boundary = 0xFF5A6170;
                t.panel = 0xFF1C1F24; t.grid = 0x22FFFFFF;
                t.mark = 0x1CFFFFFF;
                t.tints = new int[]{0xFF15202E, 0xFF221A30, 0xFF142A20, 0xFF2C2016, 0xFF1C2230, 0xFF2A1820};
            } else {
                t.bg = 0xFFFFFFFF; t.dimBg = 0xFFF3F4F6; t.text = 0xFF1F2328; t.sub = 0xFF6B7280;
                t.red = 0xFFD93025; t.accent = 0xFF1A73E8; t.todayBg = 0x221A73E8; t.boundary = 0xFF9AA3AF;
                t.panel = 0xFFF6F7F9; t.grid = 0x14000000;
                t.mark = 0x14000000;
                t.tints = new int[]{0xFFEEF5FF, 0xFFF6EFFF, 0xFFEDF8F1, 0xFFFFF4E8, 0xFFFDEFF3, 0xFFEFF7F8};
            }
            return t;
        }
    }
}
