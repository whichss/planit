package com.example.planit.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.planit.R;
import com.example.planit.database.AppDatabase;
import com.example.planit.database.TaskDao;
import com.example.planit.model.Task;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StatisticsFragment extends Fragment {

    // 스트릭
    private CardView cardStreak;
    private TextView tvStreakCount, tvStreakMessage;

    // 오늘의 현황
    private TextView tvTodayTodo, tvTodayRoutine, tvTodayEvent;

    // 이번 주 요약
    private TextView tvWeekTodoCount, tvWeekTodoRate, tvWeekRoutineCount, tvWeekRoutineRate, tvWeekEventCount;
    private ProgressBar progressWeekTodo, progressWeekRoutine;

    // 이번 달 달성률
    private TextView tvCompletionRate, tvTotalCompleted, tvTotalPending;
    private ProgressBar progressCompletion;

    // 주간 차트
    private LinearLayout layoutWeeklyChart;

    // 집중 시간
    private TextView tvTotalFocusTime;

    private TaskDao taskDao;
    private ExecutorService executor;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_statistics, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews(view);
        initData();
        loadStatistics();
    }

    private void initViews(View view) {
        // 스트릭
        cardStreak = view.findViewById(R.id.cardStreak);
        tvStreakCount = view.findViewById(R.id.tvStreakCount);
        tvStreakMessage = view.findViewById(R.id.tvStreakMessage);

        // 오늘의 현황
        tvTodayTodo = view.findViewById(R.id.tvTodayTodo);
        tvTodayRoutine = view.findViewById(R.id.tvTodayRoutine);
        tvTodayEvent = view.findViewById(R.id.tvTodayEvent);

        // 이번 주 요약
        tvWeekTodoCount = view.findViewById(R.id.tvWeekTodoCount);
        tvWeekTodoRate = view.findViewById(R.id.tvWeekTodoRate);
        tvWeekRoutineCount = view.findViewById(R.id.tvWeekRoutineCount);
        tvWeekRoutineRate = view.findViewById(R.id.tvWeekRoutineRate);
        tvWeekEventCount = view.findViewById(R.id.tvWeekEventCount);
        progressWeekTodo = view.findViewById(R.id.progressWeekTodo);
        progressWeekRoutine = view.findViewById(R.id.progressWeekRoutine);

        // 이번 달 달성률
        tvCompletionRate = view.findViewById(R.id.tvCompletionRate);
        tvTotalCompleted = view.findViewById(R.id.tvTotalCompleted);
        tvTotalPending = view.findViewById(R.id.tvTotalPending);
        progressCompletion = view.findViewById(R.id.progressCompletion);

        // 주간 차트
        layoutWeeklyChart = view.findViewById(R.id.layoutWeeklyChart);

        // 집중 시간
        tvTotalFocusTime = view.findViewById(R.id.tvTotalFocusTime);
    }

    private void initData() {
        taskDao = AppDatabase.getInstance(requireContext()).taskDao();
        executor = Executors.newSingleThreadExecutor();
    }

    private void loadStatistics() {
        executor.execute(() -> {
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat monthFormat = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
            Calendar cal = Calendar.getInstance();
            String today = dateFormat.format(cal.getTime());
            String currentMonth = monthFormat.format(cal.getTime());

            // ========== 오늘의 현황 ==========
            List<Task> todayTasks = taskDao.getTasksByDateSync(today);
            int todayTodoTotal = 0, todayTodoCompleted = 0;
            int todayEventCount = 0;

            for (Task task : todayTasks) {
                if (task.getEndDate() != null && !task.getEndDate().isEmpty()) {
                    // 기간 일정
                    todayEventCount++;
                } else {
                    // 할일 (루틴 포함)
                    todayTodoTotal++;
                    if (task.isCompleted()) {
                        todayTodoCompleted++;
                    }
                }
            }

            // 진행 중인 기간 일정 (오늘이 기간 내에 있는 일정)
            List<Task> allTasks = taskDao.getAllTasksSync();
            int ongoingEvents = 0;
            for (Task task : allTasks) {
                if (task.getEndDate() != null && !task.getEndDate().isEmpty()) {
                    if (isDateInRange(today, task.getDate(), task.getEndDate())) {
                        ongoingEvents++;
                    }
                }
            }

            final int finalTodayTodoTotal = todayTodoTotal;
            final int finalTodayTodoCompleted = todayTodoCompleted;
            final int finalOngoingEvents = ongoingEvents;

            // ========== 스트릭 계산 ==========
            int streak = calculateStreak(dateFormat);

            // ========== 이번 주 요약 ==========
            cal.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY);
            int weekTodoTotal = 0, weekTodoCompleted = 0;
            int weekEventCompleted = 0;
            Map<Integer, Integer> weeklyData = new HashMap<>();

            for (int i = 0; i < 7; i++) {
                String date = dateFormat.format(cal.getTime());
                List<Task> dayTasks = taskDao.getTasksByDateSync(date);
                int dayCompleted = 0;

                for (Task task : dayTasks) {
                    if (task.getEndDate() != null && !task.getEndDate().isEmpty()) {
                        // 기간 일정
                        if (task.isCompleted()) weekEventCompleted++;
                    } else {
                        // 할일
                        weekTodoTotal++;
                        if (task.isCompleted()) {
                            weekTodoCompleted++;
                            dayCompleted++;
                        }
                    }
                }

                weeklyData.put(i, dayCompleted);
                cal.add(Calendar.DAY_OF_MONTH, 1);
            }

            final int finalWeekTodoTotal = weekTodoTotal;
            final int finalWeekTodoCompleted = weekTodoCompleted;
            final int finalWeekEventCompleted = weekEventCompleted;

            // ========== 이번 달 통계 ==========
            int monthCompleted = 0;
            int monthPending = 0;
            long totalFocusSeconds = 0;

            List<String> datesInMonth = taskDao.getDatesWithTasksInMonth(currentMonth);
            for (String date : datesInMonth) {
                List<Task> dayTasks = taskDao.getTasksByDateSync(date);
                for (Task task : dayTasks) {
                    if (task.isCompleted()) {
                        monthCompleted++;
                    } else {
                        monthPending++;
                    }
                    totalFocusSeconds += task.getActualTime();
                }
            }

            final int finalMonthCompleted = monthCompleted;
            final int finalMonthPending = monthPending;
            final long finalFocusSeconds = totalFocusSeconds;
            final int finalStreak = streak;

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    updateUI(
                        finalStreak,
                        finalTodayTodoCompleted, finalTodayTodoTotal, finalOngoingEvents,
                        finalWeekTodoCompleted, finalWeekTodoTotal, finalWeekEventCompleted,
                        finalMonthCompleted, finalMonthPending, finalFocusSeconds,
                        weeklyData
                    );
                });
            }
        });
    }

    private int calculateStreak(SimpleDateFormat dateFormat) {
        int streak = 0;
        Calendar cal = Calendar.getInstance();

        // 오늘부터 과거로 체크
        while (true) {
            String date = dateFormat.format(cal.getTime());
            List<Task> dayTasks = taskDao.getTasksByDateSync(date);

            if (dayTasks.isEmpty()) {
                // 할일이 없는 날은 스트릭 유지
                cal.add(Calendar.DAY_OF_MONTH, -1);

                // 최대 30일까지만 체크
                if (streak > 30) break;
                continue;
            }

            // 모든 할일이 완료되었는지 체크
            boolean allCompleted = true;
            int todoCount = 0;
            for (Task task : dayTasks) {
                // 기간 일정은 제외하고 할일만 체크
                if (task.getEndDate() == null || task.getEndDate().isEmpty()) {
                    todoCount++;
                    if (!task.isCompleted()) {
                        allCompleted = false;
                        break;
                    }
                }
            }

            if (todoCount == 0) {
                // 할일이 없는 날은 스트릭 유지
                cal.add(Calendar.DAY_OF_MONTH, -1);
                continue;
            }

            if (allCompleted) {
                streak++;
                cal.add(Calendar.DAY_OF_MONTH, -1);
            } else {
                break;
            }

            // 최대 365일까지만 체크
            if (streak > 365) break;
        }

        return streak;
    }

    private boolean isDateInRange(String checkDate, String startDate, String endDate) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            java.util.Date check = sdf.parse(checkDate);
            java.util.Date start = sdf.parse(startDate);
            java.util.Date end = sdf.parse(endDate);

            return check != null && start != null && end != null &&
                   !check.before(start) && !check.after(end);
        } catch (Exception e) {
            return false;
        }
    }

    private void updateUI(
            int streak,
            int todayTodoCompleted, int todayTodoTotal, int ongoingEvents,
            int weekTodoCompleted, int weekTodoTotal, int weekEventCompleted,
            int monthCompleted, int monthPending, long focusSeconds,
            Map<Integer, Integer> weeklyData) {

        // ========== 스트릭 ==========
        tvStreakCount.setText(String.valueOf(streak));
        if (streak == 0) {
            tvStreakMessage.setText("오늘 할일을 완료해보세요!");
        } else if (streak < 7) {
            tvStreakMessage.setText("연속 달성 중!");
        } else if (streak < 30) {
            tvStreakMessage.setText("대단해요! 계속 가세요!");
        } else {
            tvStreakMessage.setText("놀라워요! 습관이 되었네요!");
        }

        // ========== 오늘의 현황 ==========
        tvTodayTodo.setText(todayTodoCompleted + "/" + todayTodoTotal);
        tvTodayRoutine.setText(todayTodoCompleted + "/" + todayTodoTotal); // 현재는 할일과 동일하게 표시
        tvTodayEvent.setText(ongoingEvents + "개");

        // ========== 이번 주 요약 ==========
        tvWeekTodoCount.setText(weekTodoCompleted + "/" + weekTodoTotal);
        int weekTodoRate = weekTodoTotal > 0 ? (weekTodoCompleted * 100) / weekTodoTotal : 0;
        tvWeekTodoRate.setText(weekTodoRate + "%");
        progressWeekTodo.setProgress(weekTodoRate);

        // 루틴은 현재 할일과 동일하게 (별도 구분 없음)
        tvWeekRoutineCount.setText(weekTodoCompleted + "/" + weekTodoTotal);
        tvWeekRoutineRate.setText(weekTodoRate + "%");
        progressWeekRoutine.setProgress(weekTodoRate);

        tvWeekEventCount.setText(weekEventCompleted + "개 완료");

        // ========== 이번 달 달성률 ==========
        int total = monthCompleted + monthPending;
        int rate = total > 0 ? (monthCompleted * 100) / total : 0;
        tvCompletionRate.setText(rate + "%");
        progressCompletion.setProgress(rate);
        tvTotalCompleted.setText(monthCompleted + "개");
        tvTotalPending.setText(monthPending + "개");

        // ========== 집중 시간 ==========
        long hours = focusSeconds / 3600;
        long minutes = (focusSeconds % 3600) / 60;
        if (hours > 0) {
            tvTotalFocusTime.setText(hours + "시간 " + minutes + "분");
        } else if (minutes > 0) {
            tvTotalFocusTime.setText(minutes + "분");
        } else {
            tvTotalFocusTime.setText("0분");
        }

        // ========== 주간 차트 ==========
        buildWeeklyChart(weeklyData);
    }

    private void buildWeeklyChart(Map<Integer, Integer> weeklyData) {
        layoutWeeklyChart.removeAllViews();

        int maxValue = 1;
        for (int value : weeklyData.values()) {
            if (value > maxValue) maxValue = value;
        }

        for (int i = 0; i < 7; i++) {
            int value = weeklyData.getOrDefault(i, 0);

            LinearLayout dayColumn = new LinearLayout(getContext());
            dayColumn.setOrientation(LinearLayout.VERTICAL);
            dayColumn.setGravity(android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL);
            LinearLayout.LayoutParams columnParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            columnParams.setMargins(dpToPx(4), 0, dpToPx(4), 0);
            dayColumn.setLayoutParams(columnParams);

            // Value label
            TextView tvValue = new TextView(getContext());
            tvValue.setText(String.valueOf(value));
            tvValue.setTextSize(11);
            tvValue.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            tvValue.setGravity(android.view.Gravity.CENTER);
            dayColumn.addView(tvValue);

            // Bar
            View bar = new View(getContext());
            int barHeight = maxValue > 0 ? (int) (((float) value / maxValue) * dpToPx(80)) : dpToPx(4);
            if (barHeight < dpToPx(4)) barHeight = dpToPx(4);

            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(dpToPx(24), barHeight);
            barParams.topMargin = dpToPx(4);
            bar.setLayoutParams(barParams);
            bar.setBackgroundResource(R.drawable.bg_chart_bar);

            dayColumn.addView(bar);
            layoutWeeklyChart.addView(dayColumn);
        }
    }

    private String getTodayDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        return sdf.format(Calendar.getInstance().getTime());
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (executor != null) {
            executor.shutdown();
        }
    }
}
