package com.example.skillocal_final;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    ApiService api = ApiInstance.getApi();

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private ImageView iconMenu, iconKebab;
    private TextView toolbarTitle, tvEstCount, tvJobCount;

    // -------------------------------
    // ADDED FOR PROFILE PHOTO
    // -------------------------------
    private ImageView headerProfileImage;
    private TextView headerProfileName;

    private TextView headerProfileRole;
    private ActivityResultLauncher<String> imagePicker;
    // -------------------------------

    private SharedPreferences sharedPreferences;
    private static final String PREFS_NAME = "SkillocalPrefs";
    private static final String KEY_ESTABLISHMENTS = "establishments_per_user";
    private static final String KEY_JOBS = "jobs_per_user";

    int establishmentCount;
    int vacancyCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        String role = getSharedPreferences("MyRole", MODE_PRIVATE)
                .getString("role", "Worker");

        String fName = getSharedPreferences("MyRole", MODE_PRIVATE)
                .getString("fName", "fName"); // default employee

        String mName = getSharedPreferences("MyRole", MODE_PRIVATE)
                .getString("mName", "mName"); // default employee

        String lName = getSharedPreferences("MyRole", MODE_PRIVATE)
                .getString("lName", "lName"); // default employee



        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);
        iconMenu = findViewById(R.id.icon_menu);
        iconKebab = findViewById(R.id.icon_kebab);
        toolbarTitle = findViewById(R.id.toolbar_title);
        tvEstCount = findViewById(R.id.tv_est_count);
        tvJobCount = findViewById(R.id.tv_job_count);

        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        navigationView.setNavigationItemSelectedListener(this);

        // OPEN DRAWER
        iconMenu.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        // -------------------------------
        // GET HEADER VIEW (FIXED IDs)
        // -------------------------------
        View headerView = navigationView.getHeaderView(0);
        headerProfileImage = headerView.findViewById(R.id.imgProfileHeader);
        headerProfileName = headerView.findViewById(R.id.tvHeaderName);
        headerProfileRole = headerView.findViewById(R.id.tvHeaderRole); // new line for role

        SharedPreferences userPrefs = getSharedPreferences("UserAccount", MODE_PRIVATE);
        headerProfileName.setText(userPrefs.getString("name", fName + " " + mName + " " + lName));
        headerProfileRole.setText(userPrefs.getString("role", role)); // set role

        String savedImg = userPrefs.getString("profile_image", null);
        if (savedImg != null) headerProfileImage.setImageURI(Uri.parse(savedImg));

        // -------------------------------
        // IMAGE PICKER
        // -------------------------------
        imagePicker = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        headerProfileImage.setImageURI(uri);

                        SharedPreferences.Editor editor =
                                getSharedPreferences("UserAccount", MODE_PRIVATE).edit();
                        editor.putString("profile_image", uri.toString());
                        editor.apply();
                    }
                }
        );

        // CLICK TO CHANGE PROFILE
        headerProfileImage.setOnClickListener(v -> imagePicker.launch("image/*"));
        // -------------------------------

        Menu menu = navigationView.getMenu();
        MenuItem estItem = menu.findItem(R.id.nav_establishments);
        MenuItem empProf = menu.findItem(R.id.nav_employee_profile);
        MenuItem jobVacant = menu.findItem(R.id.nav_job_vacancy);
        MenuItem jVacMatch = menu.findItem(R.id.nav_job_matching_employee);
        MenuItem carPortfolio = menu.findItem(R.id.nav_career_portfolio);
        MenuItem manageEmpProf = menu.findItem(R.id.nav_manage_employee_profile);
        MenuItem jApplication = menu.findItem(R.id.nav_job_application);
        MenuItem jMatch = menu.findItem(R.id.nav_job_matching);
        MenuItem jobsApplied = menu.findItem(R.id.nav_jobs_applied);
        MenuItem applicantList = menu.findItem(R.id.nav_applicants_list);

        applicantList.setVisible(false);

        // ROLE FILTER
        if (role.equals("Employer")) {
            carPortfolio.setVisible(false);
            manageEmpProf.setVisible(false);
            jApplication.setVisible(false);
            jVacMatch.setVisible(false);
            jobsApplied.setVisible(false);
        } else {
            jMatch.setVisible(false);
            estItem.setVisible(false);
            empProf.setVisible(false);
            jobVacant.setVisible(false);
            applicantList.setVisible(false);
        }

        // LOGOUT POPUP (UNCHANGED)
        iconKebab.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(MainActivity.this, v);
            popup.getMenuInflater().inflate(R.menu.kebab_menu, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.action_logout) {
                    SharedPreferences prefs = getSharedPreferences("UserAccount", MODE_PRIVATE);
                    prefs.edit().putBoolean("isLoggedIn", false).apply();

                    Intent i = new Intent(MainActivity.this, LoginActivity.class);
                    i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i);
                    finish();
                    return true;
                }
                return false;
            });
            popup.show();
        });

        // LOAD COUNTS
        loadEstablishments(new CountCallback() {
            @Override public void onSuccess(int count) {
                establishmentCount = count;
                loadJobVacancies(new CountCallback() {
                    @Override public void onSuccess(int count) {
                        vacancyCount = count;
                        updateCounts();
                    }
                    @Override public void onError(String msg) {}
                });
            }
            @Override public void onError(String msg) {}
        });
    }

    private void updateCounts() {
        tvEstCount.setText("Establishments\n" + establishmentCount);
        tvJobCount.setText("Job Postings\n" + vacancyCount);
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.nav_dashboard) {
            toolbarTitle.setText("Dashboard");
            updateCounts();
        } else if (id == R.id.nav_establishments) {
            startActivity(new Intent(this, EstablishmentsActivity.class));
        } else if (id == R.id.nav_employee_profile) {
            startActivity(new Intent(this, ManageEmployerProfileActivity.class));
        } else if (id == R.id.nav_job_vacancy) {
            startActivity(new Intent(this, JobVacancyActivity.class));
        } else if (id == R.id.nav_job_matching) {
            startActivity(new Intent(this, JobMatchingEmployerActivity.class));
        } else if (id == R.id.nav_applicants_list) {
            startActivity(new Intent(this, ApplicantsListActivity.class));
        } else if (id == R.id.nav_career_portfolio) {
            startActivity(new Intent(this, CareerPortfolioActivity.class));
        } else if (id == R.id.nav_manage_employee_profile) {
            startActivity(new Intent(this, ManageEmployeeProfileActivity.class));
        } else if (id == R.id.nav_job_application) {
            startActivity(new Intent(this, JobApplicationActivity.class));
        } else if (id == R.id.nav_job_matching_employee) {
            startActivity(new Intent(this, JobMatchingEmployeeActivity.class));
        } else if (id == R.id.nav_jobs_applied) {
            startActivity(new Intent(this, JobsAppliedActivity.class));
        }

        drawerLayout.closeDrawers();
        return true;
    }

    private void loadEstablishments(CountCallback callback) {
        api.getAllEstablishment("*", "establishment_id.asc")
                .enqueue(new Callback<List<Establishment>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<Establishment>> call,
                                           @NonNull Response<List<Establishment>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            callback.onSuccess(response.body().size());
                        } else callback.onError("Failed");
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<Establishment>> call,
                                          @NonNull Throwable t) {
                        callback.onError(t.getMessage());
                    }
                });
    }

    private void loadJobVacancies(CountCallback callback) {
        api.getAllJobVacancy("*", "not.eq.Deleted")
                .enqueue(new Callback<List<JobVacancy>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<JobVacancy>> call,
                                           @NonNull Response<List<JobVacancy>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            callback.onSuccess(response.body().size());
                        } else callback.onError("Failed");
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<JobVacancy>> call,
                                          @NonNull Throwable t) {
                        callback.onError(t.getMessage());
                    }
                });
    }

    public interface CountCallback {
        void onSuccess(int count);
        void onError(String msg);
    }
}
