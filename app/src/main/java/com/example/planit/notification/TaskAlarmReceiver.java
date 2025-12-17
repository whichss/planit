package com.example.planit.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class TaskAlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        long taskId = intent.getLongExtra("task_id", -1);
        String taskTitle = intent.getStringExtra("task_title");
        String taskTime = intent.getStringExtra("task_time");

        if (taskId != -1 && taskTitle != null) {
            NotificationHelper notificationHelper = new NotificationHelper(context);
            notificationHelper.showNotification(taskId, taskTitle, taskTime);
        }
    }
}
