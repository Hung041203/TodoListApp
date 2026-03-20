package com.example.todoapp.adapters;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.todoapp.R;
import com.example.todoapp.activities.DetailActivity;
import com.example.todoapp.database.DatabaseHelper;
import com.example.todoapp.models.Todo;
import com.example.todoapp.widget.TodoWidget;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TodoAdapter extends RecyclerView.Adapter<TodoAdapter.ViewHolder> {

    private final Context context;
    private List<Todo> todos;
    private final DatabaseHelper db;

    public TodoAdapter(Context context, List<Todo> todos) {
        this.context = context;
        this.todos   = todos;
        this.db      = new DatabaseHelper(context);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_todo, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Todo todo = todos.get(position);

        h.tvTitle.setText(todo.getTitle());
        h.tvDeadline.setText(formatDeadline(todo.getDeadline()));

        // Check if overdue
        boolean isOverdue = checkIfOverdue(todo.getDeadline()) && !todo.isCompleted();

        // Apply styles based on status
        applyStyle(h, todo.isCompleted(), isOverdue);

        // Checkbox – toggle completion
        h.cbDone.setOnCheckedChangeListener(null);
        h.cbDone.setChecked(todo.isCompleted());
        h.cbDone.setOnCheckedChangeListener((btn, checked) -> {
            todo.setCompleted(checked);
            db.updateTodo(todo);
            updateWidget();
            notifyItemChanged(position);
        });

        // Row click → DetailActivity
        h.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, DetailActivity.class);
            intent.putExtra(DetailActivity.EXTRA_TODO_ID, todo.getId());
            context.startActivity(intent);
        });
    }

    private void updateWidget() {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, TodoWidget.class));
        manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list);
    }

    @Override
    public int getItemCount() { return todos.size(); }

    public void updateList(List<Todo> newList) {
        this.todos = newList;
        notifyDataSetChanged();
    }

    public Todo getTodoAt(int position) {
        return todos.get(position);
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void applyStyle(ViewHolder h, boolean completed, boolean overdue) {
        if (completed) {
            h.tvTitle.setPaintFlags(h.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            h.tvTitle.setAlpha(0.45f);
            h.tvDeadline.setAlpha(0.45f);
            h.tvDeadline.setTextColor(ContextCompat.getColor(context, R.color.primary));
        } else {
            h.tvTitle.setPaintFlags(h.tvTitle.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            h.tvTitle.setAlpha(1f);
            h.tvDeadline.setAlpha(1f);
            
            if (overdue) {
                h.tvDeadline.setTextColor(Color.RED);
                h.tvTitle.setTextColor(Color.RED);
            } else {
                h.tvDeadline.setTextColor(ContextCompat.getColor(context, R.color.primary));
                h.tvTitle.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
            }
        }
    }

    private boolean checkIfOverdue(String deadline) {
        if (deadline == null || deadline.isEmpty()) return false;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            Date date = sdf.parse(deadline);
            return date != null && date.before(new Date());
        } catch (Exception e) {
            return false;
        }
    }

    private String formatDeadline(String deadline) {
        if (deadline == null || deadline.isEmpty()) return "";
        try {
            String[] parts = deadline.split(" ");
            String[] dateParts = parts[0].split("-");
            return dateParts[2] + "/" + dateParts[1] + "/" + dateParts[0]
                    + "  " + (parts.length > 1 ? parts[1] : "");
        } catch (Exception e) {
            return deadline;
        }
    }

    // ── ViewHolder ───────────────────────────────────────────────────────────

    static class ViewHolder extends RecyclerView.ViewHolder {
        CheckBox cbDone;
        TextView tvTitle, tvDeadline;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            cbDone     = itemView.findViewById(R.id.cbDone);
            tvTitle    = itemView.findViewById(R.id.tvTitle);
            tvDeadline = itemView.findViewById(R.id.tvDeadline);
        }
    }
}
