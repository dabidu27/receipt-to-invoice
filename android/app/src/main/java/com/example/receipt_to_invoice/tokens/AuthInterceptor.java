package com.example.receipt_to_invoice.tokens;

import androidx.annotation.NonNull;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;


//Runs on every request, skips auth requests, and attaches the token to the request, when the token exists
public class AuthInterceptor implements Interceptor {

    private final TokenManager tokenManager;

    public AuthInterceptor(@NonNull TokenManager tokenManager){
        this.tokenManager = tokenManager;
    }


    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {

        //Get the request - intercept it the way it currently is
        Request request = chain.request();
        //Get the url path
        String path = request.url().encodedPath();
        //Skip auth requests
        if(path.startsWith("/api/auth/login") || path.startsWith("/api/auth/refresh") || path.startsWith("/api/auth/register") || path.startsWith("/api/auth/logout")){
            return chain.proceed(request); //Proceed with the original request
        }

        String accessToken = tokenManager.getAccessToken();
        //Build the new request from the old one, by attaching the authorization header
        String authorizationHeader = accessToken != null ? "Bearer " + accessToken : "Bearer "; //"Bearer" alone will faild => unauthorized, which is what we want when the accessToken does not exist
        Request authorizedRequest = request.newBuilder().header("Authorization", authorizationHeader).build();
        return chain.proceed(authorizedRequest); //Proceed with the authorized request, that has the authorization token

        //If the jwt does not exist, the request will fail with 401 and the Authenticator will refresh the token

    }
}
