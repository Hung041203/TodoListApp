package com.example.todoapp.activities;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.todoapp.R;
import com.example.todoapp.adapters.CategoryAdapter;
import com.example.todoapp.database.DatabaseHelper;
import com.example.todoapp.models.Category;

import java.util.ArrayList;
import java.util.List;

public class CategoryActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private List<Category> displayList;
    private CategoryAdapter adapter;
    private ListView lvCategories;
    private Uri selectedExternalUri = null;

    private final int[] availableIcons = {
            R.drawable.worktasks, R.drawable.studygoals, R.drawable.travelplans,
            R.drawable.dailytodos, R.drawable.lifeerrands, R.drawable.ic_calendar,
            R.drawable.ic_schedule, R.drawable.ic_filter, R.drawable.ic_check_circle,
            R.drawable.ic_add, R.drawable.ic_home, R.drawable.ic_work, R.drawable.ic_shopping
    };

    private ActivityResultLauncher<Intent> pickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category);

        db = new DatabaseHelper(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.app_name);
        }

        lvCategories = findViewById(R.id.lvCategories);
        
        // Initial load
        refreshCategories();

        lvCategories.setOnItemClickListener((parent, view, position, id) -> {
            Category selectedCategory = displayList.get(position);
            if (!selectedCategory.isHeader()) {
                Intent intent = new Intent(CategoryActivity.this, MainActivity.class);
                intent.putExtra("CATEGORY", selectedCategory.getName());
                startActivity(intent);
            }
        });

        pickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        selectedExternalUri = result.getData().getData();
                        if (selectedExternalUri != null) {
                            getContentResolver().takePersistableUriPermission(selectedExternalUri,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        }
                    }
                }
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh every time we return to this screen to update task counts
        refreshCategories();
    }

    private void refreshCategories() {
        displayList = new ArrayList<>();
        displayList.add(new Category(getString(R.string.cat_today), R.drawable.ic_calendar, false));
        displayList.add(new Category(getString(R.string.cat_next_7_days), R.drawable.ic_schedule, false));
        displayList.add(new Category(getString(R.string.cat_header_list), 0, true));
        
        List<Category> userCategories = db.getAllCategories();
        if (userCategories.isEmpty()) {
            seedDefaultCategories();
            userCategories = db.getAllCategories();
        }
        displayList.addAll(userCategories);

        displayList.add(new Category(getString(R.string.cat_header_filter), 0, true));
        displayList.add(new Category(getString(R.string.cat_this_week), R.drawable.ic_filter, false));
        displayList.add(new Category(getString(R.string.cat_overdue), R.drawable.ic_schedule, false));

        if (adapter == null) {
            adapter = new CategoryAdapter(this, displayList);
            adapter.setOnCategoryActionListener(new CategoryAdapter.OnCategoryActionListener() {
                @Override
                public void onEdit(Category category) { showAddEditCategoryDialog(category); }
                @Override
                public void onDelete(Category category) {
                    new AlertDialog.Builder(CategoryActivity.this)
                            .setTitle("Xoá danh sách")
                            .setMessage("Bạn có chắc muốn xoá \"" + category.getName() + "\"?")
                            .setPositiveButton("Xoá", (d, w) -> {
                                db.deleteCategory(category.getId());
                                refreshCategories();
                            })
                            .setNegativeButton("Huỷ", null).show();
                }
            });
            lvCategories.setAdapter(adapter);
        } else {
            adapter.clear();
            adapter.addAll(displayList);
            adapter.notifyDataSetChanged();
        }
    }

    private void seedDefaultCategories() {
        db.insertCategory(new Category(getString(R.string.cat_work_tasks), R.drawable.worktasks, false));
        db.insertCategory(new Category(getString(R.string.cat_study_goals), R.drawable.studygoals, false));
        db.insertCategory(new Category(getString(R.string.cat_travel_plans), R.drawable.travelplans, false));
        db.insertCategory(new Category(getString(R.string.cat_daily_todos), R.drawable.dailytodos, false));
        db.insertCategory(new Category(getString(R.string.cat_life_errands), R.drawable.lifeerrands, false));
    }

    private void showAddEditCategoryDialog(Category existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_category, null);
        EditText etName = view.findViewById(R.id.etCategoryName);
        GridView gvIcons = view.findViewById(R.id.gvIcons);
        ImageView ivSelected = view.findViewById(R.id.ivSelectedIcon);
        Button btnGallery = view.findViewById(R.id.btnPickGallery);

        selectedExternalUri = (existing != null && existing.getIconUri() != null) ? Uri.parse(existing.getIconUri()) : null;
        final int[] selectedResId = {existing != null ? existing.getIconResId() : availableIcons[0]};

        if (existing != null) {
            etName.setText(existing.getName());
            if (selectedExternalUri != null) ivSelected.setImageURI(selectedExternalUri);
            else ivSelected.setImageResource(selectedResId[0]);
        }

        IconAdapter iconAdapter = new IconAdapter(selectedResId, ivSelected);
        gvIcons.setAdapter(iconAdapter);
        
        btnGallery.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            pickerLauncher.launch(intent);
        });

        new AlertDialog.Builder(this)
                .setTitle(existing == null ? "Thêm danh sách" : "Sửa danh sách")
                .setView(view)
                .setPositiveButton("Lưu", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) return;
                    
                    String uriStr = selectedExternalUri != null ? selectedExternalUri.toString() : null;
                    if (existing == null) {
                        db.insertCategory(new Category(0, name, selectedResId[0], uriStr, false));
                    } else {
                        existing.setName(name);
                        existing.setIconResId(selectedResId[0]);
                        existing.setIconUri(uriStr);
                        db.updateCategory(existing);
                    }
                    refreshCategories();
                })
                .setNegativeButton("Huỷ", null).show();
    }

    private class IconAdapter extends BaseAdapter {
        private final int[] selectedResId;
        private final ImageView ivSelected;
        IconAdapter(int[] selectedResId, ImageView ivSelected) { 
            this.selectedResId = selectedResId; 
            this.ivSelected = ivSelected;
        }
        @Override
        public int getCount() { return availableIcons.length; }
        @Override
        public Object getItem(int position) { return availableIcons[position]; }
        @Override
        public long getItemId(int position) { return position; }
        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ImageView iv = (convertView == null) ? new ImageView(CategoryActivity.this) : (ImageView) convertView;
            if (convertView == null) {
                iv.setLayoutParams(new GridView.LayoutParams(120, 120));
                iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                iv.setPadding(12, 12, 12, 12);
            }
            int resId = availableIcons[position];
            iv.setImageResource(resId);
            iv.setOnClickListener(v -> {
                selectedResId[0] = resId;
                selectedExternalUri = null;
                ivSelected.setImageResource(resId);
                notifyDataSetChanged();
            });
            iv.setBackgroundResource(resId == selectedResId[0] && selectedExternalUri == null ? R.drawable.bg_category_icon : 0);
            return iv;
        }
    }
}
