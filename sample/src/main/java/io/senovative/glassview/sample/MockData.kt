package io.senovative.glassview.sample

/** A demo content row, used by both the XML and Compose examples. */
data class DemoItem(val title: String, val subtitle: String)

/** Mock data — long enough to scroll behind the floating glass surfaces, varied so search works. */
object MockData {
    private val names = listOf(
        "Aurora", "Marina", "Coral", "Tide", "Lagoon", "Azure", "Reef", "Pearl",
        "Harbor", "Wave", "Ocean", "Glacier", "Frost", "Crystal", "Mist", "Cove",
    )

    val items: List<DemoItem> = List(40) { index ->
        val name = names[index % names.size]
        DemoItem(
            title = "$name Glass #${index + 1}",
            subtitle = "Scroll me behind the frosted surfaces — search by name like \"$name\".",
        )
    }
}
