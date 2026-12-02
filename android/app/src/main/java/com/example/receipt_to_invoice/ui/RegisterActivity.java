package com.example.receipt_to_invoice.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.receipt_to_invoice.R;
import com.example.receipt_to_invoice.data.model.RegisterRequestDTO;
import com.example.receipt_to_invoice.data.model.RegisterResponseDTO;
import com.example.receipt_to_invoice.viewmodel.AuthViewModel;
import com.example.receipt_to_invoice.viewmodel.InvoiceViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextInputEditText etCui;

    private MaterialButton btnRegister;

    private AuthViewModel viewModel;

    private Snackbar errorSnackbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etCui = findViewById(R.id.etRegisterCui);
        etEmail = findViewById(R.id.etRegisterEmail);
        etPassword = findViewById(R.id.etRegisterPassword);
        btnRegister = findViewById(R.id.btnRegister);

        if(savedInstanceState != null){
            etEmail.setText(savedInstanceState.getString("Email", ""));
            etPassword.setText(savedInstanceState.getString("Password", ""));
            etCui.setText(savedInstanceState.getString("CUI", ""));
        }

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getIsLoading().observe(this, new Observer<Boolean>() {
            @Override
            public void onChanged(Boolean aBoolean) {
                btnRegister.setEnabled(!Boolean.TRUE.equals(aBoolean));
            }
        });

        viewModel.getErrorMessage().observe(this, new Observer<String>() {
            @Override
            public void onChanged(String s) {
                if(s != null && !s.isEmpty()){
                    if(errorSnackbar != null)
                        errorSnackbar.dismiss();
                    errorSnackbar = Snackbar.make(findViewById(R.id.main), s, Snackbar.LENGTH_INDEFINITE)
                            .setAnchorView(btnRegister)
                            .setAction("Incearca din nou", v -> {
                                RegisterActivity.this.tryRegister();
                            });
                    errorSnackbar.show();
                }
            }
        });

        viewModel.getCanAdvance().observe(this, new Observer<RegisterResponseDTO>() {
            @Override
            public void onChanged(RegisterResponseDTO registerResponseDTO) {
                if(registerResponseDTO != null){
                    //Go to login - prefill email
                    Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                    intent.putExtra(LoginActivity.EXTRA_EMAIL, registerResponseDTO.getEmail());
                    startActivity(intent);
                    finish(); //remove the register activity from the stack so the user cannot go back to this
                    viewModel.clearCanAdvance();
                }
            }
        });

        btnRegister.setOnClickListener(v -> {
            this.tryRegister();
        });

        findViewById(R.id.btnGoToLogin).setOnClickListener(v -> {
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            finish();
        });
    }

    private void tryRegister(){
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String cui = etCui.getText().toString().trim();

        if(email.isEmpty()){
            etEmail.setError("Email-ul este obligatoriu");
            etEmail.requestFocus();
            return;
        }else if (password.isEmpty()){
            etPassword.setError("Parola este obligatorie");
            etPassword.requestFocus();
            return;
        }else if (cui.isEmpty()){
            etCui.setError("CUI-ul este obligatoriu");
            etCui.requestFocus();
            return;
        }


        RegisterRequestDTO registerRequest = new RegisterRequestDTO(email, password, cui);
        viewModel.register(registerRequest);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("Email", etEmail.getText().toString());
        outState.putString("Password", etPassword.getText().toString());
        outState.putString("CUI", etCui.getText().toString());
    }
}
