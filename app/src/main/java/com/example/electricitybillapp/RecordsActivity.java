package com.example.electricitybillapp;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.widget.Toolbar;
import androidx.appcompat.app.AppCompatActivity;

public class RecordsActivity extends AppCompatActivity {

    private ListView listViewRecords;
    private TextView tvEmpty;
    private DatabaseHelper dbHelper;
    private Cursor cursor; // Cursor points to rows in the database result

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_records);

        Toolbar toolbar = findViewById(R.id.toolbarRecords);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = new DatabaseHelper(this);
        listViewRecords = findViewById(R.id.listViewRecords);
        tvEmpty = findViewById(R.id.tvEmptyRecords);

        loadRecords();

        // When a list item is tapped, open DetailActivity
        listViewRecords.setOnItemClickListener((parent, view, position, id) -> {
            // 'id' here is the database row ID (because we used SimpleCursorAdapter)
            Intent intent = new Intent(RecordsActivity.this, DetailActivity.class);
            intent.putExtra("RECORD_ID", (int) id); // pass the ID to the next screen
            startActivity(intent);
        });
    }

    private void loadRecords() {
        // Close old cursor if exists (prevent memory leak)
        if (cursor != null) {
            cursor.close();
        }

        cursor = dbHelper.getAllRecords(); // get all rows from database

        if (cursor.getCount() == 0) {
            // No records: show the empty message, hide the list
            listViewRecords.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }

        listViewRecords.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        // SimpleCursorAdapter maps database columns to layout TextViews
        // "from" = column names in database
        // "to" = view IDs in list_item_record.xml
        String[] from = {
                DatabaseHelper.COL_MONTH,
                DatabaseHelper.COL_FINAL
        };
        int[] to = {
                R.id.tvListMonth,
                R.id.tvListFinalCost
        };

        SimpleCursorAdapter adapter = new SimpleCursorAdapter(
                this,
                R.layout.list_item_record, // layout for each row
                cursor,
                from,
                to,
                0
        );

        // Custom view binder to format the final cost as "RM X.XX"
        adapter.setViewBinder((view, cursor1, columnIndex) -> {
            if (view.getId() == R.id.tvListFinalCost) {
                double finalCost = cursor1.getDouble(columnIndex);
                ((TextView) view).setText(String.format("RM %.2f", finalCost));
                return true; // we handled this column
            }
            return false; // let the adapter handle other columns normally
        });

        listViewRecords.setAdapter(adapter);
    }

    // Reload the list when returning from DetailActivity (in case of edit/delete)
    @Override
    protected void onResume() {
        super.onResume();
        loadRecords();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish(); // go back when back arrow is pressed
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cursor != null) cursor.close(); // clean up cursor to prevent memory leak
    }
}
