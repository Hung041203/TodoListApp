package com.example.todoapp.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.todoapp.models.Category;
import com.example.todoapp.models.Todo;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "todo_db";
    private static final int DATABASE_VERSION = 7; // Bumped to 7 for contact_info column

    // Table Todos
    public static final String TABLE_TODOS     = "todos";
    public static final String COL_ID          = "id";
    public static final String COL_TITLE       = "title";
    public static final String COL_DEADLINE    = "deadline";
    public static final String COL_COMPLETED   = "completed";
    public static final String COL_CATEGORY    = "category";
    public static final String COL_NOTES       = "notes";
    public static final String COL_CONTACT     = "contact_info";

    // Table Categories
    public static final String TABLE_CATEGORIES = "categories";
    public static final String COL_CAT_ID       = "id";
    public static final String COL_CAT_NAME     = "name";
    public static final String COL_CAT_ICON     = "icon_res_id";
    public static final String COL_CAT_URI      = "icon_uri";

    private static final String CREATE_TABLE_TODOS =
            "CREATE TABLE " + TABLE_TODOS + " (" +
            COL_ID        + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
            COL_TITLE     + " TEXT NOT NULL, " +
            COL_DEADLINE  + " TEXT, " +
            COL_COMPLETED + " INTEGER DEFAULT 0, " +
            COL_CATEGORY  + " TEXT, " +
            COL_NOTES     + " TEXT, " +
            COL_CONTACT   + " TEXT" +
            ")";

    private static final String CREATE_TABLE_CATEGORIES =
            "CREATE TABLE " + TABLE_CATEGORIES + " (" +
            COL_CAT_ID   + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
            COL_CAT_NAME + " TEXT NOT NULL, " +
            COL_CAT_ICON + " INTEGER NOT NULL, " +
            COL_CAT_URI  + " TEXT" +
            ")";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE_TODOS);
        db.execSQL(CREATE_TABLE_CATEGORIES);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE_TODOS + " ADD COLUMN " + COL_CATEGORY + " TEXT");
        }
        if (oldVersion < 3) {
            db.execSQL(CREATE_TABLE_CATEGORIES);
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE " + TABLE_CATEGORIES + " ADD COLUMN " + COL_CAT_URI + " TEXT");
        }
        if (oldVersion < 6) {
            db.execSQL("ALTER TABLE " + TABLE_TODOS + " ADD COLUMN " + COL_NOTES + " TEXT");
        }
        if (oldVersion < 7) {
            db.execSQL("ALTER TABLE " + TABLE_TODOS + " ADD COLUMN " + COL_CONTACT + " TEXT");
        }
    }

    // ── TODOS CRUD ──────────────────────────────────────────────────────────
    public long insertTodo(Todo todo) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_TITLE,     todo.getTitle());
        cv.put(COL_DEADLINE,  todo.getDeadline());
        cv.put(COL_COMPLETED, todo.isCompleted() ? 1 : 0);
        cv.put(COL_CATEGORY,  todo.getCategory());
        cv.put(COL_NOTES,     todo.getNotes());
        cv.put(COL_CONTACT,   todo.getContactInfo());
        long id = db.insert(TABLE_TODOS, null, cv);
        db.close();
        return id;
    }

    public List<Todo> getAllTodos() {
        return queryTodos(null, null, COL_DEADLINE + " ASC");
    }

    public List<Todo> getTodosByCategory(String category) {
        return queryTodos(COL_CATEGORY + "=?", new String[]{category}, COL_DEADLINE + " ASC");
    }

    public int updateTodo(Todo todo) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_TITLE,     todo.getTitle());
        cv.put(COL_DEADLINE,  todo.getDeadline());
        cv.put(COL_COMPLETED, todo.isCompleted() ? 1 : 0);
        cv.put(COL_CATEGORY,  todo.getCategory());
        cv.put(COL_NOTES,     todo.getNotes());
        cv.put(COL_CONTACT,   todo.getContactInfo());
        int rows = db.update(TABLE_TODOS, cv, COL_ID + "=?",
                new String[]{String.valueOf(todo.getId())});
        db.close();
        return rows;
    }

    public int deleteTodo(int id) {
        SQLiteDatabase db = getWritableDatabase();
        int rows = db.delete(TABLE_TODOS, COL_ID + "=?",
                new String[]{String.valueOf(id)});
        db.close();
        return rows;
    }

    private List<Todo> queryTodos(String selection, String[] selArgs, String orderBy) {
        SQLiteDatabase db = getReadableDatabase();
        List<Todo> list = new ArrayList<>();
        Cursor c = db.query(TABLE_TODOS, null, selection, selArgs, null, null, orderBy);
        if (c != null) {
            while (c.moveToNext()) {
                Todo t = new Todo();
                t.setId(c.getInt(c.getColumnIndexOrThrow(COL_ID)));
                t.setTitle(c.getString(c.getColumnIndexOrThrow(COL_TITLE)));
                t.setDeadline(c.getString(c.getColumnIndexOrThrow(COL_DEADLINE)));
                t.setCompleted(c.getInt(c.getColumnIndexOrThrow(COL_COMPLETED)) == 1);
                t.setCategory(c.getString(c.getColumnIndexOrThrow(COL_CATEGORY)));
                t.setNotes(c.getString(c.getColumnIndexOrThrow(COL_NOTES)));
                t.setContactInfo(c.getString(c.getColumnIndexOrThrow(COL_CONTACT)));
                list.add(t);
            }
            c.close();
        }
        db.close();
        return list;
    }

    // ── CATEGORIES CRUD ─────────────────────────────────────────────────────
    public long insertCategory(Category category) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_CAT_NAME, category.getName());
        cv.put(COL_CAT_ICON, category.getIconResId());
        cv.put(COL_CAT_URI,  category.getIconUri());
        long id = db.insert(TABLE_CATEGORIES, null, cv);
        db.close();
        return id;
    }

    public List<Category> getAllCategories() {
        SQLiteDatabase db = getReadableDatabase();
        List<Category> list = new ArrayList<>();
        Cursor c = db.query(TABLE_CATEGORIES, null, null, null, null, null, null);
        if (c != null) {
            while (c.moveToNext()) {
                int id = c.getInt(c.getColumnIndexOrThrow(COL_CAT_ID));
                String name = c.getString(c.getColumnIndexOrThrow(COL_CAT_NAME));
                int icon = c.getInt(c.getColumnIndexOrThrow(COL_CAT_ICON));
                String uri = c.getString(c.getColumnIndexOrThrow(COL_CAT_URI));
                list.add(new Category(id, name, icon, uri, false));
            }
            c.close();
        }
        db.close();
        return list;
    }

    public int updateCategory(Category category) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_CAT_NAME, category.getName());
        cv.put(COL_CAT_ICON, category.getIconResId());
        cv.put(COL_CAT_URI,  category.getIconUri());
        int rows = db.update(TABLE_CATEGORIES, cv, COL_CAT_ID + "=?",
                new String[]{String.valueOf(category.getId())});
        db.close();
        return rows;
    }

    public int deleteCategory(int id) {
        SQLiteDatabase db = getWritableDatabase();
        int rows = db.delete(TABLE_CATEGORIES, COL_CAT_ID + "=?",
                new String[]{String.valueOf(id)});
        db.close();
        return rows;
    }
}
