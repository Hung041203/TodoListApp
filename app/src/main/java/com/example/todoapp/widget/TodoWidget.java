package com.example.todoapp.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.RemoteViews;
import android.widget.Toast;

import com.example.todoapp.R;
import com.example.todoapp.activities.DetailActivity;
import com.example.todoapp.database.DatabaseHelper;
import com.example.todoapp.database.TodoProvider;

public class TodoWidget extends AppWidgetProvider {

    public static final String ACTION_CLICK_ITEM = "com.example.todoapp.ACTION_CLICK_ITEM";
    public static final String EXTRA_ACTION_TYPE = "action_type";
    public static final String ACTION_OPEN_DETAIL = "open_detail";
    public static final String ACTION_MARK_DONE = "mark_done";

    static void updateAppWidget(Context context, AppWidgetManager appWidgetManager,
                                int appWidgetId) {

        Intent intent = new Intent(context, TodoWidgetService.class);
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        intent.setData(Uri.parse(intent.toUri(Intent.URI_INTENT_SCHEME)));

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.todo_widget);
        views.setRemoteAdapter(R.id.widget_list, intent);
        views.setEmptyView(R.id.widget_list, R.id.empty_view);

        // Tạo Template cho Click (Gửi về chính TodoWidget để điều hướng)
        Intent clickIntent = new Intent(context, TodoWidget.class);
        clickIntent.setAction(ACTION_CLICK_ITEM);
        PendingIntent clickPI = PendingIntent.getBroadcast(context, 0, 
                clickIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);
        views.setPendingIntentTemplate(R.id.widget_list, clickPI);

        appWidgetManager.updateAppWidget(appWidgetId, views);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        
        if (ACTION_CLICK_ITEM.equals(intent.getAction())) {
            int todoId = intent.getIntExtra(DetailActivity.EXTRA_TODO_ID, -1);
            String type = intent.getStringExtra(EXTRA_ACTION_TYPE);

            if (ACTION_MARK_DONE.equals(type)) {
                // THỰC HÀNH CONTENT PROVIDER: Cập nhật dữ liệu từ Widget
                ContentValues values = new ContentValues();
                values.put(DatabaseHelper.COL_COMPLETED, 1);
                
                context.getContentResolver().update(
                        TodoProvider.CONTENT_URI,
                        values,
                        DatabaseHelper.COL_ID + "=?",
                        new String[]{String.valueOf(todoId)}
                );
                
                Toast.makeText(context, "Đã xong!", Toast.LENGTH_SHORT).show();
                
                // Cập nhật lại Widget
                AppWidgetManager manager = AppWidgetManager.getInstance(context);
                int[] ids = manager.getAppWidgetIds(new ComponentName(context, TodoWidget.class));
                manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list);
                
            } else if (ACTION_OPEN_DETAIL.equals(type)) {
                // Mở màn hình chi tiết
                Intent detailIntent = new Intent(context, DetailActivity.class);
                detailIntent.putExtra(DetailActivity.EXTRA_TODO_ID, todoId);
                detailIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(detailIntent);
            }
        }
    }
}
