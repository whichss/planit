package com.example.planit.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.planit.database.AppDatabase;
import com.example.planit.model.Task;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * 기기 재부팅 후 알림 재예약
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            rescheduleAllReminders(context);
        }
    }

    private void rescheduleAllReminders(Context context) {
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                AppDatabase db = AppDatabase.getInstance(context);
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                String today = sdf.format(new Date());

                // 오늘 이후의 시간이 설정된 할일들 가져오기
                List<Task> tasks = db.taskDao().getTasksWithTimeFromDate(today);

                NotificationHelper helper = new NotificationHelper(context);
                for (Task task : tasks) {
                    if (!task.isCompleted() && task.getTime() != null) {
                        helper.scheduleTaskReminder(task);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }
}
