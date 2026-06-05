package com.seklysmorka.remote.ui

import android.os.Bundle
import android.text.InputType
import android.view.View
import androidx.lifecycle.lifecycleScope
import androidx.preference.EditTextPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.seklysmorka.remote.R
import com.seklysmorka.remote.SeklysMorkaApp
import com.seklysmorka.remote.util.PrefsManager
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainPreferenceFragment : PreferenceFragmentCompat() {

    private lateinit var app: SeklysMorkaApp

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.pref_main, rootKey)
        app = requireActivity().application as SeklysMorkaApp

        setupMasterPin()
        setupTestMode()
        setupNavigation()
    }

    override fun onResume() {
        super.onResume()
        activity?.title = getString(R.string.app_name)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        updateDynamicSummaries()
    }

    private fun setupMasterPin() {
        findPreference<EditTextPreference>(PrefsManager.KEY_MASTER_PIN)?.apply {
            setOnBindEditTextListener { editText ->
                editText.inputType =
                    InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            }
            setOnPreferenceChangeListener { pref, newValue ->
                val pin = newValue as String
                pref.summary = if (pin.isNotEmpty()) {
                    getString(R.string.master_pin_set)
                } else {
                    getString(R.string.master_pin_not_set)
                }
                true
            }
            // Set initial summary
            summary = if (app.prefs.masterPin.isNotEmpty()) {
                getString(R.string.master_pin_set)
            } else {
                getString(R.string.master_pin_not_set)
            }
        }
    }

    private fun setupTestMode() {
        // SwitchPreferenceCompat auto-persists to SharedPreferences, no extra binding needed
    }

    private fun setupNavigation() {
        findPreference<Preference>("contacts")?.setOnPreferenceClickListener {
            (activity as? SettingsActivity)?.navigateTo(ContactsPreferenceFragment())
            true
        }
        findPreference<Preference>("commands")?.setOnPreferenceClickListener {
            (activity as? SettingsActivity)?.navigateTo(CommandsPreferenceFragment())
            true
        }
        findPreference<Preference>("log")?.setOnPreferenceClickListener {
            (activity as? SettingsActivity)?.navigateTo(LogFragment())
            true
        }
    }

    private fun updateDynamicSummaries() {
        viewLifecycleOwner.lifecycleScope.launch {
            app.database.contactDao().getAllFlow().collectLatest { contacts ->
                findPreference<Preference>("contacts")?.summary = if (contacts.isEmpty()) {
                    getString(R.string.no_contacts)
                } else {
                    getString(R.string.contacts_summary_format, contacts.size)
                }
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            app.database.commandConfigDao().getAllFlow().collectLatest { configs ->
                val enabled = configs.count { it.enabled }
                findPreference<Preference>("commands")?.summary =
                    getString(R.string.commands_summary_format, enabled, configs.size)
            }
        }
    }
}
