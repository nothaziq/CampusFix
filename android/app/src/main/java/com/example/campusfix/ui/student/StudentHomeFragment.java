package com.example.campusfix.ui.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.campusfix.R;

/** Home tab for students. Shows the greeting and recent tickets. */
public class StudentHomeFragment extends Fragment {

    public StudentHomeFragment() {
        super(R.layout.fragment_student_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        view.findViewById(R.id.buttonReportIssue).setOnClickListener(button ->
                startActivity(new Intent(requireContext(), ReportIssueActivity.class)));
    }
}