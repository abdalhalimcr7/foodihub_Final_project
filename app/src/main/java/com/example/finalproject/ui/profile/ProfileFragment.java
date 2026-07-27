package com.example.finalproject.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.example.finalproject.R;
import com.example.finalproject.auth.AuthActivity;
import com.example.finalproject.data.remote.AuthRepository;
import com.example.finalproject.data.remote.FirebaseRepository;
import com.example.finalproject.util.SessionManager;

/**
 * Profile Fragment - Shows user info and logout option
 */
public class ProfileFragment extends Fragment {

    private ImageView ivProfileImage;
    private TextView tvName, tvEmail;
    private Button btnLogout;

    private AuthRepository authRepository;
    private SessionManager sessionManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
        initRepository();
        loadProfile();
    }

    private void initViews(View view) {
        ivProfileImage = view.findViewById(R.id.ivProfileImage);
        tvName = view.findViewById(R.id.tvName);
        tvEmail = view.findViewById(R.id.tvEmail);
        btnLogout = view.findViewById(R.id.btnLogout);

        btnLogout.setOnClickListener(v -> showLogoutConfirmation());
    }

    private void initRepository() {
        sessionManager = new SessionManager(requireContext());
        FirebaseRepository firebaseRepository = new FirebaseRepository(sessionManager);
        authRepository = new AuthRepository(firebaseRepository, sessionManager);
    }

    private void loadProfile() {
        String name = sessionManager.getName();
        String email = sessionManager.getEmail();

        tvName.setText(name != null ? name : "User");
        tvEmail.setText(email != null ? email : "No email");

        // Load a placeholder profile image
        Glide.with(this)
                .load(R.drawable.ic_person)
                .apply(new RequestOptions()
                        .placeholder(R.drawable.ic_person)
                        .circleCrop())
                .into(ivProfileImage);
    }

    private void showLogoutConfirmation() {
        new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                .setTitle(R.string.logout)
                .setMessage(R.string.logout_confirmation)
                .setPositiveButton(R.string.logout, (dialog, which) -> performLogout())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void performLogout() {
        authRepository.logout();
        if (getActivity() instanceof androidx.appcompat.app.AppCompatActivity) {
            android.content.Intent intent = new android.content.Intent(requireContext(), AuthActivity.class);
            intent.setFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            requireActivity().finish();
        }
    }
}