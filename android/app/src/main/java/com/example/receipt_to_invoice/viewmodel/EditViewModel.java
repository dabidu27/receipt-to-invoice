package com.example.receipt_to_invoice.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.receipt_to_invoice.data.model.RegisterResponseDTO;
import com.example.receipt_to_invoice.data.model.UpdateMeRequestDto;
import com.example.receipt_to_invoice.data.repository.EditRepository;
import com.example.receipt_to_invoice.ui.uistate.EditUiState;
import com.example.receipt_to_invoice.ui.uistate.MainEvent;

public class EditViewModel extends ViewModel {

    //When we enter the activity (when the activity is created), we fetch the firm data
    //Without this event, we would fill the fields on the success state
    //But, the user might change the data afterwards
    //When the screen is rotated, the state observer is called again, and the view model remembered the last state - success =>
    //=> if the fields are filled when the fetched data inside the success state branch, the fields will be filled again with the initial fetched data, even though the user just changed the data => the user changes will be overwritten
    //What we need is that the fields are filled only once, and afterwards the field function with what the user inputs (or not) in them => One-off event
    //The success state branch will only take care of enabling the save button back and hiding the progress bar
    public class FirmDataLoaded extends MainEvent{
        public RegisterResponseDTO firmData;

        public FirmDataLoaded(RegisterResponseDTO firmData) {
            this.firmData = firmData;
        }
    };

    //Same thing happens after we update the firm data. We want to leave the activity, but this only fires once => one-off event
    public class NavigateBack extends MainEvent{}

    private final EditRepository repository = EditRepository.getInstance();
    private final MutableLiveData<EditUiState> editUiState = new MutableLiveData<>(EditUiState.loading());
    public LiveData<EditUiState> getEditUiState(){
        return editUiState;
    }

    private final MutableLiveData<MainEvent> events = new MutableLiveData<>();
    public LiveData<MainEvent> getEvents(){
        return events;
    }

    private Runnable lastAction;

    public EditViewModel(){

    }

    public void fetchFirmData(){

        lastAction = this::fetchFirmData;
        editUiState.setValue(EditUiState.loading());

        repository.getFirmData(new EditRepository.FirmCallback() {
            @Override
            public void onSuccess(RegisterResponseDTO firmData) {
                editUiState.setValue(EditUiState.success());
                events.setValue(new FirmDataLoaded(firmData));
            }

            @Override
            public void onError(String message) {
                editUiState.setValue(EditUiState.error(message));
            }
        });

    }

    public void updateFirm(UpdateMeRequestDto updateMeRequestDto){

        lastAction = () -> updateFirm(updateMeRequestDto);
        editUiState.setValue(EditUiState.loading());

        repository.updateFirmData(updateMeRequestDto, new EditRepository.FirmCallback() {
            @Override
            public void onSuccess(RegisterResponseDTO firmData) {
                editUiState.setValue(EditUiState.success());
                events.setValue(new NavigateBack());
            }

            @Override
            public void onError(String message) {
                editUiState.setValue(EditUiState.error(message));
            }
        });

    }

    public void retryLastAction(){
        if(lastAction != null)
            lastAction.run();
    }

}
