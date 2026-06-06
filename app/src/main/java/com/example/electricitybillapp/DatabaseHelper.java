package com.example.electricitybillapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

// This class manages our SQLite database
// It extends SQLiteOpenHelper which gives us methods to create and manage the database
public class DatabaseHelper extends SQLiteOpenHelper {

    // --- DATABASE CONSTANTS ---
    private static final String DATABASE_NAME = "electricity_bills.db"; // file name on phone
    private static final int DATABASE_VERSION = 1; // increase this if you change the table

    // Table name
    public static final String TABLE_NAME = "bills";

    // Column names - these match the columns in our SQLite table
    public static final String COL_ID = "_id";           // auto-generated row number
    public static final String COL_MONTH = "month";     // e.g. "January"
    public static final String COL_UNITS = "units";     // e.g. 250
    public static final String COL_REBATE = "rebate";   // e.g. 5.0 (percent)
    public static final String COL_TOTAL = "total_charges";  // e.g. 60.30
    public static final String COL_FINAL = "final_cost";     // e.g. 57.285

    // SQL command to CREATE our table (runs only once on install)
    // INTEGER PRIMARY KEY AUTOINCREMENT = Android assigns the ID automatically
    private static final String CREATE_TABLE =
            "CREATE TABLE " + TABLE_NAME + " (" +
                    COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_MONTH + " TEXT NOT NULL, " +
                    COL_UNITS + " REAL NOT NULL, " +
                    COL_REBATE + " REAL NOT NULL, " +
                    COL_TOTAL + " REAL NOT NULL, " +
                    COL_FINAL + " REAL NOT NULL" +
                    ")";

    // Constructor - called when we write: new DatabaseHelper(this) in an Activity
    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Called ONCE when the app is first installed
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_TABLE); // run our CREATE TABLE command
    }

    // Called when DATABASE_VERSION number increases (for future updates)
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NAME); // delete old table
        onCreate(db); // recreate fresh table
    }

    // =============================================
    // INSERT: Save a new bill record to database
    // Returns the row ID of the new record (-1 if failed)
    // =============================================
    public long insertRecord(String month, double units, double rebate,
                             double totalCharges, double finalCost) {
        SQLiteDatabase db = this.getWritableDatabase(); // open database for writing

        // ContentValues is like a Map/dictionary of column -> value pairs
        ContentValues values = new ContentValues();
        values.put(COL_MONTH, month);
        values.put(COL_UNITS, units);
        values.put(COL_REBATE, rebate);
        values.put(COL_TOTAL, totalCharges);
        values.put(COL_FINAL, finalCost);

        long result = db.insert(TABLE_NAME, null, values); // insert into table
        db.close(); // always close when done!
        return result; // returns -1 if insert failed
    }

    // =============================================
    // READ ALL: Get every record for the ListView
    // Returns a Cursor (like a pointer that moves through rows)
    // =============================================
    public Cursor getAllRecords() {
        SQLiteDatabase db = this.getReadableDatabase(); // open for reading only
        // SELECT * FROM bills ORDER BY id DESC (newest first)
        return db.rawQuery("SELECT * FROM " + TABLE_NAME +
                " ORDER BY " + COL_ID + " DESC", null);
        // NOTE: We do NOT close db here because the Cursor still needs it
        // The Activity will close the Cursor when done
    }

    // =============================================
    // READ ONE: Get a single record by its ID (for detail page)
    // =============================================
    public Cursor getRecordById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_NAME +
                " WHERE " + COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    // =============================================
    // UPDATE: Edit an existing record
    // =============================================
    public boolean updateRecord(int id, String month, double units, double rebate,
                                double totalCharges, double finalCost) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_MONTH, month);
        values.put(COL_UNITS, units);
        values.put(COL_REBATE, rebate);
        values.put(COL_TOTAL, totalCharges);
        values.put(COL_FINAL, finalCost);

        // WHERE id = ? — the ? is replaced by the actual id (prevents SQL injection)
        int rowsAffected = db.update(TABLE_NAME, values,
                COL_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
        return rowsAffected > 0; // true if update succeeded
    }

    // =============================================
    // DELETE: Remove a record by ID
    // =============================================
    public boolean deleteRecord(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rowsDeleted = db.delete(TABLE_NAME,
                COL_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
        return rowsDeleted > 0; // true if something was deleted
    }
}