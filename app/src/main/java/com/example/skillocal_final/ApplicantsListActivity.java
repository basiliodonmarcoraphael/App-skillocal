package com.example.skillocal_final;

import android.content.Intent;
import android.os.Bundle;
import android.text.Html;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.text.TextUtils;
import android.app.AlertDialog;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ApplicantsListActivity extends AppCompatActivity {

    private LinearLayout layoutApplicants;
    private List<JobApplication> jobApplicants;
    private List<User> userList;

    private List<WorkExperience> workExpList;
    private List<Eligibility> eligibilityList;
    private List<Training> trainingList;

    private List<Applicant> finalApplicantsList = new ArrayList<>();

    ApiService apiExt = ApiInstance.getApi();
    ApiServiceWorker apiWorker = ApiInstance.getApiWorker();

    private Button btnCloseHiring;
    private int vacancyId;

    private String jobVacancyStatus;

    public User findUserById(List<User> users, int userId) {
        if (users == null) return null;

        for (User u : users) {
            if (u.getUserId() != null && u.getUserId() == userId) {
                return u;
            }
        }
        return null;
    }

    private String getWorkExpList(List<WorkExperience> wkList, int id){
        if(wkList.isEmpty()){
            return "No Work Experience";
        }
        String workList = "";
        for(WorkExperience e: wkList){
            if(e.getUserId() == id){
                if(TextUtils.isEmpty(workList)){
                    workList = e.getPosition() + " at " + e.getCompany();
                } else {
                    workList += ", "+ e.getPosition() + " at " + e.getCompany();
                }
            }
        }
        return TextUtils.isEmpty(workList) ? "No Work Experience" : workList;
    }

    private void getAllEligibility() {
        apiWorker.getAllEligibility("*").enqueue(new Callback<List<Eligibility>>() {
            @Override
            public void onResponse(@NonNull Call<List<Eligibility>> call,
                                   @NonNull Response<List<Eligibility>> response) {
                if (response.isSuccessful()) {
                    eligibilityList = response.body();
                    getAllTraining();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Eligibility>> call, @NonNull Throwable t) {
                Log.e("API", "Eligibility Failed: " + t.getMessage());
            }
        });
    }

    private void getAllTraining() {
        apiWorker.getAllTraining("*").enqueue(new Callback<List<Training>>() {
            @Override
            public void onResponse(@NonNull Call<List<Training>> call,
                                   @NonNull Response<List<Training>> response) {
                if (response.isSuccessful()) {
                    trainingList = response.body();
                    getAllUsers();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Training>> call, @NonNull Throwable t) {
                Log.e("API", "Training Failed: " + t.getMessage());
            }
        });
    }

    private void getAllWorkExperience() {
        apiWorker.getAllWorkExperience("*").enqueue(new Callback<List<WorkExperience>>() {
            @Override
            public void onResponse(@NonNull Call<List<WorkExperience>> call,
                                   @NonNull Response<List<WorkExperience>> response) {
                if (response.isSuccessful()) {
                    workExpList = response.body();
                    getAllEligibility();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<WorkExperience>> call, @NonNull Throwable t) {
                Log.e("API", "WorkExp Failed: " + t.getMessage());
            }
        });
    }

    private void getAllUsers(){
        apiExt.getAllUsers("*").enqueue(new Callback<List<User>>() {
            @Override
            public void onResponse(@NonNull Call<List<User>> call,
                                   @NonNull Response<List<User>> response) {
                if (response.isSuccessful()) {
                    userList = response.body();
                    List<Applicant> applicants = new ArrayList<>();

                    for (JobApplication e : jobApplicants) {
                        User user = findUserById(userList, e.getUser_id());
                        String email = user.getEmail();

                        String work = getWorkExpList(workExpList, e.getUser_id());
                        String eligibility = getEligibilityList(e.getUser_id());
                        String training = getTrainingList(e.getUser_id());

                        String resumeDetails =
                                "<b>Email:</b><br>" + email + "<br><br>" +
                                        "<b>Work Experience:</b><br>" + work + "<br><br>" +
                                        "<b>Eligibility:</b><br>" + eligibility + "<br><br>" +
                                        "<b>Training:</b><br>" + training;

                        applicants.add(new Applicant(
                                e.getFirstName() + " " + e.getMiddleName() + " " + e.getLastName(),
                                email,
                                resumeDetails,
                                e.getUser_id() // include user id
                        ));
                    }

                    finalApplicantsList = applicants;

                    for (Applicant applicant : applicants) {
                        addApplicantCard(applicant);
                    }
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<User>> call, @NonNull Throwable t) {
                Log.e("API", "Failed: " + t.getMessage());
            }
        });
    }

    private String getEligibilityList(int userId) {
        if (eligibilityList == null || eligibilityList.isEmpty())
            return "No Eligibility";

        String result = "";
        for (Eligibility e : eligibilityList) {
            if (e.getUserId() == userId) {
                if (TextUtils.isEmpty(result)) {
                    result = e.getName();
                } else {
                    result += ", " + e.getName();
                }
            }
        }
        return TextUtils.isEmpty(result) ? "No Eligibility" : result;
    }

    private String getTrainingList(int userId) {
        if (trainingList == null || trainingList.isEmpty())
            return "No Training";

        String result = "";
        for (Training t : trainingList) {
            if (t.getUserId() == userId) {
                if (TextUtils.isEmpty(result)) {
                    result = t.getName();
                } else {
                    result += ", " + t.getName();
                }
            }
        }
        return TextUtils.isEmpty(result) ? "No Training" : result;
    }


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        JobApplicationList wrapper =
                (JobApplicationList) getIntent().getSerializableExtra("applications_list");

        vacancyId = getIntent().getIntExtra("vacancy_id", -1);
        jobVacancyStatus = (String) getIntent().getSerializableExtra("status");

        assert wrapper != null;
        jobApplicants = wrapper.getList();

        setContentView(R.layout.activity_applicants_list);

        layoutApplicants = findViewById(R.id.layout_applicants_list);
        btnCloseHiring = findViewById(R.id.btn_close_hiring);

        // 🔥 Hide button if job is NOT Active
        if (!"Active".equalsIgnoreCase(jobVacancyStatus)) {
            btnCloseHiring.setVisibility(View.GONE);
        }

        ImageView iconBack = findViewById(R.id.icon_back_applicants);
        iconBack.setOnClickListener(v -> finish());

        btnCloseHiring.setOnClickListener(v -> handleCloseHiring());

        getAllWorkExperience();
    }


    private void addApplicantCard(Applicant applicant) {
        View card = LayoutInflater.from(this)
                .inflate(R.layout.item_applicant_card, layoutApplicants, false);

        TextView tvName = card.findViewById(R.id.tv_applicant_name);
        TextView tvResume = card.findViewById(R.id.tv_applicant_resume);
        LinearLayout detailsLayout = card.findViewById(R.id.layout_applicant_details);
        TextView btnViewDetails = card.findViewById(R.id.btn_view_details);
        CheckBox cbHired = card.findViewById(R.id.checkbox_hired);

        tvName.setText(applicant.getName());
        tvResume.setText(Html.fromHtml(applicant.getResume(), Html.FROM_HTML_MODE_LEGACY));

        // 🔥 Get REAL STATUS from jobApplicants
        JobApplication original = null;
        for (JobApplication ja : jobApplicants) {
            if (ja.getUser_id() == applicant.getUserId()) {
                original = ja;
                break;
            }
        }

        if (original != null) {
            boolean isHired = "Hired".equalsIgnoreCase(original.getApplicationStatus());
            applicant.setHired(isHired);
            cbHired.setChecked(isHired);
        }

        // 🔥 Disable checkbox if job is NOT Active
        if (!"Active".equalsIgnoreCase(jobVacancyStatus)) {
            cbHired.setEnabled(false);
        } else {
            cbHired.setOnCheckedChangeListener((buttonView, isChecked) -> {
                applicant.setHired(isChecked);
            });
        }

        btnViewDetails.setOnClickListener(v -> {
            detailsLayout.setVisibility(
                    detailsLayout.getVisibility() == View.GONE
                            ? View.VISIBLE
                            : View.GONE
            );
        });

        layoutApplicants.addView(card);
    }


    private void handleCloseHiring() {
        List<Applicant> hiredList = new ArrayList<>();
        List<Applicant> notHiredList = new ArrayList<>();

        for (Applicant a : finalApplicantsList) {
            if (a.isHired()) hiredList.add(a);
            else notHiredList.add(a);
        }

        // Build message for confirmation dialog
        StringBuilder msg = new StringBuilder("Are you sure you want to close hiring?\n\n");

        if (hiredList.isEmpty()) {
            msg.append("No applicants were selected to be hired.");
        } else {
            msg.append("The following applicants will be hired:\n\n");
            for (Applicant a : hiredList) {
                msg.append("• ").append(a.getName()).append("\n");
            }
        }

        new AlertDialog.Builder(this)
                .setTitle("Close Hiring")
                .setMessage(msg.toString())
                .setPositiveButton("Confirm", (dialog, which) ->
                        applyHiring(hiredList, notHiredList)
                )
                .setNegativeButton("Cancel", null)
                .show();
    }


    private void applyHiring(List<Applicant> hired, List<Applicant> notHired) {
        List<Applicant> allApplicants = new ArrayList<>();
        allApplicants.addAll(hired);
        allApplicants.addAll(notHired);


        if (vacancyId == -1) {
            Toast.makeText(this, "Invalid vacancy ID. Cannot proceed.", Toast.LENGTH_LONG).show();
            return;
        }

        final int totalUpdates = allApplicants.size();
        final int[] completedUpdates = {0};
        final boolean[] hasError = {false};

        for (Applicant a : allApplicants) {

            String applicationStatus = a.isHired() ? "Hired" : "Not Hired";

            okhttp3.Response.Builder response;
            Log.e("API", "Data to send " + a.getUserId() + " / " + vacancyId + " / " + applicationStatus);

            String userIdFilter = "eq." + a.getUserId();
            String vacancyIdFilter = "eq." + vacancyId;

            apiExt.updateApplicationStatus(
                    userIdFilter,
                    vacancyIdFilter,
                    new ApplicationStatusRequest(a.isHired() ? "Hired" : "Not Hired")
            ).enqueue(new Callback<Void>() {
                @Override
                public void onResponse(Call<Void> call, Response<Void> response) {
                    if (response.isSuccessful()) {
                        Log.e("API", "Applicant updated successfully!");
                    } else {
                        hasError[0] = true;
                        Log.e("API", "Update failed: " + response.code() + " " + response.message());
                    }
                    completedUpdates[0]++;
                    checkCompletion(completedUpdates[0], totalUpdates, hasError[0]);
                }

                @Override
                public void onFailure(Call<Void> call, Throwable t) {
                    hasError[0] = true;
                    completedUpdates[0]++;
                    Log.e("API", "Update failed: " + t.getMessage());
                    checkCompletion(completedUpdates[0], totalUpdates, hasError[0]);
                }
            });
        }


    }

    private void checkCompletion(int completed, int total, boolean hasError) {
        if (completed == total) {
            String vacancyIdFilter = "eq." + vacancyId;

            // All applicants updated, now close vacancy
            apiExt.updateJobVacancyStatus(vacancyIdFilter, new JobVacancyStatusUpdate("Closed")).enqueue(new Callback<Void>() {
                        @Override
                        public void onResponse(Call<Void> call, Response<Void> response) {
                            if (response.isSuccessful()) {
                                Toast.makeText(ApplicantsListActivity.this,
                                        "Hiring closed successfully!",
                                        Toast.LENGTH_SHORT).show();
                                finish();
                            } else {
                                Log.e("API", "Closing vacancy failed: " + response.code());
                                Toast.makeText(ApplicantsListActivity.this,
                                        "Failed to close hiring!",
                                        Toast.LENGTH_LONG).show();
                            }
                        }


                        @Override
                        public void onFailure(Call<Void> call, Throwable t) {
                            Log.e("API", "Error closing vacancy: " + t.getMessage());
                            Toast.makeText(ApplicantsListActivity.this,
                                    "Error closing hiring. Please try again.",
                                    Toast.LENGTH_LONG).show();
                        }
                    });

            if (!hasError) {
                Toast.makeText(this, "All application statuses updated successfully.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Some updates failed. Check logs.", Toast.LENGTH_SHORT).show();
            }
        }


    }


    // Updated Applicant class
    private static class Applicant {
        private final String name;
        private final String email;
        private final String resume;
        private final int userId;
        private boolean isHired;

        public Applicant(String name, String email, String resume, int userId) {
            this.name = name;
            this.email = email;
            this.resume = resume;
            this.userId = userId;
        }

        public String getName() { return name; }
        public int getUserId() { return userId; }
        public String getResume() { return resume; }

        public boolean isHired() { return isHired; }
        public void setHired(boolean hired) { isHired = hired; }
    }
}
