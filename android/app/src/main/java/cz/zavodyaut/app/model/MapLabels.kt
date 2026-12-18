package cz.zavodyaut.app.model

// The OpenFreeMap styles label places in English first ("Prague", "Czechia").
// RaceMap swaps such labels for the Czech name; this decides which labels those are.

/**
 * True for a label that shows a place's name (`text-field` as JSON of its expression);
 * road numbers (`ref`) and house numbers stay as they are.
 */
fun showsPlaceName(textFieldJson: String?): Boolean =
    textFieldJson != null && Regex("\"name[:_\"]").containsMatchIn(textFieldJson)
