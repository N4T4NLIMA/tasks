package com.todoroo.astrid.activity

import android.content.Context
import android.os.Bundle
import android.view.MenuItem
import android.view.ViewGroup
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.databinding.BeastModePrefActivityBinding
import org.tasks.injection.ThemedInjectingAppCompatActivity
import org.tasks.preferences.Preferences
import org.tasks.preferences.beast.BeastModeRecyclerAdapter
import javax.inject.Inject

@AndroidEntryPoint
class BeastModePreferences : ThemedInjectingAppCompatActivity(), Toolbar.OnMenuItemClickListener {

    @Inject lateinit var preferences: Preferences
    private lateinit var adapter: BeastModeRecyclerAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val binding = BeastModePrefActivityBinding.inflate(layoutInflater)
        val toolbar = binding.toolbar.toolbar
        val recyclerView = binding.recyclerView
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            (toolbar.layoutParams as ViewGroup.MarginLayoutParams).topMargin = systemBars.top
            recyclerView.setPadding(0, 0, 0, systemBars.bottom)
            insets
        }

        toolbar.navigationIcon = getDrawable(R.drawable.ic_outline_arrow_back_24px)
        toolbar.setNavigationOnClickListener { finish() }
        toolbar.inflateMenu(R.menu.beast_mode)
        toolbar.setOnMenuItemClickListener(this)

        adapter = BeastModeRecyclerAdapter(this, constructOrderedControlList(preferences, this))
        recyclerView.setHasFixedSize(true)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter.applyToRecyclerView(recyclerView)
    }

    override fun onMenuItemClick(item: MenuItem): Boolean =
        if (item.itemId == R.id.menu_reset_to_defaults) {
            adapter.setItems(resources.getStringArray(R.array.TEA_control_sets_prefs).toList())
            true
        } else {
            onOptionsItemSelected(item)
        }

    override fun finish() {
        val oldValue = preferences.getStringValue(R.string.p_beast_mode_order)
        val newValue = serialize(adapter.items)
        if (oldValue != newValue) {
            preferences.setString(R.string.p_beast_mode_order, newValue)
            setResult(RESULT_OK)
        }
        super.finish()
    }

    companion object {
        private const val SEPARATOR = ";"

        private fun serialize(items: List<String>) =
            items.joinToString("") { it + SEPARATOR }

        fun setDefaultOrder(preferences: Preferences, context: Context) {
            if (preferences.getStringValue(R.string.p_beast_mode_order) != null) {
                return
            }
            preferences.setString(
                R.string.p_beast_mode_order,
                serialize(constructOrderedControlList(preferences, context)),
            )
        }

        fun constructOrderedControlList(preferences: Preferences, context: Context): ArrayList<String> {
            val order = preferences.getStringValue(R.string.p_beast_mode_order)
            val defaults = context.resources.getStringArray(R.array.TEA_control_sets_prefs)
            if (order == null) {
                return ArrayList(defaults.toList())
            }
            val list = ArrayList(order.split(SEPARATOR).filter { it.isNotEmpty() })
            defaults.forEachIndexed { index, item ->
                if (!list.contains(item)) {
                    list.add(index, item)
                }
            }
            return list
        }
    }
}
