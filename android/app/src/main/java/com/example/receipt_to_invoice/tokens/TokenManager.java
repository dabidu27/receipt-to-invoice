package com.example.receipt_to_invoice.tokens;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import com.example.receipt_to_invoice.ReceiptToInvoiceApp;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.concurrent.atomic.AtomicReference;

public class TokenManager {

    private static final String PREFS_FILE = "secure_auth_prefs";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";

    private SharedPreferences sharedPrefs;

    //AtomicReference is thread-safe - it allows multiple threads to access and update the reference safely without using locks
    //Also keep the jwt in memory for speed - we only get it from file when we don't have the jwt in memory already
    private final AtomicReference<String> cachedAccessToken = new AtomicReference<>(null);

    public TokenManager(){

        //Initialize the encrypted shared preferences
        this.sharedPrefs = initEncryptedSharedPreferences(ReceiptToInvoiceApp.getAppContext());
        //Warm-up the jwt from file - bring it into memory - if the jwt for the user exists and it is saved in shared preferences, the first request will have it, so the user does not need to log in again
        cachedAccessToken.set(this.sharedPrefs.getString(KEY_ACCESS_TOKEN, null));
    }

    //The methods that read and write tokens have to be synchronized, as TokenManager has only 1 instance shared by multiple threads (by sharing only 1 instance of ApiClient, only 1 instance of TokenMangaer is ever created)
    //Let's say 1 OkHttpWorker calls getAccessToken() to get the jwt and attach it to the request, and 1 Authenticator thread calls clearTokens(), because the user session is expired, at the same time
    //Without synchronization and locks, this is what can happen:
    //The OkHttpWorker checks the cached token and sees it is empty => it gets it from the file, BEFORE getting to update the cached in-memory variable
    //The execution moves to the Authenticator thread, which clears the in-memory variable and the files
    //The execution comes back to the OkHttpWorker thread, which only now updates the in-memory variable
    //So, although the in-memory token should have been empty, because the user session was expired, it is not, and the user is half-logged in until the process dies and the jwt is no longer in memory
    //So, the write and read methods have to happen from start to end before the execution can switch to another thread
    //As the TokenManager instance is shared, we can just put synchronized on the methods (to synchronize on this)

    public synchronized void saveTokens(@NonNull String accessToken, @NonNull String refreshToken){

        //Save the token in memory
        cachedAccessToken.set(accessToken);
        sharedPrefs.edit().putString(KEY_ACCESS_TOKEN, accessToken).putString(KEY_REFRESH_TOKEN, refreshToken).apply();
    }

    public synchronized String getAccessToken(){
        //Return the jwt from memory if it exists, otherwise, grab it from shared preferences
        if(cachedAccessToken.get() != null){
            return cachedAccessToken.get();
        }
        //Before returning it, because the jwt was not in memory, also bring it into memory
        String accessToken = sharedPrefs.getString(KEY_ACCESS_TOKEN, null);
        cachedAccessToken.set(accessToken);
        return accessToken;
    }

    public synchronized String getRefreshToken(){
        return sharedPrefs.getString(KEY_REFRESH_TOKEN, null);
    }

    public synchronized boolean hasSession(){
        String refresh = getRefreshToken();
        return refresh != null && !refresh.isBlank();
    }

    public synchronized void clearTokens(){
        cachedAccessToken.set(null);
        sharedPrefs.edit().putString(KEY_REFRESH_TOKEN, null).putString(KEY_ACCESS_TOKEN, null).apply();
    }


    private SharedPreferences initEncryptedSharedPreferences(Context context) {
        try {
            //The master key encrypts the data encryption key itself, so it can be stored on the device
            MasterKey key = new MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build();
            return EncryptedSharedPreferences.create(context, PREFS_FILE, key, EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV, EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);

        } catch (GeneralSecurityException | IOException e) {
            //Known issue on some devices/backups: Keystore key becomes corrupted or mismatched.
            //Delete the corrupted prefs file and recreate it cleanly.
            context.deleteSharedPreferences(PREFS_FILE);
            try {
                MasterKey masterKey = new MasterKey.Builder(context)
                        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                        .build();
                return EncryptedSharedPreferences.create(
                        context,
                        PREFS_FILE,
                        masterKey,
                        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                );
            } catch (GeneralSecurityException | IOException ex) {
                throw new IllegalStateException("Failed to initialize EncryptedSharedPreferences", ex);
            }
        }
    }
}
