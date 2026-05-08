package com.valentinesgarage.ui.main
 
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.valentinesgarage.R
import com.valentinesgarage.databinding.ActivityMainBinding
import com.valentinesgarage.ui.auth.LoginActivity
import com.valentinesgarage.ui.viewmodel.AuthViewModel
 
class MainActivity : AppCompatActivity() {
 
    private lateinit var binding: ActivityMainBinding
    private val authViewModel: AuthViewModel by viewModels()
 
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
 
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        binding.bottomNavigation.setupWithNavController(navController)
 
        authViewModel.loadCurrentUser()
 
        // Show/hide Reports tab based on role
        authViewModel.currentUser.observe(this) { user ->
            val reportsItem = binding.bottomNavigation.menu.findItem(R.id.reportsFragment)
            reportsItem?.isVisible = user?.role == "ADMIN"
        }
    }
 
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }
 
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_logout) {
            authViewModel.logout()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
        return super.onOptionsItemSelected(item)
    }
}
