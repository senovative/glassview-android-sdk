package io.senovative.glassview.sample.xml

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.senovative.glassview.sample.MockData
import io.senovative.glassview.sample.R
import io.senovative.glassview.sdk.view.GlassBottomNavigationView
import io.senovative.glassview.sdk.view.GlassFloatingActionButton
import io.senovative.glassview.sdk.view.GlassSearchView

/** Full XML/View-based showcase of every GlassView widget over a long, scrollable backdrop. */
class XmlExamplesActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_xml_examples)

        val list = findViewById<RecyclerView>(R.id.list)
        val search = findViewById<GlassSearchView>(R.id.search)
        val fab = findViewById<GlassFloatingActionButton>(R.id.fab)
        val bottomNav = findViewById<GlassBottomNavigationView>(R.id.bottomNav)

        list.layoutManager = LinearLayoutManager(this)
        val adapter = GlassDemoAdapter(MockData.items)
        list.adapter = adapter

        // Filter the list as the user types in the floating glass search field.
        search.doOnTextChanged { query ->
            val q = query.trim()
            adapter.submit(
                if (q.isEmpty()) {
                    MockData.items
                } else {
                    MockData.items.filter {
                        it.title.contains(q, ignoreCase = true) ||
                            it.subtitle.contains(q, ignoreCase = true)
                    }
                },
            )
            list.scrollToPosition(0)
        }

        // Items are declared in XML via app:glassMenu="@menu/bottom_nav" (5 items → "Pay" is the
        // raised floating center button). You could also set them in code with bottomNav.setItems(…).
        val labels = listOf("Home", "Browse", "Pay", "Search", "Profile")
        bottomNav.onItemSelected = { index ->
            Toast.makeText(this, "Tab: ${labels[index]}", Toast.LENGTH_SHORT).show()
        }

        fab.setOnClickListener { Toast.makeText(this, "FAB tapped", Toast.LENGTH_SHORT).show() }

        // Point the floating glass surfaces at the scrolling list for a real backdrop blur (API 31+).
        search.backdropView = list
        fab.backdropView = list
        bottomNav.backdropView = list
    }
}
