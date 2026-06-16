package com.example.app.Fragment.Auth;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.core.content.res.ResourcesCompat;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;

import com.example.app.Data.Remote.Api.APIClient;
import com.example.app.Data.Remote.Model.TokenResponse;
import com.example.app.UI.Activity.ShopActivity;
import com.example.app.Util.TokenManager;
import com.example.app.Domain.Model.User;
import com.example.app.R;
import com.example.app.Util.NetworkResult;
import com.example.app.ViewModel.AuthViewModel;
import com.example.app.databinding.FragmentRegisterBinding;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;


public class RegisterFragment extends Fragment {
    private FragmentRegisterBinding binding;
    private AuthViewModel viewModel;
    private boolean passwordVisible = false;
    private GoogleSignInClient googleSignInClient;
    private ActivityResultLauncher<Intent> googleSignInLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Assigned here so the launcher callback (registered below) never touches
        // a null viewModel if dispatched around fragment re-creation.
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        // Same Google Sign-In flow as LoginFragment — "Sign up with Google" and
        // "Sign in with Google" both resolve to the same /auth/google endpoint
        // (it creates the account on first use).
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.google_web_client_id))
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(requireActivity(), gso);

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
                        loading(false);
                        Toast.makeText(requireContext(),
                                getString(R.string.toast_login_failed), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // viewModel is created in onCreate().

        Typeface tf = ResourcesCompat.getFont(requireContext(), R.font.poppins);
        binding.etName.setTypeface(tf);
        binding.etEmail.setTypeface(tf);
        binding.etPassword.setTypeface(tf);

        viewModel.getRegisterData().observe(getViewLifecycleOwner(), result -> {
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
                Intent intent = new Intent(getActivity(), ShopActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                viewModel.resetRegister();
            } else if (result instanceof NetworkResult.Error) {
                loading(false);
                Toast.makeText(requireContext(), result.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        // Google sign-up result arrives on the shared login stream.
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
                // Clear so a stale Success isn't replayed when this screen re-observes.
                viewModel.resetLogin();
                Intent intent = new Intent(getActivity(), ShopActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
            } else if (result instanceof NetworkResult.Error) {
                loading(false);
                viewModel.resetLogin();
                Toast.makeText(requireContext(),
                        getString(R.string.toast_login_failed), Toast.LENGTH_SHORT).show();
            }
        });

        binding.ivRegister.setOnClickListener(v -> {
            if (validate()) register();
        });

        binding.btnGoogle.setOnClickListener(v -> {
            loading(true);
            googleSignInClient.signOut().addOnCompleteListener(t ->
                    googleSignInLauncher.launch(googleSignInClient.getSignInIntent()));
        });

        binding.tvLogin.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_registerFragment_to_loginFragment));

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

    private void register() {
        User user = new User(
                binding.etName.getText().toString().trim(),
                binding.etEmail.getText().toString().trim(),
                binding.etPassword.getText().toString().trim(),
                ""
        );
        viewModel.register(user);
    }

    private boolean validate() {
        String name = binding.etName.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        if (name.isEmpty()) {
            binding.etName.setError("Username is required");
            return false;
        }
        if (name.length() < 3 || name.length() > 64) {
            // Mirror the backend's username min_length=3, max_length=64 rule.
            binding.etName.setError("Username must be 3–64 characters");
            return false;
        }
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
            binding.ivRegister.setVisibility(View.INVISIBLE);
            binding.pbRegister.setVisibility(View.VISIBLE);
        } else {
            binding.ivRegister.setVisibility(View.VISIBLE);
            binding.pbRegister.setVisibility(View.GONE);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
