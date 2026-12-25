package org.simplemodeling.textus.knowledgeworkbench.impl

import org.simplemodeling.textus.knowledgeworkbench.value

/*
 * @since   Oct. 30, 2026
 * @version Oct. 30, 2026
 */
object SemanticContext {
  val bounded: value.SemanticContext = value.SemanticContext(
    "textus:publication", "1", "Review supplied publication and name assertions",
    "textus-bounded-publication-v1", Vector("publication", "work", "person", "organization"),
    Vector("isbn", "title", "author", "publisher"),
    "Controlled local vocabulary; no external identity resolution or inferred author/publisher. Manual corrections are explicit assertions.")
}
