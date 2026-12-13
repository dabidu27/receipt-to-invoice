package com.example.receipt_to_invoice.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.receipt_to_invoice.R;
import com.example.receipt_to_invoice.data.api.ApiClient;
import com.example.receipt_to_invoice.data.model.LoginRequestDTO;
import com.example.receipt_to_invoice.data.model.LoginResponseDTO;
import com.example.receipt_to_invoice.ui.uistate.AuthUiState;
import com.example.receipt_to_invoice.viewmodel.AuthViewModel;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity {

    public static String EXTRA_EMAIL = "EMAIL";
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private Button btnLogin;
    private ProgressBar loginProgressBar;

    private AuthViewModel viewModel;

    private Snackbar errorSnackbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        View appBar = findViewById(R.id.appBarLayout);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            appBar.setPadding(0, systemBars.top, 0, 0);
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        setSupportActionBar(toolbar);
        setTitle(R.string.login_title);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        tilEmail = findViewById(R.id.tilLoginEmail);
        tilPassword = findViewById(R.id.tilLoginPassword);
        etEmail = findViewById(R.id.etLoginEmail);
        etPassword = findViewById(R.id.etLoginPassword);
        btnLogin = findViewById(R.id.btnLogin);
        loginProgressBar = findViewById(R.id.loginProgressBar);

        clearErrorOnType(tilEmail, etEmail);
        clearErrorOnType(tilPassword, etPassword);

        String prefilledEmail = getIntent().getStringExtra(EXTRA_EMAIL);
        if(prefilledEmail != null && !prefilledEmail.isEmpty()){
            etEmail.setText(prefilledEmail);
            etPassword.requestFocus();
        }

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        viewModel.getAuthUiState().observe(this, new Observer<AuthUiState>() {
            @Override
            public void onChanged(AuthUiState authUiState) {
                if(authUiState.status == AuthUiState.STATUS.IDLE){
                    btnLogin.setEnabled(true);
                    loginProgressBar.setVisibility(View.GONE);
                }else if (authUiState.status == AuthUiState.STATUS.LOADING){
                    btnLogin.setEnabled(false);
                    loginProgressBar.setVisibility(View.VISIBLE);
                    //Clear the old snackbar if we retry
                    if (errorSnackbar != null) {
                        errorSnackbar.dismiss();
                        errorSnackbar = null;
                    }
                }else if (authUiState.status == AuthUiState.STATUS.ERROR){
                    loginProgressBar.setVisibility(View.GONE);
                    if(errorSnackbar != null)
                        errorSnackbar.dismiss();
                    errorSnackbar = Snackbar.make(findViewById(R.id.main), authUiState.errorMessage, Snackbar.LENGTH_INDEFINITE)
                            .setAction(R.string.retry_action, v -> {
                                LoginActivity.this.tryLogin();
                            });
                    errorSnackbar.show();
                    btnLogin.setEnabled(true);

                }else if(authUiState.status == AuthUiState.STATUS.SUCCESS){
                    loginProgressBar.setVisibility(View.GONE);
                    Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                    finish();
                    startActivity(intent);
                }
            }
        });

        btnLogin.setOnClickListener(v -> {
            tryLogin();
        });

        findViewById(R.id.btnGoToRegister).setOnClickListener(v -> {
            Intent intent = new Intent(this, RegisterActivity.class);
            startActivity(intent);
            finish();
        });

    }

    private void clearErrorOnType(TextInputLayout til, TextInputEditText et) {
        et.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (til.getError() != null) {
                    til.setError(null);
                }
                if(errorSnackbar != null){
                    errorSnackbar.dismiss();
                    errorSnackbar = null;
                    viewModel.toIdle(); //prevents staying in error state and keeping the snackbar on rotation
                }

            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void tryLogin(){
        tilEmail.setError(null);
        tilPassword.setError(null);

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if(email.isEmpty()){
            tilEmail.setError(getString(R.string.error_email_required));
            etEmail.requestFocus();
            return;
        }else if (password.isEmpty()){
            tilPassword.setError(getString(R.string.error_password_required));
            etPassword.requestFocus();
            return;
        }

        viewModel.login(new LoginRequestDTO(email, password));
    }

    @Override
    public boolean onSupportNavigateUp() {
        Intent intent = new Intent(this, RegisterActivity.class);
        startActivity(intent);
        finish();
        return true;
    }
}
