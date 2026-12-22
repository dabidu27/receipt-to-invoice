package com.example.receipt_to_invoice.data.api;

import android.content.Context;

import com.example.receipt_to_invoice.tokens.AuthInterceptor;
import com.example.receipt_to_invoice.tokens.TokenManager;
import com.example.receipt_to_invoice.tokens.TokenRefreshAuthenticator;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    public static volatile ApiClient instance; //volatile makes sure that when a change is done to the variable, it is visible to all other threads - in the case of multiple concurrent threads trying to grab an instance that does not exist yet, instance will be created by only one of the threads, and the other threads have to know that the instance was created to avoid creating it again

    private InvoiceSummaryApi invoiceSummaryApi;

    private final TokenManager tokenManager;

    private ApiClient(){

        tokenManager = new TokenManager();

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .addInterceptor(new AuthInterceptor(tokenManager))
                .authenticator(new TokenRefreshAuthenticator(tokenManager))
                .build();

        Retrofit retrofit = new Retrofit.Builder().baseUrl("https://receipt-to-invoice.vercel.app/").
                client(client).
                addConverterFactory(GsonConverterFactory.create()).build();
        invoiceSummaryApi = retrofit.create(InvoiceSummaryApi.class);
    }

    //All the multiple calls should use the same ApiClient - this is the point of the singleton pattern
    //The calls should not instantiate different ApiClient objects, but rather use the same one
    //The OkHttpClient has a thread pool with multiple connections, so more calls can be made on the same client, we do not need different clients
    //Moreover, creating more instances of ApiClient would create more instances of TokenManager, which, remeber, has a synchronized(this) block to prevent overwriting just acquired refresh tokens by concurrent calls - with multiple instances, each instance will have "their own this", and the lock will not work
    //If multiple calls happen at the same time, the calls will all see instance == null, and each will create their own instance
    //We have to syncronize, and inside a synchronized block create a new instance, but only after checking that an instance does not already exist
    //If 2 threads call getInstance at the same time (for example, 2 background threads making a call to the backend at the same time)
    //they will first check if the instance exists (!= null) - if it does, they both grab it (they grab a copy/a reference to the instance)
    //If it does not exist, only 1 has to create the instance, to avoid creating it twice - that's why we synchronize - the first thread to get the lock will create the instance
    //The second thread, once it acquires the lock, it will enter the block, it will see that the instance was create (!= null), and it will not create it again
    //Now, they both can grab the instance safely
    public static ApiClient getInstance(){

        if(instance != null)
            return instance;

        synchronized (ApiClient.class){
            if(instance == null)
                instance = new ApiClient();
        }

        return instance;
    }

    public TokenManager getTokenManager(){
        return tokenManager; //expose it so the login request can save the tokens
    }

    public InvoiceSummaryApi getInvoiceSummaryApi(){
        return invoiceSummaryApi;
    }
}

