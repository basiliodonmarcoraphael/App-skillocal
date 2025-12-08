package com.example.skillocal_final;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Response;

public class JobMatchingEmployerActivity extends AppCompatActivity {

    private LinearLayout layoutContainer;  // layout_employer from XML
    private EditText searchBar;
    ApiServiceJobVacancy apiJobVacancy = ApiInstance.getApiJobVacancy();
    ApiService apiExt = ApiInstance.getApi(); // for establishments, industries, etc
    ApiServiceWorker apiWorker = ApiInstance.getApiWorker(); // worker-related tables
    private Integer currentId;

    // UI controls
    private Button btnRunMatching;
    private ProgressBar progressMatching;

    // background executor
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private static final String TAG = "JobMatchActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_job_matching_employer);

        currentId = getSharedPreferences("MyRole", MODE_PRIVATE)
                .getInt("userId", 0);

        // Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar_employer);
        setSupportActionBar(toolbar);

        // Back button
        findViewById(R.id.icon_back_employer).setOnClickListener(v -> finish());

        // Initialize search + list container
        searchBar = findViewById(R.id.et_search_employer);
        layoutContainer = findViewById(R.id.layout_employer);

        // Run matching UI
        btnRunMatching = findViewById(R.id.btnRunMatching);
        progressMatching = findViewById(R.id.progressMatching);

        btnRunMatching.setOnClickListener(v -> startMatchingAllVacancies());

        // Keep existing behavior: load employer's vacancies list in UI (not matching)
//        getAllJobVacancy(this);

        // Search listener filters layoutContainer children (existing)
        searchBar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterList(s.toString());
            }
        });
    }

    // --------------------------------------------------------------------
    // Filter list based on search text (keeps your previous logic)
    private void filterList(String query) {
        query = query.toLowerCase(Locale.getDefault());

        for (int i = 0; i < layoutContainer.getChildCount(); i++) {
            View child = layoutContainer.getChildAt(i);
            if (child instanceof TextView) {
                TextView item = (TextView) child;
                if (item.getText().toString().toLowerCase(Locale.getDefault()).contains(query)) {
                    item.setVisibility(View.VISIBLE);
                } else {
                    item.setVisibility(View.GONE);
                }
            } else {
                // If it's a complex card (LinearLayout with TextViews), handle generically
                String combinedText = "";
                if (child instanceof LinearLayout) {
                    LinearLayout ll = (LinearLayout) child;
                    for (int j = 0; j < ll.getChildCount(); j++) {
                        View gc = ll.getChildAt(j);
                        if (gc instanceof TextView) combinedText += ((TextView) gc).getText().toString() + " ";
                    }
                }
                boolean show = combinedText.toLowerCase(Locale.getDefault()).contains(query);
                child.setVisibility(show ? View.VISIBLE : View.GONE);
            }
        }
    }

    // --------------------------------------------------------------------
    // Load vacancies for current employer (keeps your UI sample loader)
    private void getAllJobVacancy(Context cont){
        apiJobVacancy.getAllJobVacancyByUserId("*", "eq." + currentId, "vacancy_id.asc")
                .enqueue(new retrofit2.Callback<List<JobVacancy>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<JobVacancy>> call, @NonNull retrofit2.Response<List<JobVacancy>> response) {
                        if (response.isSuccessful()) {
                            List<JobVacancy> resList = response.body();
                            assert resList != null;
                            layoutContainer.removeAllViews();
                            for (JobVacancy e : resList) {
                                TextView tv = new TextView(cont);
                                tv.setText(e.getJob_title());
                                tv.setTextSize(16);
                                tv.setPadding(20, 20, 20, 20);
                                tv.setBackgroundColor(0xFFFFFFFF);
                                tv.setElevation(4);

                                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.MATCH_PARENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT
                                );
                                params.setMargins(0, 10, 0, 10);
                                tv.setLayoutParams(params);

                                layoutContainer.addView(tv);
                            }
                        } else {
                            Log.e(TAG, "getAllJobVacancy: not successful " + response.code());
                        }
                    }
                    @Override
                    public void onFailure(@NonNull Call<List<JobVacancy>> call, @NonNull Throwable t) {
                        Log.e(TAG, "getAllJobVacancy Failed: " + t.getMessage());
                    }
                });
    }

    // --------------------------------------------------------------------
    // Trigger: run matching for ALL vacancies (your choice)
    private void startMatchingAllVacancies() {
        btnRunMatching.setEnabled(false);
        progressMatching.setVisibility(View.VISIBLE);
        layoutContainer.removeAllViews(); // clear before showing results

        executor.submit(() -> {
            try {
                // 1) Fetch all active vacancies (All Vacancies across system)
                Call<List<JobVacancy>> vacCall = apiWorker.getAllJobVacancyByUserId("*", "eq."+ String.valueOf(currentId),"eq.Active", "vacancy_id.asc");
                Response<List<JobVacancy>> vacResp = vacCall.execute();

                if (!vacResp.isSuccessful() || vacResp.body() == null) {
                    runOnUiThread(() -> {
                        Toast.makeText(this, "Failed to fetch vacancies", Toast.LENGTH_LONG).show();
                        btnRunMatching.setEnabled(true);
                        progressMatching.setVisibility(View.GONE);
                    });
                    return;
                }

                List<JobVacancy> vacancies = vacResp.body();

                // Preload full tables to avoid repeated calls per vacancy (matches your JS approach)
                List<WorkExperience> allWorkExp = fetchAllWorkExperience();
                List<Eligibility> allElig = fetchAllEligibility();
                List<Training> allTrainings = fetchAllTraining();
                List<Industry> allIndustry = fetchAllIndustry();

                // Build a map of userId -> aggregated applicant text (from preloaded tables) once per vacancy loop
                // We'll rebuild per vacancy because matching is per vacancy words, but the aggregation of applicant text can be reused.
                // Collect set of userIds that appear in any of the worker tables
                Set<Integer> allUserIdsSet = new HashSet<>();
                if (allWorkExp != null) {
                    for (WorkExperience w : allWorkExp) if (w != null) allUserIdsSet.add(w.getUserId());
                }
                if (allElig != null) {
                    for (Eligibility e : allElig) if (e != null && e.getUserId() != null) allUserIdsSet.add(e.getUserId());
                }
                if (allTrainings != null) {
                    for (Training t : allTrainings) if (t != null && t.getUserId() != null) allUserIdsSet.add(t.getUserId());
                }

                // Pre-aggregate applicant texts (userId -> combined lowercase string)
                Map<Integer, String> applicantCombinedText = new HashMap<>();
                for (Integer uid : allUserIdsSet) applicantCombinedText.put(uid, "");

                if (allWorkExp != null) {
                    for (WorkExperience w : allWorkExp) {
                        if (w == null ) continue;
                        Integer uid = w.getUserId();
                        String prev = applicantCombinedText.getOrDefault(uid, "");
                        StringBuilder sb = new StringBuilder(prev);
                        if (w.getPosition() != null) sb.append(" ").append(w.getPosition());
                        if (w.getCompany() != null) sb.append(" ").append(w.getCompany());
                        if (w.getAddress() != null) sb.append(" ").append(w.getAddress());
                        applicantCombinedText.put(uid, sb.toString().toLowerCase(Locale.getDefault()));
                    }
                }

                if (allElig != null) {
                    for (Eligibility el : allElig) {
                        if (el == null || el.getUserId() == null) continue;
                        Integer uid = el.getUserId();
                        String prev = applicantCombinedText.getOrDefault(uid, "");
                        StringBuilder sb = new StringBuilder(prev);
                        if (el.getName() != null) sb.append(" ").append(el.getName());
                        applicantCombinedText.put(uid, sb.toString().toLowerCase(Locale.getDefault()));
                    }
                }

                if (allTrainings != null) {
                    for (Training tr : allTrainings) {
                        if (tr == null || tr.getUserId() == null) continue;
                        Integer uid = tr.getUserId();
                        String prev = applicantCombinedText.getOrDefault(uid, "");
                        StringBuilder sb = new StringBuilder(prev);
                        if (tr.getName() != null) sb.append(" ").append(tr.getName());
                        if (tr.getSkillsAcquired() != null) sb.append(" ").append(tr.getSkillsAcquired());
                        applicantCombinedText.put(uid, sb.toString().toLowerCase(Locale.getDefault()));
                    }
                }

                // For each vacancy compute top3 using percentage scoring (Option A + Option 2)
                for (JobVacancy vac : vacancies) {
                    int vacancyId = vac.getVacancy_id();
                    String jobTitle = vac.getJob_title();
                    String remarks = vac.getRemarks();
                    int establishmentId = vac.getEstablishment_id();
                    Integer industryId = vac.getIndustry_id();
                    String status = vac.getStatus();

                    // find industry name using preloaded list
                    String industryName = "";
                    if (industryId != null && allIndustry != null) {
                        for (Industry ind : allIndustry) {
                            if (ind != null && ind.getIndustry_id() == industryId) {
                                industryName = ind.getIndustry_name();
                                break;
                            }
                        }
                    }

                    // fetch establishment name by id (single call)
                    String establishmentName = "";
                    try {
                        Call<List<Establishment>> estCall = apiWorker.getEstablishmentByEstablishmentId("*", "eq." + establishmentId);
                        Response<List<Establishment>> estResp = estCall.execute();
                        if (estResp.isSuccessful() && estResp.body() != null && !estResp.body().isEmpty()) {
                            establishmentName = estResp.body().get(0).getEstablishmentName();
                        }
                    } catch (IOException e) {
                        Log.e(TAG, "Establishment fetch failed: " + e.getMessage());
                    }

                    // Build vacancy word list (Option A: count ALL individual words)
                    List<String> vacancyWords = new ArrayList<>();
                    if (remarks != null && !remarks.trim().isEmpty()) {
                        for (String w : remarks.trim().toLowerCase(Locale.getDefault()).split("\\s+")) {
                            if (!w.isEmpty()) vacancyWords.add(w);
                        }
                    }
                    if (establishmentName != null && !establishmentName.trim().isEmpty()) {
                        for (String w : establishmentName.trim().toLowerCase(Locale.getDefault()).split("\\s+")) {
                            if (!w.isEmpty()) vacancyWords.add(w);
                        }
                    }
                    if (industryName != null && !industryName.trim().isEmpty()) {
                        for (String w : industryName.trim().toLowerCase(Locale.getDefault()).split("\\s+")) {
                            if (!w.isEmpty()) vacancyWords.add(w);
                        }
                    }
                    if (jobTitle != null && !jobTitle.trim().isEmpty()) {
                        for (String w : jobTitle.trim().toLowerCase(Locale.getDefault()).split("\\s+")) {
                            if (!w.isEmpty()) vacancyWords.add(w);
                        }
                    }

                    // If no search terms / words, create a "No Match Found" card quickly
                    if (vacancyWords.isEmpty()) {
                        final View card = buildNoMatchCard(vacancyId, jobTitle, industryName, establishmentName, remarks, status);
                        runOnUiThread(() -> layoutContainer.addView(card));
                        continue;
                    }

                    final int totalWordsInVacancy = vacancyWords.size();

                    // Now compute matched words per user (Option 2: each matched word = 1 point)
                    Map<Integer, Integer> matchedCounts = new HashMap<>();

                    for (Map.Entry<Integer, String> e : applicantCombinedText.entrySet()) {
                        Integer uid = e.getKey();
                        String combined = e.getValue() == null ? "" : e.getValue();
                        int matched = 0;
                        // For each vacancy word, check if it's contained in applicant combined text
                        for (String vw : vacancyWords) {
                            if (vw == null || vw.isEmpty()) continue;
                            if (combined.contains(vw)) {
                                matched++;
                            }
                        }
                        if (matched > 0) matchedCounts.put(uid, matched);
                    }

                    // Convert matchedCounts to percentage map (uid -> percent)
                    Map<Integer, Double> percentMap = new HashMap<>();
                    for (Map.Entry<Integer, Integer> mc : matchedCounts.entrySet()) {
                        double percent = (mc.getValue() / (double) totalWordsInVacancy) * 100.0;
                        percentMap.put(mc.getKey(), percent);
                    }

                    // Prepare ranked list by percentage (descending)
                    List<Map.Entry<Integer, Double>> ranked = new ArrayList<>(percentMap.entrySet());
                    Collections.sort(ranked, (a, b) -> Double.compare(b.getValue(), a.getValue()));

                    // If no matches
                    if (ranked.isEmpty()) {
                        final View card = buildNoMatchCard(vacancyId, jobTitle, industryName, establishmentName, remarks, status);
                        runOnUiThread(() -> layoutContainer.addView(card));
                    } else {
                        // get up to top 3 entries
                        int limit = Math.min(3, ranked.size());
                        List<Map.Entry<Integer, Double>> top3 = ranked.subList(0, limit);

                        // Fetch user details for top3 (one-by-one)
                        List<User> topUsers = new ArrayList<>();
                        for (Map.Entry<Integer, Double> entry : top3) {
                            Integer uid = entry.getKey();
                            try {
                                Call<List<User>> uCall = apiWorker.getUserByUserId("*", "eq." + uid);
                                Response<List<User>> uResp = uCall.execute();
                                if (uResp.isSuccessful() && uResp.body() != null && !uResp.body().isEmpty()) {
                                    topUsers.add(uResp.body().get(0));
                                } else {
                                    // create a placeholder User if not found
                                    User unknown = new User();
                                    unknown.setUser_id(uid);
                                    unknown.setFirstName("Unknown");
                                    topUsers.add(unknown);
                                }
                            } catch (IOException e) {
                                Log.e(TAG, "getUserByUserId failed: " + e.getMessage());
                            }
                        }

                        final View card = buildMatchCard(vacancyId, jobTitle, industryName, establishmentName, remarks, status, top3, topUsers);
                        runOnUiThread(() -> layoutContainer.addView(card));
                    }
                } // end for vacancies

                // Done
                runOnUiThread(() -> {
                    Toast.makeText(JobMatchingEmployerActivity.this, "Matching complete", Toast.LENGTH_SHORT).show();
                    btnRunMatching.setEnabled(true);
                    progressMatching.setVisibility(View.GONE);
                });

            } catch (Exception ex) {
                Log.e(TAG, "Matching error", ex);
                runOnUiThread(() -> {
                    Toast.makeText(JobMatchingEmployerActivity.this, "Matching failed: " + ex.getMessage(), Toast.LENGTH_LONG).show();
                    btnRunMatching.setEnabled(true);
                    progressMatching.setVisibility(View.GONE);
                });
            }
        });
    }

    // --------------------------------------------------------------------
    // Helpers: Fetch full tables (synchronous calls executed on background thread)
    private List<WorkExperience> fetchAllWorkExperience() {
        try {
            Call<List<WorkExperience>> call = apiWorker.getAllWorkExperience("*");
            Response<List<WorkExperience>> resp = call.execute();
            if (resp.isSuccessful() && resp.body() != null) return resp.body();
        } catch (IOException e) {
            Log.e(TAG, "fetchAllWorkExperience error: " + e.getMessage());
        }
        return new ArrayList<>();
    }

    private List<Eligibility> fetchAllEligibility() {
        try {
            Call<List<Eligibility>> call = apiWorker.getAllEligibility("*");
            Response<List<Eligibility>> resp = call.execute();
            if (resp.isSuccessful() && resp.body() != null) return resp.body();
        } catch (IOException e) {
            Log.e(TAG, "fetchAllEligibility error: " + e.getMessage());
        }
        return new ArrayList<>();
    }

    private List<Training> fetchAllTraining() {
        try {
            Call<List<Training>> call = apiWorker.getAllTraining("*");
            Response<List<Training>> resp = call.execute();
            if (resp.isSuccessful() && resp.body() != null) return resp.body();
        } catch (IOException e) {
            Log.e(TAG, "fetchAllTraining error: " + e.getMessage());
        }
        return new ArrayList<>();
    }

    private List<Industry> fetchAllIndustry() {
        try {
            Call<List<Industry>> call = apiExt.getAllIndustry("*");
            Response<List<Industry>> resp = call.execute();
            if (resp.isSuccessful() && resp.body() != null) return resp.body();
        } catch (IOException e) {
            Log.e(TAG, "fetchAllIndustry error: " + e.getMessage());
        }
        return new ArrayList<>();
    }

    // --------------------------------------------------------------------
    // Build a simple "No Match Found" card view (TextView-based)
    private View buildNoMatchCard(int vacancyId, String jobTitle, String industryName, String establishmentName, String remarks, String status) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(24, 24, 24, 24);
        card.setBackgroundColor(0xFFFAFAFA);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 12, 0, 12);
        card.setLayoutParams(lp);

        TextView title = new TextView(this);
        title.setText(String.format(Locale.getDefault(), "%s", jobTitle));
        title.setTextSize(16);
        title.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView meta = new TextView(this);
        meta.setText(String.format("Establishment: %s • Industry: %s", establishmentName, industryName));

        TextView remarkTV = new TextView(this);
        remarkTV.setText("Remarks: " + (remarks == null ? "-" : remarks));

        TextView statusTV = new TextView(this);
        statusTV.setText("Status: " + status + " • No Match Found");
        statusTV.setGravity(Gravity.END);

        card.addView(title);
        card.addView(meta);
        card.addView(remarkTV);
        card.addView(statusTV);

        return card;
    }

    // --------------------------------------------------------------------
    // Build a match card showing top 3
    // topList: entries (user_id -> percentage)
    // topUsers: parallel list of User objects in same order (size matches topList.size())
    private View buildMatchCard(int vacancyId, String jobTitle, String industryName, String establishmentName, String remarks, String status,
                                List<Map.Entry<Integer, Double>> topList, List<User> topUsers) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(24, 24, 24, 24);
        card.setBackgroundColor(0xFFFFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 12, 0, 12);
        card.setLayoutParams(lp);

        TextView title = new TextView(this);
        title.setText(jobTitle);
        title.setTextSize(16);
        title.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView meta = new TextView(this);
        meta.setText(String.format("Establishment: %s • Industry: %s", establishmentName, industryName));

        TextView remarkTV = new TextView(this);
        remarkTV.setText("Remarks: " + (remarks == null ? "-" : remarks));

        TextView statusTV = new TextView(this);
        statusTV.setText("Status: " + status);
        statusTV.setGravity(Gravity.END);

        card.addView(title);
        card.addView(meta);
        card.addView(remarkTV);

        // Top 3 lines (show percentage instead of raw points)
        for (int i = 0; i < topList.size(); i++) {
            Map.Entry<Integer, Double> entry = topList.get(i);
            User u = (i < topUsers.size() ? topUsers.get(i) : null);
            String name = (u != null ? formatUserFullName(u) : ("User ID: " + entry.getKey()));
            double pct = entry.getValue();

            TextView matchLine = new TextView(this);
            matchLine.setText(String.format(Locale.getDefault(), "Top %d: %s — %.2f%%", i+1, name, pct));
            matchLine.setPadding(0, 8, 0, 8);
            card.addView(matchLine);
        }

        card.addView(statusTV);
        return card;
    }

    private String formatUserFullName(User u) {
        StringBuilder b = new StringBuilder();
        if (u.getFName() != null) b.append(u.getFName()).append(" ");
        if (u.getMName() != null) b.append(u.getMName()).append(" ");
        if (u.getLName() != null) b.append(u.getLName()).append(" ");
        if (u.getSuffix() != null) b.append(u.getSuffix()).append(" ");
        String name = b.toString().trim().replaceAll("\\s+", " ");
        return name.isEmpty() ? ("User ID: " + u.getUserId()) : name;
    }

    // --------------------------------------------------------------------
    // Scoring helper: identical to your JS version (kept for compatibility)
    private double scoreField(String text, List<String> terms, double weight) {
        if (text == null) return 0.0;
        String lower = text.toLowerCase(Locale.getDefault());
        double score = 0.0;
        for (String t : terms) {
            if (t == null) continue;
            String term = t.toLowerCase(Locale.getDefault());
            if (lower.equals(term)) score += 1.0 * weight;
            else if (lower.contains(term)) score += 1.0 * weight;
        }
        return score;
    }
}
