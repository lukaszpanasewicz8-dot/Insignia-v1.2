package pl.insignia.dashboard

import android.os.Bundle
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class RadioSearchActivity : AppCompatActivity() {

    private lateinit var prefs: AppPrefs
    private lateinit var etSearch: EditText
    private lateinit var tvStatus: TextView
    private lateinit var rvResults: RecyclerView
    private lateinit var rvSaved: RecyclerView

    private val searchResults = mutableListOf<RadioSearchResult>()
    private val savedStations = mutableListOf<RadioStation>()

    private lateinit var resultsAdapter: SearchAdapter
    private lateinit var savedAdapter: SavedAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_radio_search)

        prefs = AppPrefs(this)
        etSearch = findViewById(R.id.etSearchQuery)
        tvStatus = findViewById(R.id.tvSearchStatus)
        rvResults = findViewById(R.id.rvSearchResults)
        rvSaved = findViewById(R.id.rvSavedStations)

        findViewById<View>(R.id.btnRadioBack).setOnClickListener { finish() }

        resultsAdapter = SearchAdapter(
            items = searchResults,
            onPlay = { item ->
                InternetRadioManager.play(RadioStation(item.name, item.url))
                Toast.makeText(this, "Odtwarzam: ${item.name}", Toast.LENGTH_SHORT).show()
            },
            onAdd = { item ->
                val added = InternetRadioManager.addStation(prefs, RadioStation(item.name, item.url))
                if (added) {
                    reloadSaved()
                    Toast.makeText(this, "Dodano do paska: ${item.name}", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Ta stacja jest już na liście", Toast.LENGTH_SHORT).show()
                }
            }
        )
        rvResults.layoutManager = LinearLayoutManager(this)
        rvResults.adapter = resultsAdapter

        savedAdapter = SavedAdapter(
            items = savedStations,
            onPlay = { st ->
                InternetRadioManager.play(st)
                Toast.makeText(this, "Odtwarzam: ${st.name}", Toast.LENGTH_SHORT).show()
            },
            onRemove = { st ->
                InternetRadioManager.removeStation(prefs, st)
                reloadSaved()
                Toast.makeText(this, "Usunięto: ${st.name}", Toast.LENGTH_SHORT).show()
            }
        )
        rvSaved.layoutManager = LinearLayoutManager(this)
        rvSaved.adapter = savedAdapter

        findViewById<View>(R.id.btnDoSearch).setOnClickListener { runSearch() }
        etSearch.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            ) {
                runSearch()
                true
            } else {
                false
            }
        }

        findViewById<View>(R.id.btnResetStations).setOnClickListener {
            InternetRadioManager.resetDefaults(prefs)
            reloadSaved()
            Toast.makeText(this, "Przywrócono domyślne stacje", Toast.LENGTH_SHORT).show()
        }

        reloadSaved()
    }

    private fun reloadSaved() {
        savedStations.clear()
        savedStations.addAll(InternetRadioManager.loadStations(prefs))
        savedAdapter.notifyDataSetChanged()
    }

    private fun runSearch() {
        val query = etSearch.text?.toString().orEmpty().trim()
        if (query.isEmpty()) {
            tvStatus.text = "Wpisz np. elka, eska, rmf, jazz..."
            return
        }
        hideKeyboard()
        tvStatus.text = "Szukam „$query”..."
        RadioBrowserClient.search(query) { results, error ->
            runOnUiThread {
                searchResults.clear()
                searchResults.addAll(results)
                resultsAdapter.notifyDataSetChanged()
                tvStatus.text = when {
                    error != null -> error
                    results.isEmpty() -> "Nie znaleziono stacji dla „$query”"
                    else -> "Znaleziono ${results.size} stacji — kliknij + Dodaj, aby przypiąć na pulpit"
                }
            }
        }
    }

    private fun hideKeyboard() {
        try {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(etSearch.windowToken, 0)
        } catch (_: Exception) {
        }
    }

    private class SearchAdapter(
        private val items: List<RadioSearchResult>,
        private val onPlay: (RadioSearchResult) -> Unit,
        private val onAdd: (RadioSearchResult) -> Unit
    ) : RecyclerView.Adapter<SearchAdapter.VH>() {

        class VH(view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(R.id.tvRowTitle)
            val sub: TextView = view.findViewById(R.id.tvRowSub)
            val btnPlay: TextView = view.findViewById(R.id.btnRowPlay)
            val btnAction: TextView = view.findViewById(R.id.btnRowAction)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_radio_row, parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.title.text = item.name
            val parts = buildList {
                if (item.country.isNotBlank()) add(item.country)
                if (item.bitrate > 0) add("${item.bitrate} kbps")
                if (item.tags.isNotBlank()) add(item.tags)
            }
            holder.sub.text = parts.joinToString(" • ").ifBlank { "Radio internetowe" }
            holder.btnAction.text = "+ Dodaj"
            holder.btnAction.setTextColor(holder.itemView.context.getColor(R.color.accent_green))
            holder.btnPlay.setOnClickListener { onPlay(item) }
            holder.btnAction.setOnClickListener { onAdd(item) }
        }

        override fun getItemCount(): Int = items.size
    }

    private class SavedAdapter(
        private val items: List<RadioStation>,
        private val onPlay: (RadioStation) -> Unit,
        private val onRemove: (RadioStation) -> Unit
    ) : RecyclerView.Adapter<SavedAdapter.VH>() {

        class VH(view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(R.id.tvRowTitle)
            val sub: TextView = view.findViewById(R.id.tvRowSub)
            val btnPlay: TextView = view.findViewById(R.id.btnRowPlay)
            val btnAction: TextView = view.findViewById(R.id.btnRowAction)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_radio_row, parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val st = items[position]
            holder.title.text = st.name
            holder.sub.text = st.url
            holder.btnAction.text = "Usuń"
            holder.btnAction.setTextColor(holder.itemView.context.getColor(R.color.accent_red))
            holder.btnPlay.setOnClickListener { onPlay(st) }
            holder.btnAction.setOnClickListener { onRemove(st) }
        }

        override fun getItemCount(): Int = items.size
    }
}
