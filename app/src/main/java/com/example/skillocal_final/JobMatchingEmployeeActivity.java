package com.example.skillocal_final;

import android.app.AlertDialog;
import android.content.Intent;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

    String firstName;
    String middleName;
    String lastName;
    String suffix;

    List<Establishment> establistmentList = new ArrayList<>();
    List<Industry> industryList = new ArrayList<>();

    // Local caches for user data
    List<WorkExperience> userWorkExperiences = new ArrayList<>();
    List<Eligibility> userEligibilities = new ArrayList<>();
    List<Training> userTrainings = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_job_matching_employee);

        currentId = getSharedPreferences("MyRole", MODE_PRIVATE)
                .getInt("userId", 0 );

        layoutJobs = findViewById(R.id.layout_matching_employee);
        btnRunMatching = findViewById(R.id.btnRunMatching);
        progressMatching = findViewById(R.id.progress_matching); // optional ProgressBar in layout

        // Setup back button
        ImageView iconBack = findViewById(R.id.icon_back_matching_employee);
        iconBack.setOnClickListener(v -> finish());

        // Load establishments and industries early so we can resolve names
        loadEstablishments(() ->
                loadIndustries(() ->
                        loadUser(() -> {
                            // user info loaded — enable matching button
                            btnRunMatching.setEnabled(true);
                        })
                )
        );

        // Run matching when button clicked
        btnRunMatching.setOnClickListener(v -> runMatchingForCurrentUser());
    }

    // -------------------------
    // UI: Add job card (modified to show score)
    // -------------------------
    private void addJobCard(JobVacancy job, String establishmentName, double score) {
        View card = LayoutInflater.from(this).inflate(R.layout.item_job_card, layoutJobs, false);

        TextView tvJobTitle = card.findViewById(R.id.tv_job_card_title);
        LinearLayout root = card.findViewById(R.id.job_card_root);
        LinearLayout details = card.findViewById(R.id.layout_job_details);
        TextView tvJobInfo = card.findViewById(R.id.tv_job_info);
        Button btnApply = card.findViewById(R.id.btn_apply_job);

        // Show score in title
        String jobTitle = job.getJob_title() + " at " + establishmentName + "  (Score: " + formatScore(score) + ")";
        String info = "Location: " + job.getLocation() +
                "\nEmployment Type: " + job.getEmployment_type() +
                "\nStatus: " + job.getStatus() +
                "\nRemarks: " + job.getRemarks();

        tvJobInfo.setText(info);
        tvJobTitle.setText(jobTitle);

        // Expand/Collapse details when clicking on card
        root.setOnClickListener(v -> {
            if (details.getVisibility() == View.GONE) {
                details.setVisibility(View.VISIBLE);
            } else {
                details.setVisibility(View.GONE);
            }
        });

        // Apply button (keeps existing behavior)
        btnApply.setOnClickListener(v -> showApplyConfirmation(job, establishmentName));

        layoutJobs.addView(card);
    }

    private String formatScore(double score) {
        if (Math.floor(score) == score) {
            return String.valueOf((int) score);
        } else {
            return String.format("%.1f", score);
        }
    }

    private void showApplyConfirmation(JobVacancy job, String establishmentName) {
        new AlertDialog.Builder(this)
                .setTitle("Confirm Application")
                .setMessage("Are you sure you want to apply for " + job.getJob_title() + " at " + establishmentName + "?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    applyForJob(job.getVacancy_id(), currentId, firstName, middleName, lastName, suffix);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // -------------------------
    // Load helper methods
    // -------------------------
    private void loadEstablishments(Runnable onComplete) {
        api.getEstablishmentByEstablishment("*")
                .enqueue(new Callback<List<Establishment>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<Establishment>> call, @NonNull Response<List<Establishment>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            establistmentList.clear();
                            establistmentList.addAll(response.body());
                            onComplete.run();
                        } else {
                            onComplete.run(); // continue anyway
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<Establishment>> call, @NonNull Throwable t) {
                        Log.e("API", "Failed (Est): " + t.getMessage());
                        onComplete.run();
                    }
                });
    }

    private void loadIndustries(Runnable onComplete) {
        // NOTE: make sure your ApiServiceWorker has a method to fetch industries.
        // If your method name is different, update the call accordingly.
        api.getIndustryByIndustry("*")
                .enqueue(new Callback<List<Industry>>() {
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
        api.getUserByUserId("*", "eq." + currentId)
                .enqueue(new Callback<List<User>>() {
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
    // Main: run matching for current user (triggered by button)
    // -------------------------
    private void runMatchingForCurrentUser() {
        layoutJobs.removeAllViews();

        // show progress
        if (progressMatching != null) progressMatching.setVisibility(View.VISIBLE);
        btnRunMatching.setEnabled(false);

        // Step 1: load user's WorkExperience, Eligibility, Trainings
        // NOTE: replace these API method names with the ones you have if they differ.
        Call<List<WorkExperience>> workCall = api.getAllWorkExperience("*"); // <-- adapt method name if needed
        Call<List<Eligibility>> eligCall = api.getAllEligibility("*");      // <-- adapt method name if needed
        Call<List<Training>> trainCall = api.getAllTrainings("*");          // <-- adapt method name if needed

        // We'll fetch them sequentially to keep code simple (you can parallelize if preferred)
        workCall.enqueue(new Callback<List<WorkExperience>>() {
            @Override
            public void onResponse(@NonNull Call<List<WorkExperience>> call, @NonNull Response<List<WorkExperience>> response) {
                userWorkExperiences.clear();
                if (response.isSuccessful() && response.body() != null) {
                    // filter only rows for current user
                    for (WorkExperience w : response.body()) {
                        if (w.getUser_id() != null && Objects.equals(w.getUser_id(), currentId)) {
                            userWorkExperiences.add(w);
                        }
                    }
                }
                // Next: eligibility
                eligCall.enqueue(new Callback<List<Eligibility>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<Eligibility>> call, @NonNull Response<List<Eligibility>> response) {
                        userEligibilities.clear();
                        if (response.isSuccessful() && response.body() != null) {
                            for (Eligibility el : response.body()) {
                                if (el.getUser_id() != null && Objects.equals(el.getUser_id(), currentId)) {
                                    userEligibilities.add(el);
                                }
                            }
                        }
                        // Next: trainings
                        trainCall.enqueue(new Callback<List<Training>>() {
                            @Override
                            public void onResponse(@NonNull Call<List<Training>> call, @NonNull Response<List<Training>> response) {
                                userTrainings.clear();
                                if (response.isSuccessful() && response.body() != null) {
                                    for (Training tr : response.body()) {
                                        if (tr.getUser_id() != null && Objects.equals(tr.getUser_id(), currentId)) {
                                            userTrainings.add(tr);
                                        }
                                    }
                                }
                                // All user data loaded -> fetch active vacancies and match
                                fetchActiveVacanciesAndMatch();
                            }

                            @Override
                            public void onFailure(@NonNull Call<List<Training>> call, @NonNull Throwable t) {
                                Log.e("API", "Failed (Train): " + t.getMessage());
                                // proceed anyway
                                fetchActiveVacanciesAndMatch();
                            }
                        });
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<Eligibility>> call, @NonNull Throwable t) {
                        Log.e("API", "Failed (Elig): " + t.getMessage());
                        // still try trainings then match
                        trainCall.enqueue(new Callback<List<Training>>() {
                            @Override
                            public void onResponse(@NonNull Call<List<Training>> call, @NonNull Response<List<Training>> response) {
                                userTrainings.clear();
                                if (response.isSuccessful() && response.body() != null) {
                                    for (Training tr : response.body()) {
                                        if (tr.getUser_id() != null && Objects.equals(tr.getUser_id(), currentId)) {
                                            userTrainings.add(tr);
                                        }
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
                });
            }

            @Override
            public void onFailure(@NonNull Call<List<WorkExperience>> call, @NonNull Throwable t) {
                Log.e("API", "Failed (WorkExp): " + t.getMessage());
                // try continue with empty lists
                eligCall.enqueue(new Callback<List<Eligibility>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<Eligibility>> call, @NonNull Response<List<Eligibility>> response) {
                        userEligibilities.clear();
                        if (response.isSuccessful() && response.body() != null) {
                            for (Eligibility el : response.body()) {
                                if (el.getUser_id() != null && Objects.equals(el.getUser_id(), currentId)) {
                                    userEligibilities.add(el);
                                }
                            }
                        }
                        trainCall.enqueue(new Callback<List<Training>>() {
                            @Override
                            public void onResponse(@NonNull Call<List<Training>> call, @NonNull Response<List<Training>> response) {
                                userTrainings.clear();
                                if (response.isSuccessful() && response.body() != null) {
                                    for (Training tr : response.body()) {
                                        if (tr.getUser_id() != null && Objects.equals(tr.getUser_id(), currentId)) {
                                            userTrainings.add(tr);
                                        }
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

                    @Override
                    public void onFailure(@NonNull Call<List<Eligibility>> call, @NonNull Throwable t) {
                        Log.e("API", "Failed (Elig): " + t.getMessage());
                        fetchActiveVacanciesAndMatch();
                    }
                });
            }
        });
    }

    // -------------------------
    // Fetch active vacancies, then match
    // -------------------------
    private void fetchActiveVacanciesAndMatch() {
        // Assumes your api.getAllJobVacancy takes (select, filter, order) as in the original code.
        // We'll pass filter "eq.Active" so only Active statuses are returned.
        api.getAllJobVacancy("*", "eq.Active", "vacancy_id.asc")
                .enqueue(new Callback<List<JobVacancy>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<JobVacancy>> call, @NonNull Response<List<JobVacancy>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            List<JobVacancy> vacancies = response.body();

                            // For each vacancy, resolve establishmentName and industryName and compute score
                            List<MatchResult> matchesToShow = new ArrayList<>();

                            for (JobVacancy v : vacancies) {
                                // find establishment name
                                Establishment foundEst = establistmentList.stream()
                                        .filter(u -> Objects.equals(u.getEstablishment_id(), v.getEstablishment_id()))
                                        .findFirst()
                                        .orElse(null);
                                String estabName = (foundEst != null) ? foundEst.getEstablishmentName() : "";

                                // find industry name
                                Industry foundInd = industryList.stream()
                                        .filter(u -> Objects.equals(u.getIndustry_id(), v.getIndustry_id()))
                                        .findFirst()
                                        .orElse(null);
                                String industryName = (foundInd != null) ? foundInd.getIndustry_name() : "";

                                // Build search terms
                                List<String> terms = new ArrayList<>();
                                if (v.getRemarks() != null) terms.add(v.getRemarks());
                                if (estabName != null && !estabName.isEmpty()) terms.add(estabName);
                                if (industryName != null && !industryName.isEmpty()) terms.add(industryName);
                                if (v.getJob_title() != null) terms.add(v.getJob_title());

                                // compute points for current user only
                                double totalPoints = computePointsForUser(terms);

                                // only include >= 1
                                if (totalPoints >= 1.0) {
                                    matchesToShow.add(new MatchResult(v, estabName, totalPoints));
                                }
                            }

                            // Sort descending by points
                            matchesToShow.sort((a, b) -> Double.compare(b.points, a.points));

                            // Display results (only jobs where user has >=1 point)
                            layoutJobs.removeAllViews();
                            if (matchesToShow.isEmpty()) {
                                // No matches — show message on screen
                                TextView tv = new TextView(JobMatchingEmployeeActivity.this);
                                tv.setText("No matched jobs found for your profile.");
                                layoutJobs.addView(tv);
                            } else {
                                for (MatchResult mr : matchesToShow) {
                                    addJobCard(mr.job, mr.establishmentName, mr.points);
                                }
                            }

                        } else {
                            Log.e("API", "Failed to fetch vacancies: " + response.errorBody());
                            Toast.makeText(JobMatchingEmployeeActivity.this,
                                    "Failed to fetch vacancies for matching.", Toast.LENGTH_SHORT).show();
                        }

                        // hide progress and re-enable button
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
    // Compute points for current user based on loaded user data lists
    // -------------------------
    private double computePointsForUser(List<String> vacancyTerms) {
        double total = 0.0;

        // weights (match your JS version)
        double workWeight = 2.0;
        double trainingWeight = 1.5;
        double eligibilityWeight = 1.0;

        // WorkExperience: position, address, company
        for (WorkExperience w : userWorkExperiences) {
            double score = 0.0;
            score += scoreField(w.getPosition(), vacancyTerms) * workWeight;
            score += scoreField(w.getAddress(), vacancyTerms) * workWeight;
            score += scoreField(w.getCompany(), vacancyTerms) * workWeight;
            total += score;
        }

        // Eligibility: name
        for (Eligibility e : userEligibilities) {
            total += scoreField(e.getName(), vacancyTerms) * eligibilityWeight;
        }

        // Trainings: name, skills_acquired
        for (Training t : userTrainings) {
            double score = 0.0;
            score += scoreField(t.getName(), vacancyTerms) * trainingWeight;
            score += scoreField(t.getSkills_acquired(), vacancyTerms) * trainingWeight;
            total += score;
        }

        return total;
    }

    // Score a single field against a list of terms.
    // Returns number of matches (1 per match), JS logic: exact match or contains -> 1
    private int scoreField(String fieldValue, List<String> terms) {
        if (fieldValue == null || fieldValue.trim().isEmpty()) return 0;

        int points = 0;
        String lowerField = fieldValue.toLowerCase();

        for (String t : terms) {
            if (t == null || t.trim().isEmpty()) continue;
            String term = t.toLowerCase();

            if (lowerField.equals(term)) {
                points += 1; // exact match
            } else if (lowerField.contains(term)) {
                points += 1; // partial match
            }
            // NOTE: the JS version awarded same +1 for exact and contains — we follow same.
        }

        return points;
    }

    // -------------------------
    // Helper classes & models used locally
    // (If you already have these POJOs, keep using yours instead.)
    // -------------------------
    private static class MatchResult {
        JobVacancy job;
        String establishmentName;
        double points;

        MatchResult(JobVacancy j, String e, double p) {
            job = j;
            establishmentName = e;
            points = p;
        }
    }

    // -------------------------
    // Existing apply / insert functions (unchanged)
    // -------------------------
    private void applyForJob(Integer vacancyId, Integer userId, String firstName, String middleName, String lastName, String suffix) {
        Log.e("API", "SELECTED JOB: " + userId + "/" + vacancyId);
        api.getJobApplicationDuplicates("*",
                        "eq." + userId,
                        "eq." + vacancyId)
                .enqueue(new Callback<List<JobApplicationInterfaceWorker>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<JobApplicationInterfaceWorker>> call,
                                           @NonNull Response<List<JobApplicationInterfaceWorker>> response) {

                        if (response.isSuccessful()) {
                            List<JobApplicationInterfaceWorker> resList = response.body();

                            if (resList == null || resList.isEmpty()) {
                                JobApplicationInterfaceWorker application = new JobApplicationInterfaceWorker(
                                        userId, vacancyId, firstName, middleName, lastName, suffix
                                );
                                insertApplication(application);
                            } else {
                                Toast.makeText(JobMatchingEmployeeActivity.this,
                                        "You already applied for this.", Toast.LENGTH_SHORT).show();
                            }

                        } else {
                            Log.e("API", "Response not successful: " + response.errorBody());
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<List<JobApplicationInterfaceWorker>> call,
                                          @NonNull Throwable t) {
                        Log.e("API", "Failed: " + t.getMessage());
                    }
                });
    }

    private void insertApplication(JobApplicationInterfaceWorker application) {
        api.insertJobApplication(application)
                .enqueue(new Callback<List<JobApplicationInterfaceWorker>>() {

                    @Override
                    public void onResponse(Call<List<JobApplicationInterfaceWorker>> call,
                                           Response<List<JobApplicationInterfaceWorker>> response) {

                        if (response.isSuccessful() && response.body() != null) {
                            Toast.makeText(JobMatchingEmployeeActivity.this,
                                    "Job Application Successfully Sent!",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            Log.e("API", "Insert failed: " + response.code());
                            Log.e("API", "Error body: " + response.errorBody());
                        }
                    }

                    @Override
                    public void onFailure(Call<List<JobApplicationInterfaceWorker>> call, Throwable t) {
                        Log.e("API", "Network error: " + t.getMessage());
                    }
                });
    }
}
