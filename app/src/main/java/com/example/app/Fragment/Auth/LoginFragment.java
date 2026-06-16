package com.example.app.Fragment.Auth;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.Data.Remote.Model.TokenResponse;
import com.example.app.UI.Activity.ShopActivity;
import com.example.app.Util.TokenManager;
import com.example.app.Fragment.Dialog.ForgotPasswordDialog;
import com.example.app.Fragment.Dialog.OnEditTextDialogListener;
import com.example.app.R;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.AuthViewModel;
import com.example.app.databinding.FragmentLoginBinding;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.snackbar.Snackbar;


public class LoginFragment extends Fragment {
    private FragmentLoginBinding binding;
    private AuthViewModel viewModel;
    private boolean passwordVisible = false;
    private GoogleSignInClient googleSignInClient;
    private ActivityResultLauncher<Intent> googleSignInLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Assigned here (not just onViewCreated) because the launcher callback
        // below can be dispatched around fragment re-creation, before the view
        // is ready — touching viewModel then would NPE.
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        // Request an ID token (verified server-side) + email. The web client ID is
        // the OAuth 2.0 *Web* client, and must match the backend's GOOGLE_CLIENT_ID.
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.google_web_client_id))
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(requireActivity(), gso);

        // Register here (not in onViewCreated) so the launcher is ready before STARTED.
        googleSignInLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    Task<GoogleSignInAccount> task =
                            GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                    try {
                        GoogleSignInAccount account = task.getResult(ApiException.class);
                        String idToken = account != null ? account.getIdToken() : null;
                        if (idToken != null) {
                            viewModel.googleLogin(idToken);
                        } else {
                            loading(false);
                            Toast.makeText(requireContext(),
                                    getString(R.string.toast_login_failed), Toast.LENGTH_SHORT).show();
                        }
                    } catch (ApiException e) {
                        // Includes user-cancelled (status 12501) and config errors (10).
                        loading(false);
                        Toast.makeText(requireContext(),
                                getString(R.string.toast_login_failed), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // viewModel is created in onCreate().

        Typeface tf = ResourcesCompat.getFont(requireContext(), R.font.poppins);
        binding.etEmail.setTypeface(tf);
        binding.etPassword.setTypeface(tf);

        viewModel.getLoginData().observe(getViewLifecycleOwner(), result -> {
            if (result instanceof NetworkResult.Loading) {
                loading(true);
            } else if (result instanceof NetworkResult.Success) {
                loading(false);
                TokenResponse resp = ((NetworkResult.Success<TokenResponse>) result).getData();
                if (resp != null && resp.getAccessToken() != null) {
                    TokenManager.saveTokens(requireContext(), resp.getAccessToken(), resp.getRefreshToken());
                    APIClient.init(requireContext());
                    APIClient.setToken(resp.getAccessToken());
                }
                // Clear the result so re-observing (rotation/back) won't re-navigate.
                viewModel.resetLogin();
                Intent intent = new Intent(getActivity(), ShopActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
            } else if (result instanceof NetworkResult.Error) {
                loading(false);
                viewModel.resetLogin();
                Toast.makeText(requireContext(), getString(R.string.toast_login_failed), Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getForgotPasswordData().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;
            if (result instanceof NetworkResult.Loading) {
                // Visual feedback while waiting for server — disable link to prevent double tap
                binding.tvForgotPassword.setEnabled(false);
            } else if (result instanceof NetworkResult.Success) {
                binding.tvForgotPassword.setEnabled(true);
                String email = ((NetworkResult.Success<String>) result).getData();
                // Reset state BEFORE navigating so re-entry doesn't auto-navigate
                viewModel.resetForgotPassword();
                android.os.Bundle args = new android.os.Bundle();
                args.putString("email", email);
                args.putBoolean("isPasswordReset", true);
                Navigation.findNavController(requireView())
                        .navigate(R.id.action_loginFragment_to_verificationFragment, args);
            } else if (result instanceof NetworkResult.Error) {
                binding.tvForgotPassword.setEnabled(true);
                viewModel.resetForgotPassword();
                Snackbar.make(requireView(),
                        ((NetworkResult.Error<String>) result).getMessage() != null
                                ? ((NetworkResult.Error<String>) result).getMessage()
                                : "Có lỗi xảy ra",
                        Snackbar.LENGTH_LONG).show();
            }
        });

        binding.ivLogin.setOnClickListener(v -> {
            if (validate()) {
                viewModel.login(binding.etEmail.getText().toString().trim(),
                        binding.etPassword.getText().toString());
            }
        });

        binding.btnGoogle.setOnClickListener(v -> {
            loading(true);
            // Sign out first so the account chooser is always shown (no silent re-login).
            googleSignInClient.signOut().addOnCompleteListener(t ->
                    googleSignInLauncher.launch(googleSignInClient.getSignInIntent()));
        });

        binding.tvRegister.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_loginFragment_to_registerFragment));

        binding.tvForgotPassword.setOnClickListener(v -> {
            ForgotPasswordDialog dialog = new ForgotPasswordDialog(email -> viewModel.forgotPassword(email));
            dialog.show(getChildFragmentManager(), dialog.getTag());
        });

        binding.ivPasswordToggle.setOnClickListener(v -> {
            passwordVisible = !passwordVisible;
            if (passwordVisible) {
                binding.etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                binding.ivPasswordToggle.setImageResource(R.drawable.ic_eye_on);
            } else {
                binding.etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                binding.ivPasswordToggle.setImageResource(R.drawable.ic_eye_off);
            }
            // setInputType resets the typeface to monospace — re-apply Poppins.
            binding.etPassword.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.poppins));
            binding.etPassword.setSelection(binding.etPassword.getText().length());
        });
    }

    private boolean validate() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.setError("Valid email is required");
            return false;
        }
        if (password.length() < 6) {
            binding.etPassword.setError(getString(R.string.toast_pw_min));
            return false;
        }
        return true;
    }

    private void loading(boolean isLoading) {
        if (isLoading) {
            // Hide the whole button (INVISIBLE keeps its space so layout doesn't
            // jump) and show only the centered spinner.
            binding.ivLogin.setVisibility(View.INVISIBLE);
            binding.pbLogin.setVisibility(View.VISIBLE);
        } else {
            binding.ivLogin.setVisibility(View.VISIBLE);
            binding.pbLogin.setVisibility(View.GONE);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
