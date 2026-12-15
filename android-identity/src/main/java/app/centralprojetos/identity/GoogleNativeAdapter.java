package app.centralprojetos.identity;

import android.app.Activity;
import android.accounts.Account;
import android.content.Intent;
import android.os.CancellationSignal;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.common.api.Scope;
import java.util.Arrays;
import java.util.function.Consumer;

/** Native SDK adapter only. Not connected to an Activity or vault.
 * Tokens/results stay in native memory; consumers must verify them and discard them.
 * Never pass raw tokens to JS, logs, backups, or persistent preferences. */
public final class GoogleNativeAdapter {
    private GoogleNativeAdapter(){}
    public static void requestIdentity(Activity activity,String webClientId,String nonce,
            CancellationSignal cancellation,Consumer<String> unverifiedToken, Runnable failed){
        if(webClientId==null||!webClientId.matches("[A-Za-z0-9_-]+\\.apps\\.googleusercontent\\.com")
                ||nonce==null||!nonce.matches("[a-f0-9]{64}")){failed.run();return;}
        GetSignInWithGoogleOption option=new GetSignInWithGoogleOption.Builder(webClientId).setNonce(nonce).build();
        GetCredentialRequest request=new GetCredentialRequest.Builder().addCredentialOption(option).build();
        CredentialManager.create(activity).getCredentialAsync(activity,request,cancellation,activity.getMainExecutor(),
            new CredentialManagerCallback<GetCredentialResponse,GetCredentialException>(){
                @Override public void onResult(GetCredentialResponse response){
                    if(cancellation.isCanceled()||activity.isFinishing()||activity.isDestroyed())return;
                    if(!(response.getCredential() instanceof CustomCredential)){failed.run();return;}
                    CustomCredential value=(CustomCredential)response.getCredential();
                    if(!GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(value.getType())){failed.run();return;}
                    final String token;
                    try{token=GoogleIdTokenCredential.createFrom(value.getData()).getIdToken();}
                    catch(RuntimeException ex){failed.run();return;}
                    if(token==null||token.isEmpty()||token.length()>16384){failed.run();return;}
                    unverifiedToken.accept(token); // NOT login success. Verified ID token required.
                }
                @Override public void onError(GetCredentialException error){
                    if(!cancellation.isCanceled()&&!activity.isFinishing()&&!activity.isDestroyed())failed.run();
                }
            });
    }
    public static void requestDrive(Activity activity,String verifiedGoogleEmail,
            Consumer<AuthorizationResult> unverifiedResult,Runnable failed){
        if(verifiedGoogleEmail==null||verifiedGoogleEmail.isEmpty()||verifiedGoogleEmail.length()>320){failed.run();return;}
        AuthorizationRequest request=AuthorizationRequest.builder()
            .setAccount(new Account(verifiedGoogleEmail,"com.google"))
            .setRequestedScopes(Arrays.asList(new Scope(IdentityGate.DRIVE_FILE),new Scope(IdentityGate.OPENID)))
            .build();
        Identity.getAuthorizationClient(activity).authorize(request)
            .addOnSuccessListener(activity,result->{
                if(!activity.isFinishing()&&!activity.isDestroyed())unverifiedResult.accept(result);
            }).addOnFailureListener(activity,error->failed.run());
    }
    // Caller must present any PendingIntent using Android's activity-result mechanism,
    // bind it to the live one-time request, and verify userinfo subject and scopes.
    public static AuthorizationResult parseDriveResolution(Activity activity,Intent data)
            throws com.google.android.gms.common.api.ApiException {
        return Identity.getAuthorizationClient(activity).getAuthorizationResultFromIntent(data);
    }
}
