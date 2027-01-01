package com.munshi.manpower

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var db: AppDatabase
    private var entriesCache: List<WorkerEntry> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "munshi_manpower_v2.db"
        ).fallbackToDestructiveMigration().build()

        val etDate = findViewById<EditText>(R.id.etDate)
        val etForeman = findViewById<EditText>(R.id.etForeman)
        val etMobile = findViewById<EditText>(R.id.etMobile)
        val spTrade = findViewById<Spinner>(R.id.spTrade)
        val etFloor = findViewById<EditText>(R.id.etFloor)
        val etSkilled = findViewById<EditText>(R.id.etSkilled)
        val etUnskilled = findViewById<EditText>(R.id.etUnskilled)
        val etInTime = findViewById<EditText>(R.id.etInTime)
        val etOutTime = findViewById<EditText>(R.id.etOutTime)
        val btnSave = findViewById<Button>(R.id.btnSave)

        val trades = listOf("Fitter", "Electrician", "Welder", "Helper", "Mason", "Carpenter")
        spTrade.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, trades)

        val tabEntry = findViewById<View>(R.id.tabEntryContainer)
        val tabWhatsApp = findViewById<View>(R.id.tabWhatsAppContainer)
        val tabFiles = findViewById<View>(R.id.tabFilesContainer)

        val navEntry = findViewById<Button>(R.id.navEntry)
        val navWhatsApp = findViewById<Button>(R.id.navWhatsApp)
        val navFiles = findViewById<Button>(R.id.navFiles)

        fun switchTab(active: Int) {
            tabEntry.visibility = if (active == 0) View.VISIBLE else View.GONE
            tabWhatsApp.visibility = if (active == 1) View.VISIBLE else View.GONE
            tabFiles.visibility = if (active == 2) View.VISIBLE else View.GONE

            navEntry.setTextColor(if (active == 0) Color.parseColor("#1565C0") else Color.parseColor("#546E7A"))
            navWhatsApp.setTextColor(if (active == 1) Color.parseColor("#1565C0") else Color.parseColor("#546E7A"))
            navFiles.setTextColor(if (active == 2) Color.parseColor("#1565C0") else Color.parseColor("#546E7A"))
        }

        navEntry.setOnClickListener { switchTab(0) }
        navWhatsApp.setOnClickListener { switchTab(1) }
        navFiles.setOnClickListener { switchTab(2) }

        btnSave.setOnClickListener {
            val foreman = etForeman.text.toString().trim()
            if (foreman.isEmpty()) {
                Toast.makeText(this, "Foreman Name daalein", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val entry = WorkerEntry(
                date = etDate.text.toString().trim().ifEmpty { "01/01/2027" },
                foremanName = foreman,
                mobile = etMobile.text.toString().trim(),
                trade = spTrade.selectedItem?.toString() ?: "Fitter",
                floor = etFloor.text.toString().trim(),
                skilledWorkers = etSkilled.text.toString().toIntOrNull() ?: 0,
                unskilledWorkers = etUnskilled.text.toString().toIntOrNull() ?: 0,
                inTime = etInTime.text.toString().trim(),
                outTime = etOutTime.text.toString().trim()
            )

            lifecycleScope.launch {
                withContext(Dispatchers.IO) { db.manpowerDao().insert(entry) }
                etForeman.text.clear()
                etFloor.text.clear()
                etSkilled.text.clear()
                etUnskilled.text.clear()
                Toast.makeText(this@MainActivity, "Entry saved offline!", Toast.LENGTH_SHORT).show()
                refreshEntries()
            }
        }

        findViewById<Button>(R.id.btnShareWhatsApp).setOnClickListener {
            val report = buildReport()
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, report)
            }
            startActivity(Intent.createChooser(intent, "Share Report"))
        }

        findViewById<Button>(R.id.btnExportCsv).setOnClickListener {
            lifecycleScope.launch {
                val file = withContext(Dispatchers.IO) {
                    val outFile = File(getExternalFilesDir(null), "munshi_manpower_report.csv")
                    val sb = StringBuilder("Date,Foreman,Mobile,Trade,Floor,Skilled,Unskilled,InTime,OutTime\n")
                    for (e in entriesCache) {
                        sb.append("${e.date},${e.foremanName},${e.mobile},${e.trade},${e.floor},${e.skilledWorkers},${e.unskilledWorkers},${e.inTime},${e.outTime}\n")
                    }
                    outFile.writeText(sb.toString())
                    outFile
                }
                Toast.makeText(this@MainActivity, "Saved: ${file.name}", Toast.LENGTH_LONG).show()
            }
        }

        findViewById<Button>(R.id.btnClearAll).setOnClickListener {
            lifecycleScope.launch {
                withContext(Dispatchers.IO) { db.manpowerDao().clearAll() }
                refreshEntries()
                Toast.makeText(this@MainActivity, "All entries cleared", Toast.LENGTH_SHORT).show()
            }
        }

        refreshEntries()
    }

    private fun refreshEntries() {
        lifecycleScope.launch {
            entriesCache = withContext(Dispatchers.IO) { db.manpowerDao().getAll() }
            val tvCount = findViewById<TextView>(R.id.tvEntryCount)
            val tvRecent = findViewById<TextView>(R.id.tvRecentList)
            val tvPreview = findViewById<TextView>(R.id.tvReportPreview)

            tvCount.text = "${entriesCache.size} entries"
            if (entriesCache.isEmpty()) {
                tvRecent.text = "Abhi koi entry nahi hai."
            } else {
                tvRecent.text = entriesCache.joinToString("\n\n") { e ->
                    "• ${e.date} | ${e.foremanName} (${e.trade})\n  Floor: ${e.floor.ifEmpty { "-" }} | Skilled: ${e.skilledWorkers}, Unskilled: ${e.unskilledWorkers}"
                }
            }
            tvPreview.text = buildReport()
        }
    }

    private fun buildReport(): String {
        if (entriesCache.isEmpty()) return "Munshi Manpower Report\nAbhi koi entry nahi hai."
        val totalSkilled = entriesCache.sumOf { it.skilledWorkers }
        val totalUnskilled = entriesCache.sumOf { it.unskilledWorkers }
        val lines = entriesCache.joinToString("\n") { e ->
            "- ${e.date}: ${e.foremanName} [${e.trade}] S:${e.skilledWorkers}/U:${e.unskilledWorkers}"
        }
        return "Munshi Manpower (Offline)\nTotal Skilled: $totalSkilled | Unskilled: $totalUnskilled\n\n$lines"
    }
}
