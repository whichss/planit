package com.example.planit.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.planit.model.Diary;

import java.util.List;

@Dao
public interface DiaryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Diary diary);

    @Update
    void update(Diary diary);

    @Delete
    void delete(Diary diary);

    @Query("SELECT * FROM diaries WHERE date = :date LIMIT 1")
    Diary getDiaryByDate(String date);

    @Query("SELECT * FROM diaries WHERE date = :date LIMIT 1")
    LiveData<Diary> getDiaryByDateLive(String date);

    @Query("SELECT * FROM diaries ORDER BY date DESC")
    LiveData<List<Diary>> getAllDiaries();

    @Query("SELECT * FROM diaries WHERE date LIKE :yearMonth || '%' ORDER BY date DESC")
    List<Diary> getDiariesInMonth(String yearMonth);

    @Query("SELECT DISTINCT date FROM diaries WHERE date LIKE :yearMonth || '%'")
    List<String> getDatesWithDiaryInMonth(String yearMonth);

    @Query("SELECT COUNT(*) FROM diaries WHERE mood = :mood")
    int getMoodCount(String mood);

    // 모든 일기 삭제
    @Query("DELETE FROM diaries")
    void deleteAllDiaries();
}
