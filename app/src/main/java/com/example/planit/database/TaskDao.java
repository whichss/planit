package com.example.planit.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.planit.model.Task;

import java.util.List;

@Dao
public interface TaskDao {

    @Insert
    long insert(Task task);

    @Update
    void update(Task task);

    @Delete
    void delete(Task task);

    @Query("SELECT * FROM tasks ORDER BY date ASC, time ASC")
    LiveData<List<Task>> getAllTasks();

    @Query("SELECT * FROM tasks ORDER BY date ASC, time ASC")
    List<Task> getAllTasksSync();

    @Query("SELECT * FROM tasks WHERE date = :date ORDER BY time ASC")
    LiveData<List<Task>> getTasksByDate(String date);

    @Query("SELECT * FROM tasks WHERE date = :date ORDER BY time ASC")
    List<Task> getTasksByDateSync(String date);

    @Query("SELECT * FROM tasks WHERE id = :id")
    Task getTaskById(long id);

    @Query("SELECT * FROM tasks WHERE isCompleted = 0 AND date < :today ORDER BY date DESC")
    LiveData<List<Task>> getIncompletePastTasks(String today);

    @Query("SELECT COUNT(*) FROM tasks WHERE date = :date AND isCompleted = 1")
    int getCompletedCountByDate(String date);

    @Query("SELECT COUNT(*) FROM tasks WHERE date = :date")
    int getTotalCountByDate(String date);

    @Query("SELECT DISTINCT date FROM tasks WHERE date LIKE :yearMonth || '%'")
    List<String> getDatesWithTasksInMonth(String yearMonth);

    @Query("SELECT * FROM tasks WHERE category = :category ORDER BY date ASC")
    LiveData<List<Task>> getTasksByCategory(String category);

    @Query("SELECT DISTINCT category FROM tasks WHERE category IS NOT NULL")
    LiveData<List<String>> getAllCategories();

    @Query("UPDATE tasks SET isCompleted = :completed WHERE id = :taskId")
    void updateCompletionStatus(long taskId, boolean completed);

    @Query("UPDATE tasks SET date = :newDate WHERE id = :taskId")
    void updateTaskDate(long taskId, String newDate);

    @Query("DELETE FROM tasks WHERE id = :taskId")
    void deleteById(long taskId);

    @Query("SELECT * FROM tasks WHERE date >= :fromDate AND time IS NOT NULL AND isCompleted = 0 ORDER BY date ASC, time ASC")
    List<Task> getTasksWithTimeFromDate(String fromDate);

    @Query("SELECT COUNT(*) FROM tasks WHERE date BETWEEN :startDate AND :endDate AND isCompleted = 1")
    int getCompletedCountBetweenDates(String startDate, String endDate);

    @Query("SELECT COUNT(*) FROM tasks WHERE date BETWEEN :startDate AND :endDate")
    int getTotalCountBetweenDates(String startDate, String endDate);

    @Query("SELECT date, COUNT(*) as total, SUM(CASE WHEN isCompleted = 1 THEN 1 ELSE 0 END) as completed FROM tasks WHERE date BETWEEN :startDate AND :endDate GROUP BY date ORDER BY date ASC")
    List<DailyStats> getDailyStatsBetweenDates(String startDate, String endDate);

    class DailyStats {
        public String date;
        public int total;
        public int completed;
    }

    @Query("SELECT * FROM tasks WHERE endDate IS NOT NULL AND " +
           "((date LIKE :yearMonth || '%') OR (endDate LIKE :yearMonth || '%') OR " +
           "(date < :yearMonth || '-01' AND endDate > :yearMonth || '-31'))")
    List<Task> getMultiDayEventsInMonth(String yearMonth);

    @Query("SELECT * FROM tasks WHERE endDate IS NOT NULL AND date <= :selectedDate AND endDate >= :selectedDate")
    List<Task> getMultiDayTasksForDate(String selectedDate);

    @Query("DELETE FROM tasks")
    void deleteAllTasks();
}
