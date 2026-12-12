package com.miashs.fluentlyenglish;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.miashs.fluentlyenglish.auth.AuthIntents;
import com.miashs.fluentlyenglish.auth.AuthRepository;
import com.miashs.fluentlyenglish.auth.AuthValidator;
import com.miashs.fluentlyenglish.auth.SessionManager;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;

import java.util.Arrays;
import java.util.concurrent.ExecutorService;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    private TextInputLayout emailLayout;
    private TextInputLayout passwordLayout;
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private TextView authMessage;
    private ProgressBar loadingIndicator;
    private MaterialButton loginButton;

    private AuthRepository authRepository;
    private SessionManager sessionManager;
    private ExecutorService databaseExecutor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_login);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        authMessage = findViewById(R.id.authMessage);
        loadingIndicator = findViewById(R.id.loadingIndicator);
        loginButton = findViewById(R.id.loginButton);

        authRepository = new AuthRepository(
                AppDatabase.getDatabase(getApplicationContext())
        );
        sessionManager = new SessionManager(this);
        databaseExecutor = DatabaseExecutor.get();

        loginButton.setOnClickListener(view -> login());
        findViewById(R.id.openRegister).setOnClickListener(view ->
                startActivity(new Intent(this, RegisterActivity.class)));

        if (sessionManager.isLoggedIn()) {
            openMain();
        }
        if (getIntent().getBooleanExtra(AuthIntents.EXTRA_REGISTRATION_SUCCESS, false)) {
            showMessage(getString(R.string.registration_success), false);
        }
    }

    private void login() {
        clearFieldErrors();
        String email = emailInput.getText() == null
                ? "" : emailInput.getText().toString().trim();
        char[] password = readCharacters(passwordInput);
        passwordInput.setText(null);

        AuthValidator.LoginError validation = AuthValidator.validateLogin(email, password);
        if (validation != AuthValidator.LoginError.NONE) {
            Arrays.fill(password, '\0');
            showValidationError(validation);
            return;
        }

        sessionManager.clearSession();
        setLoading(true);
        showMessage(getString(R.string.login_progress), false);
        databaseExecutor.execute(() -> {
            try {
                AuthRepository.LoginResult result = authRepository.login(email, password);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    setLoading(false);
                    if (result.getStatus() == AuthRepository.LoginStatus.AUTHENTICATED) {
                        sessionManager.saveSession(result.getLearnerId());
                        openMain();
                    } else if (result.getStatus()
                            == AuthRepository.LoginStatus.INCORRECT_CREDENTIALS) {
                        showMessage(getString(R.string.generic_login_error), true);
                    } else {
                        showMessage(getString(R.string.login_failed_error), true);
                    }
                });
            } catch (Exception exception) {
                Log.e(TAG, "Sign in failed unexpectedly.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        setLoading(false);
                        showMessage(getString(R.string.login_failed_error), true);
                    }
                });
            } finally {
                Arrays.fill(password, '\0');
            }
        });
    }

    private void showValidationError(AuthValidator.LoginError error) {
        if (error == AuthValidator.LoginError.EMPTY_EMAIL) {
            emailLayout.setError(getString(R.string.empty_email_error));
            showMessage(getString(R.string.empty_email_error), true);
        } else if (error == AuthValidator.LoginError.EMPTY_PASSWORD) {
            passwordLayout.setError(getString(R.string.empty_password_error));
            showMessage(getString(R.string.empty_password_error), true);
        } else {
            emailLayout.setError(getString(R.string.invalid_email_error));
            showMessage(getString(R.string.invalid_email_error), true);
        }
    }

    private void clearFieldErrors() {
        emailLayout.setError(null);
        passwordLayout.setError(null);
    }

    private void setLoading(boolean loading) {
        loginButton.setEnabled(!loading);
        emailInput.setEnabled(!loading);
        passwordInput.setEnabled(!loading);
        loadingIndicator.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showMessage(String message, boolean error) {
        authMessage.setText(message);
        authMessage.setTextColor(getColor(error ? R.color.auth_error : R.color.auth_blue_dark));
    }

    private void openMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private static char[] readCharacters(TextInputEditText input) {
        if (input.getText() == null) {
            return new char[0];
        }
        int length = input.getText().length();
        char[] characters = new char[length];
        input.getText().getChars(0, length, characters, 0);
        return characters;
    }
}
