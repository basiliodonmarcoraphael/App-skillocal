package com.example.skillocal_final;

import android.app.DatePickerDialog;
import android.content.Context;
import android.widget.EditText;

import java.io.Serializable;
import java.util.Calendar;

// class or type for Work Experience
public class ApplicationStatusRequest {
    private String applicationStatus;

    public ApplicationStatusRequest(String applicationStatus) {
        this.applicationStatus = applicationStatus;
    }

    public String getApplicationStatus() { return applicationStatus; }
    public void setApplicationStatus(String applicationStatus) { this.applicationStatus = applicationStatus; }
}


