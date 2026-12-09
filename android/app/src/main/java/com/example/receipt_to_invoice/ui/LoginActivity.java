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
import com.example.receipt_to_invoice.ui.uistate.AuthUiState;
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
                }else if (authUiState.status == AuthUiState.STATUS.LOADING){
                    btnLogin.setEnabled(false);
                    //Clear the old snackbar if we retry
                    if (errorSnackbar != null) {
                        errorSnackbar.dismiss();
                        errorSnackbar = null;
                    }
                }else if (authUiState.status == AuthUiState.STATUS.ERROR){
                    if(errorSnackbar != null)
                        errorSnackbar.dismiss();
                    errorSnackbar = Snackbar.make(findViewById(R.id.main), authUiState.errorMessage, Snackbar.LENGTH_INDEFINITE)
                            .setAnchorView(btnLogin)
                            .setAction("Incearca din nou", v -> {
                                LoginActivity.this.tryLogin();
                            });
                    errorSnackbar.show();
                    btnLogin.setEnabled(true);

                }else if(authUiState.status == AuthUiState.STATUS.SUCCESS){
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
