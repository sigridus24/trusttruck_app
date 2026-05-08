package com.valentinesgarage.ui.auth
 
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.valentinesgarage.databinding.ActivityLoginBinding
import com.valentinesgarage.ui.main.MainActivity
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.util.Resource
 
class LoginActivity : AppCompatActivity() {
 
    private lateinit var binding: ActivityLoginBinding
    private val viewModel: AuthViewModel by viewModels()
 
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
 
        // Skip login if already authenticated
        if (viewModel.isLoggedIn) goToMain()
 
        binding.btnLogin.setOnClickListener { attemptLogin() }
 
        viewModel.loginState.observe(this) { state ->
            when (state) {
                is Resource.Loading -> showLoading(true)
                is Resource.Success -> { showLoading(false); goToMain() }
                is Resource.Error  -> {
                    showLoading(false)
                    Snackbar.make(binding.root, state.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }
 
    private fun attemptLogin() {
        val email = binding.etEmail.text.toString().trim()
        val pass  = binding.etPassword.text.toString()
        if (email.isEmpty() || pass.isEmpty()) {
            Snackbar.make(binding.root, "Please fill all fields", Snackbar.LENGTH_SHORT).show()
            return
        }
        viewModel.login(email, pass)
    }
 
    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !show
    }
 
    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
