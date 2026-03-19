package com.example.todoapp.adapters;

import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.todoapp.R;
import com.example.todoapp.database.DatabaseHelper;
import com.example.todoapp.models.Category;
import com.example.todoapp.models.Todo;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CategoryAdapter extends ArrayAdapter<Category> {
    private final Context context;
    private final List<Category> categories;
    private OnCategoryActionListener actionListener;
    private final DatabaseHelper db;

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_ITEM = 1;

    public interface OnCategoryActionListener {
        void onEdit(Category category);
        void onDelete(Category category);
    }

    public void setOnCategoryActionListener(OnCategoryActionListener listener) {
        this.actionListener = listener;
    }

    public CategoryAdapter(@NonNull Context context, @NonNull List<Category> categories) {
        super(context, 0, categories);
        this.context = context;
        this.categories = categories;
        this.db = new DatabaseHelper(context);
    }

    @Override
    public int getViewTypeCount() {
        return 2;
    }

    @Override
    public int getItemViewType(int position) {
        return categories.get(position).isHeader() ? TYPE_HEADER : TYPE_ITEM;
    }

    @Override
    public boolean isEnabled(int position) {
        return !categories.get(position).isHeader();
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        Category category = categories.get(position);
        int type = getItemViewType(position);

        if (convertView == null) {
            LayoutInflater inflater = LayoutInflater.from(context);
            if (type == TYPE_HEADER) {
                convertView = inflater.inflate(R.layout.item_category_header, parent, false);
            } else {
                convertView = inflater.inflate(R.layout.item_category, parent, false);
            }
        }

        if (type == TYPE_HEADER) {
            TextView tvHeader = convertView.findViewById(R.id.tvHeader);
            tvHeader.setText(category.getName());

            ImageView ivAdd = convertView.findViewById(R.id.ivAddCategory);
            if (ivAdd != null) {
                if (getContext().getString(R.string.cat_header_list).equals(category.getName())) {
                    ivAdd.setVisibility(View.VISIBLE);
                    ivAdd.setOnClickListener(v -> {
                        if (actionListener != null) actionListener.onEdit(null);
                    });
                } else {
                    ivAdd.setVisibility(View.GONE);
                }
            }
        } else {
            ImageView ivIcon = convertView.findViewById(R.id.ivCategoryIcon);
            TextView tvName = convertView.findViewById(R.id.tvCategoryName);
            TextView tvCount = convertView.findViewById(R.id.tvTaskCount);
            ImageView ivEdit = convertView.findViewById(R.id.ivEditCategory);
            ImageView ivDelete = convertView.findViewById(R.id.ivDeleteCategory);
            ImageView ivChevron = convertView.findViewById(R.id.ivChevron);

            if (category.getIconUri() != null && !category.getIconUri().isEmpty()) {
                ivIcon.setImageURI(Uri.parse(category.getIconUri()));
            } else {
                ivIcon.setImageResource(category.getIconResId());
            }

            tvName.setText(category.getName());

            // Improved Task Count Logic
            int count = getTaskCountForCategory(category.getName());
            tvCount.setText(String.valueOf(count));
            tvCount.setVisibility(count > 0 ? View.VISIBLE : View.GONE);

            if (category.getId() > 0) {
                ivEdit.setVisibility(View.VISIBLE);
                ivDelete.setVisibility(View.VISIBLE);
                ivChevron.setVisibility(View.GONE);

                ivEdit.setOnClickListener(v -> {
                    if (actionListener != null) actionListener.onEdit(category);
                });
                ivDelete.setOnClickListener(v -> {
                    if (actionListener != null) actionListener.onDelete(category);
                });
            } else {
                ivEdit.setVisibility(View.GONE);
                ivDelete.setVisibility(View.GONE);
                ivChevron.setVisibility(View.VISIBLE);
            }
        }

        return convertView;
    }

    private int getTaskCountForCategory(String categoryName) {
        List<Todo> allTodos = db.getAllTodos();
        int count = 0;

        String todayLabel = context.getString(R.string.cat_today);
        String next7DaysLabel = context.getString(R.string.cat_next_7_days);
        String thisWeekLabel = context.getString(R.string.cat_this_week);
        String overdueLabel = context.getString(R.string.cat_overdue);

        for (Todo t : allTodos) {
            if (t.isCompleted()) continue;

            if (categoryName.equalsIgnoreCase(todayLabel)) {
                if (isToday(t.getDeadline())) count++;
            } else if (categoryName.equalsIgnoreCase(next7DaysLabel)) {
                if (isWithinNext7Days(t.getDeadline())) count++;
            } else if (categoryName.equalsIgnoreCase(thisWeekLabel)) {
                if (isThisWeek(t.getDeadline())) count++;
            } else if (categoryName.equalsIgnoreCase(overdueLabel)) {
                if (isOverdue(t.getDeadline())) count++;
            } else {
                // For custom lists
                if (t.getCategory() != null && t.getCategory().equalsIgnoreCase(categoryName)) {
                    count++;
                }
            }
        }
        return count;
    }

    private boolean isToday(String deadline) {
        if (deadline == null || deadline.isEmpty()) return false;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            String today = sdf.format(new Date());
            return deadline.startsWith(today);
        } catch (Exception e) { return false; }
    }

    private boolean isWithinNext7Days(String deadline) {
        if (deadline == null || deadline.isEmpty()) return false;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            Date date = sdf.parse(deadline);
            if (date == null) return false;
            long now = System.currentTimeMillis();
            long diff = date.getTime() - now;
            return diff >= 0 && diff <= 7L * 24 * 60 * 60 * 1000;
        } catch (Exception e) { return false; }
    }

    private boolean isThisWeek(String deadline) {
        if (deadline == null || deadline.isEmpty()) return false;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            Date date = sdf.parse(deadline);
            if (date == null) return false;
            Calendar cal = Calendar.getInstance();
            Calendar target = Calendar.getInstance();
            target.setTime(date);
            return cal.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                   cal.get(Calendar.WEEK_OF_YEAR) == target.get(Calendar.WEEK_OF_YEAR);
        } catch (Exception e) { return false; }
    }

    private boolean isOverdue(String deadline) {
        if (deadline == null || deadline.isEmpty()) return false;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            Date date = sdf.parse(deadline);
            return date != null && date.before(new Date());
        } catch (Exception e) { return false; }
    }
}
