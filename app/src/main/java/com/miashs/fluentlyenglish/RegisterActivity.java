package com.miashs.fluentlyenglish;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.miashs.fluentlyenglish.auth.AuthIntents;
import com.miashs.fluentlyenglish.auth.AuthRepository;
import com.miashs.fluentlyenglish.auth.AuthValidator;
import com.miashs.fluentlyenglish.data.database.AppDatabase;
import com.miashs.fluentlyenglish.data.database.DatabaseExecutor;

import java.util.Arrays;
import java.util.concurrent.ExecutorService;

public class RegisterActivity extends AppCompatActivity {

    private static final String TAG = "RegisterActivity";

    private TextInputLayout nameLayout;
    private TextInputLayout ageLayout;
    private TextInputLayout emailLayout;
    private TextInputLayout passwordLayout;
    private TextInputLayout confirmPasswordLayout;
    private TextInputLayout levelLayout;
    private TextInputEditText nameInput;
    private TextInputEditText ageInput;
    private TextInputEditText emailInput;
    private TextInputEditText passwordInput;
    private TextInputEditText confirmPasswordInput;
    private MaterialAutoCompleteTextView levelInput;
    private TextView authMessage;
    private ProgressBar loadingIndicator;
    private MaterialButton registerButton;

    private AuthRepository authRepository;
    private ExecutorService databaseExecutor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_register);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        nameLayout = findViewById(R.id.nameLayout);
        ageLayout = findViewById(R.id.ageLayout);
        emailLayout = findViewById(R.id.emailLayout);
        passwordLayout = findViewById(R.id.passwordLayout);
        confirmPasswordLayout = findViewById(R.id.confirmPasswordLayout);
        levelLayout = findViewById(R.id.levelLayout);
        nameInput = findViewById(R.id.nameInput);
        ageInput = findViewById(R.id.ageInput);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        confirmPasswordInput = findViewById(R.id.confirmPasswordInput);
        levelInput = findViewById(R.id.levelInput);
        authMessage = findViewById(R.id.authMessage);
        loadingIndicator = findViewById(R.id.loadingIndicator);
        registerButton = findViewById(R.id.registerButton);

        ArrayAdapter<CharSequence> levelAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.english_levels,
                android.R.layout.simple_list_item_1
        );
        levelInput.setAdapter(levelAdapter);
        levelInput.setText(getString(R.string.select_level), false);

        authRepository = new AuthRepository(
                AppDatabase.getDatabase(getApplicationContext())
        );
        databaseExecutor = DatabaseExecutor.get();

        registerButton.setOnClickListener(view -> register());
        findViewById(R.id.openLogin).setOnClickListener(view -> openLogin(false));
    }

    private void register() {
        clearFieldErrors();
        String name = getText(nameInput);
        String age = getText(ageInput);
        String email = getText(emailInput);
        String level = getText(levelInput);
        char[] password = readCharacters(passwordInput);
        char[] confirmPassword = readCharacters(confirmPasswordInput);
        passwordInput.setText(null);
        confirmPasswordInput.setText(null);

        AuthValidator.RegistrationError validation = AuthValidator.validateRegistration(
                name, age, email, password, confirmPassword, level
        );
        if (validation != AuthValidator.RegistrationError.NONE) {
            Arrays.fill(password, '\0');
            Arrays.fill(confirmPassword, '\0');
            showValidationError(validation);
            return;
        }

        setLoading(true);
        showMessage(getString(R.string.register_progress), false);
        databaseExecutor.execute(() -> {
            try {
                AuthRepository.RegistrationResult result = authRepository.register(
                        name, age, email, password, confirmPassword, level
                );
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    setLoading(false);
                    if (result.getStatus() == AuthRepository.RegistrationStatus.CREATED) {
                        openLogin(true);
                    } else if (result.getStatus()
                            == AuthRepository.RegistrationStatus.DUPLICATE_EMAIL) {
                        emailLayout.setError(getString(R.string.duplicate_email_error));
                        showMessage(getString(R.string.duplicate_email_error), true);
                    } else {
                        showMessage(getString(R.string.registration_failed_error), true);
                    }
                });
            } catch (Exception exception) {
                Log.e(TAG, "Registration failed unexpectedly.", exception);
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        setLoading(false);
                        showMessage(getString(R.string.registration_failed_error), true);
                    }
                });
            } finally {
                Arrays.fill(password, '\0');
                Arrays.fill(confirmPassword, '\0');
            }
        });
    }

    private void showValidationError(AuthValidator.RegistrationError error) {
        int message;
        switch (error) {
            case EMPTY_FIELD:
                message = R.string.empty_fields_error;
                break;
            case INVALID_EMAIL:
                emailLayout.setError(getString(R.string.invalid_email_error));
                message = R.string.invalid_email_error;
                break;
            case INVALID_AGE:
                ageLayout.setError(getString(R.string.invalid_age_error));
                message = R.string.invalid_age_error;
                break;
            case WEAK_PASSWORD:
                passwordLayout.setError(getString(R.string.weak_password_error));
                message = R.string.weak_password_error;
                break;
            case PASSWORD_MISMATCH:
                confirmPasswordLayout.setError(getString(R.string.password_mismatch_error));
                message = R.string.password_mismatch_error;
                break;
            case INVALID_LEVEL:
                levelLayout.setError(getString(R.string.invalid_level_error));
                message = R.string.invalid_level_error;
                break;
            default:
                message = R.string.registration_failed_error;
                break;
        }
        showMessage(getString(message), true);
    }

    private void clearFieldErrors() {
        nameLayout.setError(null);
        ageLayout.setError(null);
        emailLayout.setError(null);
        passwordLayout.setError(null);
        confirmPasswordLayout.setError(null);
        levelLayout.setError(null);
    }

    private void setLoading(boolean loading) {
        registerButton.setEnabled(!loading);
        nameInput.setEnabled(!loading);
        ageInput.setEnabled(!loading);
        emailInput.setEnabled(!loading);
        passwordInput.setEnabled(!loading);
        confirmPasswordInput.setEnabled(!loading);
        levelInput.setEnabled(!loading);
        loadingIndicator.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private void showMessage(String message, boolean error) {
        authMessage.setText(message);
        authMessage.setTextColor(getColor(error ? R.color.auth_error : R.color.auth_blue_dark));
    }

    private void openLogin(boolean registrationSucceeded) {
        Intent intent = new Intent(this, LoginActivity.class);
        if (registrationSucceeded) {
            intent.putExtra(AuthIntents.EXTRA_REGISTRATION_SUCCESS, true);
        }
        startActivity(intent);
        finish();
    }

    private static String getText(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    private static String getText(MaterialAutoCompleteTextView input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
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
