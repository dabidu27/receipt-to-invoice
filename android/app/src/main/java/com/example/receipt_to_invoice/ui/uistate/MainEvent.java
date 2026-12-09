package com.example.receipt_to_invoice.ui.uistate;

//We need this class to provide the consume event mechanism to the event classes
//An event being consumed meant it already happened once after it was created (emphasis on after it was created)
//When we come back on the main activity after opening a pdf preview for example, the activity wakes up its observers
//The viewmodel holds the last data it had (it is not recreated), and the onChanged methods are called
//This is good for the things drawn on the screen, as we need them redrawn everytime, but for one-off events (like clicks on a button), we need them to happen only when WE start them (like when WE click the button)
//If we do not check that the event already happened once after its creation, when the onChanged method is called for the events observer, the event will run again unprompted by us
//In plain terms, for example, after we logout, go to the login screen, login again, and come back to the main activity, we would be redirected to the login screen again
//Emphasis on after it was created, because every triggering of the event (for example every click on the button for logout), creates a new MainEvent object (meaning an event class that extends MainEvent, like NavigateToLogout)
//So the event is not forced to run 1 time in total, it is forced to run only 1 time after it was triggered, to avoid being done again when we comeback to the activity
public abstract class MainEvent{
    private boolean hasBeenHandled = false;
    public boolean consume(){
        if(hasBeenHandled == true)
            return false;
        hasBeenHandled = true;
        return true;
    }
}
