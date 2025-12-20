package com.example.planit.fragment;

import android.animation.ValueAnimator;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.planit.R;
import com.example.planit.TimerActivity;
import com.example.planit.adapter.CalendarAdapter;
import com.example.planit.adapter.CategoryTaskAdapter;
import com.example.planit.adapter.ParsedTaskAdapter;
import com.example.planit.adapter.PriorityAdapter;
import com.example.planit.adapter.TimelineAdapter;
import com.example.planit.api.ApiClient;
import com.example.planit.api.GeminiApiService;
import com.example.planit.api.GeminiRequest;
import com.example.planit.api.GeminiResponse;
import com.example.planit.database.AppDatabase;
import com.example.planit.database.CategoryDao;
import com.example.planit.database.DiaryDao;
import com.example.planit.database.TaskDao;
import com.example.planit.database.TaskRepository;
import com.example.planit.model.CalendarDay;
import com.example.planit.model.Category;
import com.example.planit.model.Diary;
import com.example.planit.model.MultiDayEvent;
import com.example.planit.model.SmartTask;
import com.example.planit.model.Task;
import com.example.planit.notification.NotificationHelper;
import com.example.planit.util.AiPrompts;
import com.example.planit.util.Constants;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HomeFragment extends Fragment {

    private TextView tvYearMonth, tvSelectedDate, tvTaskCount;
    private TextView btnMonthView, btnWeekView;
    private RecyclerView rvCalendar, rvWeekCalendar, rvTasks, rvTimeline;
    private LinearLayout layoutEmpty, layoutWeekDays, layoutTaskContainer, layoutTaskHeader, layoutCalendarContainer, layoutViewModeToggle;
    private ImageButton btnPrevMonth, btnNextMonth, btnDiary;
    private ImageButton btnListView, btnTimelineView, btnAiSummary;
    private ImageView ivExpandCollapse;

    private CalendarAdapter calendarAdapter;
    private CalendarAdapter weekCalendarAdapter;
    private CategoryTaskAdapter taskAdapter;
    private TimelineAdapter timelineAdapter;
    private TaskRepository taskRepository;
    private NotificationHelper notificationHelper;
    private DiaryDao diaryDao;
    private CategoryDao categoryDao;
    private TaskDao taskDao;

    private Calendar currentCalendar;
    private String selectedDate;
    private String todayDate;
    private boolean isMonthView = false; // Default to week view
    private boolean isTimelineView = false; // List view vs timeline view
    private boolean isTaskListExpanded = true; // 할일 목록 펼침/접힘 상태

    private String selectedColor = "#00C851";
    private String selectedTime = null;

    // AI API 중복 호출 방지 플래그
    private boolean isAiCallInProgress = false;

    // 일기 이미지 관련
    private ActivityResultLauncher<PickVisualMediaRequest> pickMediaLauncher;
    private ImageView currentDiaryImagePreview;
    private Uri selectedImageUri;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 이미지 선택 런처 초기화
        pickMediaLauncher = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(),
            uri -> {
                if (uri != null) {
                    selectedImageUri = uri;
                    // 영구 권한 부여 시도
                    try {
                        requireContext().getContentResolver().takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                        );
                    } catch (SecurityException e) {
                        // 일부 기기에서 지원하지 않을 수 있음
                    }
                    if (currentDiaryImagePreview != null) {
                        currentDiaryImagePreview.setImageURI(uri);
                        currentDiaryImagePreview.setVisibility(View.VISIBLE);
                    }
                }
            }
        );
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews(view);
        initData();
        setupCalendar();
        setupTaskList();
        setupClickListeners();
    }

    private void initViews(View view) {
        tvYearMonth = view.findViewById(R.id.tvYearMonth);
        tvSelectedDate = view.findViewById(R.id.tvSelectedDate);
        tvTaskCount = view.findViewById(R.id.tvTaskCount);
        btnMonthView = view.findViewById(R.id.btnMonthView);
        btnWeekView = view.findViewById(R.id.btnWeekView);
        rvCalendar = view.findViewById(R.id.rvCalendar);
        rvWeekCalendar = view.findViewById(R.id.rvWeekCalendar);
        rvTasks = view.findViewById(R.id.rvTasks);
        rvTimeline = view.findViewById(R.id.rvTimeline);
        layoutEmpty = view.findViewById(R.id.layoutEmpty);
        layoutWeekDays = view.findViewById(R.id.layoutWeekDays);
        layoutTaskContainer = view.findViewById(R.id.layoutTaskContainer);
        layoutTaskHeader = view.findViewById(R.id.layoutTaskHeader);
        layoutCalendarContainer = view.findViewById(R.id.layoutCalendarContainer);
        ivExpandCollapse = view.findViewById(R.id.ivExpandCollapse);
        btnPrevMonth = view.findViewById(R.id.btnPrevMonth);
        btnNextMonth = view.findViewById(R.id.btnNextMonth);
        btnDiary = view.findViewById(R.id.btnDiary);
        layoutViewModeToggle = view.findViewById(R.id.layoutViewModeToggle);
        btnListView = view.findViewById(R.id.btnListView);
        btnTimelineView = view.findViewById(R.id.btnTimelineView);
        btnAiSummary = view.findViewById(R.id.btnAiSummary);
    }

    private void initData() {
        taskRepository = new TaskRepository(requireActivity().getApplication());
        notificationHelper = new NotificationHelper(requireContext());
        diaryDao = AppDatabase.getInstance(requireContext()).diaryDao();
        categoryDao = AppDatabase.getInstance(requireContext()).categoryDao();
        taskDao = AppDatabase.getInstance(requireContext()).taskDao();
        currentCalendar = Calendar.getInstance();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        todayDate = dateFormat.format(currentCalendar.getTime());
        selectedDate = todayDate;
    }

    private void setupCalendar() {
        // Month Calendar
        calendarAdapter = new CalendarAdapter();
        calendarAdapter.setTodayDate(todayDate);
        calendarAdapter.setSelectedDate(selectedDate);
        calendarAdapter.setOnDateClickListener(date -> {
            selectedDate = date;
            calendarAdapter.setSelectedDate(date);
            if (weekCalendarAdapter != null) {
                weekCalendarAdapter.setSelectedDate(date);
            }
            updateSelectedDateUI();
            loadTasksForDate(date);
        });

        rvCalendar.setLayoutManager(new GridLayoutManager(getContext(), 7));
        rvCalendar.setAdapter(calendarAdapter);

        // Week Calendar
        weekCalendarAdapter = new CalendarAdapter();
        weekCalendarAdapter.setTodayDate(todayDate);
        weekCalendarAdapter.setSelectedDate(selectedDate);
        weekCalendarAdapter.setOnDateClickListener(date -> {
            selectedDate = date;
            calendarAdapter.setSelectedDate(date);
            weekCalendarAdapter.setSelectedDate(date);
            updateSelectedDateUI();
            loadTasksForDate(date);
        });

        rvWeekCalendar.setLayoutManager(new GridLayoutManager(getContext(), 7));
        rvWeekCalendar.setAdapter(weekCalendarAdapter);

        updateCalendar();
        updateSelectedDateUI();
    }

    private void setupTaskList() {
        taskAdapter = new CategoryTaskAdapter();
        taskAdapter.setOnTaskActionListener(new CategoryTaskAdapter.OnTaskActionListener() {
            @Override
            public void onTaskChecked(Task task, boolean isChecked) {
                task.setCompleted(isChecked);
                taskRepository.update(task);
                updateCalendarDots();
                loadTasksForDate(selectedDate);
            }

            @Override
            public void onTaskTimerClick(Task task) {
                Intent intent = new Intent(getActivity(), TimerActivity.class);
                intent.putExtra("task_id", task.getId());
                intent.putExtra("task_title", task.getTitle());
                startActivity(intent);
            }

            @Override
            public void onTaskMoreClick(Task task, View anchor) {
                showTaskPopupMenu(task, anchor);
            }

            @Override
            public void onTaskClick(Task task) {
                showEditTaskDialog(task);
            }

            @Override
            public void onAddToCategory(String categoryName, String categoryColor) {
                showAddTaskWithCategory(categoryName, categoryColor);
            }

            @Override
            public void onCategoryClick(String categoryName, String categoryColor) {
                showCategoryEditDialog(categoryName, categoryColor);
            }
        });

        rvTasks.setLayoutManager(new LinearLayoutManager(getContext()));
        rvTasks.setAdapter(taskAdapter);

        // Timeline adapter setup
        timelineAdapter = new TimelineAdapter();
        timelineAdapter.setOnTaskClickListener(new TimelineAdapter.OnTaskClickListener() {
            @Override
            public void onTaskClick(Task task) {
                showEditTaskDialog(task);
            }

            @Override
            public void onTaskLongClick(Task task) {
                showTaskPopupMenu(task, null);
            }

            @Override
            public void onTaskChecked(Task task, boolean isChecked) {
                task.setCompleted(isChecked);
                taskRepository.update(task);
                updateCalendarDots();
                loadTasksForDate(selectedDate);
            }
        });
        rvTimeline.setLayoutManager(new LinearLayoutManager(getContext()));
        rvTimeline.setAdapter(timelineAdapter);

        loadTasksForDate(selectedDate);
    }

    private void setupClickListeners() {
        btnPrevMonth.setOnClickListener(v -> {
            if (isMonthView) {
                currentCalendar.add(Calendar.MONTH, -1);
            } else {
                currentCalendar.add(Calendar.WEEK_OF_YEAR, -1);
            }
            updateCalendar();
        });

        btnNextMonth.setOnClickListener(v -> {
            if (isMonthView) {
                currentCalendar.add(Calendar.MONTH, 1);
            } else {
                currentCalendar.add(Calendar.WEEK_OF_YEAR, 1);
            }
            updateCalendar();
        });

        btnMonthView.setOnClickListener(v -> {
            if (!isMonthView) {
                isMonthView = true;
                updateViewToggle();
                updateCalendar();
            }
        });

        btnWeekView.setOnClickListener(v -> {
            if (isMonthView) {
                isMonthView = false;
                updateViewToggle();
                updateCalendar();

                // 주간 모드에서는 항상 할일 목록 펼침
                if (!isTaskListExpanded) {
                    expandTaskListImmediate();
                }
            }
        });

        btnDiary.setOnClickListener(v -> showDiaryDialog());
        btnAiSummary.setOnClickListener(v -> showAiSummaryDialog());

        // 할일 목록 접기/펼치기
        layoutTaskHeader.setOnClickListener(v -> toggleTaskList());

        // List/Timeline view toggle
        btnListView.setOnClickListener(v -> {
            if (isTimelineView) {
                isTimelineView = false;
                updateViewModeToggle();
                loadTasksForDate(selectedDate);
            }
        });

        btnTimelineView.setOnClickListener(v -> {
            if (!isTimelineView) {
                isTimelineView = true;
                updateViewModeToggle();
                loadTasksForDate(selectedDate);
            }
        });
    }

    private void updateViewModeToggle() {
        if (isTimelineView) {
            btnTimelineView.setBackgroundResource(R.drawable.bg_toggle_selected);
            btnTimelineView.setImageTintList(android.content.res.ColorStateList.valueOf(
                getResources().getColor(R.color.white, null)));
            btnListView.setBackground(null);
            btnListView.setImageTintList(android.content.res.ColorStateList.valueOf(
                getResources().getColor(R.color.text_secondary, null)));
            rvTasks.setVisibility(View.GONE);
            rvTimeline.setVisibility(View.VISIBLE);
        } else {
            btnListView.setBackgroundResource(R.drawable.bg_toggle_selected);
            btnListView.setImageTintList(android.content.res.ColorStateList.valueOf(
                getResources().getColor(R.color.white, null)));
            btnTimelineView.setBackground(null);
            btnTimelineView.setImageTintList(android.content.res.ColorStateList.valueOf(
                getResources().getColor(R.color.text_secondary, null)));
            rvTasks.setVisibility(View.VISIBLE);
            rvTimeline.setVisibility(View.GONE);
        }
    }

    private void toggleTaskList() {
        isTaskListExpanded = !isTaskListExpanded;

        final int animDuration = 300;

        if (isTaskListExpanded) {
            // 펼치기 - 할일 목록 표시, 캘린더 원래 크기로
            ivExpandCollapse.animate().rotation(0).setDuration(animDuration).start();

            // 설정 버튼들 보이기
            layoutViewModeToggle.setVisibility(View.VISIBLE);
            layoutViewModeToggle.setAlpha(0f);
            layoutViewModeToggle.animate().alpha(1f).setDuration(animDuration).start();
            btnDiary.setVisibility(View.VISIBLE);
            btnDiary.setAlpha(0f);
            btnDiary.animate().alpha(1f).setDuration(animDuration).start();

            // 할일 목록 보이게
            layoutTaskContainer.setVisibility(View.VISIBLE);

            // 현재 아이템 높이 저장 (월간 모드일 때)
            final int currentItemHeight = isMonthView ? calendarAdapter.getExpandedItemHeight() : 0;

            // 월간 모드일 때 rvCalendar를 WRAP_CONTENT로 설정하고 아이템 높이 0으로 측정
            if (isMonthView) {
                calendarAdapter.setExpandedItemHeight(0);
                LinearLayout.LayoutParams rvParams = (LinearLayout.LayoutParams) rvCalendar.getLayoutParams();
                rvParams.height = LinearLayout.LayoutParams.WRAP_CONTENT;
                rvCalendar.setLayoutParams(rvParams);
            }

            // 목표 높이 측정 (캘린더 WRAP_CONTENT일 때)
            layoutCalendarContainer.measure(
                View.MeasureSpec.makeMeasureSpec(layoutCalendarContainer.getWidth(), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            );
            final int targetCalendarHeight = layoutCalendarContainer.getMeasuredHeight();
            final int currentCalendarHeight = layoutCalendarContainer.getHeight();

            // 아이템 높이 다시 복원 (애니메이션용)
            if (isMonthView && currentItemHeight > 0) {
                calendarAdapter.setExpandedItemHeight(currentItemHeight);
            }

            // TaskContainer의 목표 높이 (weight=1일 때의 높이)
            View parent = (View) layoutCalendarContainer.getParent();
            int parentHeight = parent.getHeight();
            int headerHeight = layoutCalendarContainer.getTop();
            float density = getResources().getDisplayMetrics().density;
            int dividerHeight = (int) (1 * density);
            int taskHeaderHeight = layoutTaskHeader.getHeight();
            // fragmentContainer에 이미 marginBottom 적용됨
            final int targetTaskContainerHeight = parentHeight - headerHeight - targetCalendarHeight - dividerHeight - taskHeaderHeight;

            // 동시에 캘린더 축소 + 할일목록 확장 애니메이션
            ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(animDuration);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(animation -> {
                float fraction = (float) animation.getAnimatedValue();

                // 캘린더 높이 축소
                int calHeight = (int) (currentCalendarHeight + (targetCalendarHeight - currentCalendarHeight) * fraction);
                LinearLayout.LayoutParams calParams = (LinearLayout.LayoutParams) layoutCalendarContainer.getLayoutParams();
                calParams.height = calHeight;
                calParams.weight = 0;
                layoutCalendarContainer.setLayoutParams(calParams);

                // 월간 모드일 때 아이템 높이도 축소
                if (isMonthView && currentItemHeight > 0) {
                    int itemCount = calendarAdapter.getItemCount();
                    int rowCount = (int) Math.ceil(itemCount / 7.0);
                    int paddingVertical = (int) (8 * density);
                    int targetItemHeight = (targetCalendarHeight - paddingVertical) / rowCount;
                    int itemHeight = (int) (currentItemHeight + (targetItemHeight - currentItemHeight) * fraction);
                    calendarAdapter.setExpandedItemHeight(itemHeight);
                }

                // 할일 목록 높이 확장
                int taskHeight = (int) (targetTaskContainerHeight * fraction);
                LinearLayout.LayoutParams taskParams = (LinearLayout.LayoutParams) layoutTaskContainer.getLayoutParams();
                taskParams.height = taskHeight;
                taskParams.weight = 0;
                layoutTaskContainer.setLayoutParams(taskParams);

                // 알파값
                layoutTaskContainer.setAlpha(fraction);
            });
            animator.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    // 애니메이션 완료 후 원래 레이아웃으로 복원
                    LinearLayout.LayoutParams calParams = (LinearLayout.LayoutParams) layoutCalendarContainer.getLayoutParams();
                    calParams.height = LinearLayout.LayoutParams.WRAP_CONTENT;
                    calParams.weight = 0;
                    layoutCalendarContainer.setLayoutParams(calParams);

                    LinearLayout.LayoutParams taskParams = (LinearLayout.LayoutParams) layoutTaskContainer.getLayoutParams();
                    taskParams.height = 0;
                    taskParams.weight = 1;
                    layoutTaskContainer.setLayoutParams(taskParams);

                    layoutTaskContainer.setAlpha(1f);

                    // 월간 모드일 때 아이템 높이 원래대로
                    if (isMonthView) {
                        calendarAdapter.setExpandedItemHeight(0);
                        LinearLayout.LayoutParams rvParams = (LinearLayout.LayoutParams) rvCalendar.getLayoutParams();
                        rvParams.height = LinearLayout.LayoutParams.WRAP_CONTENT;
                        rvCalendar.setLayoutParams(rvParams);
                    }
                }
            });
            animator.start();

        } else {
            // 접기 - 캘린더 확장, 할일 목록 숨기기 (월간 모드에서만 확장)
            ivExpandCollapse.animate().rotation(-90).setDuration(animDuration).start();

            // 설정 버튼들 숨기기
            layoutViewModeToggle.animate().alpha(0f).setDuration(animDuration / 2).withEndAction(() -> {
                layoutViewModeToggle.setVisibility(View.GONE);
            }).start();
            btnDiary.animate().alpha(0f).setDuration(animDuration / 2).withEndAction(() -> {
                btnDiary.setVisibility(View.GONE);
            }).start();

            // 주간 모드일 경우 월간 모드로 전환
            if (!isMonthView) {
                isMonthView = true;
                updateViewToggle();
                updateCalendar();
            }

            // 월간 모드: 달력 확장 애니메이션
            final int currentCalendarHeight = layoutCalendarContainer.getHeight();
            final int currentTaskContainerHeight = layoutTaskContainer.getHeight();

            // 최대 달력 높이 계산 (fragmentContainer에 이미 marginBottom 적용됨)
            float density = getResources().getDisplayMetrics().density;
            View parent = (View) layoutCalendarContainer.getParent();
            int availableHeight = parent.getHeight();
            int headerHeight = layoutCalendarContainer.getTop();
            int dividerHeight = (int) (1 * density);
            int taskHeaderHeight = layoutTaskHeader.getHeight();
            int maxCalendarHeight = availableHeight - headerHeight - dividerHeight - taskHeaderHeight;

            // 목표 높이는 최대값을 초과하지 않도록
            final int targetCalendarHeight = Math.min(currentCalendarHeight + currentTaskContainerHeight, maxCalendarHeight);

            // 달력 아이템 높이 계산 (행 수로 나눔)
            int itemCount = calendarAdapter.getItemCount();
            int rowCount = (int) Math.ceil(itemCount / 7.0); // 7열 그리드
            int paddingVertical = (int) (8 * density); // paddingBottom 8dp
            final int expandedItemHeight = (targetCalendarHeight - paddingVertical) / rowCount;

            // rvCalendar를 MATCH_PARENT로 설정
            LinearLayout.LayoutParams rvParams = (LinearLayout.LayoutParams) rvCalendar.getLayoutParams();
            rvParams.height = LinearLayout.LayoutParams.MATCH_PARENT;
            rvCalendar.setLayoutParams(rvParams);

            // TaskContainer의 weight를 제거하고 고정 높이로 변경
            LinearLayout.LayoutParams taskParams = (LinearLayout.LayoutParams) layoutTaskContainer.getLayoutParams();
            taskParams.height = currentTaskContainerHeight;
            taskParams.weight = 0;
            layoutTaskContainer.setLayoutParams(taskParams);

            // 현재 아이템 높이 저장
            final int currentItemHeight = calendarAdapter.getExpandedItemHeight() > 0
                ? calendarAdapter.getExpandedItemHeight()
                : (currentCalendarHeight - paddingVertical) / rowCount;

            // 동시에 캘린더 확장 + 할일목록 축소 애니메이션
            ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(animDuration);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(animation -> {
                float fraction = (float) animation.getAnimatedValue();

                // 캘린더 높이 확장
                int calHeight = (int) (currentCalendarHeight + (targetCalendarHeight - currentCalendarHeight) * fraction);
                LinearLayout.LayoutParams calParams = (LinearLayout.LayoutParams) layoutCalendarContainer.getLayoutParams();
                calParams.height = calHeight;
                calParams.weight = 0;
                layoutCalendarContainer.setLayoutParams(calParams);

                // 달력 아이템 높이 확장
                int itemHeight = (int) (currentItemHeight + (expandedItemHeight - currentItemHeight) * fraction);
                calendarAdapter.setExpandedItemHeight(itemHeight);

                // 할일 목록 높이 축소
                int taskHeight = (int) (currentTaskContainerHeight * (1 - fraction));
                LinearLayout.LayoutParams tParams = (LinearLayout.LayoutParams) layoutTaskContainer.getLayoutParams();
                tParams.height = Math.max(taskHeight, 0);
                tParams.weight = 0;
                layoutTaskContainer.setLayoutParams(tParams);

                // 알파값
                layoutTaskContainer.setAlpha(1 - fraction);
            });
            animator.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    layoutTaskContainer.setVisibility(View.GONE);
                    layoutTaskContainer.setAlpha(1f);
                    // 최종 아이템 높이 설정
                    calendarAdapter.setExpandedItemHeight(expandedItemHeight);
                }
            });
            animator.start();
        }
    }

    // 애니메이션 없이 즉시 할일 목록 펼치기 (주간 모드 전환용)
    private void expandTaskListImmediate() {
        isTaskListExpanded = true;
        ivExpandCollapse.setRotation(0);

        // 설정 버튼들 보이기
        layoutViewModeToggle.setVisibility(View.VISIBLE);
        layoutViewModeToggle.setAlpha(1f);
        btnDiary.setVisibility(View.VISIBLE);
        btnDiary.setAlpha(1f);

        // 달력 아이템 높이 원래대로
        calendarAdapter.setExpandedItemHeight(0);

        // 캘린더 컨테이너 원래 크기로
        LinearLayout.LayoutParams calParams = (LinearLayout.LayoutParams) layoutCalendarContainer.getLayoutParams();
        calParams.height = LinearLayout.LayoutParams.WRAP_CONTENT;
        calParams.weight = 0;
        layoutCalendarContainer.setLayoutParams(calParams);

        // rvCalendar WRAP_CONTENT로
        LinearLayout.LayoutParams rvParams = (LinearLayout.LayoutParams) rvCalendar.getLayoutParams();
        rvParams.height = LinearLayout.LayoutParams.WRAP_CONTENT;
        rvCalendar.setLayoutParams(rvParams);

        // 할일 목록 표시
        layoutTaskContainer.setVisibility(View.VISIBLE);
        layoutTaskContainer.setAlpha(1f);
        LinearLayout.LayoutParams taskParams = (LinearLayout.LayoutParams) layoutTaskContainer.getLayoutParams();
        taskParams.height = 0;
        taskParams.weight = 1;
        layoutTaskContainer.setLayoutParams(taskParams);
    }

    private void updateViewToggle() {
        if (isMonthView) {
            btnMonthView.setBackgroundResource(R.drawable.bg_toggle_selected);
            btnMonthView.setTextColor(getResources().getColor(R.color.white, null));
            btnWeekView.setBackground(null);
            btnWeekView.setTextColor(getResources().getColor(R.color.text_secondary, null));
            rvCalendar.setVisibility(View.VISIBLE);
            rvWeekCalendar.setVisibility(View.GONE);
        } else {
            btnWeekView.setBackgroundResource(R.drawable.bg_toggle_selected);
            btnWeekView.setTextColor(getResources().getColor(R.color.white, null));
            btnMonthView.setBackground(null);
            btnMonthView.setTextColor(getResources().getColor(R.color.text_secondary, null));
            rvCalendar.setVisibility(View.GONE);
            rvWeekCalendar.setVisibility(View.VISIBLE);
        }
    }

    private void updateCalendar() {
        SimpleDateFormat monthFormat = new SimpleDateFormat("yyyy년 M월", Locale.KOREAN);
        tvYearMonth.setText(monthFormat.format(currentCalendar.getTime()));

        if (isMonthView) {
            List<CalendarDay> days = generateMonthDays();
            calendarAdapter.setDays(days);
        } else {
            List<CalendarDay> days = generateWeekDays();
            weekCalendarAdapter.setDays(days);
        }

        updateCalendarDots();
    }

    private List<CalendarDay> generateMonthDays() {
        List<CalendarDay> days = new ArrayList<>();
        Calendar cal = (Calendar) currentCalendar.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);

        int firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1;
        int maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH);

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        for (int i = 0; i < firstDayOfWeek; i++) {
            days.add(new CalendarDay(0, null));
        }

        for (int day = 1; day <= maxDay; day++) {
            cal.set(Calendar.DAY_OF_MONTH, day);
            String date = dateFormat.format(cal.getTime());
            days.add(new CalendarDay(day, date));
        }

        return days;
    }

    private List<CalendarDay> generateWeekDays() {
        List<CalendarDay> days = new ArrayList<>();
        Calendar cal = (Calendar) currentCalendar.clone();
        cal.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY);

        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        for (int i = 0; i < 7; i++) {
            int day = cal.get(Calendar.DAY_OF_MONTH);
            String date = dateFormat.format(cal.getTime());
            days.add(new CalendarDay(day, date));
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }

        return days;
    }

    private void updateCalendarDots() {
        SimpleDateFormat yearMonthFormat = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
        String yearMonth = yearMonthFormat.format(currentCalendar.getTime());

        taskRepository.getDatesWithTasksInMonth(yearMonth, dates -> {
            for (String date : dates) {
                final String currentDate = date;
                taskRepository.getTasksByDateSync(currentDate, tasks -> {
                    int completedCount = 0;
                    final int totalCount = tasks.size();
                    for (Task task : tasks) {
                        if (task.isCompleted()) completedCount++;
                    }
                    final int finalCompleted = completedCount;

                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            calendarAdapter.updateDateTaskCount(currentDate, finalCompleted, totalCount);
                            if (weekCalendarAdapter != null) {
                                weekCalendarAdapter.updateDateTaskCount(currentDate, finalCompleted, totalCount);
                            }
                        });
                    }
                });
            }
        });

        // 다중일 이벤트 로드
        loadMultiDayEvents(yearMonth);
    }

    /**
     * 다중일 이벤트 로드 및 캘린더에 표시
     */
    private void loadMultiDayEvents(String yearMonth) {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<Task> multiDayTasks = taskDao.getMultiDayEventsInMonth(yearMonth);
            List<MultiDayEvent> events = new ArrayList<>();

            for (Task task : multiDayTasks) {
                if (task.getEndDate() != null && !task.getEndDate().isEmpty()) {
                    events.add(new MultiDayEvent(
                        task.getId(),
                        task.getTitle(),
                        task.getDate(),
                        task.getEndDate(),
                        task.getCategoryColor(),
                        task.getCategory()
                    ));
                }
            }

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    calendarAdapter.setMultiDayEvents(events);
                    if (weekCalendarAdapter != null) {
                        weekCalendarAdapter.setMultiDayEvents(events);
                    }
                });
            }
        });
    }

    private void updateSelectedDateUI() {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat outputFormat = new SimpleDateFormat("M월 d일 EEEE", Locale.KOREAN);
            java.util.Date date = inputFormat.parse(selectedDate);
            if (date != null) {
                tvSelectedDate.setText(outputFormat.format(date));
            }
        } catch (Exception e) {
            tvSelectedDate.setText(selectedDate);
        }
    }

    private void loadTasksForDate(String date) {
        taskRepository.getTasksByDate(date).observe(getViewLifecycleOwner(), tasks -> {
            if (tasks != null) {
                // 기간 일정도 함께 로드
                Executors.newSingleThreadExecutor().execute(() -> {
                    List<Task> multiDayTasks = taskDao.getMultiDayTasksForDate(date);

                    // 중복 제거하며 합치기
                    List<Task> allTasks = new ArrayList<>(tasks);
                    for (Task multiDayTask : multiDayTasks) {
                        boolean isDuplicate = false;
                        for (Task task : allTasks) {
                            if (task.getId() == multiDayTask.getId()) {
                                isDuplicate = true;
                                break;
                            }
                        }
                        if (!isDuplicate) {
                            allTasks.add(multiDayTask);
                        }
                    }

                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            updateTaskList(allTasks);
                        });
                    }
                });
            }
        });
    }

    private void updateTaskList(List<Task> tasks) {
        // 스크롤 위치 저장
        int scrollPosition = 0;
        int scrollOffset = 0;
        if (rvTasks.getLayoutManager() instanceof LinearLayoutManager) {
            LinearLayoutManager lm = (LinearLayoutManager) rvTasks.getLayoutManager();
            scrollPosition = lm.findFirstVisibleItemPosition();
            View firstView = lm.findViewByPosition(scrollPosition);
            if (firstView != null) {
                scrollOffset = firstView.getTop();
            }
        }

        taskAdapter.setTasks(tasks);
        timelineAdapter.setTasks(tasks);

        // 스크롤 위치 복원
        if (scrollPosition > 0 && rvTasks.getLayoutManager() instanceof LinearLayoutManager) {
            final int pos = scrollPosition;
            final int offset = scrollOffset;
            rvTasks.post(() -> {
                ((LinearLayoutManager) rvTasks.getLayoutManager()).scrollToPositionWithOffset(pos, offset);
            });
        }

        if (tasks.isEmpty()) {
            rvTasks.setVisibility(View.GONE);
            rvTimeline.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
            tvTaskCount.setText("할 일 없음");
        } else {
            layoutEmpty.setVisibility(View.GONE);

            // Show appropriate view based on mode
            if (isTimelineView) {
                rvTasks.setVisibility(View.GONE);
                rvTimeline.setVisibility(View.VISIBLE);
            } else {
                rvTasks.setVisibility(View.VISIBLE);
                rvTimeline.setVisibility(View.GONE);
            }

            int completed = 0;
            for (Task task : tasks) {
                if (task.isCompleted()) completed++;
            }
            tvTaskCount.setText(completed + "/" + tasks.size() + " 완료");
        }
    }

    // Routine state
    private boolean isRoutineTask = false;
    private Set<String> selectedDays = new HashSet<>();
    private String repeatStartDate = null;
    private String repeatEndDate = null;

    public void showAddTaskDialog() {
        if (getContext() == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_task, null);

        // Common elements
        EditText etTaskTitle = dialogView.findViewById(R.id.etTaskTitle);
        EditText etDescription = dialogView.findViewById(R.id.etDescription);
        TextView tvCategory = dialogView.findViewById(R.id.tvCategory);

        // Tab buttons
        TextView tabTodo = dialogView.findViewById(R.id.tabTodo);
        TextView tabEvent = dialogView.findViewById(R.id.tabEvent);
        TextView tabRoutine = dialogView.findViewById(R.id.tabRoutine);

        // Tab content layouts
        LinearLayout layoutTodoOptions = dialogView.findViewById(R.id.layoutTodoOptions);
        LinearLayout layoutEventOptions = dialogView.findViewById(R.id.layoutEventOptions);
        LinearLayout layoutRoutineOptions = dialogView.findViewById(R.id.layoutRoutineOptions);

        // 할일 탭 elements
        TextView tvTodoDate = dialogView.findViewById(R.id.tvTodoDate);
        TextView tvTime = dialogView.findViewById(R.id.tvTime);
        TextView tvDeadline = dialogView.findViewById(R.id.tvDeadline);

        // 일정 탭 elements
        TextView tvEventStartDate = dialogView.findViewById(R.id.tvEventStartDate);
        TextView tvEventEndDate = dialogView.findViewById(R.id.tvEventEndDate);

        // 루틴 탭 elements
        TextView tvRoutineTime = dialogView.findViewById(R.id.tvRoutineTime);
        TextView tvRoutineStartDate = dialogView.findViewById(R.id.tvRoutineStartDate);
        TextView tvRoutineEndDate = dialogView.findViewById(R.id.tvRoutineEndDate);
        TextView daySun = dialogView.findViewById(R.id.daySun);
        TextView dayMon = dialogView.findViewById(R.id.dayMon);
        TextView dayTue = dialogView.findViewById(R.id.dayTue);
        TextView dayWed = dialogView.findViewById(R.id.dayWed);
        TextView dayThu = dialogView.findViewById(R.id.dayThu);
        TextView dayFri = dialogView.findViewById(R.id.dayFri);
        TextView daySat = dialogView.findViewById(R.id.daySat);

        // Color elements
        View colorGreen = dialogView.findViewById(R.id.colorGreen);
        View colorBlue = dialogView.findViewById(R.id.colorBlue);
        View colorPurple = dialogView.findViewById(R.id.colorPurple);
        View colorOrange = dialogView.findViewById(R.id.colorOrange);
        View colorPink = dialogView.findViewById(R.id.colorPink);
        View colorCyan = dialogView.findViewById(R.id.colorCyan);

        // State variables
        final int[] currentTab = {0}; // 0: 할일, 1: 일정, 2: 루틴
        selectedColor = "#00C851";
        selectedTime = null;
        selectedDays.clear();

        final String[] todoDate = {selectedDate};
        final String[] todoDeadline = {null};
        final String[] eventStartDate = {selectedDate};
        final String[] eventEndDate = {null};
        final String[] routineStartDate = {selectedDate};
        final String[] routineEndDate = {null};
        final String[] routineTime = {null};
        final String[] selectedCategoryName = {null};

        // 초기값 표시
        tvTodoDate.setText(formatDateDisplay(selectedDate));
        tvEventStartDate.setText(formatDateDisplay(selectedDate));
        tvRoutineStartDate.setText(formatDateDisplay(selectedDate));

        // ========== 탭 전환 로직 ==========
        View.OnClickListener tabClickListener = v -> {
            // 모든 탭 초기화
            tabTodo.setBackgroundResource(0);
            tabTodo.setTextColor(getResources().getColor(R.color.text_secondary, null));
            tabTodo.setTypeface(null, android.graphics.Typeface.NORMAL);
            tabEvent.setBackgroundResource(0);
            tabEvent.setTextColor(getResources().getColor(R.color.text_secondary, null));
            tabEvent.setTypeface(null, android.graphics.Typeface.NORMAL);
            tabRoutine.setBackgroundResource(0);
            tabRoutine.setTextColor(getResources().getColor(R.color.text_secondary, null));
            tabRoutine.setTypeface(null, android.graphics.Typeface.NORMAL);

            layoutTodoOptions.setVisibility(View.GONE);
            layoutEventOptions.setVisibility(View.GONE);
            layoutRoutineOptions.setVisibility(View.GONE);

            // 선택된 탭 활성화
            TextView selectedTab = (TextView) v;
            selectedTab.setBackgroundResource(R.drawable.bg_toggle_selected);
            selectedTab.setTextColor(getResources().getColor(R.color.white, null));
            selectedTab.setTypeface(null, android.graphics.Typeface.BOLD);

            if (v.getId() == R.id.tabTodo) {
                currentTab[0] = 0;
                layoutTodoOptions.setVisibility(View.VISIBLE);
            } else if (v.getId() == R.id.tabEvent) {
                currentTab[0] = 1;
                layoutEventOptions.setVisibility(View.VISIBLE);
            } else if (v.getId() == R.id.tabRoutine) {
                currentTab[0] = 2;
                layoutRoutineOptions.setVisibility(View.VISIBLE);
            }
        };

        tabTodo.setOnClickListener(tabClickListener);
        tabEvent.setOnClickListener(tabClickListener);
        tabRoutine.setOnClickListener(tabClickListener);

        // ========== 할일 탭 이벤트 ==========
        tvTodoDate.setOnClickListener(v -> showDatePickerForTextView(tvTodoDate, todoDate));
        tvTime.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new TimePickerDialog(getContext(), (view, hourOfDay, minute) -> {
                selectedTime = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute);
                tvTime.setText(formatTimeDisplay(selectedTime));
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show();
        });
        tvDeadline.setOnClickListener(v -> showDatePickerForTextView(tvDeadline, todoDeadline));

        // ========== 일정 탭 이벤트 ==========
        tvEventStartDate.setOnClickListener(v -> showDatePickerForTextView(tvEventStartDate, eventStartDate));
        tvEventEndDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                if (eventEndDate[0] != null) {
                    cal.setTime(sdf.parse(eventEndDate[0]));
                } else {
                    cal.setTime(sdf.parse(eventStartDate[0]));
                    cal.add(Calendar.DAY_OF_MONTH, 1);
                }
            } catch (Exception e) { }
            new android.app.DatePickerDialog(getContext(), (view, year, month, dayOfMonth) -> {
                String date = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                if (date.compareTo(eventStartDate[0]) < 0) {
                    Toast.makeText(getContext(), "종료일은 시작일 이후여야 합니다", Toast.LENGTH_SHORT).show();
                    return;
                }
                eventEndDate[0] = date;
                tvEventEndDate.setText(formatDateDisplay(date));
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        // ========== 루틴 탭 이벤트 ==========
        tvRoutineTime.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new TimePickerDialog(getContext(), (view, hourOfDay, minute) -> {
                routineTime[0] = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute);
                tvRoutineTime.setText(formatTimeDisplay(routineTime[0]));
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show();
        });

        setupDayButton(daySun, "sun");
        setupDayButton(dayMon, "mon");
        setupDayButton(dayTue, "tue");
        setupDayButton(dayWed, "wed");
        setupDayButton(dayThu, "thu");
        setupDayButton(dayFri, "fri");
        setupDayButton(daySat, "sat");

        tvRoutineStartDate.setOnClickListener(v -> showDatePickerForTextView(tvRoutineStartDate, routineStartDate));
        tvRoutineEndDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                if (routineEndDate[0] != null) {
                    cal.setTime(sdf.parse(routineEndDate[0]));
                } else {
                    cal.setTime(sdf.parse(routineStartDate[0]));
                    cal.add(Calendar.MONTH, 1);
                }
            } catch (Exception e) { }
            new android.app.DatePickerDialog(getContext(), (view, year, month, dayOfMonth) -> {
                String date = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                routineEndDate[0] = date;
                tvRoutineEndDate.setText(formatDateDisplay(date));
                tvRoutineEndDate.setTextColor(getResources().getColor(R.color.primary, null));
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        // ========== 공통: 카테고리 & 색상 ==========
        tvCategory.setOnClickListener(v -> {
            showCategoryPicker(tvCategory, selectedCategoryName, colorGreen, colorBlue, colorPurple, colorOrange, colorPink, colorCyan);
        });

        View.OnClickListener colorClickListener = v -> {
            resetColorSelections(colorGreen, colorBlue, colorPurple, colorOrange, colorPink, colorCyan);
            v.setScaleX(1.3f);
            v.setScaleY(1.3f);

            int id = v.getId();
            if (id == R.id.colorGreen) selectedColor = "#00C851";
            else if (id == R.id.colorBlue) selectedColor = "#3182F6";
            else if (id == R.id.colorPurple) selectedColor = "#9C27B0";
            else if (id == R.id.colorOrange) selectedColor = "#FF9800";
            else if (id == R.id.colorPink) selectedColor = "#E91E63";
            else if (id == R.id.colorCyan) selectedColor = "#00BCD4";
        };

        colorGreen.setOnClickListener(colorClickListener);
        colorBlue.setOnClickListener(colorClickListener);
        colorPurple.setOnClickListener(colorClickListener);
        colorOrange.setOnClickListener(colorClickListener);
        colorPink.setOnClickListener(colorClickListener);
        colorCyan.setOnClickListener(colorClickListener);
        colorGreen.setScaleX(1.3f);
        colorGreen.setScaleY(1.3f);

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        dialogView.findViewById(R.id.btnCancel).setOnClickListener(v -> dialog.dismiss());

        // ========== 저장 로직 ==========
        dialogView.findViewById(R.id.btnSave).setOnClickListener(v -> {
            String title = etTaskTitle.getText().toString().trim();
            String description = etDescription.getText().toString().trim();
            if (title.isEmpty()) {
                etTaskTitle.setError("제목을 입력하세요");
                return;
            }

            if (currentTab[0] == 0) {
                // 할일 저장
                Task task = new Task();
                task.setTitle(title);
                task.setDescription(description.isEmpty() ? null : description);
                task.setDate(todoDate[0]);
                task.setTime(selectedTime);
                task.setDeadline(todoDeadline[0]);
                task.setCategoryColor(selectedColor);
                task.setCategory(selectedCategoryName[0]);

                taskRepository.insertWithCallback(task, taskId -> {
                    task.setId(taskId);
                    if (selectedTime != null && getActivity() != null) {
                        getActivity().runOnUiThread(() -> notificationHelper.scheduleTaskReminder(task));
                    }
                });
                dialog.dismiss();
                Toast.makeText(getContext(), "할일이 추가되었습니다", Toast.LENGTH_SHORT).show();

            } else if (currentTab[0] == 1) {
                // 일정 저장
                if (eventEndDate[0] == null) {
                    Toast.makeText(getContext(), "종료일을 선택해주세요", Toast.LENGTH_SHORT).show();
                    return;
                }
                Task task = new Task();
                task.setTitle(title);
                task.setDescription(description.isEmpty() ? null : description);
                task.setDate(eventStartDate[0]);
                task.setEndDate(eventEndDate[0]);
                task.setCategoryColor(selectedColor);
                task.setCategory(selectedCategoryName[0]);

                taskRepository.insert(task);
                dialog.dismiss();
                Toast.makeText(getContext(), "일정이 추가되었습니다", Toast.LENGTH_SHORT).show();

            } else if (currentTab[0] == 2) {
                // 루틴 저장
                if (selectedDays.isEmpty()) {
                    Toast.makeText(getContext(), "반복할 요일을 선택해주세요", Toast.LENGTH_SHORT).show();
                    return;
                }
                int createdCount = createRoutineTasksWithCategory(title, description, routineTime[0],
                    selectedColor, selectedCategoryName[0], selectedDays, routineStartDate[0], routineEndDate[0]);
                dialog.dismiss();
                Toast.makeText(getContext(), createdCount + "개의 루틴이 생성되었습니다", Toast.LENGTH_SHORT).show();
            }
            updateCalendarDots();
        });

        dialog.show();
    }

    private void showDatePickerForTextView(TextView textView, String[] dateHolder) {
        Calendar cal = Calendar.getInstance();
        try {
            if (dateHolder[0] != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                cal.setTime(sdf.parse(dateHolder[0]));
            }
        } catch (Exception e) { }
        new android.app.DatePickerDialog(getContext(), (view, year, month, dayOfMonth) -> {
            String date = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth);
            dateHolder[0] = date;
            textView.setText(formatDateDisplay(date));
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private int createRoutineTasksWithCategory(String title, String description, String time,
            String color, String category, Set<String> days, String startDate, String endDate) {
        int count = 0;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Calendar cal = Calendar.getInstance();
            cal.setTime(sdf.parse(startDate));

            Calendar endCal = Calendar.getInstance();
            if (endDate != null) {
                endCal.setTime(sdf.parse(endDate));
            } else {
                endCal.setTime(sdf.parse(startDate));
                endCal.add(Calendar.MONTH, 3);
            }

            while (!cal.after(endCal)) {
                String dayCode = getDayCode(cal.get(Calendar.DAY_OF_WEEK));
                if (days.contains(dayCode)) {
                    Task task = new Task();
                    task.setTitle(title);
                    task.setDescription(description);
                    task.setDate(sdf.format(cal.getTime()));
                    task.setTime(time);
                    task.setCategoryColor(color);
                    task.setCategory(category);
                    taskRepository.insert(task);
                    count++;
                }
                cal.add(Calendar.DAY_OF_MONTH, 1);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return count;
    }

    private void setupDayButton(TextView dayView, String dayCode) {
        dayView.setOnClickListener(v -> {
            if (selectedDays.contains(dayCode)) {
                selectedDays.remove(dayCode);
                dayView.setBackgroundResource(R.drawable.bg_toggle_container);
                dayView.setTextColor(getResources().getColor(R.color.text_secondary, null));
            } else {
                selectedDays.add(dayCode);
                dayView.setBackgroundResource(R.drawable.bg_toggle_selected);
                dayView.setTextColor(getResources().getColor(R.color.white, null));
            }
        });
    }

    private void showDatePicker(TextView targetView, boolean isStartDate) {
        Calendar cal = Calendar.getInstance();
        android.app.DatePickerDialog datePickerDialog = new android.app.DatePickerDialog(
            getContext(),
            (view, year, month, dayOfMonth) -> {
                String date = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                if (isStartDate) {
                    repeatStartDate = date;
                } else {
                    repeatEndDate = date;
                }
                targetView.setText(date);
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    /**
     * 카테고리 선택/추가 다이얼로그
     */
    private void showCategoryPicker(TextView tvCategory, String[] selectedCategoryName,
                                     View colorGreen, View colorBlue, View colorPurple,
                                     View colorOrange, View colorPink, View colorCyan) {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<Category> categories = categoryDao.getAllCategoriesSync();

            if (getActivity() == null) return;
            getActivity().runOnUiThread(() -> {
                List<String> items = new ArrayList<>();
                items.add("없음");
                for (Category cat : categories) {
                    items.add(cat.getName());
                }
                items.add("+ 새 카테고리 추가");

                String[] itemArray = items.toArray(new String[0]);

                new AlertDialog.Builder(getContext())
                    .setTitle("카테고리 선택")
                    .setItems(itemArray, (dialog, which) -> {
                        if (which == 0) {
                            // 없음
                            selectedCategoryName[0] = null;
                            tvCategory.setText("없음");
                        } else if (which == items.size() - 1) {
                            // 새 카테고리 추가
                            showAddCategoryDialog(tvCategory, selectedCategoryName,
                                colorGreen, colorBlue, colorPurple, colorOrange, colorPink, colorCyan);
                        } else {
                            // 기존 카테고리 선택
                            Category selected = categories.get(which - 1);
                            selectedCategoryName[0] = selected.getName();
                            tvCategory.setText(selected.getName());
                            selectedColor = selected.getColor();
                            updateColorSelection(selected.getColor(),
                                colorGreen, colorBlue, colorPurple, colorOrange, colorPink, colorCyan);
                        }
                    })
                    .show();
            });
        });
    }

    /**
     * 새 카테고리 추가 다이얼로그
     */
    private void showAddCategoryDialog(TextView tvCategory, String[] selectedCategoryName,
                                        View parentColorGreen, View parentColorBlue, View parentColorPurple,
                                        View parentColorOrange, View parentColorPink, View parentColorCyan) {
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_category, null);
        EditText etName = dialogView.findViewById(R.id.etCategoryName);

        // dialog_add_category.xml uses colorGreen, colorBlue, etc. as IDs
        View catColorGreen = dialogView.findViewById(R.id.colorGreen);
        View catColorBlue = dialogView.findViewById(R.id.colorBlue);
        View catColorPurple = dialogView.findViewById(R.id.colorPurple);
        View catColorOrange = dialogView.findViewById(R.id.colorOrange);
        View catColorPink = dialogView.findViewById(R.id.colorPink);
        View catColorCyan = dialogView.findViewById(R.id.colorCyan);

        final String[] newCategoryColor = {"#00C851"};

        View.OnClickListener colorListener = v -> {
            resetColorSelections(catColorGreen, catColorBlue, catColorPurple, catColorOrange, catColorPink, catColorCyan);
            v.setScaleX(1.3f);
            v.setScaleY(1.3f);

            if (v == catColorGreen) newCategoryColor[0] = "#00C851";
            else if (v == catColorBlue) newCategoryColor[0] = "#3182F6";
            else if (v == catColorPurple) newCategoryColor[0] = "#9C27B0";
            else if (v == catColorOrange) newCategoryColor[0] = "#FF9800";
            else if (v == catColorPink) newCategoryColor[0] = "#E91E63";
            else if (v == catColorCyan) newCategoryColor[0] = "#00BCD4";
        };

        catColorGreen.setOnClickListener(colorListener);
        catColorBlue.setOnClickListener(colorListener);
        catColorPurple.setOnClickListener(colorListener);
        catColorOrange.setOnClickListener(colorListener);
        catColorPink.setOnClickListener(colorListener);
        catColorCyan.setOnClickListener(colorListener);
        catColorGreen.setScaleX(1.3f);
        catColorGreen.setScaleY(1.3f);

        AlertDialog categoryDialog = new AlertDialog.Builder(getContext())
            .setView(dialogView)
            .create();

        dialogView.findViewById(R.id.btnCancel).setOnClickListener(v -> categoryDialog.dismiss());
        dialogView.findViewById(R.id.btnSave).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                etName.setError("이름을 입력하세요");
                return;
            }
            Category newCategory = new Category(name, newCategoryColor[0]);
            Executors.newSingleThreadExecutor().execute(() -> {
                categoryDao.insert(newCategory);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        selectedCategoryName[0] = name;
                        tvCategory.setText(name);
                        selectedColor = newCategoryColor[0];
                        updateColorSelection(newCategoryColor[0],
                            parentColorGreen, parentColorBlue, parentColorPurple, parentColorOrange, parentColorPink, parentColorCyan);
                        Toast.makeText(getContext(), "카테고리가 추가되었습니다", Toast.LENGTH_SHORT).show();
                        categoryDialog.dismiss();
                    });
                }
            });
        });

        categoryDialog.show();
    }

    /**
     * 색상 선택 UI 업데이트
     */
    private void updateColorSelection(String color, View green, View blue, View purple, View orange, View pink, View cyan) {
        resetColorSelections(green, blue, purple, orange, pink, cyan);
        View toHighlight = null;
        switch (color) {
            case "#00C851": toHighlight = green; break;
            case "#3182F6": toHighlight = blue; break;
            case "#9C27B0": toHighlight = purple; break;
            case "#FF9800": toHighlight = orange; break;
            case "#E91E63": toHighlight = pink; break;
            case "#00BCD4": toHighlight = cyan; break;
        }
        if (toHighlight != null) {
            toHighlight.setScaleX(1.3f);
            toHighlight.setScaleY(1.3f);
        }
    }

    /**
     * 루틴 자동 생성: 선택한 요일에 맞는 날짜마다 할일 생성
     */
    private int createRoutineTasks(String title, String time, String color,
                                   Set<String> days, String startDate, String endDate) {
        int createdCount = 0;
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        try {
            Calendar startCal = Calendar.getInstance();
            startCal.setTime(sdf.parse(startDate));

            Calendar endCal = Calendar.getInstance();
            if (endDate != null && !endDate.isEmpty()) {
                endCal.setTime(sdf.parse(endDate));
            } else {
                // 종료일이 없으면 3개월 뒤까지
                endCal.setTime(sdf.parse(startDate));
                endCal.add(Calendar.MONTH, 3);
            }

            // 시작일부터 종료일까지 반복
            while (!startCal.after(endCal)) {
                int dayOfWeek = startCal.get(Calendar.DAY_OF_WEEK);
                String dayCode = getDayCode(dayOfWeek);

                // 선택한 요일과 일치하면 할일 생성
                if (days.contains(dayCode)) {
                    Task task = new Task();
                    task.setTitle(title);
                    task.setDate(sdf.format(startCal.getTime()));
                    task.setTime(time);
                    task.setCategoryColor(color);
                    task.setRoutine(true);
                    task.setRepeatDays(String.join(",", days));
                    taskRepository.insert(task);
                    createdCount++;
                }

                startCal.add(Calendar.DAY_OF_MONTH, 1);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return createdCount;
    }

    /**
     * Calendar.DAY_OF_WEEK를 요일 코드로 변환
     */
    private String getDayCode(int dayOfWeek) {
        switch (dayOfWeek) {
            case Calendar.SUNDAY: return "sun";
            case Calendar.MONDAY: return "mon";
            case Calendar.TUESDAY: return "tue";
            case Calendar.WEDNESDAY: return "wed";
            case Calendar.THURSDAY: return "thu";
            case Calendar.FRIDAY: return "fri";
            case Calendar.SATURDAY: return "sat";
            default: return "";
        }
    }

    /**
     * AI가 반환한 repeatDays 문자열을 요일 코드 Set으로 변환
     * 예: "매일" -> {sun, mon, tue, wed, thu, fri, sat}
     *     "주중" -> {mon, tue, wed, thu, fri}
     *     "주말" -> {sat, sun}
     *     "월,수,금" -> {mon, wed, fri}
     */
    private Set<String> parseRepeatDays(String repeatDays) {
        Set<String> days = new HashSet<>();
        if (repeatDays == null || repeatDays.isEmpty()) {
            return days;
        }

        repeatDays = repeatDays.trim();

        // 특수 케이스 처리
        if (repeatDays.equals("매일")) {
            days.add("sun");
            days.add("mon");
            days.add("tue");
            days.add("wed");
            days.add("thu");
            days.add("fri");
            days.add("sat");
            return days;
        }

        if (repeatDays.equals("주중")) {
            days.add("mon");
            days.add("tue");
            days.add("wed");
            days.add("thu");
            days.add("fri");
            return days;
        }

        if (repeatDays.equals("주말")) {
            days.add("sat");
            days.add("sun");
            return days;
        }

        // 개별 요일 파싱 (콤마로 구분)
        String[] dayParts = repeatDays.split(",");
        for (String day : dayParts) {
            day = day.trim();
            switch (day) {
                case "일": case "일요일": days.add("sun"); break;
                case "월": case "월요일": days.add("mon"); break;
                case "화": case "화요일": days.add("tue"); break;
                case "수": case "수요일": days.add("wed"); break;
                case "목": case "목요일": days.add("thu"); break;
                case "금": case "금요일": days.add("fri"); break;
                case "토": case "토요일": days.add("sat"); break;
            }
        }

        return days;
    }

    /**
     * 카테고리 이름으로 색상 조회
     */
    private String getCategoryColor(String categoryName) {
        if (categoryName == null || categoryName.isEmpty()) {
            return "#6366F1"; // 기본 primary 색상
        }
        Category category = categoryDao.getCategoryByNameSync(categoryName);
        if (category != null) {
            return category.getColor();
        }
        return "#6366F1";
    }

    /**
     * AI 메모 결과 메시지 생성
     */
    private String buildResultMessage(int todoCount, int eventCount, int routineCount) {
        StringBuilder sb = new StringBuilder();
        if (todoCount > 0) {
            sb.append("할일 ").append(todoCount).append("개");
        }
        if (eventCount > 0) {
            if (sb.length() > 0) sb.append(", ");
            sb.append("일정 ").append(eventCount).append("개");
        }
        if (routineCount > 0) {
            if (sb.length() > 0) sb.append(", ");
            sb.append("루틴 ").append(routineCount).append("개");
        }
        if (sb.length() == 0) {
            return "추가된 항목이 없습니다";
        }
        sb.append(" 추가됨!");
        return sb.toString();
    }

    private void showEditTaskDialog(Task task) {
        if (getContext() == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_task, null);

        EditText etTaskTitle = dialogView.findViewById(R.id.etTaskTitle);
        EditText etDescription = dialogView.findViewById(R.id.etDescription);
        TextView tvTime = dialogView.findViewById(R.id.tvTime);

        etTaskTitle.setText(task.getTitle());
        if (task.getDescription() != null) {
            etDescription.setText(task.getDescription());
        }
        selectedTime = task.getTime();
        selectedColor = task.getCategoryColor();

        if (selectedTime != null) {
            tvTime.setText(formatTimeDisplay(selectedTime));
        }

        View colorGreen = dialogView.findViewById(R.id.colorGreen);
        View colorBlue = dialogView.findViewById(R.id.colorBlue);
        View colorPurple = dialogView.findViewById(R.id.colorPurple);
        View colorOrange = dialogView.findViewById(R.id.colorOrange);
        View colorPink = dialogView.findViewById(R.id.colorPink);
        View colorCyan = dialogView.findViewById(R.id.colorCyan);

        View.OnClickListener colorClickListener = v -> {
            resetColorSelections(colorGreen, colorBlue, colorPurple, colorOrange, colorPink, colorCyan);
            v.setScaleX(1.3f);
            v.setScaleY(1.3f);

            int id = v.getId();
            if (id == R.id.colorGreen) selectedColor = "#00C851";
            else if (id == R.id.colorBlue) selectedColor = "#3182F6";
            else if (id == R.id.colorPurple) selectedColor = "#9C27B0";
            else if (id == R.id.colorOrange) selectedColor = "#FF9800";
            else if (id == R.id.colorPink) selectedColor = "#E91E63";
            else if (id == R.id.colorCyan) selectedColor = "#00BCD4";
        };

        colorGreen.setOnClickListener(colorClickListener);
        colorBlue.setOnClickListener(colorClickListener);
        colorPurple.setOnClickListener(colorClickListener);
        colorOrange.setOnClickListener(colorClickListener);
        colorPink.setOnClickListener(colorClickListener);
        colorCyan.setOnClickListener(colorClickListener);

        highlightCurrentColor(selectedColor, colorGreen, colorBlue, colorPurple, colorOrange, colorPink, colorCyan);

        tvTime.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new TimePickerDialog(getContext(), (view, hourOfDay, minute) -> {
                selectedTime = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute);
                tvTime.setText(formatTimeDisplay(selectedTime));
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show();
        });

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        dialogView.findViewById(R.id.btnCancel).setOnClickListener(v -> dialog.dismiss());

        TextView btnSave = dialogView.findViewById(R.id.btnSave);
        btnSave.setText("수정");
        btnSave.setOnClickListener(v -> {
            String title = etTaskTitle.getText().toString().trim();
            String description = etDescription.getText().toString().trim();
            if (title.isEmpty()) {
                etTaskTitle.setError("할 일을 입력하세요");
                return;
            }

            task.setTitle(title);
            task.setDescription(description.isEmpty() ? null : description);
            task.setTime(selectedTime);
            task.setCategoryColor(selectedColor);

            taskRepository.update(task);
            dialog.dismiss();
            Toast.makeText(getContext(), "수정되었습니다", Toast.LENGTH_SHORT).show();
        });

        dialog.show();
    }

    private void showTaskPopupMenu(Task task, View anchor) {
        PopupMenu popup = new PopupMenu(getContext(), anchor);
        popup.getMenu().add("수정");
        popup.getMenu().add("삭제");
        popup.getMenu().add("내일로 미루기");

        popup.setOnMenuItemClickListener(item -> {
            String title = item.getTitle().toString();
            if ("수정".equals(title)) {
                showEditTaskDialog(task);
            } else if ("삭제".equals(title)) {
                new AlertDialog.Builder(getContext())
                        .setTitle("삭제")
                        .setMessage("이 할 일을 삭제하시겠습니까?")
                        .setPositiveButton("삭제", (d, w) -> {
                            taskRepository.delete(task);
                            Toast.makeText(getContext(), "삭제되었습니다", Toast.LENGTH_SHORT).show();
                            updateCalendarDots();
                        })
                        .setNegativeButton("취소", null)
                        .show();
            } else if ("내일로 미루기".equals(title)) {
                Calendar cal = Calendar.getInstance();
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    cal.setTime(sdf.parse(task.getDate()));
                    cal.add(Calendar.DAY_OF_MONTH, 1);
                    String tomorrow = sdf.format(cal.getTime());
                    taskRepository.updateTaskDate(task.getId(), tomorrow);
                    Toast.makeText(getContext(), "내일로 미뤘습니다", Toast.LENGTH_SHORT).show();
                    updateCalendarDots();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            return true;
        });

        popup.show();
    }

    private void resetColorSelections(View... views) {
        for (View v : views) {
            v.setScaleX(1.0f);
            v.setScaleY(1.0f);
        }
    }

    private void highlightCurrentColor(String color, View green, View blue, View purple, View orange, View pink, View cyan) {
        resetColorSelections(green, blue, purple, orange, pink, cyan);
        if (color == null) return;

        View toHighlight = null;
        switch (color) {
            case "#00C851": toHighlight = green; break;
            case "#3182F6": toHighlight = blue; break;
            case "#9C27B0": toHighlight = purple; break;
            case "#FF9800": toHighlight = orange; break;
            case "#E91E63": toHighlight = pink; break;
            case "#00BCD4": toHighlight = cyan; break;
        }
        if (toHighlight != null) {
            toHighlight.setScaleX(1.3f);
            toHighlight.setScaleY(1.3f);
        }
    }

    private String formatTimeDisplay(String time) {
        if (time == null) return "설정 안 함";
        try {
            SimpleDateFormat input = new SimpleDateFormat("HH:mm", Locale.getDefault());
            SimpleDateFormat output = new SimpleDateFormat("a h:mm", Locale.KOREAN);
            return output.format(input.parse(time));
        } catch (Exception e) {
            return time;
        }
    }

    private String formatDateDisplay(String date) {
        if (date == null) return "설정 안 함";
        try {
            SimpleDateFormat input = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat output = new SimpleDateFormat("M월 d일 (E)", Locale.KOREAN);
            return output.format(input.parse(date));
        } catch (Exception e) {
            return date;
        }
    }

    public String getSelectedDate() {
        return selectedDate;
    }

    /**
     * AI 메모 다이얼로그 - 간단한 메모장 스타일
     * 텍스트만 입력하고 완료 누르면 AI가 자동 분리
     */
    public void showAiMemoDialog() {
        if (getContext() == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_ai_memo, null);

        EditText etMemo = dialogView.findViewById(R.id.etMemo);
        View layoutLoading = dialogView.findViewById(R.id.layoutLoading);
        TextView tvResult = dialogView.findViewById(R.id.tvResult);
        MaterialButton btnCancel = dialogView.findViewById(R.id.btnCancel);
        MaterialButton btnComplete = dialogView.findViewById(R.id.btnComplete);

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnComplete.setOnClickListener(v -> {
            String input = etMemo.getText().toString().trim();
            if (input.isEmpty()) {
                Toast.makeText(getContext(), "내용을 입력하세요", Toast.LENGTH_SHORT).show();
                return;
            }

            // Check API key
            if (!Constants.isApiKeySet()) {
                tvResult.setText("API 키를 먼저 설정하세요 (MY > AI API 설정)");
                tvResult.setTextColor(getResources().getColor(R.color.error, null));
                tvResult.setVisibility(View.VISIBLE);
                return;
            }

            // Show loading
            layoutLoading.setVisibility(View.VISIBLE);
            btnComplete.setEnabled(false);
            btnComplete.setText("처리 중...");

            // 중복 호출 방지 플래그 설정
            isAiCallInProgress = true;

            callGeminiApi(input, new MagicInputCallback() {
                @Override
                public void onSuccess(List<SmartTask> tasks) {
                    if (getActivity() == null) return;

                    if (tasks.isEmpty()) {
                        getActivity().runOnUiThread(() -> {
                            layoutLoading.setVisibility(View.GONE);
                            btnComplete.setEnabled(true);
                            btnComplete.setText("완료");
                            tvResult.setText("할 일을 찾지 못했어요. 다시 시도해주세요.");
                            tvResult.setTextColor(getResources().getColor(R.color.error, null));
                            tvResult.setVisibility(View.VISIBLE);
                        });
                        return;
                    }

                    // 백그라운드에서 DB 작업 수행
                    new Thread(() -> {
                        int todoCount = 0;
                        int eventCount = 0;
                        int routineCount = 0;

                        try {
                            for (SmartTask smartTask : tasks) {
                                String taskType = smartTask.getTaskType();

                                if ("routine".equals(taskType) && smartTask.getRepeatDays() != null) {
                                    // 루틴 처리: repeatDays를 파싱하여 여러 태스크 생성
                                    Set<String> days = parseRepeatDays(smartTask.getRepeatDays());
                                    if (!days.isEmpty()) {
                                        String startDate = smartTask.getDate() != null ? smartTask.getDate() : selectedDate;
                                        // 카테고리 색상 조회
                                        String categoryColor = getCategoryColor(smartTask.getCategory());
                                        int created = createRoutineTasksWithCategory(
                                            smartTask.getTitle(),
                                            smartTask.getDescription(),
                                            smartTask.getTime(),
                                            categoryColor,
                                            smartTask.getCategory(),
                                            days,
                                            startDate,
                                            null  // 기본 3개월
                                        );
                                        routineCount += created;
                                    }
                                } else {
                                    // 할일 또는 일정 처리
                                    Task task = new Task();
                                    task.setTitle(smartTask.getTitle());
                                    task.setDescription(smartTask.getDescription());
                                    task.setDate(smartTask.getDate() != null ? smartTask.getDate() : selectedDate);
                                    task.setEndDate(smartTask.getEndDate());
                                    task.setTime(smartTask.getTime());

                                    // AI가 추천한 카테고리 적용
                                    applyCategoryToTask(task, smartTask.getCategory());

                                    // 시간이 있으면 알림 예약
                                    if (smartTask.getTime() != null) {
                                        taskRepository.insertWithCallback(task, taskId -> {
                                            task.setId(taskId);
                                            if (getActivity() != null) {
                                                getActivity().runOnUiThread(() -> {
                                                    notificationHelper.scheduleTaskReminder(task);
                                                });
                                            }
                                        });
                                    } else {
                                        taskRepository.insert(task);
                                    }

                                    if ("event".equals(taskType)) {
                                        eventCount++;
                                    } else {
                                        todoCount++;
                                    }
                                }
                            }

                            // UI 업데이트는 메인 스레드에서
                            final int finalTodoCount = todoCount;
                            final int finalEventCount = eventCount;
                            final int finalRoutineCount = routineCount;
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    layoutLoading.setVisibility(View.GONE);
                                    String message = buildResultMessage(finalTodoCount, finalEventCount, finalRoutineCount);
                                    Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
                                    updateCalendarDots();
                                    loadTasksForDate(selectedDate);
                                    dialog.dismiss();
                                });
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    layoutLoading.setVisibility(View.GONE);
                                    Toast.makeText(getContext(), "저장 중 오류: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                });
                            }
                        }
                    }).start();
                }

                @Override
                public void onError(String error) {
                    if (getActivity() == null) return;
                    isAiCallInProgress = false;
                    getActivity().runOnUiThread(() -> {
                        layoutLoading.setVisibility(View.GONE);
                        btnComplete.setEnabled(true);
                        btnComplete.setText("완료");
                        tvResult.setText("오류: " + error);
                        tvResult.setTextColor(getResources().getColor(R.color.error, null));
                        tvResult.setVisibility(View.VISIBLE);
                    });
                }
            });
        });

        // 다이얼로그 닫힐 때 플래그 해제
        dialog.setOnDismissListener(d -> isAiCallInProgress = false);

        dialog.show();
    }

    /**
     * AI 매직 인풋 다이얼로그
     * 자연어로 입력하면 AI가 할 일을 자동으로 파싱
     */
    public void showMagicInputDialog() {
        if (getContext() == null) return;

        // 중복 호출 방지
        if (isAiCallInProgress) {
            Toast.makeText(getContext(), "AI 요청 처리 중입니다", Toast.LENGTH_SHORT).show();
            return;
        }

        // API 키 확인
        if (!Constants.isApiKeySet()) {
            Toast.makeText(getContext(),
                "AI 기능을 사용하려면 먼저 API 키를 설정하세요\n(MY > AI API 설정)",
                Toast.LENGTH_LONG).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_magic_input, null);

        EditText etMagicInput = dialogView.findViewById(R.id.etMagicInput);
        LinearLayout layoutResult = dialogView.findViewById(R.id.layoutResult);
        LinearLayout layoutLoading = dialogView.findViewById(R.id.layoutLoading);
        TextView tvError = dialogView.findViewById(R.id.tvError);
        RecyclerView rvParsedTasks = dialogView.findViewById(R.id.rvParsedTasks);
        MaterialButton btnCancel = dialogView.findViewById(R.id.btnCancel);
        MaterialButton btnConvert = dialogView.findViewById(R.id.btnConvert);
        MaterialButton btnAddAll = dialogView.findViewById(R.id.btnAddAll);

        ParsedTaskAdapter parsedTaskAdapter = new ParsedTaskAdapter();
        rvParsedTasks.setLayoutManager(new LinearLayoutManager(getContext()));
        rvParsedTasks.setAdapter(parsedTaskAdapter);

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnConvert.setOnClickListener(v -> {
            String input = etMagicInput.getText().toString().trim();
            if (input.isEmpty()) {
                etMagicInput.setError("할 일을 입력해주세요");
                return;
            }

            // Show loading
            layoutLoading.setVisibility(View.VISIBLE);
            layoutResult.setVisibility(View.GONE);
            tvError.setVisibility(View.GONE);
            btnConvert.setEnabled(false);

            // 중복 호출 방지 플래그 설정
            isAiCallInProgress = true;

            // Call Gemini API
            callGeminiApi(input, new MagicInputCallback() {
                @Override
                public void onSuccess(List<SmartTask> tasks) {
                    if (getActivity() == null) return;
                    isAiCallInProgress = false;
                    getActivity().runOnUiThread(() -> {
                        layoutLoading.setVisibility(View.GONE);
                        btnConvert.setEnabled(true);

                        if (tasks.isEmpty()) {
                            tvError.setText("할 일을 찾지 못했어요. 다시 시도해주세요.");
                            tvError.setVisibility(View.VISIBLE);
                        } else {
                            layoutResult.setVisibility(View.VISIBLE);
                            btnConvert.setVisibility(View.GONE);
                            btnAddAll.setVisibility(View.VISIBLE);
                            parsedTaskAdapter.setTasks(tasks);
                        }
                    });
                }

                @Override
                public void onError(String error) {
                    if (getActivity() == null) return;
                    isAiCallInProgress = false;
                    getActivity().runOnUiThread(() -> {
                        layoutLoading.setVisibility(View.GONE);
                        btnConvert.setEnabled(true);
                        tvError.setText(error);
                        tvError.setVisibility(View.VISIBLE);
                    });
                }
            });
        });

        btnAddAll.setOnClickListener(v -> {
            List<SmartTask> selectedTasks = parsedTaskAdapter.getSelectedTasks();
            if (selectedTasks.isEmpty()) {
                Toast.makeText(getContext(), "추가할 할 일을 선택하세요", Toast.LENGTH_SHORT).show();
                return;
            }

            int taskCount = selectedTasks.size();

            // 백그라운드에서 DB 작업 수행
            new Thread(() -> {
                for (SmartTask smartTask : selectedTasks) {
                    Task task = new Task();
                    task.setTitle(smartTask.getTitle());
                    task.setDescription(smartTask.getDescription());
                    task.setDate(smartTask.getDate() != null ? smartTask.getDate() : selectedDate);
                    task.setEndDate(smartTask.getEndDate());
                    task.setTime(smartTask.getTime());

                    // AI가 추천한 카테고리 적용
                    applyCategoryToTask(task, smartTask.getCategory());

                    // 시간이 있으면 알림 예약
                    if (smartTask.getTime() != null) {
                        taskRepository.insertWithCallback(task, taskId -> {
                            task.setId(taskId);
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> {
                                    notificationHelper.scheduleTaskReminder(task);
                                });
                            }
                        });
                    } else {
                        taskRepository.insert(task);
                    }
                }

                // UI 업데이트는 메인 스레드에서
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(),
                            taskCount + "개의 할 일이 추가되었습니다",
                            Toast.LENGTH_SHORT).show();
                        updateCalendarDots();
                        loadTasksForDate(selectedDate);
                        dialog.dismiss();
                    });
                }
            }).start();
        });

        // 다이얼로그 닫힐 때 플래그 해제
        dialog.setOnDismissListener(d -> isAiCallInProgress = false);

        dialog.show();
    }

    private void callGeminiApi(String userInput, MagicInputCallback callback) {
        // 기존 카테고리 목록 가져오기
        new Thread(() -> {
            List<Category> categories = categoryDao.getAllCategoriesSync();
            StringBuilder categoryNames = new StringBuilder();
            for (int i = 0; i < categories.size(); i++) {
                if (i > 0) categoryNames.append(", ");
                categoryNames.append(categories.get(i).getName());
            }
            String existingCategories = categoryNames.toString();

            // 카테고리 포함 프롬프트 생성
            String prompt = AiPrompts.getMagicInputPromptWithCategories(userInput, existingCategories);

            GeminiRequest.Part part = new GeminiRequest.Part(prompt);
            GeminiRequest.Content content = new GeminiRequest.Content(Arrays.asList(part));
            GeminiRequest request = new GeminiRequest(Arrays.asList(content));

            GeminiApiService apiService = ApiClient.getGeminiApiService();
            apiService.generateContent(Constants.GEMINI_API_KEY, request)
                .enqueue(new Callback<GeminiResponse>() {
                    @Override
                    public void onResponse(Call<GeminiResponse> call, Response<GeminiResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            String textResponse = response.body().getTextResponse();
                            if (textResponse != null) {
                                List<SmartTask> tasks = parseJsonResponse(textResponse);
                                callback.onSuccess(tasks);
                            } else {
                                callback.onError("AI 응답을 처리할 수 없습니다");
                            }
                        } else {
                            callback.onError(getApiErrorMessage(response.code()));
                        }
                    }

                    @Override
                    public void onFailure(Call<GeminiResponse> call, Throwable t) {
                        callback.onError("네트워크 오류: " + t.getMessage());
                    }
                });
        }).start();
    }

    private List<SmartTask> parseJsonResponse(String jsonString) {
        List<SmartTask> tasks = new ArrayList<>();
        try {
            // Clean up the response (remove markdown formatting if present)
            jsonString = jsonString.trim();
            if (jsonString.startsWith("```json")) {
                jsonString = jsonString.substring(7);
            }
            if (jsonString.startsWith("```")) {
                jsonString = jsonString.substring(3);
            }
            if (jsonString.endsWith("```")) {
                jsonString = jsonString.substring(0, jsonString.length() - 3);
            }
            jsonString = jsonString.trim();

            JSONArray jsonArray = new JSONArray(jsonString);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                SmartTask task = new SmartTask();
                task.setTitle(obj.optString("title", ""));
                task.setDate(obj.optString("date", null));
                task.setEndDate(obj.isNull("endDate") ? null : obj.optString("endDate", null));
                task.setTime(obj.isNull("time") ? null : obj.optString("time", null));
                task.setCategory(obj.isNull("category") ? null : obj.optString("category", null));
                task.setDescription(obj.isNull("description") ? null : obj.optString("description", null));
                task.setTaskType(obj.isNull("taskType") ? "todo" : obj.optString("taskType", "todo"));
                task.setRepeatDays(obj.isNull("repeatDays") ? null : obj.optString("repeatDays", null));
                if (!task.getTitle().isEmpty()) {
                    tasks.add(task);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return tasks;
    }

    interface MagicInputCallback {
        void onSuccess(List<SmartTask> tasks);
        void onError(String error);
    }

    /**
     * 일기 다이얼로그 표시
     */
    private void showDiaryDialog() {
        if (getContext() == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_diary, null);

        ImageButton btnClose = dialogView.findViewById(R.id.btnClose);
        TextView btnSave = dialogView.findViewById(R.id.btnSave);
        TextView tvDate = dialogView.findViewById(R.id.tvDate);
        EditText etContent = dialogView.findViewById(R.id.etContent);
        ImageButton btnAddImage = dialogView.findViewById(R.id.btnAddImage);
        ImageView ivPreview = dialogView.findViewById(R.id.ivPreview);

        // 이미지 관련 초기화
        currentDiaryImagePreview = ivPreview;
        selectedImageUri = null;

        // 이미지 추가 버튼 클릭
        btnAddImage.setOnClickListener(v -> {
            pickMediaLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
        });

        // Mood buttons
        TextView moodGreat = dialogView.findViewById(R.id.moodGreat);
        TextView moodGood = dialogView.findViewById(R.id.moodGood);
        TextView moodNeutral = dialogView.findViewById(R.id.moodNeutral);
        TextView moodBad = dialogView.findViewById(R.id.moodBad);
        TextView moodTerrible = dialogView.findViewById(R.id.moodTerrible);

        final String[] selectedMood = {"neutral"};
        TextView[] moodViews = {moodGreat, moodGood, moodNeutral, moodBad, moodTerrible};
        String[] moodCodes = {"great", "good", "neutral", "bad", "terrible"};

        // 날짜 표시
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat outputFormat = new SimpleDateFormat("yyyy년 M월 d일 EEEE", Locale.KOREAN);
            java.util.Date date = inputFormat.parse(selectedDate);
            if (date != null) {
                tvDate.setText(outputFormat.format(date));
            }
        } catch (Exception e) {
            tvDate.setText(selectedDate);
        }

        // 기분 선택 리스너
        for (int i = 0; i < moodViews.length; i++) {
            final int index = i;
            moodViews[i].setOnClickListener(v -> {
                selectedMood[0] = moodCodes[index];
                for (TextView mv : moodViews) {
                    mv.setSelected(false);
                }
                moodViews[index].setSelected(true);
            });
        }

        // 기존 일기 불러오기
        Executors.newSingleThreadExecutor().execute(() -> {
            Diary existingDiary = diaryDao.getDiaryByDate(selectedDate);
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (existingDiary != null) {
                        etContent.setText(existingDiary.getContent());
                        // 기분 선택 표시
                        if (existingDiary.getMood() != null) {
                            selectedMood[0] = existingDiary.getMood();
                            for (int i = 0; i < moodCodes.length; i++) {
                                if (moodCodes[i].equals(existingDiary.getMood())) {
                                    moodViews[i].setSelected(true);
                                    break;
                                }
                            }
                        }
                        // 기존 이미지 표시
                        if (existingDiary.getImagePath() != null && !existingDiary.getImagePath().isEmpty()) {
                            try {
                                selectedImageUri = Uri.parse(existingDiary.getImagePath());
                                ivPreview.setImageURI(selectedImageUri);
                                ivPreview.setVisibility(View.VISIBLE);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    }
                });
            }
        });

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        btnClose.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String content = etContent.getText().toString().trim();
            if (content.isEmpty()) {
                Toast.makeText(getContext(), "일기 내용을 입력하세요", Toast.LENGTH_SHORT).show();
                return;
            }

            // 이미지 URI를 로컬 변수에 복사 (람다에서 사용)
            final String imagePath = selectedImageUri != null ? selectedImageUri.toString() : null;

            Executors.newSingleThreadExecutor().execute(() -> {
                Diary diary = diaryDao.getDiaryByDate(selectedDate);
                if (diary == null) {
                    diary = new Diary();
                    diary.setDate(selectedDate);
                }
                diary.setContent(content);
                diary.setMood(selectedMood[0]);
                diary.setImagePath(imagePath);
                diaryDao.insert(diary);

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "일기가 저장되었습니다", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    });
                }
            });
        });

        dialog.show();
    }

    /**
     * AI 우선순위 추천 다이얼로그
     */
    public void showAiPriorityDialog() {
        if (getContext() == null) return;

        // 중복 호출 방지
        if (isAiCallInProgress) {
            Toast.makeText(getContext(), "AI 요청 처리 중입니다", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Constants.isApiKeySet()) {
            Toast.makeText(getContext(), "API 키를 먼저 설정하세요 (MY > AI API 설정)", Toast.LENGTH_LONG).show();
            return;
        }

        isAiCallInProgress = true;

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_ai_priority, null);

        View layoutLoading = dialogView.findViewById(R.id.layoutLoading);
        RecyclerView rvPriority = dialogView.findViewById(R.id.rvPriority);
        TextView tvError = dialogView.findViewById(R.id.tvError);
        View btnClose = dialogView.findViewById(R.id.btnClose);

        PriorityAdapter adapter = new PriorityAdapter();
        rvPriority.setLayoutManager(new LinearLayoutManager(getContext()));
        rvPriority.setAdapter(adapter);

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        // 다이얼로그 닫힐 때 플래그 해제
        dialog.setOnDismissListener(d -> isAiCallInProgress = false);

        btnClose.setOnClickListener(v -> dialog.dismiss());

        // 오늘 할일 가져와서 분석
        taskRepository.getTasksByDateSync(selectedDate, tasks -> {
            if (tasks == null || tasks.isEmpty()) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        layoutLoading.setVisibility(View.GONE);
                        tvError.setText("오늘 할 일이 없어요. 할 일을 먼저 추가해주세요!");
                        tvError.setVisibility(View.VISIBLE);
                    });
                }
                return;
            }

            // 완료되지 않은 할일만 필터
            List<Task> pendingTasks = new ArrayList<>();
            for (Task task : tasks) {
                if (!task.isCompleted()) {
                    pendingTasks.add(task);
                }
            }

            if (pendingTasks.isEmpty()) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        layoutLoading.setVisibility(View.GONE);
                        tvError.setText("모든 할 일을 완료했어요! 🎉");
                        tvError.setVisibility(View.VISIBLE);
                    });
                }
                return;
            }

            // JSON으로 변환
            StringBuilder tasksJson = new StringBuilder("[");
            for (int i = 0; i < pendingTasks.size(); i++) {
                Task task = pendingTasks.get(i);
                tasksJson.append("{\"title\":\"").append(task.getTitle()).append("\"");
                if (task.getTime() != null) {
                    tasksJson.append(",\"time\":\"").append(task.getTime()).append("\"");
                }
                tasksJson.append("}");
                if (i < pendingTasks.size() - 1) tasksJson.append(",");
            }
            tasksJson.append("]");

            // AI 호출
            String prompt = AiPrompts.getPriorityPrompt(tasksJson.toString());
            callGeminiApiForPriority(prompt, new PriorityCallback() {
                @Override
                public void onSuccess(List<PriorityAdapter.PriorityItem> items) {
                    if (getActivity() == null) return;
                    getActivity().runOnUiThread(() -> {
                        layoutLoading.setVisibility(View.GONE);
                        rvPriority.setVisibility(View.VISIBLE);
                        adapter.setItems(items);
                    });
                }

                @Override
                public void onError(String error) {
                    if (getActivity() == null) return;
                    getActivity().runOnUiThread(() -> {
                        layoutLoading.setVisibility(View.GONE);
                        tvError.setText(error);
                        tvError.setVisibility(View.VISIBLE);
                    });
                }
            });
        });

        dialog.show();
    }

    private void callGeminiApiForPriority(String prompt, PriorityCallback callback) {
        GeminiRequest.Part part = new GeminiRequest.Part(prompt);
        GeminiRequest.Content content = new GeminiRequest.Content(Arrays.asList(part));
        GeminiRequest request = new GeminiRequest(Arrays.asList(content));

        GeminiApiService apiService = ApiClient.getGeminiApiService();
        apiService.generateContent(Constants.GEMINI_API_KEY, request)
            .enqueue(new Callback<GeminiResponse>() {
                @Override
                public void onResponse(Call<GeminiResponse> call, Response<GeminiResponse> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        String textResponse = response.body().getTextResponse();
                        if (textResponse != null) {
                            List<PriorityAdapter.PriorityItem> items = parsePriorityResponse(textResponse);
                            callback.onSuccess(items);
                        } else {
                            callback.onError("AI 응답을 처리할 수 없습니다");
                        }
                    } else {
                        callback.onError(getApiErrorMessage(response.code()));
                    }
                }

                @Override
                public void onFailure(Call<GeminiResponse> call, Throwable t) {
                    callback.onError("네트워크 오류: " + t.getMessage());
                }
            });
    }

    private List<PriorityAdapter.PriorityItem> parsePriorityResponse(String jsonString) {
        List<PriorityAdapter.PriorityItem> items = new ArrayList<>();
        try {
            jsonString = cleanJsonResponse(jsonString);
            JSONArray jsonArray = new JSONArray(jsonString);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                String title = obj.optString("title", "");
                int priority = obj.optInt("priority", i + 1);
                String reason = obj.optString("reason", "");
                if (!title.isEmpty()) {
                    items.add(new PriorityAdapter.PriorityItem(title, priority, reason));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return items;
    }

    interface PriorityCallback {
        void onSuccess(List<PriorityAdapter.PriorityItem> items);
        void onError(String error);
    }

    /**
     * AI 하루 요약 다이얼로그
     */
    public void showAiSummaryDialog() {
        if (getContext() == null) return;

        // 중복 호출 방지
        if (isAiCallInProgress) {
            Toast.makeText(getContext(), "AI 요청 처리 중입니다", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Constants.isApiKeySet()) {
            Toast.makeText(getContext(), "API 키를 먼저 설정하세요 (MY > AI API 설정)", Toast.LENGTH_LONG).show();
            return;
        }

        isAiCallInProgress = true;

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_ai_summary, null);

        TextView tvDate = dialogView.findViewById(R.id.tvDate);
        View layoutLoading = dialogView.findViewById(R.id.layoutLoading);
        View layoutResult = dialogView.findViewById(R.id.layoutResult);
        TextView tvCompletedCount = dialogView.findViewById(R.id.tvCompletedCount);
        TextView tvPendingCount = dialogView.findViewById(R.id.tvPendingCount);
        TextView tvSummary = dialogView.findViewById(R.id.tvSummary);
        TextView tvError = dialogView.findViewById(R.id.tvError);
        View btnClose = dialogView.findViewById(R.id.btnClose);

        // 날짜 표시
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat outputFormat = new SimpleDateFormat("yyyy년 M월 d일 EEEE", Locale.KOREAN);
            java.util.Date date = inputFormat.parse(selectedDate);
            if (date != null) {
                tvDate.setText(outputFormat.format(date));
            }
        } catch (Exception e) {
            tvDate.setText(selectedDate);
        }

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        // 다이얼로그 닫힐 때 플래그 해제
        dialog.setOnDismissListener(d -> isAiCallInProgress = false);

        btnClose.setOnClickListener(v -> dialog.dismiss());

        // 오늘 할일 가져와서 분석
        taskRepository.getTasksByDateSync(selectedDate, tasks -> {
            if (tasks == null || tasks.isEmpty()) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        layoutLoading.setVisibility(View.GONE);
                        tvError.setText("오늘 할 일이 없어요. 할 일을 먼저 추가해주세요!");
                        tvError.setVisibility(View.VISIBLE);
                    });
                }
                return;
            }

            List<String> completedTitles = new ArrayList<>();
            List<String> pendingTitles = new ArrayList<>();

            for (Task task : tasks) {
                if (task.isCompleted()) {
                    completedTitles.add(task.getTitle());
                } else {
                    pendingTitles.add(task.getTitle());
                }
            }

            String completedJson = "[" + String.join(",", wrapQuotes(completedTitles)) + "]";
            String pendingJson = "[" + String.join(",", wrapQuotes(pendingTitles)) + "]";

            String prompt = AiPrompts.getDailySummaryPrompt(completedJson, pendingJson, selectedDate);
            callGeminiApiForSummary(prompt, new SummaryCallback() {
                @Override
                public void onSuccess(String summary, int completed, int pending) {
                    if (getActivity() == null) return;
                    getActivity().runOnUiThread(() -> {
                        layoutLoading.setVisibility(View.GONE);
                        layoutResult.setVisibility(View.VISIBLE);
                        tvCompletedCount.setText(String.valueOf(completed));
                        tvPendingCount.setText(String.valueOf(pending));
                        tvSummary.setText(summary);
                    });
                }

                @Override
                public void onError(String error) {
                    if (getActivity() == null) return;
                    getActivity().runOnUiThread(() -> {
                        layoutLoading.setVisibility(View.GONE);
                        tvError.setText(error);
                        tvError.setVisibility(View.VISIBLE);
                    });
                }
            });
        });

        dialog.show();
    }

    private List<String> wrapQuotes(List<String> items) {
        List<String> result = new ArrayList<>();
        for (String item : items) {
            result.add("\"" + item.replace("\"", "\\\"") + "\"");
        }
        return result;
    }

    private void callGeminiApiForSummary(String prompt, SummaryCallback callback) {
        GeminiRequest.Part part = new GeminiRequest.Part(prompt);
        GeminiRequest.Content content = new GeminiRequest.Content(Arrays.asList(part));
        GeminiRequest request = new GeminiRequest(Arrays.asList(content));

        GeminiApiService apiService = ApiClient.getGeminiApiService();
        apiService.generateContent(Constants.GEMINI_API_KEY, request)
            .enqueue(new Callback<GeminiResponse>() {
                @Override
                public void onResponse(Call<GeminiResponse> call, Response<GeminiResponse> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        String textResponse = response.body().getTextResponse();
                        if (textResponse != null) {
                            parseSummaryResponse(textResponse, callback);
                        } else {
                            callback.onError("AI 응답을 처리할 수 없습니다");
                        }
                    } else {
                        callback.onError(getApiErrorMessage(response.code()));
                    }
                }

                @Override
                public void onFailure(Call<GeminiResponse> call, Throwable t) {
                    callback.onError("네트워크 오류: " + t.getMessage());
                }
            });
    }

    /**
     * API 에러 코드별 친절한 메시지 반환
     */
    private String getApiErrorMessage(int code) {
        switch (code) {
            case 429:
                return "요청 한도 초과! 1-2분 후 다시 시도해주세요";
            case 401:
            case 403:
                return "API 키가 유효하지 않습니다. MY > AI API 설정에서 확인해주세요";
            case 400:
                return "잘못된 요청입니다. 다시 시도해주세요";
            case 500:
            case 503:
                return "서버 오류입니다. 잠시 후 다시 시도해주세요";
            default:
                return "API 오류: " + code;
        }
    }

    private void parseSummaryResponse(String jsonString, SummaryCallback callback) {
        try {
            jsonString = cleanJsonResponse(jsonString);
            JSONObject obj = new JSONObject(jsonString);
            String summary = obj.optString("summary", "오늘도 수고하셨어요!");
            int completed = obj.optInt("completedCount", 0);
            int pending = obj.optInt("pendingCount", 0);
            callback.onSuccess(summary, completed, pending);
        } catch (Exception e) {
            e.printStackTrace();
            callback.onError("응답 파싱 오류");
        }
    }

    private String cleanJsonResponse(String jsonString) {
        jsonString = jsonString.trim();
        if (jsonString.startsWith("```json")) {
            jsonString = jsonString.substring(7);
        }
        if (jsonString.startsWith("```")) {
            jsonString = jsonString.substring(3);
        }
        if (jsonString.endsWith("```")) {
            jsonString = jsonString.substring(0, jsonString.length() - 3);
        }
        return jsonString.trim();
    }

    interface SummaryCallback {
        void onSuccess(String summary, int completed, int pending);
        void onError(String error);
    }

    /**
     * 할 일 완료 후기 다이얼로그
     */
    private void showReviewDialog(Task task) {
        if (getContext() == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_review, null);

        TextView tvTaskTitle = dialogView.findViewById(R.id.tvTaskTitle);
        EditText etReview = dialogView.findViewById(R.id.etReview);
        ImageView star1 = dialogView.findViewById(R.id.star1);
        ImageView star2 = dialogView.findViewById(R.id.star2);
        ImageView star3 = dialogView.findViewById(R.id.star3);
        ImageView star4 = dialogView.findViewById(R.id.star4);
        ImageView star5 = dialogView.findViewById(R.id.star5);

        tvTaskTitle.setText(task.getTitle());

        final int[] selectedRating = {0};
        ImageView[] stars = {star1, star2, star3, star4, star5};

        // 별점 클릭 리스너
        for (int i = 0; i < stars.length; i++) {
            final int rating = i + 1;
            stars[i].setOnClickListener(v -> {
                selectedRating[0] = rating;
                updateStarDisplay(stars, rating);
            });
        }

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        dialogView.findViewById(R.id.btnSkip).setOnClickListener(v -> dialog.dismiss());

        dialogView.findViewById(R.id.btnSave).setOnClickListener(v -> {
            String review = etReview.getText().toString().trim();
            task.setReview(review);
            task.setRating(selectedRating[0]);
            taskRepository.update(task);
            Toast.makeText(getContext(), "후기가 저장되었습니다", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.show();
    }

    private void updateStarDisplay(ImageView[] stars, int rating) {
        for (int i = 0; i < stars.length; i++) {
            if (i < rating) {
                stars[i].setImageResource(R.drawable.ic_star_filled);
            } else {
                stars[i].setImageResource(R.drawable.ic_star_outline);
            }
        }
    }

    /**
     * AI가 추천한 카테고리를 Task에 적용
     * 기존 카테고리가 있으면 해당 색상 사용, 없으면 새로 생성
     */
    private void applyCategoryToTask(Task task, String categoryName) {
        if (categoryName == null || categoryName.isEmpty()) {
            task.setCategoryColor("#3182F6"); // 기본 파란색
            return;
        }

        // 기존 카테고리 목록에서 찾기
        List<Category> categories = categoryDao.getAllCategoriesSync();
        for (Category category : categories) {
            if (category.getName().equals(categoryName)) {
                task.setCategory(categoryName);
                task.setCategoryColor(category.getColor());
                return;
            }
        }

        // 새 카테고리 생성 (카테고리별 기본 색상)
        String newColor = getDefaultColorForCategory(categoryName);
        Category newCategory = new Category(categoryName, newColor);
        categoryDao.insert(newCategory);

        task.setCategory(categoryName);
        task.setCategoryColor(newColor);
    }

    /**
     * 카테고리 이름에 따른 기본 색상 반환
     */
    private String getDefaultColorForCategory(String categoryName) {
        switch (categoryName) {
            case "회사":
            case "업무":
            case "회의":
                return "#3182F6"; // 파란색
            case "학교":
            case "학습":
            case "공부":
                return "#5856D6"; // 보라색
            case "개인":
            case "약속":
                return "#FF9500"; // 주황색
            case "건강":
            case "운동":
                return "#34C759"; // 녹색
            case "여행":
            case "휴가":
                return "#FF6B6B"; // 빨간색
            case "생활":
            case "집안일":
                return "#FF2D55"; // 분홍색
            case "자기계발":
                return "#AF52DE"; // 자주색
            case "취미":
                return "#00C7BE"; // 청록색
            default:
                return "#8E8E93"; // 회색
        }
    }

    /**
     * 특정 카테고리에 새 할 일 추가
     */
    private void showAddTaskWithCategory(String categoryName, String categoryColor) {
        if (getContext() == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_task, null);

        EditText etTaskTitle = dialogView.findViewById(R.id.etTaskTitle);
        TextView tvTime = dialogView.findViewById(R.id.tvTime);
        TextView tvCategory = dialogView.findViewById(R.id.tvCategory);

        // 카테고리 미리 설정
        tvCategory.setText(categoryName);
        selectedColor = categoryColor;
        selectedTime = null;

        tvTime.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new TimePickerDialog(getContext(), (view, hourOfDay, minute) -> {
                selectedTime = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute);
                tvTime.setText(formatTimeDisplay(selectedTime));
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show();
        });

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        dialogView.findViewById(R.id.btnCancel).setOnClickListener(v -> dialog.dismiss());

        dialogView.findViewById(R.id.btnSave).setOnClickListener(v -> {
            String title = etTaskTitle.getText().toString().trim();
            if (title.isEmpty()) {
                etTaskTitle.setError("할 일을 입력하세요");
                return;
            }

            Task task = new Task();
            task.setTitle(title);
            task.setDate(selectedDate);
            task.setTime(selectedTime);
            task.setCategory(categoryName);
            task.setCategoryColor(categoryColor);

            taskRepository.insert(task);
            dialog.dismiss();
            Toast.makeText(getContext(), "할 일이 추가되었습니다", Toast.LENGTH_SHORT).show();
            updateCalendarDots();
        });

        dialog.show();
    }

    /**
     * 카테고리 이름 수정 다이얼로그
     */
    private void showCategoryEditDialog(String oldCategoryName, String oldColor) {
        if (getContext() == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_edit_category, null);

        EditText etCategoryName = dialogView.findViewById(R.id.etCategoryName);
        etCategoryName.setText(oldCategoryName);

        // 선택된 색상 저장
        final String[] selectedColor = {oldColor != null ? oldColor : "#3182F6"};

        // 색상 버튼들
        View colorBlue = dialogView.findViewById(R.id.colorBlue);
        View colorPurple = dialogView.findViewById(R.id.colorPurple);
        View colorOrange = dialogView.findViewById(R.id.colorOrange);
        View colorGreen = dialogView.findViewById(R.id.colorGreen);
        View colorRed = dialogView.findViewById(R.id.colorRed);
        View colorPink = dialogView.findViewById(R.id.colorPink);

        View.OnClickListener colorClickListener = v -> {
            // 모든 색상 선택 해제
            colorBlue.setScaleX(1f); colorBlue.setScaleY(1f);
            colorPurple.setScaleX(1f); colorPurple.setScaleY(1f);
            colorOrange.setScaleX(1f); colorOrange.setScaleY(1f);
            colorGreen.setScaleX(1f); colorGreen.setScaleY(1f);
            colorRed.setScaleX(1f); colorRed.setScaleY(1f);
            colorPink.setScaleX(1f); colorPink.setScaleY(1f);

            // 선택된 색상 강조
            v.setScaleX(1.3f);
            v.setScaleY(1.3f);

            if (v.getId() == R.id.colorBlue) selectedColor[0] = "#3182F6";
            else if (v.getId() == R.id.colorPurple) selectedColor[0] = "#5856D6";
            else if (v.getId() == R.id.colorOrange) selectedColor[0] = "#FF9500";
            else if (v.getId() == R.id.colorGreen) selectedColor[0] = "#34C759";
            else if (v.getId() == R.id.colorRed) selectedColor[0] = "#FF6B6B";
            else if (v.getId() == R.id.colorPink) selectedColor[0] = "#FF2D55";
        };

        colorBlue.setOnClickListener(colorClickListener);
        colorPurple.setOnClickListener(colorClickListener);
        colorOrange.setOnClickListener(colorClickListener);
        colorGreen.setOnClickListener(colorClickListener);
        colorRed.setOnClickListener(colorClickListener);
        colorPink.setOnClickListener(colorClickListener);

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(R.drawable.bg_dialog);
        }

        dialogView.findViewById(R.id.btnCancel).setOnClickListener(v -> dialog.dismiss());

        dialogView.findViewById(R.id.btnSave).setOnClickListener(v -> {
            String newName = etCategoryName.getText().toString().trim();
            if (newName.isEmpty()) {
                etCategoryName.setError("이름을 입력하세요");
                return;
            }
            updateCategoryName(oldCategoryName, newName, selectedColor[0]);
            dialog.dismiss();
        });

        dialog.show();
    }

    /**
     * 카테고리 이름 일괄 변경
     */
    private void updateCategoryName(String oldName, String newName, String color) {
        Executors.newSingleThreadExecutor().execute(() -> {
            // 카테고리 테이블 업데이트
            List<Category> categories = categoryDao.getAllCategoriesSync();
            for (Category category : categories) {
                if (category.getName().equals(oldName)) {
                    categoryDao.delete(category);
                    Category newCategory = new Category(newName, color);
                    categoryDao.insert(newCategory);
                    break;
                }
            }

            // 모든 관련 할일의 카테고리 이름 업데이트
            // (TaskDao에 별도 쿼리 필요하면 추가)

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    Toast.makeText(getContext(), "카테고리가 수정되었습니다", Toast.LENGTH_SHORT).show();
                    loadTasksForDate(selectedDate);
                });
            }
        });
    }
}
