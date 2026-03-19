package com.example.todoapp.widget;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import com.example.todoapp.R;
import com.example.todoapp.activities.DetailActivity;
import com.example.todoapp.database.DatabaseHelper;
import com.example.todoapp.database.TodoProvider;

public class TodoWidgetService extends RemoteViewsService {
    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new TodoRemoteViewsFactory(this.getApplicationContext());
    }
}

class TodoRemoteViewsFactory implements RemoteViewsService.RemoteViewsFactory {
    private Context context;
    private Cursor cursor;

    public TodoRemoteViewsFactory(Context context) {
        this.context = context;
    }

    @Override
    public void onCreate() {
    }

    @Override
    public void onDataSetChanged() {
        if (cursor != null) {
            cursor.close();
        }
        
        final long token = Binder.clearCallingIdentity();
        try {
            cursor = context.getContentResolver().query(
                    TodoProvider.CONTENT_URI,
                    null,
                    DatabaseHelper.COL_COMPLETED + "=0",
                    null,
                    DatabaseHelper.COL_DEADLINE + " ASC"
            );
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    @Override
    public void onDestroy() {
        if (cursor != null) {
            cursor.close();
        }
    }

    @Override
    public int getCount() {
        return cursor != null ? cursor.getCount() : 0;
    }

    @Override
    public RemoteViews getViewAt(int position) {
        if (cursor == null || !cursor.moveToPosition(position)) {
            return null;
        }

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.item_todo_widget);
        
        int id = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ID));
        String title = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_TITLE));
        String deadline = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_DEADLINE));

        views.setTextViewText(R.id.widget_item_title, title);
        views.setTextViewText(R.id.widget_item_deadline, formatDisplay(deadline));

        // 1. Nhấn vào nội dung -> Mở chi tiết
        Intent openIntent = new Intent();
        openIntent.putExtra(DetailActivity.EXTRA_TODO_ID, id);
        openIntent.putExtra(TodoWidget.EXTRA_ACTION_TYPE, TodoWidget.ACTION_OPEN_DETAIL);
        views.setOnClickFillInIntent(R.id.widget_item_container, openIntent);

        // 2. Nhấn vào icon tích -> Đánh dấu hoàn thành (không cần mở app)
        Intent doneIntent = new Intent();
        doneIntent.putExtra(DetailActivity.EXTRA_TODO_ID, id);
        doneIntent.putExtra(TodoWidget.EXTRA_ACTION_TYPE, TodoWidget.ACTION_MARK_DONE);
        views.setOnClickFillInIntent(R.id.ivWidgetDone, doneIntent);
        
        return views;
    }

    private String formatDisplay(String dt) {
        if (dt == null || dt.isEmpty()) return "";
        try {
            String[] parts = dt.split(" ");
            String[] d = parts[0].split("-");
            return d[2] + "/" + d[1] + "/" + d[0] + "  " + (parts.length > 1 ? parts[1] : "");
        } catch (Exception e) { return dt; }
    }

    @Override
    public RemoteViews getLoadingView() {
        return null;
    }

    @Override
    public int getViewTypeCount() {
        return 1;
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public boolean hasStableIds() {
        return true;
    }
}
