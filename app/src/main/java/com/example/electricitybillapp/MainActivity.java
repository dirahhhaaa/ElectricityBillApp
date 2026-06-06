package com.example.electricitybillapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;
import android.view.View;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class MainActivity extends AppCompatActivity {

    // ===== UI Component Variables =====
    // These variables "hold" references to our UI elements
    private Spinner spinnerMonth;
    private SeekBar seekBarUnits;
    private TextView tvUnitsValue;
    private TextInputEditText etRebate;
    private TextInputLayout tilRebate;
    private TextView tvTotalCharges;
    private TextView tvFinalCost;
    private CardView cardResult;
    private Button btnCalculate;
    private Button btnSave;
    private Button btnViewRecords;

    // ===== Data Variables =====
    private double calculatedTotal = 0;    // stores result of calculation
    private double calculatedFinal = 0;   // stores final cost after rebate
    private boolean isCalculated = false; // tracks if user has calculated yet

    // Database helper instance
    private DatabaseHelper dbHelper;

    // Month names array for the Spinner dropdown
    private String[] months;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Force light mode
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbarMain);
        setSupportActionBar(toolbar);

        // Initialize database helper
        dbHelper = new DatabaseHelper(this);

        // ===== Link Java variables to XML views using their IDs =====
        spinnerMonth = findViewById(R.id.spinnerMonth);
        seekBarUnits = findViewById(R.id.seekBarUnits);
        tvUnitsValue = findViewById(R.id.tvUnitsValue);
        etRebate = findViewById(R.id.etRebate);
        tilRebate = findViewById(R.id.tilRebate);
        tvTotalCharges = findViewById(R.id.tvTotalCharges);
        tvFinalCost = findViewById(R.id.tvFinalCost);
        cardResult = findViewById(R.id.cardResult);
        btnCalculate = findViewById(R.id.btnCalculate);
        btnSave = findViewById(R.id.btnSave);
        btnViewRecords = findViewById(R.id.btnViewRecords);

        // Load months from strings.xml
        months = getResources().getStringArray(R.array.months_array);

        // ===== Set up the Spinner with month names =====
        // ArrayAdapter connects our months array to the Spinner widget
        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item, // default dropdown style
                months
        );
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMonth.setAdapter(monthAdapter);

        // ===== SeekBar listener: update the number display as slider moves =====
        seekBarUnits.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                // SeekBar goes 0-999, we want 1-1000, so add 1
                int units = progress + 1;
                tvUnitsValue.setText(String.valueOf(units)); // update the display label
                isCalculated = false; // user changed input, old result is stale
            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // ===== TextWatcher: watch the rebate field for any changes =====
// When the user changes the rebate AFTER calculating,
// we hide the old result so they can't save a stale value
        etRebate.addTextChangedListener(new android.text.TextWatcher() {

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // We don't need to do anything before the text changes
                // But this method MUST be here — Android requires it
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // This runs every time the user types or deletes in the rebate field

                if (isCalculated) {
                    // There was a previous calculation showing
                    // Now the input changed — that result is no longer valid

                    isCalculated = false; // mark result as stale

                    // Hide the result card so the user knows to recalculate
                    cardResult.setVisibility(View.GONE);
                }
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                // We don't need to do anything after the text changes
                // But this method MUST be here — Android requires it
            }
        });

        // ===== Calculate Button =====
        btnCalculate.setOnClickListener(v -> {
            if (validateInputs()) {  // only calculate if inputs are valid
                performCalculation();
            }
        });

        // ===== Save Button =====
        btnSave.setOnClickListener(v -> {
            if (!isCalculated) {
                Toast.makeText(this, "Please calculate first!", Toast.LENGTH_SHORT).show();
                return;
            }
            saveToDatabase();
        });

        // ===== View Records Button =====
        btnViewRecords.setOnClickListener(v -> {
            // Intent is how we navigate to another screen in Android
            Intent intent = new Intent(MainActivity.this, RecordsActivity.class);
            startActivity(intent);
        });
    }

    // =============================================
    // INPUT VALIDATION — checks all inputs before calculating
    // Returns true if all inputs are valid, false if any error
    // This satisfies the "Error message" rubric requirement
    // =============================================
    private boolean validateInputs() {
        boolean valid = true;

        // Validate rebate field (must not be empty and must be 0-5)
        String rebateStr = etRebate.getText() != null ? etRebate.getText().toString().trim() : "";

        if (TextUtils.isEmpty(rebateStr)) {
            tilRebate.setError("⚠️ Please enter a rebate percentage");
            valid = false;
        } else {
            double rebate;
            try {
                rebate = Double.parseDouble(rebateStr);
            } catch (NumberFormatException e) {
                tilRebate.setError("⚠️ Invalid number format");
                return false;
            }

            if (rebate < 0 || rebate > 5) {
                tilRebate.setError("⚠️ Rebate must be between 0% and 5%");
                valid = false;
            } else {
                tilRebate.setError(null); // clear error
                tilRebate.setHelperText("✅ Valid rebate");
            }
        }

        return valid;
    }

    // =============================================
    // PERFORM CALCULATION — does the math and shows results
    // =============================================
    private void performCalculation() {
        // Read the selected month
        String selectedMonth = spinnerMonth.getSelectedItem().toString();

        // Read units from SeekBar (add 1 because SeekBar starts at 0)
        int units = seekBarUnits.getProgress() + 1;

        // Read rebate percentage
        double rebate = Double.parseDouble(etRebate.getText().toString().trim());

        // Use BillCalculator class to do the math
        calculatedTotal = BillCalculator.calculateTotalCharges(units);
        calculatedFinal = BillCalculator.calculateFinalCost(calculatedTotal, rebate);

        // Format numbers to 2 decimal places using String.format
        String totalStr = String.format("RM %.2f", calculatedTotal);
        String finalStr = String.format("RM %.2f", calculatedFinal);

        // Display results
        tvTotalCharges.setText(totalStr);
        tvFinalCost.setText(finalStr);

        // Show the result card (it was hidden with visibility="gone")
        cardResult.setVisibility(View.VISIBLE);

        // Mark that a valid calculation has been done
        isCalculated = true;

        Toast.makeText(this, "✅ Bill calculated!", Toast.LENGTH_SHORT).show();
    }

    // =============================================
    // SAVE TO DATABASE
    // =============================================
    private void saveToDatabase() {
        String month = spinnerMonth.getSelectedItem().toString();
        double units = seekBarUnits.getProgress() + 1;
        double rebate = Double.parseDouble(etRebate.getText().toString().trim());

        long result = dbHelper.insertRecord(month, units, rebate,
                calculatedTotal, calculatedFinal);

        if (result != -1) {
            Toast.makeText(this, "💾 Record saved successfully!", Toast.LENGTH_LONG).show();
            isCalculated = false; // reset so they can't double-save
        } else {
            Toast.makeText(this, "❌ Failed to save. Please try again.", Toast.LENGTH_SHORT).show();
        }
    }

    // ===== TOP MENU (overflow menu with navigation) =====
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_records) {
            startActivity(new Intent(this, RecordsActivity.class));
            return true;
        } else if (id == R.id.menu_about) {
            startActivity(new Intent(this, AboutActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}