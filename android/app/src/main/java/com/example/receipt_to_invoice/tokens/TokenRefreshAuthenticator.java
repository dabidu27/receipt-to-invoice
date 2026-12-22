package com.example.receipt_to_invoice.tokens;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.receipt_to_invoice.ReceiptToInvoiceApp;
import com.example.receipt_to_invoice.data.model.LoginResponseDTO;
import com.example.receipt_to_invoice.data.repository.InvoiceRepository;
import com.example.receipt_to_invoice.ui.LoginActivity;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Authenticator;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.Route;

//The Authenticator is automatically used when a request fails with 401 (unauthorized), by .authenticate being called
public class TokenRefreshAuthenticator implements Authenticator {

    private final TokenManager tokenManager;

    //We need a separate client that makes a call to the refresh token endpoint, to get the new pair of tokens
    private final OkHttpClient client;

    private final Gson gson = new Gson();

    private final Handler mainHandler = new Handler(Looper.getMainLooper());


    public TokenRefreshAuthenticator(TokenManager tokenManager) {
        this.tokenManager = tokenManager;
        client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    @Nullable
    @Override
    public Request authenticate(@Nullable Route route, @NonNull Response response) throws IOException {

        //This method will be called again and again until we can make the request - we stop this to prevent infinite loops, we only allow a number of retries
        //This only counts how many times the initial request is made and retried, not the refresh call, because the refresh call uses a separate client
        //So the first request is made, if it fails with 401, this authenticator gets the new pair of tokens
        //Then, the request is tried again - it should pass, as we just got a new token
        //But, if the session is really expired, we will, theoretically the second request will fail again with 401, and the authenticator will try to grab a new pair of tokens again, the request will be tried again, it will fail with 401 and so on
        //This is why we allow only the initial request and the retry after the authenticator grabs a new pair of tokens
        //Notice that the authenticator is not on the chain of the request, like the interceptor, it is a separate api call before the retry
        //Practically, if the authenticator fails to grab a new pair of tokens, the user will be moved to the login page - the session is expired
        int count = 1;
        Response prior = response;
        while((prior = prior.priorResponse()) != null){ //Go back to every request made
            count++;
        }
        if(count >= 2)
            return null;
        //Ignore 401s coming from login/refresh itself
        String path = response.request().url().encodedPath();
        if (path.startsWith("/api/auth/login") || path.startsWith("/api/auth/refresh") || path.startsWith("/api/auth/logout")) {
            return null;
        }

        //Get refresh token
        String refreshToken = tokenManager.getRefreshToken();
        //If we do not have a refresh token, it means the session is truly expired
        if(refreshToken == null || refreshToken.isBlank()){
            handleSessionExpired(); //move the user to the login page
            return null;
        }

        //Otherwise, make a request for the new pair
        //API calls are on different threads, so we need some locks for safety
        synchronized (this){
            //Another request may have updated the tokens while this request waited for the lock
            //Check this, if this happened, attach the updated jwt to the request, do not generate a new one
            String accessToken = tokenManager.getAccessToken();
            String failedHeader = response.request().header("Authorization");
            if(accessToken != null && failedHeader != null && !failedHeader.equals("Bearer " + accessToken)){
                return response.request().newBuilder().header("Authorization", "Bearer " + accessToken).build();
            }

            //Otherwise, make the call for a new pair
            JsonObject body = new JsonObject();
            body.addProperty("refreshToken", refreshToken);
            //Build the request
            Request request = new Request.Builder().url("https://receipt-to-invoice.vercel.app/api/auth/refresh").post(RequestBody.create(gson.toJson(body), MediaType.get("application/json; charset=utf-8"))).build();
            try(Response refreshResponse = client.newCall(request).execute()){
                //If we cannot get the refresh token, it means the session is expired
                if(!refreshResponse.isSuccessful() || refreshResponse.body() == null){
                    if(refreshResponse.code() == 401 || refreshResponse.code() == 403) //Meaning unauthorized - we consider a session expired only if the refresh call failed with unauthorized code, not with any other code or with a network failure
                        handleSessionExpired();
                    return null;
                }

                //If the request was successful
                String jsonResponse = refreshResponse.body().string();
                LoginResponseDTO responseBody = gson.fromJson(jsonResponse, LoginResponseDTO.class);
                if(responseBody != null){
                    String newRefresh = responseBody.getRefreshToken();
                    String newAccess = responseBody.getAccessToken();
                    if(newAccess != null && newRefresh != null){
                        tokenManager.saveTokens(newAccess, newRefresh);
                        //Attach the newly obtained token
                        return response.request().newBuilder()
                                .header("Authorization", "Bearer " + newAccess)
                                .build();
                    }
                }
                return null;
            }catch (Exception e) { //On a network failure, we do not consider the session expired, we don't move the user to login
                return null;
            }
        }
    }

    private void handleSessionExpired(){
        //remove the stale tokens
        tokenManager.clearTokens();
        //Move the user to login page
        mainHandler.post(() -> {
            Context appContext = ReceiptToInvoiceApp.getAppContext();
            Intent intent = new Intent(appContext, LoginActivity.class);
            //Because we are not calling startActivity from an Activity, but from a context, which as no UI screen or back stack, Android would throw an exception
            //The FLAG_ACTIVITY_NEW_TASK flag tells Android to locate the app's existing task (window/stack) or create a new one to host LoginActivity
            //The CLEAR_TASK flag destroys every activity sitting on the task's back stack before launching the LoginActivity, so the user stays there
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            appContext.startActivity(intent);
        });
    }

}
