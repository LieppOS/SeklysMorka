package com.seklysmorka.remote.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.seklysmorka.remote.R
import com.seklysmorka.remote.SeklysMorkaApp
import com.seklysmorka.remote.data.entities.CommandConfig
import com.seklysmorka.remote.databinding.DialogEditCommandBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class CommandsPreferenceFragment : PreferenceFragmentCompat() {

    private lateinit var app: SeklysMorkaApp

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        val screen = preferenceManager.createPreferenceScreen(requireContext())
        preferenceScreen = screen
        app = requireActivity().application as SeklysMorkaApp
    }

    override fun onResume() {
        super.onResume()
        activity?.title = getString(R.string.commands)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeCommands()
    }

    private fun observeCommands() {
        viewLifecycleOwner.lifecycleScope.launch {
            app.database.commandConfigDao().getAllFlow().collectLatest { configs ->
                rebuildPreferences(configs)
            }
        }
    }

    private fun rebuildPreferences(configs: List<CommandConfig>) {
        val screen = preferenceScreen ?: return
        screen.removeAll()

        configs.forEach { config ->
            val pref = Preference(requireContext()).apply {
                key = "cmd_${config.id}"
                title = formatCommandName(config.commandType.name)
                summary = buildSummary(config)
                setOnPreferenceClickListener {
                    showEditCommandDialog(config)
                    true
                }
            }
            screen.addPreference(pref)
        }
    }

    private fun buildSummary(config: CommandConfig): String {
        val status = if (config.enabled) {
            getString(R.string.enabled)
        } else {
            "Disabled"
        }
        return "\"${config.triggerPhrase}\" — $status"
    }

    private fun formatCommandName(name: String): String {
        return name.replace('_', ' ')
            .lowercase()
            .replaceFirstChar { it.uppercase() }
    }

    private fun showEditCommandDialog(config: CommandConfig) {
        val dialogBinding = DialogEditCommandBinding.inflate(layoutInflater)
        dialogBinding.textCommandType.text = formatCommandName(config.commandType.name)
        dialogBinding.textCommandDescription.text = config.commandType.description
        dialogBinding.editTriggerPhrase.setText(config.triggerPhrase)
        dialogBinding.switchEnabled.isChecked = config.enabled

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(formatCommandName(config.commandType.name))
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                val trigger = dialogBinding.editTriggerPhrase.text?.toString()?.trim() ?: ""
                val enabled = dialogBinding.switchEnabled.isChecked
                if (trigger.isEmpty()) {
                    Toast.makeText(
                        requireContext(),
                        "Trigger phrase required",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }
                viewLifecycleOwner.lifecycleScope.launch {
                    runCatching {
                        app.database.commandConfigDao().update(
                            config.copy(triggerPhrase = trigger, enabled = enabled)
                        )
                    }.onFailure {
                        Toast.makeText(requireContext(), "Trigger phrase already exists", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
