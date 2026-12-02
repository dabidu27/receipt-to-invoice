package com.example.receipt_to_invoice.data.api;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    public static ApiClient instance;

    private InvoiceSummaryApi invoiceSummaryApi;

    private ApiClient(){

        //Attach logger
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(logging).build();

        Retrofit retrofit = new Retrofit.Builder().baseUrl("http://localhost:8080/").client(client).addConverterFactory(GsonConverterFactory.create()).build();
        invoiceSummaryApi = retrofit.create(InvoiceSummaryApi.class);
    }

    public static ApiClient getInstance(){
        if(instance == null)
            instance = new ApiClient();
        return instance;
    }

    public InvoiceSummaryApi getInvoiceSummaryApi(){
        return invoiceSummaryApi;
    }
}

