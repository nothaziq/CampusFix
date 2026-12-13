package com.example.campusfix.ui.student;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.campusfix.push.PushPermission;
import com.example.campusfix.push.PushTokenSender;
import com.example.campusfix.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Main screen for students. Holds the bottom navigation bar and the
 * fragment for the selected tab.
 */
public class StudentHomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState == null) {
            PushPermission.requestIfNeeded(this);
            PushTokenSender.sendCurrentToken(this);
        }
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_student_home);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        BottomNavigationView bottomNavigation = findViewById(R.id.bottomNavigation);
        bottomNavigation.setOnItemSelectedListener(item -> {
            showFragment(fragmentFor(item.getItemId()));
            return true;
        });

        if (savedInstanceState == null) {
            bottomNavigation.setSelectedItemId(R.id.nav_home);
        }
    }

    private Fragment fragmentFor(int itemId) {
        if (itemId == R.id.nav_tickets) {
            return new MyTicketsFragment();
        }
        if (itemId == R.id.nav_profile) {
            return new StudentProfileFragment();
        }
        return new StudentHomeFragment();
    }

    private void showFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}