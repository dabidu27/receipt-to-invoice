package com.example.receipt_to_invoice.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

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
import com.example.receipt_to_invoice.viewmodel.AuthViewModel;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {

    public static String EXTRA_EMAIL = "EMAIL";
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private Button btnLogin;

    private AuthViewModel viewModel;

    private Snackbar errorSnackbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etEmail = findViewById(R.id.etLoginEmail);
        etPassword = findViewById(R.id.etLoginPassword);
        btnLogin = findViewById(R.id.btnLogin);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getIsLoading().observe(this, new Observer<Boolean>() {
            @Override
            public void onChanged(Boolean aBoolean) {
                btnLogin.setEnabled(!Boolean.TRUE.equals(aBoolean));
            }
        });

        viewModel.getErrorMessage().observe(this, new Observer<String>() {
            @Override
            public void onChanged(String s) {
                if(s != null && !s.isEmpty()){
                    if(errorSnackbar != null)
                        errorSnackbar.dismiss();
                    errorSnackbar = Snackbar.make(findViewById(R.id.main), s, Snackbar.LENGTH_INDEFINITE)
                            .setAnchorView(btnLogin)
                            .setAction("Incearca din nou", v -> {
                                LoginActivity.this.tryLogin();
                            });
                    errorSnackbar.show();
                }else{
                    if(errorSnackbar != null) {
                        errorSnackbar.dismiss();
                        errorSnackbar = null;
                    }
                }
            }
        });

        viewModel.getCanAdvanceLogin().observe(this, new Observer<LoginResponseDTO>() {
            @Override
            public void onChanged(LoginResponseDTO loginResponseDTO) {
                if(loginResponseDTO == null)
                    return;
                String accessToken = loginResponseDTO.getAccessToken();
                String refreshToken = loginResponseDTO.getRefreshToken();
                //Save the tokens
                ApiClient.getInstance().getTokenManager().saveTokens(accessToken, refreshToken);
                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                finish();
                startActivity(intent);
                viewModel.clearCanAdvanceLogin();
            }
        });

        btnLogin.setOnClickListener(v -> {
            tryLogin();
        });

    }

    private void tryLogin(){
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if(email.isEmpty()){
            etEmail.setError("Email-ul este obligatoriu");
            etEmail.requestFocus();
            return;
        }else if (password.isEmpty()){
            etPassword.setError("Parola este obligatorie");
            etPassword.requestFocus();
            return;
        }

        viewModel.login(new LoginRequestDTO(email, password));
    }
}
