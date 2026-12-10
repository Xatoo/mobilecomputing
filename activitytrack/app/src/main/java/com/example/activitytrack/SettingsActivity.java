package com.example.activitytrack;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class SettingsActivity extends AppCompatActivity {

    private EditText etName, etHeight, etGoal;
    private UserSettings settings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        settings = new UserSettings(this);
        etName = findViewById(R.id.etName);
        etHeight = findViewById(R.id.etHeight);
        etGoal = findViewById(R.id.etGoal);

        // show saved information
        etName.setText(settings.getName());
        etHeight.setText(String.valueOf(settings.getHeightCm()));
        etGoal.setText(String.valueOf(settings.getDailyGoal()));
    }

    public void saveSettings(View view) {
        String name = etName.getText().toString().trim();
        int height, goal;
        try {
            height = Integer.parseInt(etHeight.getText().toString().trim());
            goal = Integer.parseInt(etGoal.getText().toString().trim());
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please enter valid numbers", Toast.LENGTH_SHORT).show();
            return;
        }

        if (height < 80 || height > 250) {
            Toast.makeText(this, "Height must be between 80 and 250 cm", Toast.LENGTH_SHORT).show();
            return;
        }
        if (goal < 500 || goal > 100000) {
            Toast.makeText(this, "Goal must be between 500 and 100000 steps", Toast.LENGTH_SHORT).show();
            return;
        }

        settings.save(name, height, goal);
        Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show();
        finish();
    }

    public void goBack(View view) {
        finish();
    }
}