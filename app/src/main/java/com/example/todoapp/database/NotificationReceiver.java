package com.example.todoapp.database;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.example.todoapp.R;
import com.example.todoapp.activities.DetailActivity;
import com.example.todoapp.activities.MainActivity;
import com.example.todoapp.models.Todo;

import java.util.List;

public class NotificationReceiver extends BroadcastReceiver {
    private static final String CHANNEL_ID = "todo_channel";

    @Override
    public void onReceive(Context context, Intent intent) {
        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        createNotificationChannel(notificationManager);

        String action = intent.getAction();

        if (NotificationHelper.ACTION_TODO_REMINDER.equals(action)) {
            handleTodoReminder(context, intent, notificationManager);
        } else if (NotificationHelper.ACTION_DAILY_SUMMARY.equals(action)) {
            handleDailySummary(context, notificationManager);
        }
    }

    private void handleTodoReminder(Context context, Intent intent, NotificationManager notificationManager) {
        String title = intent.getStringExtra("title");
        int id = intent.getIntExtra("id", 0);
        String type = intent.getStringExtra("notification_type");

        // Kiểm tra lại trạng thái công việc từ DB
        DatabaseHelper db = new DatabaseHelper(context);
        Todo currentTodo = null;
        List<Todo> todos = db.getAllTodos();
        for (Todo t : todos) {
            if (t.getId() == id) {
                currentTodo = t;
                break;
            }
        }

        // Nếu công việc đã hoàn thành hoặc không tồn tại, không hiện thông báo
        if (currentTodo == null || currentTodo.isCompleted()) {
            return;
        }

        String contentTitle = "Nhắc nhở công việc";
        String contentText = title;

        if (NotificationHelper.TYPE_EARLY.equals(type)) {
            contentTitle = "Sắp đến hạn (còn 1 tiếng)";
        } else if (NotificationHelper.TYPE_OVERDUE.equals(type)) {
            contentTitle = "Công việc quá hạn!";
            contentText = "Bạn vẫn chưa hoàn thành: " + title;
        }

        Intent detailIntent = new Intent(context, DetailActivity.class);
        detailIntent.putExtra(DetailActivity.EXTRA_TODO_ID, id);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, id, detailIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        showNotification(context, id, contentTitle, contentText, pendingIntent, notificationManager);
    }

    private void handleDailySummary(Context context, NotificationManager notificationManager) {
        DatabaseHelper db = new DatabaseHelper(context);
        List<Todo> allTodos = db.getAllTodos();
        int count = 0;
        for (Todo t : allTodos) {
            if (!t.isCompleted()) count++;
        }

        if (count > 0) {
            Intent mainIntent = new Intent(context, MainActivity.class);
            PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, mainIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            showNotification(context, 888, "Chào buổi sáng!", 
                "Hôm nay bạn có " + count + " công việc cần hoàn thành.", 
                pendingIntent, notificationManager);
        }
    }

    private void showNotification(Context context, int id, String title, String text, PendingIntent intent, NotificationManager manager) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_save) // Sử dụng icon có sẵn của bạn
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(intent);

        manager.notify(id, builder.build());
    }

    private void createNotificationChannel(NotificationManager manager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Todo Reminders", NotificationManager.IMPORTANCE_HIGH);
            manager.createNotificationChannel(channel);
        }
    }
}
