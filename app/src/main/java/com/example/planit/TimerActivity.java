package com.example.planit;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.planit.database.AppDatabase;
import com.example.planit.database.TaskDao;
import com.example.planit.model.Task;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TimerActivity extends AppCompatActivity {

    private TextView tvTaskTitle, tvTimer, tvPauseResume;
    private LinearLayout btnPauseResume, btnStop;
    private View viewPauseIcon;
    private ImageButton btnBack;

    private long taskId;
    private String taskTitle;

    private Handler timerHandler;
    private Runnable timerRunnable;
    private long elapsedSeconds = 0;
    private boolean isRunning = true;
    private boolean isPaused = false;

    private TaskDao taskDao;
    private ExecutorService executorService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Keep screen on
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        setContentView(R.layout.activity_timer);

        initViews();
        initData();
        startTimer();
        setupClickListeners();
    }

    private void initViews() {
        tvTaskTitle = findViewById(R.id.tvTaskTitle);
        tvTimer = findViewById(R.id.tvTimer);
        tvPauseResume = findViewById(R.id.tvPauseResume);
        btnPauseResume = findViewById(R.id.btnPauseResume);
        btnStop = findViewById(R.id.btnStop);
        viewPauseIcon = findViewById(R.id.viewPauseIcon);
        btnBack = findViewById(R.id.btnBack);
    }

    private void initData() {
        taskId = getIntent().getLongExtra("task_id", -1);
        taskTitle = getIntent().getStringExtra("task_title");

        if (taskTitle != null) {
            tvTaskTitle.setText(taskTitle);
        }

        taskDao = AppDatabase.getInstance(this).taskDao();
        executorService = Executors.newSingleThreadExecutor();
        timerHandler = new Handler(Looper.getMainLooper());

        // 이전 기록 시간 불러오기
        if (taskId > 0) {
            executorService.execute(() -> {
                Task task = taskDao.getTaskById(taskId);
                if (task != null && task.getActualTime() > 0) {
                    elapsedSeconds = task.getActualTime();
                    runOnUiThread(() -> updateTimerDisplay());
                }
            });
        }
    }

    private void startTimer() {
        timerRunnable = new Runnable() {
            @Override
            public void run() {
                if (isRunning && !isPaused) {
                    elapsedSeconds++;
                    updateTimerDisplay();
                }
                timerHandler.postDelayed(this, 1000);
            }
        };
        timerHandler.post(timerRunnable);
    }

    private void updateTimerDisplay() {
        long hours = elapsedSeconds / 3600;
        long minutes = (elapsedSeconds % 3600) / 60;
        long seconds = elapsedSeconds % 60;

        String timeString = String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds);
        tvTimer.setText(timeString);
    }

    private void setupClickListeners() {
        btnBack.setOnClickListener(v -> {
            showExitConfirmDialog();
        });

        btnPauseResume.setOnClickListener(v -> {
            togglePause();
        });

        btnStop.setOnClickListener(v -> {
            showCompleteDialog();
        });
    }

    private void togglePause() {
        isPaused = !isPaused;
        if (isPaused) {
            tvPauseResume.setText("재개하기");
            viewPauseIcon.setBackgroundResource(R.drawable.ic_play);
        } else {
            tvPauseResume.setText("진행 중");
            viewPauseIcon.setBackgroundResource(R.drawable.ic_pause);
        }
    }

    private void showExitConfirmDialog() {
        new AlertDialog.Builder(this)
                .setTitle("타이머 종료")
                .setMessage("타이머를 종료하시겠습니까?\n현재까지의 시간이 저장됩니다.")
                .setPositiveButton("종료", (dialog, which) -> {
                    saveTimeAndFinish(false);
                })
                .setNegativeButton("취소", null)
                .show();
    }

    private void showCompleteDialog() {
        String timeString = tvTimer.getText().toString();
        new AlertDialog.Builder(this)
                .setTitle("완료")
                .setMessage("'" + taskTitle + "' 완료!\n집중 시간: " + timeString)
                .setPositiveButton("완료 처리", (dialog, which) -> {
                    saveTimeAndFinish(true);
                })
                .setNegativeButton("계속하기", null)
                .show();
    }

    private void saveTimeAndFinish(boolean markComplete) {
        isRunning = false;

        if (taskId > 0) {
            executorService.execute(() -> {
                Task task = taskDao.getTaskById(taskId);
                if (task != null) {
                    task.setActualTime(elapsedSeconds);
                    if (markComplete) {
                        task.setCompleted(true);
                    }
                    taskDao.update(task);
                }
                runOnUiThread(() -> {
                    Toast.makeText(this,
                            markComplete ? "완료되었습니다!" : "시간이 저장되었습니다",
                            Toast.LENGTH_SHORT).show();
                    finish();
                });
            });
        } else {
            finish();
        }
    }

    @Override
    public void onBackPressed() {
        showExitConfirmDialog();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timerHandler != null && timerRunnable != null) {
            timerHandler.removeCallbacks(timerRunnable);
        }
        if (executorService != null) {
            executorService.shutdown();
        }
    }
}
