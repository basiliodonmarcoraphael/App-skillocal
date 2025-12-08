package com.example.skillocal_final;

import android.app.AlertDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class JobMatchingEmployeeActivity extends AppCompatActivity {

    ApiServiceWorker api = ApiInstance.getApiWorker();
    private LinearLayout layoutJobs;
    private Button btnRunMatching;
    private ProgressBar progressMatching;

    private int currentId;
    String firstName, middleName, lastName, suffix;

    List<Establishment> establistmentList = new ArrayList<>();
    List<Industry> industryList = new ArrayList<>();
    List<WorkExperience> userWorkExperiences = new ArrayList<>();
    List<Eligibility> userEligibilities = new ArrayList<>();
    List<Training> userTrainings = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_job_matching_employee);

        currentId = getSharedPreferences("MyRole", MODE_PRIVATE).getInt("userId", 0);

        layoutJobs = findViewById(R.id.layout_matching_employee);
        btnRunMatching = findViewById(R.id.btnRunMatching);
        progressMatching = findViewById(R.id.progressMatching);

        ImageView iconBack = findViewById(R.id.icon_back_matching_employee);
        iconBack.setOnClickListener(v -> finish());

        loadEstablishments(() ->
                loadIndustries(() ->
                        loadUser(() -> btnRunMatching.setEnabled(true))
                )
        );

        btnRunMatching.setOnClickListener(v -> runMatchingForCurrentUser());
    }

    // -------------------------
    // Load helpers
    // -------------------------
    private void loadEstablishments(Runnable onComplete) {
        api.getEstablishmentByEstablishment("*").enqueue(new Callback<List<Establishment>>() {
            @Override
            public void onResponse(@NonNull Call<List<Establishment>> call, @NonNull Response<List<Establishment>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    establistmentList.clear();
                    establistmentList.addAll(response.body());
                }
                onComplete.run();
            }

            @Override
            public void onFailure(@NonNull Call<List<Establishment>> call, @NonNull Throwable t) {
                Log.e("API", "Failed (Est): " + t.getMessage());
                onComplete.run();
            }
        });
    }

    private void loadIndustries(Runnable onComplete) {
        api.getAllIndustry("*").enqueue(new Callback<List<Industry>>() {
            @Override
            public void onResponse(@NonNull Call<List<Industry>> call, @NonNull Response<List<Industry>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    industryList.clear();
                    industryList.addAll(response.body());
                }
                onComplete.run();
            }

            @Override
            public void onFailure(@NonNull Call<List<Industry>> call, @NonNull Throwable t) {
                Log.e("API", "Failed (Industry): " + t.getMessage());
                onComplete.run();
            }
        });
    }

    private void loadUser(Runnable onComplete) {
        api.getUserByUserId("*", "eq." + currentId).enqueue(new Callback<List<User>>() {
            @Override
            public void onResponse(@NonNull Call<List<User>> call, @NonNull Response<List<User>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    for (User e : response.body()) {
                        if (e.getFName() != null) firstName = e.getFName();
                        if (e.getMName() != null) middleName = e.getMName();
                        if (e.getLName() != null) lastName = e.getLName();
                        if (e.getSuffix() != null) suffix = e.getSuffix();
                    }
                }
                onComplete.run();
            }

            @Override
            public void onFailure(@NonNull Call<List<User>> call, @NonNull Throwable t) {
                Log.e("API", "Failed (User): " + t.getMessage());
                onComplete.run();
            }
        });
    }

    // -------------------------
    // Run matching
    // -------------------------
    private void runMatchingForCurrentUser() {
        layoutJobs.removeAllViews();
        if (progressMatching != null) progressMatching.setVisibility(View.VISIBLE);
        btnRunMatching.setEnabled(false);

        Call<List<WorkExperience>> workCall = api.getAllWorkExperience("*");
        Call<List<Eligibility>> eligCall = api.getAllEligibility("*");
        Call<List<Training>> trainCall = api.getAllTraining("*");

        workCall.enqueue(new Callback<List<WorkExperience>>() {
            @Override
            public void onResponse(@NonNull Call<List<WorkExperience>> call, @NonNull Response<List<WorkExperience>> response) {
                userWorkExperiences.clear();
                if (response.isSuccessful() && response.body() != null) {
                    for (WorkExperience w : response.body()) {
                        if (Objects.equals(w.getUserId(), currentId)) userWorkExperiences.add(w);
                    }
                }
                fetchEligibilitiesThenTrainings(eligCall, trainCall);
            }

            @Override
            public void onFailure(@NonNull Call<List<WorkExperience>> call, @NonNull Throwable t) {
                Log.e("API", "Failed (WorkExp): " + t.getMessage());
                fetchEligibilitiesThenTrainings(eligCall, trainCall);
            }
        });
    }

    private void fetchEligibilitiesThenTrainings(Call<List<Eligibility>> eligCall, Call<List<Training>> trainCall) {
        eligCall.enqueue(new Callback<List<Eligibility>>() {
            @Override
            public void onResponse(@NonNull Call<List<Eligibility>> call, @NonNull Response<List<Eligibility>> response) {
                userEligibilities.clear();
                if (response.isSuccessful() && response.body() != null) {
                    for (Eligibility e : response.body()) {
                        if (e.getUserId() != null && Objects.equals(e.getUserId(), currentId)) userEligibilities.add(e);
                    }
                }
                fetchTrainings(trainCall);
            }

            @Override
            public void onFailure(@NonNull Call<List<Eligibility>> call, @NonNull Throwable t) {
                Log.e("API", "Failed (Elig): " + t.getMessage());
                fetchTrainings(trainCall);
            }
        });
    }

    private void fetchTrainings(Call<List<Training>> trainCall) {
        trainCall.enqueue(new Callback<List<Training>>() {
            @Override
            public void onResponse(@NonNull Call<List<Training>> call, @NonNull Response<List<Training>> response) {
                userTrainings.clear();
                if (response.isSuccessful() && response.body() != null) {
                    for (Training t : response.body()) {
                        if (t.getUserId() != null && Objects.equals(t.getUserId(), currentId)) userTrainings.add(t);
                    }
                }
                fetchActiveVacanciesAndMatch();
            }

            @Override
            public void onFailure(@NonNull Call<List<Training>> call, @NonNull Throwable t) {
                Log.e("API", "Failed (Train): " + t.getMessage());
                fetchActiveVacanciesAndMatch();
            }
        });
    }

    // -------------------------
    // Fetch vacancies and compute percentage
    // -------------------------
    private void fetchActiveVacanciesAndMatch() {
        api.getAllJobVacancy("*", "eq.Active", "vacancy_id.asc").enqueue(new Callback<List<JobVacancy>>() {
            @Override
            public void onResponse(@NonNull Call<List<JobVacancy>> call, @NonNull Response<List<JobVacancy>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<JobVacancy> vacancies = response.body();
                    layoutJobs.removeAllViews();

                    List<JobMatchResult> matches = new ArrayList<>();
                    for (JobVacancy v : vacancies) {
                        Establishment est = establistmentList.stream()
                                .filter(u -> Objects.equals(u.getEstablishment_id(), v.getEstablishment_id()))
                                .findFirst().orElse(null);
                        String estabName = (est != null) ? est.getEstablishmentName() : "";

                        double percentage = computeMatchPercentage(v);
                        if (percentage >= 1.0) matches.add(new JobMatchResult(v, estabName, percentage));
                    }

                    matches.sort((a, b) -> Double.compare(b.percentage, a.percentage));

                    if (matches.isEmpty()) {
                        TextView tv = new TextView(JobMatchingEmployeeActivity.this);
                        tv.setText("No matched jobs found for your profile.");
                        layoutJobs.addView(tv);
                    } else {
                        for (JobMatchResult mr : matches) addJobCard(mr.job, mr.establishmentName, mr.percentage);
                    }
                } else {
                    Log.e("API", "Failed to fetch vacancies: " + response.errorBody());
                    Toast.makeText(JobMatchingEmployeeActivity.this,
                            "Failed to fetch vacancies for matching.", Toast.LENGTH_SHORT).show();
                }
                if (progressMatching != null) progressMatching.setVisibility(View.GONE);
                btnRunMatching.setEnabled(true);
            }

            @Override
            public void onFailure(@NonNull Call<List<JobVacancy>> call, @NonNull Throwable t) {
                Log.e("API", "Failed (Vacancies): " + t.getMessage());
                if (progressMatching != null) progressMatching.setVisibility(View.GONE);
                btnRunMatching.setEnabled(true);
                Toast.makeText(JobMatchingEmployeeActivity.this,
                        "Network error while fetching vacancies.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // -------------------------
    // Compute match percentage based on word matches
    // -------------------------
    private double computeMatchPercentage(JobVacancy job) {

        // ---------------------------
        // STEP 1: Build vacancyWords
        // ---------------------------
        List<String> vacancyWords = new ArrayList<>();

        if (job.getJob_title() != null) {
            for (String w : job.getJob_title().toLowerCase(Locale.getDefault()).split("\\s+")) {
                if (!w.isEmpty()) vacancyWords.add(w);
            }
        }

        if (job.getRemarks() != null) {
            for (String w : job.getRemarks().toLowerCase(Locale.getDefault()).split("\\s+")) {
                if (!w.isEmpty()) vacancyWords.add(w);
            }
        }

        Establishment est = establistmentList.stream()
                .filter(e -> Objects.equals(e.getEstablishment_id(), job.getEstablishment_id()))
                .findFirst().orElse(null);

        if (est != null && est.getEstablishmentName() != null) {
            for (String w : est.getEstablishmentName().toLowerCase(Locale.getDefault()).split("\\s+")) {
                if (!w.isEmpty()) vacancyWords.add(w);
            }
        }

        Industry ind = industryList.stream()
                .filter(x -> Objects.equals(x.getIndustry_id(), job.getIndustry_id()))
                .findFirst().orElse(null);

        if (ind != null && ind.getIndustry_name() != null) {
            for (String w : ind.getIndustry_name().toLowerCase(Locale.getDefault()).split("\\s+")) {
                if (!w.isEmpty()) vacancyWords.add(w);
            }
        }

        if (vacancyWords.isEmpty()) return 0.0;


        // ---------------------------
        // STEP 2: Build applicantCombinedText (same as employer)
        // ---------------------------
        StringBuilder combinedSB = new StringBuilder();

        for (WorkExperience w : userWorkExperiences) {
            if (w.getPosition() != null) combinedSB.append(" ").append(w.getPosition());
            if (w.getCompany() != null) combinedSB.append(" ").append(w.getCompany());
            if (w.getAddress() != null) combinedSB.append(" ").append(w.getAddress());
        }

        for (Eligibility e : userEligibilities) {
            if (e.getName() != null) combinedSB.append(" ").append(e.getName());
        }

        for (Training t : userTrainings) {
            if (t.getName() != null) combinedSB.append(" ").append(t.getName());
            if (t.getSkillsAcquired() != null) combinedSB.append(" ").append(t.getSkillsAcquired());
        }

        String applicantCombined = combinedSB.toString().toLowerCase(Locale.getDefault());


        // ---------------------------
        // STEP 3: Count matches (contains)
        // ---------------------------
        int matched = 0;

        for (String vw : vacancyWords) {
            if (applicantCombined.contains(vw)) matched++;
        }


        // ---------------------------
        // STEP 4: Compute percentage
        // ---------------------------
        return (matched / (double) vacancyWords.size()) * 100.0;
    }


    // -------------------------
    // UI: Job card
    // -------------------------
    private void addJobCard(JobVacancy job, String establishmentName, double percentage) {
        View card = LayoutInflater.from(this).inflate(R.layout.item_job_card, layoutJobs, false);

        TextView tvJobTitle = card.findViewById(R.id.tv_job_card_title);
        LinearLayout root = card.findViewById(R.id.job_card_root);
        LinearLayout details = card.findViewById(R.id.layout_job_details);
        TextView tvJobInfo = card.findViewById(R.id.tv_job_info);
        Button btnApply = card.findViewById(R.id.btn_apply_job);

        String percentText = String.format("%.2f%%", percentage);
        tvJobTitle.setText(job.getJob_title() + " at " + establishmentName + " (" + percentText + ")");

        if (percentage >= 75)
            tvJobTitle.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        else if (percentage >= 40)
            tvJobTitle.setTextColor(getResources().getColor(android.R.color.holo_orange_dark));
        else
            tvJobTitle.setTextColor(getResources().getColor(android.R.color.holo_red_dark));

        String info = "Location: " + job.getLocation() +
                "\nEmployment Type: " + job.getEmployment_type() +
                "\nStatus: " + job.getStatus() +
                "\nRemarks: " + job.getRemarks();
        tvJobInfo.setText(info);

        root.setOnClickListener(v -> details.setVisibility(details.getVisibility() == View.GONE ? View.VISIBLE : View.GONE));
        btnApply.setOnClickListener(v -> showApplyConfirmation(job, establishmentName));

        layoutJobs.addView(card);
    }

    private void showApplyConfirmation(JobVacancy job, String establishmentName) {
        new AlertDialog.Builder(this)
                .setTitle("Confirm Application")
                .setMessage("Are you sure you want to apply for " + job.getJob_title() + " at " + establishmentName + "?")
                .setPositiveButton("Yes", (dialog, which) -> applyForJob(
                        job.getVacancy_id(), currentId, firstName, middleName, lastName, suffix))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // -------------------------
    // Apply logic
    // -------------------------
    private void applyForJob(Integer vacancyId, Integer userId, String firstName, String middleName, String lastName, String suffix) {
        api.getJobApplicationDuplicates("*", "eq." + userId, "eq." + vacancyId)
                .enqueue(new Callback<List<JobApplicationInterfaceWorker>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<JobApplicationInterfaceWorker>> call,
                                           @NonNull Response<List<JobApplicationInterfaceWorker>> response) {
                        if (response.isSuccessful()) {
                            List<JobApplicationInterfaceWorker> resList = response.body();
                            if (resList == null || resList.isEmpty()) {
                                insertApplication(new JobApplicationInterfaceWorker(userId, vacancyId, firstName, middleName, lastName, suffix));
                            } else {
                                Toast.makeText(JobMatchingEmployeeActivity.this, "You already applied for this.", Toast.LENGTH_SHORT).show();
                            }
                        } else Log.e("API", "Response not successful: " + response.errorBody());
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<JobApplicationInterfaceWorker>> call, @NonNull Throwable t) {
                        Log.e("API", "Failed: " + t.getMessage());
                    }
                });
    }

    private void insertApplication(JobApplicationInterfaceWorker application) {
        api.insertJobApplication(application).enqueue(new Callback<List<JobApplicationInterfaceWorker>>() {
            @Override
            public void onResponse(Call<List<JobApplicationInterfaceWorker>> call,
                                   Response<List<JobApplicationInterfaceWorker>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Toast.makeText(JobMatchingEmployeeActivity.this, "Job Application Successfully Sent!", Toast.LENGTH_SHORT).show();
                } else {
                    Log.e("API", "Insert failed: " + response.code() + " | " + response.errorBody());
                }
            }

            @Override
            public void onFailure(Call<List<JobApplicationInterfaceWorker>> call, Throwable t) {
                Log.e("API", "Network error: " + t.getMessage());
            }
        });
    }

    // -------------------------
    // Helper class for matches
    // -------------------------
    private static class JobMatchResult {
        JobVacancy job;
        String establishmentName;
        double percentage;

        JobMatchResult(JobVacancy j, String e, double p) {
            job = j;
            establishmentName = e;
            percentage = p;
        }
    }
}
