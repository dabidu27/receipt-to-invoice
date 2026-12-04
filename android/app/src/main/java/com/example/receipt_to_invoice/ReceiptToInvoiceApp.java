package com.example.receipt_to_invoice;

import android.app.Application;
import android.content.Context;

//Class that provides global application context, needed by the Authenticator
public class ReceiptToInvoiceApp extends Application {

    private static Context appContext;

    @Override
    public void onCreate() {
        super.onCreate();
        appContext = getApplicationContext();
    }

    public static Context getAppContext() {
        return appContext;
    }
}
