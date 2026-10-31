package com.seklysmorka.remote.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.seklysmorka.remote.R
import com.seklysmorka.remote.SeklysMorkaApp
import com.seklysmorka.remote.data.entities.AuthorizedContact
import com.seklysmorka.remote.databinding.DialogAddContactBinding
import com.seklysmorka.remote.util.PhoneUtils
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ContactsPreferenceFragment : PreferenceFragmentCompat() {

    private lateinit var app: SeklysMorkaApp
    private lateinit var contactsCategory: PreferenceCategory

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        val screen = preferenceManager.createPreferenceScreen(requireContext())
        preferenceScreen = screen
        app = requireActivity().application as SeklysMorkaApp

        // "Add contact" entry
        val addPref = Preference(requireContext()).apply {
            key = "add_contact"
            title = getString(R.string.add_contact)
            setIcon(android.R.drawable.ic_menu_add)
            setOnPreferenceClickListener {
                showAddContactDialog()
                true
            }
        }
        screen.addPreference(addPref)

        // Category for contact list
        contactsCategory = PreferenceCategory(requireContext()).apply {
            key = "contacts_list"
            title = getString(R.string.authorized_contacts)
        }
        screen.addPreference(contactsCategory)
    }

    override fun onResume() {
        super.onResume()
        activity?.title = getString(R.string.authorized_contacts)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeContacts()
    }

    private fun observeContacts() {
        viewLifecycleOwner.lifecycleScope.launch {
            app.database.contactDao().getAllFlow().collectLatest { contacts ->
                contactsCategory.removeAll()
                if (contacts.isEmpty()) {
                    val emptyPref = Preference(requireContext()).apply {
                        summary = getString(R.string.no_contacts)
                        isSelectable = false
                    }
                    contactsCategory.addPreference(emptyPref)
                } else {
                    contacts.forEach { contact ->
                        val pref = Preference(requireContext()).apply {
                            title = contact.name
                            summary = contact.phoneNumber +
                                (if (contact.canWipe) getString(R.string.contact_can_wipe) else "") +
                                (if (!contact.enabled) getString(R.string.contact_disabled) else "")
                            setOnPreferenceClickListener {
                                showContactActionsDialog(contact)
                                true
                            }
                        }
                        contactsCategory.addPreference(pref)
                    }
                }
            }
        }
    }

    private fun showAddContactDialog() {
        val dialogBinding = DialogAddContactBinding.inflate(layoutInflater)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.add_contact)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                val name = dialogBinding.editContactName.text?.toString()?.trim() ?: ""
                val phone = dialogBinding.editContactPhone.text?.toString()?.trim() ?: ""
                val normalizedPhone = PhoneUtils.normalizeToE164OrNull(phone)
                val canWipe = dialogBinding.checkCanWipe.isChecked

                if (name.isEmpty() || normalizedPhone == null) {
                    Toast.makeText(requireContext(), "Name and valid E.164 phone required", Toast.LENGTH_SHORT)
                        .show()
                    return@setPositiveButton
                }

                viewLifecycleOwner.lifecycleScope.launch {
                    runCatching {
                        app.database.contactDao().insert(
                            AuthorizedContact(name = name, phoneNumber = normalizedPhone, canWipe = canWipe)
                        )
                    }.onFailure {
                        Toast.makeText(requireContext(), "Contact already exists", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showContactActionsDialog(contact: AuthorizedContact) {
        val toggleLabel = if (contact.enabled) {
            getString(R.string.disable)
        } else {
            getString(R.string.enable)
        }
        val items = arrayOf(toggleLabel, getString(R.string.delete))
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.contact_actions_title, contact.name))
            .setItems(items) { _, which ->
                when (which) {
                    0 -> viewLifecycleOwner.lifecycleScope.launch {
                        app.database.contactDao().setEnabled(contact.id, !contact.enabled)
                    }
                    1 -> showDeleteDialog(contact)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showDeleteDialog(contact: AuthorizedContact) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.delete))
            .setMessage("Remove ${contact.name}?")
            .setPositiveButton(R.string.delete) { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    app.database.contactDao().delete(contact)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
