package com.example.receipt_to_invoice.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;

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
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public class RegisterActivity extends AppCompatActivity {

    //2864518
    //{"RO21 INGB 0000 9999 0123 4567": "ING", "RO63 RNCB 0082 0123 4567 0001": "BCR (Banca Comercială Română)"}

    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputLayout tilCui;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextInputEditText etCui;

    private MaterialButton btnRegister;

    private AuthViewModel viewModel;

    private Snackbar errorSnackbar;

    private LinearLayout llRegisterIbanContainer;

    private MaterialButton btnAddIban;

    private TextInputEditText etSocialCapital;

    private TextInputEditText etInvoiceSeries;

    private ProgressBar registerProgressBar;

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
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tilEmail = findViewById(R.id.tilRegisterEmail);
        tilPassword = findViewById(R.id.tilRegisterPassword);
        tilCui = findViewById(R.id.tilRegisterCui);
        etCui = findViewById(R.id.etRegisterCui);
        etEmail = findViewById(R.id.etRegisterEmail);
        etPassword = findViewById(R.id.etRegisterPassword);

        clearErrorOnType(tilEmail, etEmail);
        clearErrorOnType(tilPassword, etPassword);
        clearErrorOnType(tilCui, etCui);
        btnRegister = findViewById(R.id.btnRegister);
        registerProgressBar = findViewById(R.id.registerProgressBar);
        etSocialCapital = findViewById(R.id.etRegisterSocialCapital);
        etInvoiceSeries = findViewById(R.id.etRegisterInvoiceSeries);
        clearErrorOnType(findViewById(R.id.tilRegisterSocialCapital), etSocialCapital);
        clearErrorOnType(findViewById(R.id.tilRegisterInvoiceSeries), etInvoiceSeries);
        llRegisterIbanContainer = findViewById(R.id.llRegisterIbanContainer);
        btnAddIban = findViewById(R.id.btnAddIban);
        //Set up the remove visibility on the default first iban row
        if (llRegisterIbanContainer.getChildCount() > 0) {
            setupIbanItem(llRegisterIbanContainer.getChildAt(0));
        }
        updateRemoveVisibility();

        if(savedInstanceState != null){
            etEmail.setText(savedInstanceState.getString("Email", ""));
            etPassword.setText(savedInstanceState.getString("Password", ""));
            etCui.setText(savedInstanceState.getString("CUI", ""));
            etSocialCapital.setText(savedInstanceState.getString("Social Capital", ""));
            etInvoiceSeries.setText(savedInstanceState.getString("Serie", ""));

            //Recreate an iban item row for each saved iban
            ArrayList<String> ibans = savedInstanceState.getStringArrayList("Ibans");
            if (ibans != null && !ibans.isEmpty()) {
                //The container has 1 default row, so just remove it so we can recreate everything from scratch
                llRegisterIbanContainer.removeAllViews();
                for(int i = 0; i < ibans.size(); i++){
                    View ibanItem = LayoutInflater.from(this).inflate(R.layout.item_register_iban, llRegisterIbanContainer, false);
                    TextInputEditText etIban = ibanItem.findViewById(R.id.etRegisterIban);
                    etIban.setText(ibans.get(i));
                    //Set up the remove visibility
                    setupIbanItem(ibanItem);
                    //Add it to the container
                    llRegisterIbanContainer.addView(ibanItem);
                    updateRemoveVisibility();
                }
            }
        }

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getAuthUiState().observe(this, new Observer<AuthUiState>() {
            @Override
            public void onChanged(AuthUiState authUiState) {
                if(authUiState.status == AuthUiState.STATUS.IDLE){
                    registerProgressBar.setVisibility(View.GONE);
                    btnRegister.setEnabled(true);
                    if(errorSnackbar != null) {
                        errorSnackbar.dismiss();
                        errorSnackbar = null;
                    }
                }else if (authUiState.status == AuthUiState.STATUS.LOADING){
                    registerProgressBar.setVisibility(View.VISIBLE);
                    btnRegister.setEnabled(false);
                    //Clear the old snackbar if we retry
                    if (errorSnackbar != null) {
                        errorSnackbar.dismiss();
                        errorSnackbar = null;
                    }
                }else if (authUiState.status == AuthUiState.STATUS.ERROR){
                    registerProgressBar.setVisibility(View.GONE);
                    if(errorSnackbar != null)
                        errorSnackbar.dismiss();
                    errorSnackbar = Snackbar.make(findViewById(R.id.main), authUiState.errorMessage, Snackbar.LENGTH_INDEFINITE)
                            .setAction(R.string.retry_action, v -> {
                                RegisterActivity.this.tryRegister();
                            });
                    errorSnackbar.show();
                    btnRegister.setEnabled(true);
                }else if(authUiState.status == AuthUiState.STATUS.SUCCESS){
                    registerProgressBar.setVisibility(View.GONE);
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

        //Add another item_register_iban item to the container
        btnAddIban.setOnClickListener(v -> {
            //Inflate it
            View ibanItem = LayoutInflater.from(this).inflate(R.layout.item_register_iban, llRegisterIbanContainer, false);
            //Set up functionality to the remove button on it
            setupIbanItem(ibanItem);
            //Add it to the container
            llRegisterIbanContainer.addView(ibanItem);
            //Show the remove iban buttons for each iban item if we have more than 2 ibans, otherwise hide them
            updateRemoveVisibility();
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

    private void clearErrorOnType(TextInputLayout til, TextInputEditText et) {
        et.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (til != null && til.getError() != null) {
                    til.setError(null);
                }
                if(errorSnackbar != null){
                    errorSnackbar.dismiss();
                    errorSnackbar = null;
                    viewModel.toIdle();
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void tryRegister(){
        tilEmail.setError(null);
        tilPassword.setError(null);
        tilCui.setError(null);

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String cui = etCui.getText().toString().trim();

        if(email.isEmpty()){
            tilEmail.setError(getString(R.string.error_email_required));
            etEmail.requestFocus();
            return;
        }else if (password.isEmpty()){
            tilPassword.setError(getString(R.string.error_password_required));
            etPassword.requestFocus();
            return;
        }else if (cui.isEmpty()){
            tilCui.setError(getString(R.string.error_cui_required));
            etCui.requestFocus();
            return;
        }

        String socialCapital = etSocialCapital.getText().toString().trim();
        if (socialCapital.isEmpty()) socialCapital = null;
        String invoiceSeries = etInvoiceSeries.getText().toString().trim();
        if (invoiceSeries.isEmpty()) invoiceSeries = null;

        //Get all the ibans in a list
        List<String> ibans = new ArrayList<>();
        for(int i = 0; i < llRegisterIbanContainer.getChildCount(); i++){
            View ibanItem = llRegisterIbanContainer.getChildAt(i);
            if(ibanItem == null) continue;
            TextInputEditText etIban = ibanItem.findViewById(R.id.etRegisterIban);
            if(etIban != null){
                if(!etIban.getText().toString().trim().isEmpty()){
                    ibans.add(etIban.getText().toString().trim());
                }
            }
        }

        RegisterRequestDTO registerRequest = new RegisterRequestDTO(email, password, cui, ibans, socialCapital, invoiceSeries);
        viewModel.register(registerRequest);
    }

    //Add functionality to the remove button on an iban row
    private void setupIbanItem(View ibanItem){
        TextInputLayout tilIban = ibanItem.findViewById(R.id.tilRegisterIban);
        TextInputEditText etIban = ibanItem.findViewById(R.id.etRegisterIban);
        if (etIban != null) {
            clearErrorOnType(tilIban, etIban);
        }

        MaterialButton btnRemove = ibanItem.findViewById(R.id.btnRemoveIban);
        if(btnRemove != null)
            btnRemove.setOnClickListener(v -> {
                llRegisterIbanContainer.removeView(ibanItem);
                updateRemoveVisibility();
                if (errorSnackbar != null) {
                    errorSnackbar.dismiss();
                    errorSnackbar = null;
                    viewModel.toIdle();
                }
            });
    }


    //Show the remove iban buttons for each iban item if we have more than 2 ibans, otherwise hide them
    private void updateRemoveVisibility(){
        int noIbans = llRegisterIbanContainer.getChildCount();
        for(int i = 0; i < noIbans; i++){
            View ibanChild = llRegisterIbanContainer.getChildAt(i);
            MaterialButton btnRemove = ibanChild.findViewById(R.id.btnRemoveIban);
            if(btnRemove == null) continue;
            if(noIbans >= 2){
                btnRemove.setVisibility(View.VISIBLE);
            }else{
                btnRemove.setVisibility(View.GONE);
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("Email", etEmail.getText().toString());
        outState.putString("Password", etPassword.getText().toString());
        outState.putString("CUI", etCui.getText().toString());
        outState.putString("Social Capital", etSocialCapital.getText().toString());
        outState.putString("Serie", etInvoiceSeries.getText().toString());

        //Get all the ibans in a list
        ArrayList<String> ibans = new ArrayList<>();
        for(int i = 0; i < llRegisterIbanContainer.getChildCount(); i++){
            View ibanItem = llRegisterIbanContainer.getChildAt(i);
            if(ibanItem == null) continue;
            TextInputEditText etIban = ibanItem.findViewById(R.id.etRegisterIban);
            if(etIban != null){
                if(!etIban.getText().toString().trim().isEmpty()){
                    ibans.add(etIban.getText().toString().trim());
                }
            }
        }

        //Save the list
        outState.putStringArrayList("Ibans", ibans);

    }
}
