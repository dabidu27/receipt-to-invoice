package com.example.receipt_to_invoice.ui.uistate;

public abstract class MainEvent{
    private boolean hasBeenHandled = false;
    public boolean consume(){
        if(hasBeenHandled == true)
            return false;
        hasBeenHandled = true;
        return true;
    }
}
