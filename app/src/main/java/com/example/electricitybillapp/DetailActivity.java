package com.example.electricitybillapp;

import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class DetailActivity extends AppCompatActivity {

    private Spinner spinnerDetailMonth;
    private SeekBar seekBarDetailUnits;
    private TextView tvDetailUnitsValue;
    private TextInputEditText etDetailRebate;
    private TextInputLayout tilDetailRebate;
    private TextView tvDetailTotal;
    private TextView tvDetailFinal;
    private Button btnUpdate;
    private Button btnDelete;

    private DatabaseHelper dbHelper;
    private int recordId;
    private String[] months;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        // Set up Toolbar — REPLACES the old getSupportActionBar() lines
        Toolbar toolbar = findViewById(R.id.toolbarDetail);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dbHelper = new DatabaseHelper(this);
        recordId = getIntent().getIntExtra("RECORD_ID", -1);

        // Link variables to XML views
        spinnerDetailMonth = findViewById(R.id.spinnerDetailMonth);
        seekBarDetailUnits = findViewById(R.id.seekBarDetailUnits);
        tvDetailUnitsValue = findViewById(R.id.tvDetailUnitsValue);
        etDetailRebate = findViewById(R.id.etDetailRebate);
        tilDetailRebate = findViewById(R.id.tilDetailRebate);
        tvDetailTotal = findViewById(R.id.tvDetailTotal);
        tvDetailFinal = findViewById(R.id.tvDetailFinal);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnDelete = findViewById(R.id.btnDelete);

        // Load months from strings.xml
        months = getResources().getStringArray(R.array.months_array);

        // Set up month spinner
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, months);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDetailMonth.setAdapter(adapter);

        // SeekBar listener
        seekBarDetailUnits.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int units = progress + 1;
                tvDetailUnitsValue.setText(units + " kWh");
                recalculate();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // Load existing record data into the form
        if (recordId != -1) {
            loadRecord();
        }

        // Save Changes button
        btnUpdate.setOnClickListener(v -> {
            if (validateInputs()) {
                updateRecord();
            }
        });

        // Delete button — shows confirmation dialog first
        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Delete Record")
                    .setMessage("Are you sure you want to delete this record? This cannot be undone.")
                    .setPositiveButton("Delete", (dialog, which) -> deleteRecord())
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    private void loadRecord() {
        Cursor cursor = dbHelper.getRecordById(recordId);
        if (cursor != null && cursor.moveToFirst()) {
            String month = cursor.getString(
                    cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MONTH));
            double units = cursor.getDouble(
                    cursor.getColumnIndexOrThrow(DatabaseHelper.COL_UNITS));
            double rebate = cursor.getDouble(
                    cursor.getColumnIndexOrThrow(DatabaseHelper.COL_REBATE));
            double total = cursor.getDouble(
                    cursor.getColumnIndexOrThrow(DatabaseHelper.COL_TOTAL));
            double finalCost = cursor.getDouble(
                    cursor.getColumnIndexOrThrow(DatabaseHelper.COL_FINAL));

            // Set spinner to saved month
            for (int i = 0; i < months.length; i++) {
                if (months[i].equals(month)) {
                    spinnerDetailMonth.setSelection(i);
                    break;
                }
            }

            // Set SeekBar (minus 1 because SeekBar starts at 0)
            seekBarDetailUnits.setProgress((int) units - 1);
            tvDetailUnitsValue.setText((int) units + " kWh");

            // Set rebate field
            etDetailRebate.setText(String.valueOf(rebate));

            // Show saved results
            tvDetailTotal.setText(String.format("RM %.2f", total));
            tvDetailFinal.setText(String.format("RM %.2f", finalCost));

            cursor.close();
        }
    }

    private void recalculate() {
        int units = seekBarDetailUnits.getProgress() + 1;
        String rebateStr = etDetailRebate.getText() != null ?
                etDetailRebate.getText().toString().trim() : "0";
        double rebate = 0;
        try {
            rebate = Double.parseDouble(rebateStr);
        } catch (NumberFormatException ignored) {}

        double total = BillCalculator.calculateTotalCharges(units);
        double finalCost = BillCalculator.calculateFinalCost(total, rebate);
        tvDetailTotal.setText(String.format("RM %.2f", total));
        tvDetailFinal.setText(String.format("RM %.2f", finalCost));
    }

    private boolean validateInputs() {
        String rebateStr = etDetailRebate.getText() != null ?
                etDetailRebate.getText().toString().trim() : "";

        if (TextUtils.isEmpty(rebateStr)) {
            tilDetailRebate.setError("Please enter rebate percentage");
            return false;
        }
        try {
            double rebate = Double.parseDouble(rebateStr);
            if (rebate < 0 || rebate > 5) {
                tilDetailRebate.setError("Rebate must be 0% to 5%");
                return false;
            }
        } catch (NumberFormatException e) {
            tilDetailRebate.setError("Invalid number");
            return false;
        }
        tilDetailRebate.setError(null);
        return true;
    }

    private void updateRecord() {
        String month = spinnerDetailMonth.getSelectedItem().toString();
        double units = seekBarDetailUnits.getProgress() + 1;
        double rebate = Double.parseDouble(
                etDetailRebate.getText().toString().trim());
        double total = BillCalculator.calculateTotalCharges(units);
        double finalCost = BillCalculator.calculateFinalCost(total, rebate);

        boolean success = dbHelper.updateRecord(
                recordId, month, units, rebate, total, finalCost);

        if (success) {
            Toast.makeText(this, "✅ Record updated!", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "❌ Update failed.", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteRecord() {
        boolean success = dbHelper.deleteRecord(recordId);
        if (success) {
            Toast.makeText(this, "🗑️ Record deleted.", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "❌ Delete failed.", Toast.LENGTH_SHORT).show();
        }
    }

    // Back arrow pressed
    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}