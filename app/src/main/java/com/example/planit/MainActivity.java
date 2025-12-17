package com.example.planit;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.planit.fragment.HomeFragment;
import com.example.planit.fragment.MyFragment;
import com.example.planit.fragment.StatisticsFragment;
import com.example.planit.util.Constants;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import android.widget.PopupMenu;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;
    private FloatingActionButton fabAddTask;
    private FloatingActionButton fabAiMemo;

    private HomeFragment homeFragment;
    private StatisticsFragment statisticsFragment;
    private MyFragment myFragment;
    private Fragment activeFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);

            // Apply bottom padding to navigation bar
            BottomNavigationView navView = findViewById(R.id.bottomNav);
            if (navView != null) {
                navView.setPadding(0, 0, 0, systemBars.bottom);
            }

            return insets;
        });

        // API 키 로드
        Constants.loadApiKey(this);

        initViews();
        initFragments();
        setupNavigation();
        setupFab();
    }

    private void initViews() {
        bottomNav = findViewById(R.id.bottomNav);
        fabAddTask = findViewById(R.id.fabAddTask);
        fabAiMemo = findViewById(R.id.fabAiMemo);
    }

    private void initFragments() {
        homeFragment = new HomeFragment();
        statisticsFragment = new StatisticsFragment();
        myFragment = new MyFragment();

        // Add all fragments but hide all except home
        getSupportFragmentManager().beginTransaction()
                .add(R.id.fragmentContainer, myFragment, "my").hide(myFragment)
                .add(R.id.fragmentContainer, statisticsFragment, "statistics").hide(statisticsFragment)
                .add(R.id.fragmentContainer, homeFragment, "home")
                .commit();

        activeFragment = homeFragment;
    }

    private void setupNavigation() {
        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                switchFragment(homeFragment);
                fabAddTask.setVisibility(View.VISIBLE);
                fabAiMemo.setVisibility(View.VISIBLE);
                return true;
            } else if (itemId == R.id.nav_statistics) {
                switchFragment(statisticsFragment);
                fabAddTask.setVisibility(View.GONE);
                fabAiMemo.setVisibility(View.GONE);
                return true;
            } else if (itemId == R.id.nav_my) {
                switchFragment(myFragment);
                fabAddTask.setVisibility(View.GONE);
                fabAiMemo.setVisibility(View.GONE);
                return true;
            }

            return false;
        });
    }

    private void switchFragment(Fragment fragment) {
        if (fragment != activeFragment) {
            getSupportFragmentManager().beginTransaction()
                    .hide(activeFragment)
                    .show(fragment)
                    .commit();
            activeFragment = fragment;
        }
    }

    private void setupFab() {
        fabAddTask.setOnClickListener(v -> {
            if (activeFragment instanceof HomeFragment) {
                ((HomeFragment) activeFragment).showAddTaskDialog();
            }
        });

        // 일반 클릭: AI 메모
        fabAiMemo.setOnClickListener(v -> {
            if (activeFragment instanceof HomeFragment) {
                ((HomeFragment) activeFragment).showAiMemoDialog();
            }
        });

        // 롱클릭: AI 메뉴 표시
        fabAiMemo.setOnLongClickListener(v -> {
            if (activeFragment instanceof HomeFragment) {
                showAiMenu(v);
            }
            return true;
        });
    }

    private void showAiMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, "AI 메모");
        popup.getMenu().add(0, 2, 1, "AI 우선순위 추천");
        popup.getMenu().add(0, 3, 2, "AI 하루 요약");

        popup.setOnMenuItemClickListener(item -> {
            if (!(activeFragment instanceof HomeFragment)) return false;
            HomeFragment home = (HomeFragment) activeFragment;

            switch (item.getItemId()) {
                case 1:
                    home.showAiMemoDialog();
                    return true;
                case 2:
                    home.showAiPriorityDialog();
                    return true;
                case 3:
                    home.showAiSummaryDialog();
                    return true;
            }
            return false;
        });

        popup.show();
    }
}
