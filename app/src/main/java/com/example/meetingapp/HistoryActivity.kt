package com.example.meetingai.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import com.example.meetingai.R
import com.example.meetingai.data.ApiException
import com.example.meetingai.data.MeetingDatabase
import com.example.meetingai.data.Summary
import com.example.meetingai.databinding.ActivityHistoryBinding

class HistoryActivity : BaseActivity() {
    private lateinit var binding: ActivityHistoryBinding
    private lateinit var database: MeetingDatabase
    private val adapter = MeetingAdapter()

    private val resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) toast(R.string.deleted)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        show(binding.root)
        database = MeetingDatabase(this)
        binding.list.adapter = adapter
        binding.searchButton.setOnClickListener { load() }
        binding.list.setOnItemClickListener { _, _, position, _ ->
            val intent = Intent(this, ResultActivity::class.java)
            intent.putExtra(ResultActivity.EXTRA_ID, adapter.getItem(position).id)
            resultLauncher.launch(intent)
        }
    }

    override fun onStart() {
        super.onStart()
        load() // la liste est à jour à chaque retour sur l'écran
    }

    private fun load() {
        val api = session.api()
        val query = binding.query.text.toString()
        background { Page(query, api.meetings(query)) }
    }

    override fun onSuccess(value: Any) {
        val page = value as Page
        // Une recherche ne renvoie qu'une partie des réunions : on ne la garde pas
        if (page.query.isBlank()) database.save(page.meetings)
        display(page.meetings, offline = false)
    }

    /** Serveur injoignable : on affiche la copie locale, si elle existe. */
    override fun showError(error: Throwable) {
        val saved = if (error is ApiException && error.code == -1) database.all() else emptyList()
        if (saved.isEmpty()) return super.showError(error)
        val query = binding.query.text.toString().trim()
        display(saved.filter { it.title.contains(query, ignoreCase = true) }, offline = true)
    }

    private fun display(meetings: List<Summary>, offline: Boolean) {
        adapter.update(meetings)
        binding.offlineLabel.visibility = if (offline) View.VISIBLE else View.GONE
        binding.emptyLabel.visibility = if (meetings.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun showBusy(busy: Boolean) {
        binding.progress.visibility = if (busy) View.VISIBLE else View.GONE
    }

    override fun onDestroy() {
        database.close()
        super.onDestroy()
    }

    /** La recherche demandée et sa réponse. */
    private class Page(val query: String, val meetings: List<Summary>)
}
