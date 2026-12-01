package com.noor.tasbih

import android.os.Bundle
import android.view.KeyEvent
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.noor.tasbih.databinding.ActivityMainBinding
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.nav) { view, insets ->
            view.setPadding(0, 0, 0, 0)
            insets
        }
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction().replace(R.id.container, TasbihFragment()).commit()
        }
        binding.nav.setOnItemSelectedListener {
            val f: Fragment = when (it.itemId) {
                R.id.nav_calendar -> CalendarFragment()
                R.id.nav_birthdays -> DedicateFragment()
                else -> TasbihFragment()
            }
            supportFragmentManager.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
            supportFragmentManager.beginTransaction().replace(R.id.container, f).commit()
            true
        }
        binding.nav.setOnItemReselectedListener {
            supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        }
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "birthdays", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<BirthdayWorker>(1, TimeUnit.DAYS).build()
        )
    }

    fun push(f: Fragment) {
        supportFragmentManager.beginTransaction().replace(R.id.container, f).addToBackStack(null).commit()
    }

    fun openCounterFor(name: String, arabic: String, target: Int, chalisvanId: Long = 0L) {
        val zikrs = Store.zikrs(this)
        var index = zikrs.indexOfFirst { it.name.equals(name, ignoreCase = true) }
        if (index < 0) {
            zikrs.add(Zikr(name, arabic, target))
            index = zikrs.lastIndex
        } else {
            zikrs[index] = zikrs[index].copy(arabic = arabic, target = target)
        }
        Store.saveZikrs(this, zikrs)
        Session.zikr = index
        Session.count = 0
        Session.chalisvan = chalisvanId
        Session.persist(this)

        supportFragmentManager.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        if (binding.nav.selectedItemId == R.id.nav_tasbih) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.container, TasbihFragment())
                .commit()
        } else {
            binding.nav.selectedItemId = R.id.nav_tasbih
        }
    }

    /** Opens the main Tasbih tab while keeping the current counter state. */
    fun showTasbih() {
        if (binding.nav.selectedItemId == R.id.nav_tasbih) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.container, TasbihFragment())
                .commit()
        } else {
            binding.nav.selectedItemId = R.id.nav_tasbih
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            val f = supportFragmentManager.findFragmentById(R.id.container)
            if (f is TasbihFragment && Store.getBool(this, "volcount")) {
                f.tap()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}
