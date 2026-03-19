package com.example.todoapp.database;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.example.todoapp.models.Todo;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class NotificationHelper {

    public static final String ACTION_TODO_REMINDER = "com.example.todoapp.TODO_REMINDER";
    public static final String ACTION_DAILY_SUMMARY = "com.example.todoapp.DAILY_SUMMARY";

    public static final String TYPE_EARLY = "EARLY";
    public static final String TYPE_DUE = "DUE";
    public static final String TYPE_OVERDUE = "OVERDUE";

    @SuppressLint("ScheduleExactAlarm")
    public static void scheduleNotification(Context context, Todo todo) {
        if (todo.getDeadline() == null || todo.getDeadline().isEmpty() || todo.isCompleted()) {
            cancelNotification(context, todo.getId());
            return;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        try {
            Date date = sdf.parse(todo.getDeadline());
            if (date != null) {
                long deadlineMs = date.getTime();
                long now = System.currentTimeMillis();

                // 1. Nhắc đúng hạn (DUE)
                if (deadlineMs > now) {
                    setAlarm(context, todo, deadlineMs, TYPE_DUE);
                }

                // 2. Nhắc sớm 1 tiếng (EARLY)
                long earlyMs = deadlineMs - (60 * 60 * 1000);
                if (earlyMs > now) {
                    setAlarm(context, todo, earlyMs, TYPE_EARLY);
                }

                // 3. Nhắc quá hạn 1 tiếng (OVERDUE)
                long overdueMs = deadlineMs + (60 * 60 * 1000);
                if (overdueMs > now) {
                    setAlarm(context, todo, overdueMs, TYPE_OVERDUE);
                }
            }
        } catch (ParseException e) {
            e.printStackTrace();
        }
    }

    private static void setAlarm(Context context, Todo todo, long timeMs, String type) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, NotificationReceiver.class);
        intent.setAction(ACTION_TODO_REMINDER);
        intent.putExtra("title", todo.getTitle());
        intent.putExtra("id", todo.getId());
        intent.putExtra("notification_type", type);

        int requestCode = todo.getId() * 10 + (type.equals(TYPE_EARLY) ? 1 : (type.equals(TYPE_DUE) ? 2 : 3));

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMs, pendingIntent);
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, timeMs, pendingIntent);
        }
    }

    public static void scheduleDailySummary(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 8);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);

        if (calendar.getTimeInMillis() < System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        Intent intent = new Intent(context, NotificationReceiver.class);
        intent.setAction(ACTION_DAILY_SUMMARY);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                9999,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                calendar.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY,
                pendingIntent
        );
    }

    public static void cancelNotification(Context context, int todoId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        String[] types = {TYPE_EARLY, TYPE_DUE, TYPE_OVERDUE};
        for (int i = 0; i < types.length; i++) {
            Intent intent = new Intent(context, NotificationReceiver.class);
            int requestCode = todoId * 10 + (i + 1);
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            alarmManager.cancel(pendingIntent);
        }
    }
}
