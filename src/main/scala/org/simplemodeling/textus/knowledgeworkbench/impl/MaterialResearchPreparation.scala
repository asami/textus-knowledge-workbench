package org.simplemodeling.textus.knowledgeworkbench.impl

import io.circe.Json
import org.goldenport.Consequence

/* Workbench admission of the public Lake selection vocabulary, without source IO.
 * @since   Nov. 27, 2026
 * @version Nov. 27, 2026
 */
private[knowledgeworkbench] object MaterialResearchPreparation {
  private val _kinds = Set("page", "image", "figure", "apparatus", "table", "graph", "text")

  def validateRequest(requestId: String, selection: Json): Consequence[Unit] =
    if (!requestId.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,127}"))
      Consequence.argumentInvalid("Invalid Material preparation requestId")
    else validateSelection(selection)

  def validateSelection(selection: Json): Consequence[Unit] = {
    val locations = selection.hcursor.get[Vector[Json]]("locations").toOption
    val valid = _keys(selection, Set("schema", "materialRef", "resourceId", "locations")) &&
      selection.hcursor.get[String]("schema").toOption.contains("textus.located-material-selection/1") &&
      _string(selection, "materialRef", 2048) && _string(selection, "resourceId", 256) &&
      locations.exists(values => values.nonEmpty && values.size <= 128 && values.forall(_location) &&
        values.flatMap(_.hcursor.get[String]("unitId").toOption).distinct.size == values.size)
    if (valid) Consequence.success(())
    else Consequence.argumentInvalid("Invalid located Material selection")
  }

  private def _keys(json: Json, required: Set[String], optional: Set[String] = Set.empty): Boolean =
    json.asObject.exists(fields => required.subsetOf(fields.keys.toSet) && fields.keys.forall(required ++ optional))

  private def _string(json: Json, key: String, maximum: Int = 4096): Boolean =
    json.hcursor.get[String](key).toOption.exists(value =>
      value.nonEmpty && value.length <= maximum && !value.exists(Character.isISOControl))

  private def _location(json: Json): Boolean =
    _keys(json, Set("unitId", "kind", "page"), Set("pageLabel", "region")) &&
      _string(json, "unitId") && json.hcursor.get[String]("kind").toOption.exists(_kinds) &&
      json.hcursor.get[Int]("page").toOption.exists(_ >= 1) &&
      (!json.hcursor.downField("pageLabel").succeeded || _string(json, "pageLabel")) &&
      json.hcursor.downField("region").focus.forall(_region)

  private def _region(json: Json): Boolean = {
    val coordinates = Vector("x", "y", "width", "height").map(key => json.hcursor.get[Double](key).toOption)
    _keys(json, Set("x", "y", "width", "height", "origin", "rotation")) &&
      coordinates.forall(_.exists(_.isFinite)) &&
      (for { x <- coordinates(0); y <- coordinates(1); width <- coordinates(2); height <- coordinates(3) }
        yield x >= 0 && y >= 0 && width > 0 && height > 0 && x + width <= 1 && y + height <= 1).contains(true) &&
      json.hcursor.get[String]("origin").toOption.contains("top-left") &&
      json.hcursor.get[Int]("rotation").toOption.exists(Set(0, 90, 180, 270))
  }
}
