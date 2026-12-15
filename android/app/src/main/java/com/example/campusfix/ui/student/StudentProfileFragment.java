package com.example.campusfix.ui.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.campusfix.R;
import com.example.campusfix.data.session.SessionManager;
import com.example.campusfix.ui.auth.LoginActivity;
import com.example.campusfix.ui.common.Initials;

/** Profile tab for students: shows who is signed in and lets them log out. */
public class StudentProfileFragment extends Fragment {

    public StudentProfileFragment() {
        super(R.layout.fragment_student_profile);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        SessionManager session = new SessionManager(requireContext());

        ((TextView) view.findViewById(R.id.textProfileName)).setText(session.getFullName());
        ((TextView) view.findViewById(R.id.textProfileInitials))
                .setText(Initials.of(session.getFullName()));

        view.findViewById(R.id.buttonLogout).setOnClickListener(v -> {
            session.clear();
            startActivity(new Intent(requireContext(), LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        });
    }
}