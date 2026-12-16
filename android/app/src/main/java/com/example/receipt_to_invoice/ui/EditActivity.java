package com.example.receipt_to_invoice.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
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
import com.example.receipt_to_invoice.data.model.RegisterResponseDTO;
import com.example.receipt_to_invoice.data.model.UpdateMeRequestDto;
import com.example.receipt_to_invoice.ui.uistate.EditUiState;
import com.example.receipt_to_invoice.ui.uistate.MainEvent;
import com.example.receipt_to_invoice.viewmodel.EditViewModel;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EditActivity extends AppCompatActivity {

    private EditViewModel viewModel;
    private MaterialButton saveBtn;

    private ProgressBar progressBar;

    private Snackbar errorSnackbar;

    private TextInputLayout tilSocialCapital;
    private TextInputLayout tilSeries;

    private TextInputEditText etSocialCapital;
    private TextInputEditText etSeries;

    private LinearLayout llIbanContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit);
        View appBar = findViewById(R.id.appBarLayout);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            appBar.setPadding(0, systemBars.top, 0, 0);
            v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        setSupportActionBar(toolbar);

        setTitle(R.string.menu_edit);

        if(getSupportActionBar() != null)
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        saveBtn = findViewById(R.id.btnSave);
        progressBar = findViewById(R.id.editProgressBar);
        llIbanContainer = findViewById(R.id.llEditIbanContainer);
        tilSeries = findViewById(R.id.tilEditInvoiceSeries);
        tilSocialCapital = findViewById(R.id.tilEditSocialCapital);
        etSeries = findViewById(R.id.etEditInvoiceSeries);
        etSocialCapital = findViewById(R.id.etEditSocialCapital);


        viewModel = new ViewModelProvider(this).get(EditViewModel.class);
        viewModel.getEditUiState().observe(this, new Observer<EditUiState>() {
            @Override
            public void onChanged(EditUiState editUiState) {

                if(editUiState.status == EditUiState.STATUS.LOADING){
                    if(errorSnackbar != null)
                        errorSnackbar.dismiss();
                    saveBtn.setEnabled(false);
                    progressBar.setVisibility(View.VISIBLE);
                }else if(editUiState.status == EditUiState.STATUS.ERROR){
                    progressBar.setVisibility(View.GONE);
                    if(errorSnackbar != null)
                        errorSnackbar.dismiss();
                    errorSnackbar = Snackbar.make(findViewById(R.id.main), editUiState.errorMessage, Snackbar.LENGTH_INDEFINITE)
                            .setAction(getString(R.string.retry_action), v -> viewModel.retryLastAction());
                    errorSnackbar.show();
                    saveBtn.setEnabled(true);
                }else if(editUiState.status == EditUiState.STATUS.SUCCESS){ //SUCCESS
                    progressBar.setVisibility(View.GONE);
                    saveBtn.setEnabled(true);
                }
            }
        });

        viewModel.getEvents().observe(this, new Observer<MainEvent>() {
            @Override
            public void onChanged(MainEvent mainEvent) {
                if(mainEvent instanceof EditViewModel.FirmDataLoaded){

                    if (!mainEvent.consume())
                        return;

                    RegisterResponseDTO firmData = ((EditViewModel.FirmDataLoaded) mainEvent).firmData;
                    String socialCapital = firmData.getSocialCapital();
                    String series = firmData.getInvoiceSeries();
                    Map<String, String> ibanBankAccount = firmData.getIbanBankAccount();

                    etSocialCapital.setText(socialCapital);
                    etSeries.setText(series);

                    llIbanContainer.removeAllViews();
                    //Dynamically fill the IBAN container
                    if(ibanBankAccount != null && !ibanBankAccount.isEmpty()){
                        for(String iban: ibanBankAccount.keySet()){
                            addIbanRow(iban);
                        }
                    }else{
                        addIbanRow("");
                    }
                    updateIbanDeleteVisibility();
                }

                if(mainEvent instanceof EditViewModel.NavigateBack){
                    if (!mainEvent.consume())
                        return;
                    //MainActivity does not call finish when opening this activity, so it still sits below in the stack
                    //We just pop this activity out of the stack to return to the main activity
                    finish();
                }
            }
        });

        if(savedInstanceState == null)
            viewModel.fetchFirmData();
        else{
            etSeries.setText(savedInstanceState.getString("Series"));
            etSocialCapital.setText(savedInstanceState.getString("Social Capital"));
            //Dynamically rebuild the IBANS
            ArrayList<String> savedIbans = savedInstanceState.getStringArrayList("IBANS");
            llIbanContainer.removeAllViews();
            if(savedIbans != null && !savedIbans.isEmpty()){
                for(String iban: savedIbans){
                    addIbanRow(iban);
                }
            }else{
                addIbanRow("");
            }
            updateIbanDeleteVisibility();
        }

        findViewById(R.id.btnAddIban).setOnClickListener(v -> {
            addIbanRow("");
            updateIbanDeleteVisibility();
        });

        saveBtn.setOnClickListener(v -> {

            String socialCapital = etSocialCapital.getText().toString();
            String invoiceSeries = etSeries.getText().toString();
            //Gather ibans
            List<String> ibans = new ArrayList<>();
            for(int i = 0; i < llIbanContainer.getChildCount(); i++){
                View ibanField = llIbanContainer.getChildAt(i);

                TextInputEditText etIban = ibanField.findViewById(R.id.etRegisterIban);
                if(!etIban.getText().toString().trim().isEmpty())
                    ibans.add(etIban.getText().toString());
            }

            UpdateMeRequestDto updateMeRequestDto = new UpdateMeRequestDto(socialCapital, invoiceSeries, ibans);
            viewModel.updateFirm(updateMeRequestDto);
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {

        super.onSaveInstanceState(outState);
        outState.putString("Social Capital", etSocialCapital.getText().toString());
        outState.putString("Series", etSeries.getText().toString());
        //Dynamically save the IBANs
        ArrayList<String> ibans = new ArrayList<>();
        for(int i = 0; i < llIbanContainer.getChildCount(); i++){
            View ibanField = llIbanContainer.getChildAt(i);

            TextInputEditText etIban = ibanField.findViewById(R.id.etRegisterIban);
            String iban = etIban.getText() != null ? etIban.getText().toString() : "";
            ibans.add(iban);
        }
        outState.putStringArrayList("IBANS", ibans);
    }

    private void addIbanRow(String iban){
        View ibanField = LayoutInflater.from(llIbanContainer.getContext()).inflate(R.layout.item_register_iban, llIbanContainer, false);

        TextInputEditText etIban = ibanField.findViewById(R.id.etRegisterIban);
        TextInputLayout tilIban = ibanField.findViewById(R.id.tilRegisterIban);
        if(iban != null && !iban.isEmpty()){
            etIban.setText(iban);
            tilIban.setHelperText(null);
        }

        MaterialButton btnRemove = ibanField.findViewById(R.id.btnRemoveIban);
        btnRemove.setOnClickListener(v -> {
            llIbanContainer.removeView(ibanField);
            updateIbanDeleteVisibility();
        });

        llIbanContainer.addView(ibanField);
    }

    public void updateIbanDeleteVisibility(){

        if(llIbanContainer.getChildCount() >= 2){
            for(int i = 0; i < llIbanContainer.getChildCount(); i++){
                llIbanContainer.getChildAt(i).findViewById(R.id.btnRemoveIban).setVisibility(View.VISIBLE);
            }
        }else{
            for(int i = 0; i < llIbanContainer.getChildCount(); i++){
                llIbanContainer.getChildAt(i).findViewById(R.id.btnRemoveIban).setVisibility(View.GONE);
            }
        }

    }
}