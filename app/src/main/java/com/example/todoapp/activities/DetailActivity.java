package com.example.todoapp.activities;

import android.Manifest;
import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.provider.ContactsContract;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.todoapp.R;
import com.example.todoapp.database.DatabaseHelper;
import com.example.todoapp.database.NotificationHelper;
import com.example.todoapp.models.Todo;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class DetailActivity extends AppCompatActivity {

    public static final String EXTRA_TODO_ID = "todo_id";
    private static final int PERMISSION_REQUEST_CONTACT = 101;
    private static final int PERMISSION_REQUEST_CALENDAR = 102;

    private DatabaseHelper db;
    private Todo todo;

    private EditText etTitle, etNotes;
    private TextView tvDeadline, tvContact;
    private CheckBox cbCompleted;
    private ImageButton btnClearContact;
    private Button btnSyncCalendar;
    private final String[] selectedDeadline = {""};
    private String selectedContactInfo = null;

    private final ActivityResultLauncher<Intent> contactPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri contactUri = result.getData().getData();
                    queryContactInfo(contactUri);
                }
            }
    );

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

        etTitle         = findViewById(R.id.etDetailTitle);
        etNotes         = findViewById(R.id.etDetailNotes);
        tvDeadline      = findViewById(R.id.tvDetailDeadline);
        tvContact       = findViewById(R.id.tvAttachedContact);
        btnClearContact = findViewById(R.id.btnClearContact);
        btnSyncCalendar = findViewById(R.id.btnSyncCalendar);
        cbCompleted     = findViewById(R.id.cbDetailCompleted);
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
        
        selectedContactInfo = todo.getContactInfo();
        updateContactUi();

        tvDeadline.setOnClickListener(v -> pickDateTime());
        tvContact.setOnClickListener(v -> checkContactPermission());
        btnClearContact.setOnClickListener(v -> {
            selectedContactInfo = null;
            updateContactUi();
        });

        btnSyncCalendar.setOnClickListener(v -> checkCalendarPermission());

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

    private void updateContactUi() {
        if (selectedContactInfo != null && !selectedContactInfo.isEmpty()) {
            tvContact.setText(selectedContactInfo);
            btnClearContact.setVisibility(View.VISIBLE);
        } else {
            tvContact.setText("Nhấn để chọn người liên hệ");
            btnClearContact.setVisibility(View.GONE);
        }
    }

    private void checkContactPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_CONTACTS}, PERMISSION_REQUEST_CONTACT);
        } else {
            openContactPicker();
        }
    }

    private void checkCalendarPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CALENDAR)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.WRITE_CALENDAR, Manifest.permission.READ_CALENDAR}, 
                    PERMISSION_REQUEST_CALENDAR);
        } else {
            addEventToCalendar();
        }
    }

    private void openContactPicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI);
        contactPickerLauncher.launch(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CONTACT) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openContactPicker();
            } else {
                Toast.makeText(this, "Quyền truy cập danh bạ bị từ chối", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == PERMISSION_REQUEST_CALENDAR) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                addEventToCalendar();
            } else {
                Toast.makeText(this, "Quyền truy cập lịch bị từ chối", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void queryContactInfo(Uri contactUri) {
        Cursor cursor = getContentResolver().query(contactUri, null, null, null, null);
        if (cursor != null && cursor.moveToFirst()) {
            int nameIndex = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME);
            String name = cursor.getString(nameIndex);
            selectedContactInfo = "Liên hệ: " + name;
            updateContactUi();
            cursor.close();
        }
    }

    private void addEventToCalendar() {
        // Thực hành Calendar Provider: Ghi dữ liệu vào Lịch hệ thống
        if (selectedDeadline[0].isEmpty()) {
            Toast.makeText(this, "Vui lòng chọn deadline trước", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            Date date = sdf.parse(selectedDeadline[0]);
            if (date == null) return;

            long startMillis = date.getTime();
            long endMillis = startMillis + (60 * 60 * 1000); // Mặc định 1 giờ

            ContentValues values = new ContentValues();
            values.put(CalendarContract.Events.DTSTART, startMillis);
            values.put(CalendarContract.Events.DTEND, endMillis);
            values.put(CalendarContract.Events.TITLE, "[TODO] " + etTitle.getText().toString());
            values.put(CalendarContract.Events.DESCRIPTION, etNotes.getText().toString() + "\n" + (selectedContactInfo != null ? selectedContactInfo : ""));
            values.put(CalendarContract.Events.CALENDAR_ID, 1); // Calendar mặc định
            values.put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().getID());

            Uri uri = getContentResolver().insert(CalendarContract.Events.CONTENT_URI, values);
            if (uri != null) {
                Toast.makeText(this, "Đã thêm vào Lịch hệ thống!", Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Lỗi khi thêm vào lịch", Toast.LENGTH_SHORT).show();
        }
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
        todo.setContactInfo(selectedContactInfo);
        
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
