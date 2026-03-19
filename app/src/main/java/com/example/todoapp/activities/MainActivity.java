package com.example.todoapp.activities;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.todoapp.R;
import com.example.todoapp.adapters.TodoAdapter;
import com.example.todoapp.database.DatabaseHelper;
import com.example.todoapp.database.NotificationHelper;
import com.example.todoapp.models.Todo;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 1001;
    private DatabaseHelper db;
    private TodoAdapter adapter;
    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private String currentCategory;
    private String searchQuery = "";

    private final boolean[] selectedFilters = new boolean[8]; 
    private String[] filterNames;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        filterNames = new String[]{
                getString(R.string.filter_all),
                getString(R.string.filter_completed),
                getString(R.string.filter_incomplete),
                getString(R.string.filter_today),
                getString(R.string.filter_next_7_days),
                getString(R.string.filter_this_month),
                getString(R.string.cat_this_week),
                getString(R.string.cat_overdue)
        };

        currentCategory = getIntent().getStringExtra("CATEGORY");
        initializeFilters();

        setSupportActionBar(findViewById(R.id.toolbar));
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(currentCategory != null ? currentCategory : getString(R.string.default_title));
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        db          = new DatabaseHelper(this);
        recyclerView = findViewById(R.id.recyclerView);
        tvEmpty      = findViewById(R.id.tvEmpty);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        loadTodos();

        setupSwipeAction();

        FloatingActionButton fab = findViewById(R.id.fab);
        
        boolean isSpecialCategory = currentCategory != null && (
                currentCategory.equals(getString(R.string.cat_today)) ||
                currentCategory.equals(getString(R.string.cat_next_7_days)) ||
                currentCategory.equals(getString(R.string.cat_this_week)) ||
                currentCategory.equals(getString(R.string.cat_overdue))
        );
        
        if (isSpecialCategory) {
            fab.setVisibility(View.GONE);
        } else {
            fab.setVisibility(View.VISIBLE);
            fab.setOnClickListener(v -> showAddTodoDialog());
        }

        checkNotificationPermission();
        
        // Kích hoạt thông báo tổng hợp buổi sáng
        NotificationHelper.scheduleDailySummary(this);
    }

    private void setupSwipeAction() {
        ItemTouchHelper.SimpleCallback callback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                Todo todo = adapter.getTodoAt(position);

                if (direction == ItemTouchHelper.LEFT) {
                    new AlertDialog.Builder(MainActivity.this, R.style.DialogTheme)
                            .setTitle("Xoá công việc")
                            .setMessage("Bạn có chắc muốn xoá \"" + todo.getTitle() + "\"?")
                            .setPositiveButton("Xoá", (d, w) -> {
                                db.deleteTodo(todo.getId());
                                NotificationHelper.cancelNotification(MainActivity.this, todo.getId());
                                loadTodos();
                                Toast.makeText(MainActivity.this, "Đã xoá!", Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton("Huỷ", (d, w) -> adapter.notifyItemChanged(position))
                            .setCancelable(false)
                            .show();
                } else if (direction == ItemTouchHelper.RIGHT) {
                    todo.setCompleted(!todo.isCompleted());
                    db.updateTodo(todo);
                    NotificationHelper.scheduleNotification(MainActivity.this, todo);
                    adapter.notifyItemChanged(position);
                    
                    boolean isSpecialCategory = currentCategory != null && (
                            currentCategory.equals(getString(R.string.cat_today)) ||
                            currentCategory.equals(getString(R.string.cat_next_7_days)) ||
                            currentCategory.equals(getString(R.string.cat_this_week)) ||
                            currentCategory.equals(getString(R.string.cat_overdue))
                    );
                    if (isSpecialCategory) {
                        loadTodos();
                    }
                    
                    String status = todo.isCompleted() ? "Đã xong!" : "Chưa xong!";
                    Toast.makeText(MainActivity.this, status, Toast.LENGTH_SHORT).show();
                }
            }
        };
        new ItemTouchHelper(callback).attachToRecyclerView(recyclerView);
    }

    private void checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, PERMISSION_REQUEST_CODE);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Đã cấp quyền thông báo!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Ứng dụng cần quyền thông báo để nhắc nhở công việc", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void initializeFilters() {
        if (currentCategory == null) {
            selectedFilters[0] = true;
            return;
        }
        if (currentCategory.equals(getString(R.string.cat_today))) selectedFilters[3] = true;
        else if (currentCategory.equals(getString(R.string.cat_next_7_days))) selectedFilters[4] = true;
        else if (currentCategory.equals(getString(R.string.cat_this_week))) selectedFilters[6] = true;
        else if (currentCategory.equals(getString(R.string.cat_overdue))) selectedFilters[7] = true;
        else selectedFilters[0] = true;
    }

    @Override public boolean onSupportNavigateUp() { onBackPressed(); return true; }
    @Override protected void onResume() { super.onResume(); loadTodos(); }

    private void loadTodos() {
        List<Todo> todos = getFilteredTodos();
        if (adapter == null) {
            adapter = new TodoAdapter(this, todos);
            recyclerView.setAdapter(adapter);
        } else {
            adapter.updateList(todos);
        }
        tvEmpty.setVisibility(todos.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private List<Todo> getFilteredTodos() {
        List<Todo> baseList;
        boolean isSpecialCategory = currentCategory != null && (
                currentCategory.equals(getString(R.string.cat_today)) ||
                currentCategory.equals(getString(R.string.cat_next_7_days)) ||
                currentCategory.equals(getString(R.string.cat_this_week)) ||
                currentCategory.equals(getString(R.string.cat_overdue))
        );
        if (currentCategory == null || isSpecialCategory) baseList = db.getAllTodos();
        else baseList = db.getTodosByCategory(currentCategory);

        List<Todo> result = new ArrayList<>();
        Boolean statusFilter = null;
        if (selectedFilters[1] && !selectedFilters[2]) statusFilter = true;
        else if (selectedFilters[2] && !selectedFilters[1]) statusFilter = false;

        for (Todo t : baseList) {
            if (!searchQuery.isEmpty() && !t.getTitle().toLowerCase().contains(searchQuery.toLowerCase())) continue;
            
            if (isSpecialCategory && t.isCompleted()) continue;

            boolean matchesStatus = (statusFilter == null) || (t.isCompleted() == statusFilter);
            if (!matchesStatus) continue;

            boolean timeFilterActive = !selectedFilters[0] || isSpecialCategory;
            if (timeFilterActive) {
                if (!isWithinSelectedTime(t.getDeadline())) continue;
            }
            result.add(t);
        }
        return result;
    }

    private boolean isWithinSelectedTime(String deadline) {
        if (selectedFilters[0]) return true;
        boolean hasDeadline = (deadline != null && !deadline.isEmpty());
        
        if (selectedFilters[7]) {
            if (!hasDeadline) return false;
            try {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
                Date date = sdf.parse(deadline);
                return date != null && date.before(new Date());
            } catch (Exception e) { return false; }
        }

        if (!hasDeadline) return false;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            Date date = sdf.parse(deadline);
            if (date == null) return false;
            Calendar cal = Calendar.getInstance();
            long nowMillis = System.currentTimeMillis();
            if (selectedFilters[3]) {
                Calendar target = Calendar.getInstance();
                target.setTime(date);
                if (cal.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                    cal.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)) return true;
            }
            if (selectedFilters[4]) {
                long diff = date.getTime() - nowMillis;
                if (diff >= 0 && diff <= 7L * 24 * 60 * 60 * 1000) return true;
            }
            if (selectedFilters[5]) {
                Calendar target = Calendar.getInstance();
                target.setTime(date);
                if (cal.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                    cal.get(Calendar.MONTH) == target.get(Calendar.MONTH)) return true;
            }
            if (selectedFilters[6]) {
                Calendar target = Calendar.getInstance();
                target.setTime(date);
                if (cal.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                    cal.get(Calendar.WEEK_OF_YEAR) == target.get(Calendar.WEEK_OF_YEAR)) return true;
            }
        } catch (Exception e) { e.printStackTrace(); }
        return false;
    }

    @Override public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        MenuItem searchItem = menu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchItem.getActionView();
        searchView.setQueryHint("Tìm kiếm công việc...");
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override public boolean onQueryTextSubmit(String query) { return false; }
            @Override public boolean onQueryTextChange(String newText) {
                searchQuery = newText;
                loadTodos();
                return true;
            }
        });
        return true;
    }

    @Override public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_filter) { showFilterDialog(); return true; }
        return super.onOptionsItemSelected(item);
    }

    private void showFilterDialog() {
        boolean isSpecialTime = currentCategory != null && (
                currentCategory.equals(getString(R.string.cat_today)) ||
                currentCategory.equals(getString(R.string.cat_next_7_days)) ||
                currentCategory.equals(getString(R.string.cat_this_week)) ||
                currentCategory.equals(getString(R.string.cat_overdue))
        );
        boolean isOverdueView = currentCategory != null && currentCategory.equals(getString(R.string.cat_overdue));
        List<String> visibleNames = new ArrayList<>();
        List<Integer> visibleIndices = new ArrayList<>();
        for (int i = 0; i < filterNames.length; i++) {
            if (isSpecialTime && (i == 3 || i == 4 || i == 5 || i == 6)) continue;
            if (isOverdueView && (i == 1 || i == 2 || i == 3 || i == 4 || i == 5 || i == 6 || i == 7)) continue;
            visibleNames.add(filterNames[i]);
            visibleIndices.add(i);
        }
        final String[] namesArray = visibleNames.toArray(new String[0]);
        final boolean[] checkedArray = new boolean[visibleIndices.size()];
        for (int i = 0; i < visibleIndices.size(); i++) checkedArray[i] = selectedFilters[visibleIndices.get(i)];
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.dialog_title_filter);
        builder.setMultiChoiceItems(namesArray, checkedArray, (dialog, which, isChecked) -> {
            int originalIndex = visibleIndices.get(which);
            if (originalIndex == 0 && isChecked) {
                for (int i = 0; i < checkedArray.length; i++) {
                    if (visibleIndices.get(i) != 0) {
                        checkedArray[i] = false;
                        ((AlertDialog) dialog).getListView().setItemChecked(i, false);
                    }
                }
            } else if (isChecked) {
                for (int i = 0; i < checkedArray.length; i++) {
                    if (visibleIndices.get(i) == 0) {
                        checkedArray[i] = false;
                        ((AlertDialog) dialog).getListView().setItemChecked(0, false);
                        break;
                    }
                }
            }
            checkedArray[which] = isChecked;
        });
        builder.setPositiveButton(R.string.btn_filter, (dialog, which) -> {
            for (int i = 0; i < visibleIndices.size(); i++) selectedFilters[visibleIndices.get(i)] = checkedArray[i];
            loadTodos();
        });
        builder.setNegativeButton(R.string.btn_cancel, null);
        builder.show();
    }

    private void showAddTodoDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_todo, null);
        EditText etTitle    = dialogView.findViewById(R.id.etTitle);
        EditText etNotes    = dialogView.findViewById(R.id.etNotes);
        TextView tvDeadline = dialogView.findViewById(R.id.tvDeadlinePicker);
        final String[] selectedDeadline = {""};
        tvDeadline.setOnClickListener(v -> pickDateTime(tvDeadline, selectedDeadline));
        new AlertDialog.Builder(this, R.style.DialogTheme)
                .setTitle(R.string.dialog_title_add_todo)
                .setView(dialogView)
                .setPositiveButton(R.string.btn_add, (dlg, which) -> {
                    String title    = etTitle.getText().toString().trim();
                    String notes    = etNotes.getText().toString().trim();
                    String deadline = selectedDeadline[0];
                    if (title.isEmpty()) { Toast.makeText(this, R.string.msg_enter_title, Toast.LENGTH_SHORT).show(); return; }
                    if (deadline.isEmpty()) { Toast.makeText(this, R.string.msg_select_deadline, Toast.LENGTH_SHORT).show(); return; }
                    String categoryToSave = currentCategory;
                    if (currentCategory != null && (
                            currentCategory.equals(getString(R.string.cat_today)) ||
                            currentCategory.equals(getString(R.string.cat_next_7_days)) ||
                            currentCategory.equals(getString(R.string.cat_this_week)) ||
                            currentCategory.equals(getString(R.string.cat_overdue))
                    )) categoryToSave = null;
                    Todo todo = new Todo(title, deadline, categoryToSave, notes);
                    long id = db.insertTodo(todo);
                    todo.setId((int) id);
                    NotificationHelper.scheduleNotification(this, todo);
                    loadTodos();
                    Toast.makeText(this, R.string.msg_todo_added, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void pickDateTime(TextView tvDeadline, String[] selectedDeadline) {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, day) -> {
            new TimePickerDialog(this, (view2, hour, minute) -> {
                String dt = String.format(Locale.getDefault(), "%04d-%02d-%02d %02d:%02d", year, month + 1, day, hour, minute);
                selectedDeadline[0] = dt;
                tvDeadline.setText(String.format(Locale.getDefault(), "%02d/%02d/%04d  %02d:%02d", day, month + 1, year, hour, minute));
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }
}
