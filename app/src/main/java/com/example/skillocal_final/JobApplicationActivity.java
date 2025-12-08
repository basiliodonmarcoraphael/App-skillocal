package com.example.skillocal_final;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class JobApplicationActivity extends AppCompatActivity {
    ApiServiceWorker api = ApiInstance.getApiWorker();
    private EditText etFullName, etBirthDate, etBirthPlace,
            etHeight, etWeight, etGraduateInstitution, etGraduateCourse,
            etTertiaryInstitution, etTertiaryCourse, etSecondaryInstitution, etPrimaryInstitution, etSex, etCivilStatus;

    private Button btnSubmit;
    private ImageView iconBack;

    private SharedPreferences sharedPreferences;
    private static final String PREFS_NAME = "JobApplicationPrefs";
    private int currentId;

    int jobApplicationDetailsId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        currentId = getSharedPreferences("MyRole", MODE_PRIVATE)
                .getInt("userId", 0);
        setContentView(R.layout.activity_job_application);

        // Initialize fields
        etFullName = findViewById(R.id.et_full_name);
        etBirthDate = findViewById(R.id.et_birth_date);
        etBirthPlace = findViewById(R.id.et_birth_place);
        etSex = findViewById(R.id.et_sex);
        etCivilStatus = findViewById(R.id.et_civil_status);
        etHeight = findViewById(R.id.et_height);
        etWeight = findViewById(R.id.et_weight);
        etGraduateInstitution = findViewById(R.id.et_graduate_institution);
        etGraduateCourse = findViewById(R.id.et_graduate_course);
        etTertiaryInstitution = findViewById(R.id.et_tertiary_institution);
        etTertiaryCourse = findViewById(R.id.et_tertiary_course);
        etSecondaryInstitution = findViewById(R.id.et_secondary_institution);
        etPrimaryInstitution = findViewById(R.id.et_primary_institution);
        btnSubmit = findViewById(R.id.btn_submit);
        iconBack = findViewById(R.id.icon_back_job_seeker);

        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        // Back button
        iconBack.setOnClickListener(v -> finish());

        // Submit button saves temporarily in SharedPreferences
        btnSubmit.setOnClickListener(v -> saveJobApplication());

        loadJobApplicationDetails(); //load job application details/job seeker info
        loadUser(); //load user details

        // >>> ADDED: Load saved local inputs
        loadSavedFields();
    }

    // >>> ADDED: Method to load saved fields locally
    private void loadSavedFields() {
        etFullName.setText(sharedPreferences.getString("full_name_local", ""));
        etBirthDate.setText(sharedPreferences.getString("birth_date_local", ""));
        etBirthPlace.setText(sharedPreferences.getString("birth_place_local", ""));
        etSex.setText(sharedPreferences.getString("sex_local", ""));
        etCivilStatus.setText(sharedPreferences.getString("civil_status_local", ""));
        etHeight.setText(sharedPreferences.getString("height_local", ""));
        etWeight.setText(sharedPreferences.getString("weight_local", ""));
        etGraduateInstitution.setText(sharedPreferences.getString("graduate_institution_local", ""));
        etGraduateCourse.setText(sharedPreferences.getString("graduate_course_local", ""));
        etTertiaryInstitution.setText(sharedPreferences.getString("tertiary_institution_local", ""));
        etTertiaryCourse.setText(sharedPreferences.getString("tertiary_course_local", ""));
        etSecondaryInstitution.setText(sharedPreferences.getString("secondary_institution_local", ""));
        etPrimaryInstitution.setText(sharedPreferences.getString("primary_institution_local", ""));
    }

    private void saveJobApplication() {

        // >>> ADDED: Save inputs locally
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString("full_name_local", etFullName.getText().toString());
        editor.putString("birth_date_local", etBirthDate.getText().toString());
        editor.putString("birth_place_local", etBirthPlace.getText().toString());
        editor.putString("sex_local", etSex.getText().toString());
        editor.putString("civil_status_local", etCivilStatus.getText().toString());
        editor.putString("height_local", etHeight.getText().toString());
        editor.putString("weight_local", etWeight.getText().toString());
        editor.putString("graduate_institution_local", etGraduateInstitution.getText().toString());
        editor.putString("graduate_course_local", etGraduateCourse.getText().toString());
        editor.putString("tertiary_institution_local", etTertiaryInstitution.getText().toString());
        editor.putString("tertiary_course_local", etTertiaryCourse.getText().toString());
        editor.putString("secondary_institution_local", etSecondaryInstitution.getText().toString());
        editor.putString("primary_institution_local", etPrimaryInstitution.getText().toString());
        editor.apply();

        String fullName = etFullName.getText().toString().trim();
        String birthDate = etBirthDate.getText().toString().trim();
        String birthPlace = etBirthPlace.getText().toString().trim();
        String sex = etSex.getText().toString().trim();
        String civilStatus = etCivilStatus.getText().toString().trim();
        String height = etHeight.getText().toString().trim();
        String weight = etWeight.getText().toString().trim();
        String graduateInstitution = etGraduateInstitution.getText().toString().trim();
        String graduateCourse = etGraduateCourse.getText().toString().trim();
        String tertiaryInstitution = etTertiaryInstitution.getText().toString().trim();
        String tertiaryCourse = etTertiaryCourse.getText().toString().trim();
        String secondaryInstitution = etSecondaryInstitution.getText().toString().trim();
        String primaryInstitution = etPrimaryInstitution.getText().toString().trim();

        JobApplicationDetails jobDetails = new JobApplicationDetails(
                fullName,
                civilStatus,
                sex,
                birthPlace,
                birthDate,
                graduateInstitution,
                graduateCourse,
                tertiaryInstitution,
                tertiaryCourse,
                secondaryInstitution,
                primaryInstitution,
                height,
                weight
        );
        Log.e("API", "Deets: " + birthPlace);
        updateJobApplicationDetails(jobDetails, jobApplicationDetailsId);
    }

    private void loadJobApplicationDetails() {
        api.getJobApplicationDetailsByUserId(
                "*",
                "eq." + currentId
        ).enqueue(new Callback<List<JobApplicationDetails>>() {
            @Override
            public void onResponse(@NonNull Call<List<JobApplicationDetails>> call, @NonNull Response<List<JobApplicationDetails>> response) {
                if (response.isSuccessful()) {
                    List<JobApplicationDetails> resList = response.body();

                    assert resList != null;
                    for (JobApplicationDetails e : resList) {

                        if (e.getJobApplicationDetailsId() != null) {
                            jobApplicationDetailsId = e.getJobApplicationDetailsId();
                        }
                        if (e.getBirthplace() != null) {
                            etBirthPlace.setText(e.getBirthplace());
                        }
                        if (e.getHeight() != null) {
                            etHeight.setText(e.getHeight());
                        }
                        if (e.getWeight() != null) {
                            etWeight.setText(e.getWeight());
                        }
                        if (e.getGraduateInstitution() != null) {
                            etGraduateInstitution.setText(e.getGraduateInstitution());
                        }
                        if (e.getGraduateCourse() != null) {
                            etGraduateCourse.setText(e.getGraduateCourse());
                        }
                        if (e.getTertiaryInstitution() != null) {
                            etTertiaryInstitution.setText(e.getTertiaryInstitution());
                        }
                        if (e.getTertiaryCourse() != null) {
                            etTertiaryCourse.setText(e.getTertiaryCourse());
                        }
                        if (e.getSecondaryInstitution() != null) {
                            etSecondaryInstitution.setText(e.getSecondaryInstitution());
                        }
                        if (e.getPrimaryInstitution() != null) {
                            etPrimaryInstitution.setText(e.getPrimaryInstitution());
                        }

                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<JobApplicationDetails>> call, @NonNull Throwable t) {
                Log.e("API", "Failed: " + t.getMessage());
            }
        });
    }

    private void loadUser() {
        api.getUserByUserId(
                "*",
                "eq." + currentId
        ).enqueue(new Callback<List<User>>() {
            @Override
            public void onResponse(@NonNull Call<List<User>> call, @NonNull Response<List<User>> response) {
                if (response.isSuccessful()) {
                    List<User> resList = response.body();

                    assert resList != null;
                    for (User e : resList) {

                        String firstName = "";
                        String middleName = "";
                        String lastName = "";
                        String suffix = "";
                        String full_name = "";
                        if (e.getFName() != null) {
                            firstName = e.getFName();
                        }
                        if (e.getMName() != null) {
                            middleName = e.getMName();
                        }
                        if (e.getLName() != null) {
                            lastName = e.getLName();
                        }
                        if (e.getSuffix() != null) {
                            suffix = e.getSuffix();
                        }

                        full_name = firstName + " " + middleName + " " + lastName + " " + suffix;

                        etFullName.setText(full_name);

                        if (e.getBirthDate() != null) {
                            etBirthDate.setText(e.getBirthDate());
                        }
                        if (e.getSex() != null) {
                            etSex.setText(e.getSex());
                        }
                        if (e.getCivilStatus() != null) {
                            etCivilStatus.setText(e.getCivilStatus());
                        }

                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<User>> call, @NonNull Throwable t) {
                Log.e("API", "Failed: " + t.getMessage());
            }
        });
    }

    private void updateJobApplicationDetails(JobApplicationDetails jobApplicationDetails, Integer jobApplicationDetailsId) {

        String idFilter = "eq." + jobApplicationDetailsId;
        Log.d("API", "ID: " + idFilter);
        api.updateJobApplicationDetailsByJobApplicationId(idFilter, jobApplicationDetails).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(JobApplicationActivity.this, "Job Seeker Information Updated!", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(JobApplicationActivity.this, "Update failed: " + response.message(), Toast.LENGTH_SHORT).show();
                    Log.e("API", "Update failed: " + response.message());

                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                Toast.makeText(JobApplicationActivity.this, "Error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e("API", "Error: ", t);
            }
        });
    }
}
