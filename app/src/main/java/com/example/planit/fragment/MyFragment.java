package com.example.planit.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.planit.R;
import com.example.planit.adapter.CategoryManageAdapter;
import com.example.planit.database.AppDatabase;
import com.example.planit.database.CategoryDao;
import com.example.planit.database.TaskDao;
import com.example.planit.model.Category;
import com.example.planit.model.Task;
import com.example.planit.util.Constants;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MyFragment extends Fragment {

    private TextView tvStreakDays, tvThisMonthRate, tvTotalTasks;
    private RecyclerView rvCategories;
    private TaskDao taskDao;
    private CategoryDao categoryDao;
    private CategoryManageAdapter categoryAdapter;
    private ExecutorService executor;
    private String selectedColor = "#00C851";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_my, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews(view);
        initData();
        loadStats();
        setupClickListeners(view);
    }

    private void initViews(View view) {
        tvStreakDays = view.findViewById(R.id.tvStreakDays);
        tvThisMonthRate = view.findViewById(R.id.tvThisMonthRate);
        tvTotalTasks = view.findViewById(R.id.tvTotalTasks);
        rvCategories = view.findViewById(R.id.rvCategories);
    }

    private void initData() {
        AppDatabase db = AppDatabase.getInstance(requireContext());
        taskDao = db.taskDao();
        categoryDao = db.categoryDao();
        executor = Executors.newSingleThreadExecutor();

        // Setup category RecyclerView
        categoryAdapter = new CategoryManageAdapter();
        categoryAdapter.setOnCategoryActionListener(new CategoryManageAdapter.OnCategoryActionListener() {
            @Override
            public void onEditClick(Category category) {
                showEditCategoryDialog(category);
            }

            @Override
            public void onDeleteClick(Category category) {
                showDeleteCategoryConfirm(category);
            }
        });
        rvCategories.setLayoutManager(new LinearLayoutManager(getContext()));
        rvCategories.setAdapter(categoryAdapter);

        // Load categories
        loadCategories();
    }

    private void loadCategories() {
        categoryDao.getAllCategories().observe(getViewLifecycleOwner(), categories -> {
            if (categories != null) {
                categoryAdapter.setCategories(categories);
            }
        });
    }

    private void loadStats() {
        executor.execute(() -> {
            SimpleDateFormat monthFormat = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
            String currentMonth = monthFormat.format(Calendar.getInstance().getTime());

            List<String> datesInMonth = taskDao.getDatesWithTasksInMonth(currentMonth);

            int totalTasks = 0;
            int completedTasks = 0;

            for (String date : datesInMonth) {
                List<Task> dayTasks = taskDao.getTasksByDateSync(date);
                for (Task task : dayTasks) {
                    totalTasks++;
                    if (task.isCompleted()) {
                        completedTasks++;
                    }
                }
            }

            // Calculate streak (consecutive days with all tasks completed)
            int streak = calculateStreak();

            final int finalTotal = totalTasks;
            final int finalCompleted = completedTasks;
            final int finalStreak = streak;

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    tvTotalTasks.setText(String.valueOf(finalCompleted));
                    tvStreakDays.setText(String.valueOf(finalStreak));

                    if (finalTotal > 0) {
                        int rate = (int) ((finalCompleted / (float) finalTotal) * 100);
                        tvThisMonthRate.setText(rate + "%");
                    } else {
                        tvThisMonthRate.setText("0%");
                    }
                });
            }
        });
    }

    private int calculateStreak() {
        int streak = 0;
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        // Start from yesterday (today might not be complete yet)
        cal.add(Calendar.DAY_OF_MONTH, -1);

        while (true) {
            String date = dateFormat.format(cal.getTime());
            List<Task> dayTasks = taskDao.getTasksByDateSync(date);

            if (dayTasks.isEmpty()) {
                break;
            }

            boolean allCompleted = true;
            for (Task task : dayTasks) {
                if (!task.isCompleted()) {
                    allCompleted = false;
                    break;
                }
            }

            if (allCompleted) {
                streak++;
                cal.add(Calendar.DAY_OF_MONTH, -1);
            } else {
                break;
            }

            // Limit to prevent infinite loop
            if (streak > 365) break;
        }

        return streak;
    }

    private void setupClickListeners(View view) {
        view.findViewById(R.id.btnApiSettings).setOnClickListener(v -> {
            showApiKeyDialog();
        });

        view.findViewById(R.id.btnBackup).setOnClickListener(v -> {
            Toast.makeText(getContext(), "백업 기능은 추후 업데이트 예정입니다", Toast.LENGTH_SHORT).show();
        });

        view.findViewById(R.id.btnAbout).setOnClickListener(v -> {
            Toast.makeText(getContext(), "PlanIt v1.0 - 예쁘게 계획하고, 독하게 실행한다", Toast.LENGTH_SHORT).show();
        });

        view.findViewById(R.id.btnResetData).setOnClickListener(v -> {
            showResetDataConfirmDialog();
        });

        view.findViewById(R.id.btnAddCategory).setOnClickListener(v -> {
            showAddCategoryDialog();
        });
    }

    /**
     * 데이터 초기화 확인 다이얼로그
     */
    private void showResetDataConfirmDialog() {
        if (getContext() == null) return;

        new AlertDialog.Builder(getContext())
            .setTitle("데이터 초기화")
            .setMessage("정말로 모든 데이터를 삭제하시겠습니까?\n\n• 모든 할일\n• 모든 일기\n• 모든 카테고리\n\n이 작업은 되돌릴 수 없습니다.")
            .setPositiveButton("초기화", (dialog, which) -> {
                showFinalConfirmDialog();
            })
            .setNegativeButton("취소", null)
            .show();
    }

    /**
     * 최종 확인 다이얼로그
     */
    private void showFinalConfirmDialog() {
        if (getContext() == null) return;

        new AlertDialog.Builder(getContext())
            .setTitle("최종 확인")
            .setMessage("정말 삭제하시겠습니까?\n모든 데이터가 영구적으로 삭제됩니다.")
            .setPositiveButton("삭제", (dialog, which) -> {
                resetAllData();
            })
            .setNegativeButton("취소", null)
            .show();
    }

    /**
     * 모든 데이터 초기화
     */
    private void resetAllData() {
        executor.execute(() -> {
            AppDatabase db = AppDatabase.getInstance(requireContext());

            // 모든 할일 삭제
            db.taskDao().deleteAllTasks();

            // 모든 일기 삭제
            db.diaryDao().deleteAllDiaries();

            // 모든 카테고리 삭제
            db.categoryDao().deleteAllCategories();

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    Toast.makeText(getContext(), "모든 데이터가 초기화되었습니다", Toast.LENGTH_SHORT).show();
                    loadStats();
                });
            }
        });
    }

    /**
     * API 키 설정 다이얼로그
     */
    private void showApiKeyDialog() {
        if (getContext() == null) return;

        // Load current API key
        Constants.loadApiKey(getContext());
        String currentKey = Constants.GEMINI_API_KEY;

        // Create input field
        EditText etApiKey = new EditText(getContext());
        etApiKey.setHint("API 키를 입력하세요");
        etApiKey.setText(currentKey);
        etApiKey.setPadding(50, 40, 50, 40);
        etApiKey.setInputType(android.text.InputType.TYPE_CLASS_TEXT);

        new AlertDialog.Builder(getContext())
            .setTitle("AI API 설정")
            .setMessage("Google AI Studio에서 발급받은\nGemini API 키를 입력하세요.\n\nhttps://aistudio.google.com/apikey")
            .setView(etApiKey)
            .setPositiveButton("저장", (dialog, which) -> {
                String apiKey = etApiKey.getText().toString().trim();
                Constants.saveApiKey(getContext(), apiKey);

                if (apiKey.isEmpty()) {
                    Toast.makeText(getContext(), "API 키가 삭제되었습니다", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(getContext(), "API 키가 저장되었습니다", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("취소", null)
            .setNeutralButton("키 발급받기", (dialog, which) -> {
                // Open browser to get API key
                try {
                    android.content.Intent intent = new android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://aistudio.google.com/apikey")
                    );
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(getContext(), "브라우저를 열 수 없습니다", Toast.LENGTH_SHORT).show();
                }
            })
            .show();
    }

    private void showAddCategoryDialog() {
        if (getContext() == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_category, null);

        EditText etCategoryName = dialogView.findViewById(R.id.etCategoryName);
        selectedColor = "#00C851"; // Default green

        setupColorSelection(dialogView);

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        dialogView.findViewById(R.id.btnCancel).setOnClickListener(v -> dialog.dismiss());

        dialogView.findViewById(R.id.btnSave).setOnClickListener(v -> {
            String name = etCategoryName.getText().toString().trim();
            if (name.isEmpty()) {
                etCategoryName.setError("카테고리 이름을 입력하세요");
                return;
            }

            Category category = new Category(name, selectedColor);
            executor.execute(() -> {
                categoryDao.insert(category);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "카테고리가 추가되었습니다", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    });
                }
            });
        });

        dialog.show();
    }

    private void showEditCategoryDialog(Category category) {
        if (getContext() == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_category, null);

        TextView tvTitle = dialogView.findViewById(R.id.tvDialogTitle);
        tvTitle.setText("카테고리 수정");

        EditText etCategoryName = dialogView.findViewById(R.id.etCategoryName);
        etCategoryName.setText(category.getName());
        selectedColor = category.getColor();

        setupColorSelection(dialogView);
        highlightCurrentColor(dialogView, selectedColor);

        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        dialogView.findViewById(R.id.btnCancel).setOnClickListener(v -> dialog.dismiss());

        TextView btnSave = dialogView.findViewById(R.id.btnSave);
        btnSave.setText("수정");
        btnSave.setOnClickListener(v -> {
            String name = etCategoryName.getText().toString().trim();
            if (name.isEmpty()) {
                etCategoryName.setError("카테고리 이름을 입력하세요");
                return;
            }

            category.setName(name);
            category.setColor(selectedColor);
            executor.execute(() -> {
                categoryDao.update(category);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "카테고리가 수정되었습니다", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    });
                }
            });
        });

        dialog.show();
    }

    private void showDeleteCategoryConfirm(Category category) {
        if (getContext() == null) return;

        new AlertDialog.Builder(getContext())
            .setTitle("카테고리 삭제")
            .setMessage("'" + category.getName() + "' 카테고리를 삭제하시겠습니까?")
            .setPositiveButton("삭제", (d, w) -> {
                executor.execute(() -> {
                    categoryDao.delete(category);
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), "카테고리가 삭제되었습니다", Toast.LENGTH_SHORT).show();
                        });
                    }
                });
            })
            .setNegativeButton("취소", null)
            .show();
    }

    private void setupColorSelection(View dialogView) {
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

        // Default selection
        colorGreen.setScaleX(1.3f);
        colorGreen.setScaleY(1.3f);
    }

    private void resetColorSelections(View... views) {
        for (View v : views) {
            v.setScaleX(1.0f);
            v.setScaleY(1.0f);
        }
    }

    private void highlightCurrentColor(View dialogView, String color) {
        View colorGreen = dialogView.findViewById(R.id.colorGreen);
        View colorBlue = dialogView.findViewById(R.id.colorBlue);
        View colorPurple = dialogView.findViewById(R.id.colorPurple);
        View colorOrange = dialogView.findViewById(R.id.colorOrange);
        View colorPink = dialogView.findViewById(R.id.colorPink);
        View colorCyan = dialogView.findViewById(R.id.colorCyan);

        resetColorSelections(colorGreen, colorBlue, colorPurple, colorOrange, colorPink, colorCyan);

        View toHighlight = null;
        switch (color) {
            case "#00C851": toHighlight = colorGreen; break;
            case "#3182F6": toHighlight = colorBlue; break;
            case "#9C27B0": toHighlight = colorPurple; break;
            case "#FF9800": toHighlight = colorOrange; break;
            case "#E91E63": toHighlight = colorPink; break;
            case "#00BCD4": toHighlight = colorCyan; break;
        }
        if (toHighlight != null) {
            toHighlight.setScaleX(1.3f);
            toHighlight.setScaleY(1.3f);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (executor != null) {
            executor.shutdown();
        }
    }
}
