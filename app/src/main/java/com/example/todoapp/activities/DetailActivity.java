package com.example.todoapp.activities;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.todoapp.R;
import com.example.todoapp.database.DatabaseHelper;
import com.example.todoapp.database.NotificationHelper;
import com.example.todoapp.models.Todo;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class DetailActivity extends AppCompatActivity {

    public static final String EXTRA_TODO_ID = "todo_id";

    private DatabaseHelper db;
    private Todo todo;

    private EditText etTitle, etNotes;
    private TextView tvDeadline;
    private CheckBox cbCompleted;
    private final String[] selectedDeadline = {""};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        setSupportActionBar(findViewById(R.id.toolbar));
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Chi tiết công việc");
        }

        db = new DatabaseHelper(this);

        etTitle     = findViewById(R.id.etDetailTitle);
        etNotes     = findViewById(R.id.etDetailNotes);
        tvDeadline  = findViewById(R.id.tvDetailDeadline);
        cbCompleted = findViewById(R.id.cbDetailCompleted);
        Button btnSave   = findViewById(R.id.btnSave);
        Button btnDelete = findViewById(R.id.btnDelete);

        int todoId = getIntent().getIntExtra(EXTRA_TODO_ID, -1);
        todo = getTodoById(todoId);

        if (todo == null) {
            Toast.makeText(this, "Không tìm thấy công việc", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Populate fields
        etTitle.setText(todo.getTitle());
        etNotes.setText(todo.getNotes());
        selectedDeadline[0] = todo.getDeadline() != null ? todo.getDeadline() : "";
        tvDeadline.setText(formatDisplay(selectedDeadline[0]));
        cbCompleted.setChecked(todo.isCompleted());

        tvDeadline.setOnClickListener(v -> pickDateTime());

        btnSave.setOnClickListener(v -> saveTodo());

        btnDelete.setOnClickListener(v ->
                new AlertDialog.Builder(this, R.style.DialogTheme)
                        .setTitle("Xoá công việc")
                        .setMessage("Bạn có chắc muốn xoá \"" + todo.getTitle() + "\"?")
                        .setPositiveButton("Xoá", (d, w) -> {
                            db.deleteTodo(todo.getId());
                            NotificationHelper.cancelNotification(this, todo.getId());
                            Toast.makeText(this, "Đã xoá!", Toast.LENGTH_SHORT).show();
                            finish();
                        })
                        .setNegativeButton("Huỷ", null)
                        .show()
        );
    }

    private void saveTodo() {
        String title = etTitle.getText().toString().trim();
        String notes = etNotes.getText().toString().trim();
        if (title.isEmpty()) {
            Toast.makeText(this, "Tiêu đề không được để trống", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedDeadline[0].isEmpty()) {
            Toast.makeText(this, "Vui lòng chọn deadline", Toast.LENGTH_SHORT).show();
            return;
        }
        todo.setTitle(title);
        todo.setNotes(notes);
        todo.setDeadline(selectedDeadline[0]);
        todo.setCompleted(cbCompleted.isChecked());
        db.updateTodo(todo);
        
        NotificationHelper.scheduleNotification(this, todo);

        Toast.makeText(this, "Đã lưu!", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void pickDateTime() {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, day) ->
                new TimePickerDialog(this, (view2, hour, minute) -> {
                    String dt = String.format(Locale.getDefault(),
                            "%04d-%02d-%02d %02d:%02d", year, month + 1, day, hour, minute);
                    selectedDeadline[0] = dt;
                    tvDeadline.setText(formatDisplay(dt));
                }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show(),
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private String formatDisplay(String dt) {
        if (dt == null || dt.isEmpty()) return "Chọn ngày & giờ";
        try {
            String[] parts = dt.split(" ");
            String[] d = parts[0].split("-");
            return d[2] + "/" + d[1] + "/" + d[0] + "  " + (parts.length > 1 ? parts[1] : "");
        } catch (Exception e) { return dt; }
    }

    private Todo getTodoById(int id) {
        List<Todo> all = db.getAllTodos();
        for (Todo t : all) if (t.getId() == id) return t;
        return null;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }
}
