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
import com.example.receipt_to_invoice.data.api.ApiClient;
import com.example.receipt_to_invoice.data.model.RegisterRequestDTO;
import com.example.receipt_to_invoice.data.model.RegisterResponseDTO;
import com.example.receipt_to_invoice.ui.uistate.AuthUiState;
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

        //This is the launcher activity
        //So, in here we will check if the user has an active session, so we can move the user directly to the main activity, keeping them logged in
        //We will check if the user has a refresh token, not an active jwt
        //The jwt has a short TTL and keeps getting refreshed. A session is considered not expired if the refresh token still exists so the jwt can be refreshed
        //So, we check if we have a refresh token saved in encrypted preferences
        //If we do, the user is considered still logged in, because it can use that token to refresh the jwt, and we skip log in
        //If there is no valid jwt, the authenticator will try to refresh the token
        //The saved refresh could be indeed expired (if it was saved more than 30 days ago and never changed), but the expiry is checked by the server.
        //If the refresh token is indeed expired, the backend will return 401 on the refresh and the user will be moved back again to the login page

        //We have to make the move to the main activity (skipping register and login) before setContentView
        if(ApiClient.getInstance().getTokenManager().hasSession()){
            Intent intent = new Intent(this, MainActivity.class);
            startActivity(intent);
            finish();
            return; //stop initializing this activity
        }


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
        viewModel.getAuthUiState().observe(this, new Observer<AuthUiState>() {
            @Override
            public void onChanged(AuthUiState authUiState) {
                if(authUiState.status == AuthUiState.STATUS.IDLE){
                    btnRegister.setEnabled(true);
                    if(errorSnackbar != null) {
                        errorSnackbar.dismiss();
                        errorSnackbar = null;
                    }
                }else if (authUiState.status == AuthUiState.STATUS.LOADING){
                    btnRegister.setEnabled(false);
                    //Clear the old snackbar if we retry
                    if (errorSnackbar != null) {
                        errorSnackbar.dismiss();
                        errorSnackbar = null;
                    }
                }else if (authUiState.status == AuthUiState.STATUS.ERROR){
                    if(errorSnackbar != null)
                        errorSnackbar.dismiss();
                    errorSnackbar = Snackbar.make(findViewById(R.id.main), authUiState.errorMessage, Snackbar.LENGTH_INDEFINITE)
                            .setAnchorView(btnRegister)
                            .setAction("Incearca din nou", v -> {
                                RegisterActivity.this.tryRegister();
                            });
                    errorSnackbar.show();
                    btnRegister.setEnabled(true);
                }else if(authUiState.status == AuthUiState.STATUS.SUCCESS){
                    if(authUiState.registerResponse != null){
                        //Go to login - prefill email
                        Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                        intent.putExtra(LoginActivity.EXTRA_EMAIL, authUiState.registerResponse.getEmail());
                        startActivity(intent);
                        finish(); //remove the register activity from the stack so the user cannot go back to this
                    }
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
