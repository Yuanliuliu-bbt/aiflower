package com.example.aiflower;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.aiflower.data.FlowerDatabase;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class CalendarCheckinActivity extends AppCompatActivity {

    private TextView tvStreak, tvTotalDays, tvSpecies, tvMonthLabel, tvSelectedDate;
    private LinearLayout layoutCalendarGrid, layoutDayFlowers, layoutMilestones;
    private FlowerDatabase database;
    private Calendar currentMonth;
    private final SimpleDateFormat monthFmt = new SimpleDateFormat("yyyy年M月", Locale.getDefault());
    private List<DayItem> currentDays;
    private int selectedDayIndex = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar_checkin);
        UIUtils.setupStatusBar(this, findViewById(R.id.layout_top_bar));

        database = new FlowerDatabase(this);
        currentMonth = Calendar.getInstance();
        currentMonth.set(Calendar.DAY_OF_MONTH, 1);

        initViews();
        loadAchievements();
        refreshCalendar();
    }

    private void initViews() {
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        tvStreak = findViewById(R.id.tv_streak);
        tvTotalDays = findViewById(R.id.tv_total_days);
        tvSpecies = findViewById(R.id.tv_species);
        tvMonthLabel = findViewById(R.id.tv_month_label);
        tvSelectedDate = findViewById(R.id.tv_selected_date);
        layoutCalendarGrid = findViewById(R.id.layout_calendar_grid);
        layoutDayFlowers = findViewById(R.id.layout_day_flowers);
        layoutMilestones = findViewById(R.id.layout_milestones);

        findViewById(R.id.btn_prev_month).setOnClickListener(v -> {
            currentMonth.add(Calendar.MONTH, -1);
            refreshCalendar();
        });
        findViewById(R.id.btn_next_month).setOnClickListener(v -> {
            currentMonth.add(Calendar.MONTH, 1);
            refreshCalendar();
        });

        findViewById(R.id.btn_checkin_today).setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
        });
    }

    private void loadAchievements() {
        int streak = database.getCurrentStreak();
        int totalDays = database.getTotalCheckinDays();
        int distinctFlowers = database.getDistinctFlowerCount();

        tvStreak.setText(String.valueOf(streak));
        tvTotalDays.setText(String.valueOf(totalDays));
        tvSpecies.setText(String.valueOf(distinctFlowers));

        buildMilestones(totalDays, streak);
    }

    private void buildMilestones(int totalDays, int streak) {
        layoutMilestones.removeAllViews();
        addMilestoneBadge("7天", totalDays >= 7);
        addMilestoneBadge("30天", totalDays >= 30);
        addMilestoneBadge("100天", totalDays >= 100);
        addMilestoneBadge("365天", totalDays >= 365);
        addMilestoneBadge("7连", streak >= 7);
        addMilestoneBadge("30连", streak >= 30);
    }

    private void addMilestoneBadge(String label, boolean achieved) {
        LinearLayout badge = new LinearLayout(this);
        badge.setOrientation(LinearLayout.VERTICAL);
        badge.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        badge.setLayoutParams(params);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_petal);
        int iconSize = (int) (36 * getResources().getDisplayMetrics().density);
        icon.setLayoutParams(new LinearLayout.LayoutParams(iconSize, iconSize));
        icon.setColorFilter(achieved ? 0xFFD4A574 : 0xFFD4C8B0);

        TextView tvLabel = new TextView(this);
        tvLabel.setText(label);
        tvLabel.setTextColor(achieved ? 0xFF3B2F2F : 0xFFC8B8A8);
        tvLabel.setTextSize(12);
        tvLabel.setGravity(Gravity.CENTER);

        badge.addView(icon);
        badge.addView(tvLabel);
        layoutMilestones.addView(badge);
    }

    private void refreshCalendar() {
        selectedDayIndex = -1;
        int year = currentMonth.get(Calendar.YEAR);
        int month = currentMonth.get(Calendar.MONTH) + 1;
        tvMonthLabel.setText(monthFmt.format(currentMonth.getTime()));

        List<String> checkinDates = database.getCheckinDatesForMonth(year, month);
        currentDays = buildDayGrid(year, month, checkinDates);

        layoutCalendarGrid.removeAllViews();
        int cellHeight = (int) (44 * getResources().getDisplayMetrics().density);

        int count = currentDays.size();
        int rows = (int) Math.ceil(count / 7.0);

        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, cellHeight));
            row.setOrientation(LinearLayout.HORIZONTAL);

            for (int c = 0; c < 7; c++) {
                int idx = r * 7 + c;
                TextView cell = new TextView(this);
                LinearLayout.LayoutParams cellParams = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.MATCH_PARENT, 1.0f);
                cellParams.setMargins(2, 2, 2, 2);
                cell.setLayoutParams(cellParams);
                cell.setGravity(Gravity.CENTER);
                cell.setTextSize(14);

                if (idx < count) {
                    DayItem item = currentDays.get(idx);
                    if (item.day == 0) {
                        cell.setText("");
                        cell.setClickable(false);
                    } else {
                        cell.setText(String.valueOf(item.day));
                        cell.setTextColor(item.hasCheckin ? 0xFFC8795C : 0xFF3B2F2F);
                        cell.setClickable(true);
                        int pos = idx;
                        cell.setOnClickListener(v -> onDayClicked(pos, cell));
                    }
                }
                row.addView(cell);
            }
            layoutCalendarGrid.addView(row);
        }

        tvSelectedDate.setVisibility(View.GONE);
        layoutDayFlowers.setVisibility(View.GONE);
    }

    private List<DayItem> buildDayGrid(int year, int month, List<String> checkinDates) {
        List<DayItem> days = new ArrayList<>();
        Calendar cal = Calendar.getInstance();
        cal.set(year, month - 1, 1);

        int firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1;

        for (int i = 0; i < firstDayOfWeek; i++) {
            days.add(new DayItem(0, false));
        }

        int maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        for (int d = 1; d <= maxDays; d++) {
            cal.set(Calendar.DAY_OF_MONTH, d);
            String dateStr = sdf.format(cal.getTime());
            days.add(new DayItem(d, checkinDates.contains(dateStr)));
        }

        return days;
    }

    private void onDayClicked(int position, TextView cell) {
        // 取消旧选中
        if (selectedDayIndex >= 0 && selectedDayIndex < currentDays.size()) {
            unhighlightCell(selectedDayIndex);
        }

        selectedDayIndex = position;
        cell.setBackgroundResource(R.drawable.bg_chip_accent_selected);
        cell.setTextColor(Color.WHITE);

        DayItem day = currentDays.get(position);
        int year = currentMonth.get(Calendar.YEAR);
        int month = currentMonth.get(Calendar.MONTH) + 1;
        String dateStr = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month, day.day);

        List<String> flowers = database.getFlowerNamesForDate(dateStr);

        if (flowers.isEmpty()) {
            tvSelectedDate.setVisibility(View.GONE);
            layoutDayFlowers.setVisibility(View.GONE);
            Toast.makeText(this, dateStr + " 暂无打卡记录", Toast.LENGTH_SHORT).show();
        } else {
            tvSelectedDate.setText(dateStr + " 识花记录 (" + flowers.size() + "种)");
            tvSelectedDate.setVisibility(View.VISIBLE);
            layoutDayFlowers.setVisibility(View.VISIBLE);
            buildFlowerChips(flowers);
        }
    }

    private void unhighlightCell(int position) {
        int rowIdx = position / 7;
        int colIdx = position % 7;
        if (rowIdx < layoutCalendarGrid.getChildCount()) {
            LinearLayout row = (LinearLayout) layoutCalendarGrid.getChildAt(rowIdx);
            if (colIdx < row.getChildCount()) {
                TextView cell = (TextView) row.getChildAt(colIdx);
                cell.setBackgroundResource(0);
                DayItem item = currentDays.get(position);
                cell.setTextColor(item.hasCheckin ? 0xFFC8795C : 0xFF3B2F2F);
            }
        }
    }

    private void buildFlowerChips(List<String> names) {
        layoutDayFlowers.removeAllViews();
        for (String name : names) {
            TextView chip = new TextView(this);
            chip.setText(name);
            chip.setTextSize(14);
            chip.setTextColor(0xFF3B2F2F);
            chip.setBackgroundResource(R.drawable.bg_chip_accent_outline);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(24, 12, 24, 12);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 4, 0, 4);
            chip.setLayoutParams(lp);
            layoutDayFlowers.addView(chip);
        }
    }

    // ── 数据模型 ──

    static class DayItem {
        int day;
        boolean hasCheckin;

        DayItem(int day, boolean hasCheckin) {
            this.day = day;
            this.hasCheckin = hasCheckin;
        }
    }
}
