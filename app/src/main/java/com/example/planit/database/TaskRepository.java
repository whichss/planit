package com.example.planit.database;

import android.app.Application;

import androidx.lifecycle.LiveData;

import com.example.planit.model.Task;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TaskRepository {

    private final TaskDao taskDao;
    private final ExecutorService executorService;

    public TaskRepository(Application application) {
        AppDatabase database = AppDatabase.getInstance(application);
        taskDao = database.taskDao();
        executorService = Executors.newFixedThreadPool(4);
    }

    public void insert(Task task) {
        executorService.execute(() -> taskDao.insert(task));
    }

    public void insert(Task task, OnTaskInsertedListener listener) {
        executorService.execute(() -> {
            long id = taskDao.insert(task);
            if (listener != null) {
                listener.onTaskInserted(id);
            }
        });
    }

    public void update(Task task) {
        executorService.execute(() -> taskDao.update(task));
    }

    public void delete(Task task) {
        executorService.execute(() -> taskDao.delete(task));
    }

    public void deleteById(long taskId) {
        executorService.execute(() -> taskDao.deleteById(taskId));
    }

    public LiveData<List<Task>> getAllTasks() {
        return taskDao.getAllTasks();
    }

    public LiveData<List<Task>> getTasksByDate(String date) {
        return taskDao.getTasksByDate(date);
    }

    public void getTasksByDateSync(String date, OnTasksLoadedListener listener) {
        executorService.execute(() -> {
            List<Task> tasks = taskDao.getTasksByDateSync(date);
            if (listener != null) {
                listener.onTasksLoaded(tasks);
            }
        });
    }

    public LiveData<List<Task>> getIncompletePastTasks(String today) {
        return taskDao.getIncompletePastTasks(today);
    }

    public void getCompletedCountByDate(String date, OnCountLoadedListener listener) {
        executorService.execute(() -> {
            int count = taskDao.getCompletedCountByDate(date);
            if (listener != null) {
                listener.onCountLoaded(count);
            }
        });
    }

    public void getTotalCountByDate(String date, OnCountLoadedListener listener) {
        executorService.execute(() -> {
            int count = taskDao.getTotalCountByDate(date);
            if (listener != null) {
                listener.onCountLoaded(count);
            }
        });
    }

    public void getDatesWithTasksInMonth(String yearMonth, OnDatesLoadedListener listener) {
        executorService.execute(() -> {
            List<String> dates = taskDao.getDatesWithTasksInMonth(yearMonth);
            if (listener != null) {
                listener.onDatesLoaded(dates);
            }
        });
    }

    public void updateCompletionStatus(long taskId, boolean completed) {
        executorService.execute(() -> taskDao.updateCompletionStatus(taskId, completed));
    }

    public void updateTaskDate(long taskId, String newDate) {
        executorService.execute(() -> taskDao.updateTaskDate(taskId, newDate));
    }

    public LiveData<List<String>> getAllCategories() {
        return taskDao.getAllCategories();
    }

    // 통계용 메서드
    public void getStatsBetweenDates(String startDate, String endDate, OnStatsLoadedListener listener) {
        executorService.execute(() -> {
            int completed = taskDao.getCompletedCountBetweenDates(startDate, endDate);
            int total = taskDao.getTotalCountBetweenDates(startDate, endDate);
            if (listener != null) {
                listener.onStatsLoaded(completed, total);
            }
        });
    }

    public void getDailyStats(String startDate, String endDate, OnDailyStatsLoadedListener listener) {
        executorService.execute(() -> {
            List<TaskDao.DailyStats> stats = taskDao.getDailyStatsBetweenDates(startDate, endDate);
            if (listener != null) {
                listener.onDailyStatsLoaded(stats);
            }
        });
    }

    // 알림용: ID와 함께 insert
    public void insertWithCallback(Task task, OnTaskInsertedListener listener) {
        executorService.execute(() -> {
            long id = taskDao.insert(task);
            task.setId(id);
            if (listener != null) {
                listener.onTaskInserted(id);
            }
        });
    }

    // Callback interfaces
    public interface OnTaskInsertedListener {
        void onTaskInserted(long taskId);
    }

    public interface OnTasksLoadedListener {
        void onTasksLoaded(List<Task> tasks);
    }

    public interface OnCountLoadedListener {
        void onCountLoaded(int count);
    }

    public interface OnDatesLoadedListener {
        void onDatesLoaded(List<String> dates);
    }

    public interface OnStatsLoadedListener {
        void onStatsLoaded(int completed, int total);
    }

    public interface OnDailyStatsLoadedListener {
        void onDailyStatsLoaded(List<TaskDao.DailyStats> stats);
    }
}
