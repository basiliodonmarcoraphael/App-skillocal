package com.example.skillocal_final;

import android.os.Bundle;
import android.text.Html;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.text.TextUtils;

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
    ApiService apiExt = ApiInstance.getApi();
    ApiServiceWorker apiWorker = ApiInstance.getApiWorker();

    public User findUserById(List<User> users, int userId) {
        if (users == null) return null;

        for (User u : users) {
            if (u.getUserId() != null && u.getUserId() == userId) {
                return u; // found the unique match
            }
        }
        return null; // not found
    }

    private String getWorkExpList(List<WorkExperience> wkList, int id){
        Log.d("Test", String.valueOf(id));
        if(wkList.isEmpty()){
            return "No Work Experience";
        }
        String workList = "";
        for(WorkExperience e: wkList){
            if(e.getUserId() == id){
                if(TextUtils.isEmpty(workList)){
                    workList = e.getPosition() + " at " + e.getCompany();
                } else {
                    workList = workList+ ", "+ e.getPosition() + " at " + e.getCompany();
                }

            }
        }
        if(TextUtils.isEmpty(workList)){
            return "No Work Experience";
        }
        return workList;
    }

    private void getAllEligibility() {
        apiWorker.getAllEligibility("*").enqueue(new Callback<List<Eligibility>>() {
            @Override
            public void onResponse(@NonNull Call<List<Eligibility>> call, @NonNull Response<List<Eligibility>> response) {
                if (response.isSuccessful()) {
                    eligibilityList = response.body();
                    getAllTraining(); // continue loading chain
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
            public void onResponse(@NonNull Call<List<Training>> call, @NonNull Response<List<Training>> response) {
                if (response.isSuccessful()) {
                    trainingList = response.body();
                    getAllUsers(); // final step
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
            public void onResponse(@NonNull Call<List<WorkExperience>> call, @NonNull Response<List<WorkExperience>> response) {
                if (response.isSuccessful()) {
                    workExpList = response.body();
                    getAllEligibility(); // continue chain
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<WorkExperience>> call, @NonNull Throwable t) {
                Log.e("API", "WorkExp Failed: " + t.getMessage());
            }
        });
    }

    private void getAllUsers(){
        // Load Jobs
        apiExt.getAllUsers("*")
                .enqueue(new Callback<List<User>>() {
                    @Override
                    public void onResponse(@NonNull Call<List<User>> call, @NonNull Response<List<User>> response) {
                        if (response.isSuccessful()) {
                            userList = response.body();

                            // Sample applicants data (replace with real API data)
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
                                        resumeDetails
                                ));
                            }

                            // Add applicants to layout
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

        assert wrapper != null;
        jobApplicants = wrapper.getList();
        setContentView(R.layout.activity_applicants_list);

        layoutApplicants = findViewById(R.id.layout_applicants_list);

        // Back button functionality
        ImageView iconBack = findViewById(R.id.icon_back_applicants);
        iconBack.setOnClickListener(v -> finish());

        getAllWorkExperience();
        // the rest will chain automatically
    }

    private void addApplicantCard(Applicant applicant) {
        View card = LayoutInflater.from(this).inflate(R.layout.item_applicant_card, layoutApplicants, false);

        TextView tvName = card.findViewById(R.id.tv_applicant_name);
//        TextView tvEmail = card.findViewById(R.id.tv_applicant_email);
        TextView tvResume = card.findViewById(R.id.tv_applicant_resume);
        LinearLayout detailsLayout = card.findViewById(R.id.layout_applicant_details);
        TextView btnViewDetails = card.findViewById(R.id.btn_view_details);

        tvName.setText(applicant.getName());
//        tvEmail.setText("Email: " + applicant.getEmail());
        tvResume.setText(Html.fromHtml(applicant.getResume(), Html.FROM_HTML_MODE_LEGACY));

        btnViewDetails.setOnClickListener(v -> {
            if (detailsLayout.getVisibility() == View.GONE) {
                detailsLayout.setVisibility(View.VISIBLE);
            } else {
                detailsLayout.setVisibility(View.GONE);
            }
        });

        layoutApplicants.addView(card);
    }

    // Sample Applicant class
    private static class Applicant {
        private final String name;
        private final String email;
        private final String resume; // now includes work + eligibility + training

        public Applicant(String name, String email, String resume) {
            this.name = name;
            this.email = email;
            this.resume = resume;
        }

        public String getName() { return name; }
        public String getEmail() { return email; }
        public String getResume() { return resume; }
    }
}
