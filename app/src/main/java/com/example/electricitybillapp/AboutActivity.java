package com.example.electricitybillapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public class AboutActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        // Set up Toolbar
        Toolbar toolbar = findViewById(R.id.toolbarAbout);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Make GitHub URL underlined and clickable
        TextView tvUrl = findViewById(R.id.tvGithubUrl);
        tvUrl.setPaintFlags(tvUrl.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        tvUrl.setOnClickListener(v -> {
            String url = getString(R.string.about_app_url);
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(browserIntent);
        });
    }

    // This runs when the back arrow in the Toolbar is tapped
    @Override
    public boolean onSupportNavigateUp() {
        finish(); // closes this screen and goes back
        return true;
    }
}