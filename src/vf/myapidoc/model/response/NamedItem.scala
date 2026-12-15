package vf.myapidoc.model.response

import utopia.flow.generic.model.immutable.Model
import utopia.flow.generic.model.template.ModelConvertible
import utopia.flow.generic.casting.ValueConversions._

/**
 * Wraps a named item and its unique ID. Possibly includes a description.
 * @param id ID of this item.
 * @param name Name of this item
 * @param description Description about this item in the applicable context. Empty if not applicable.
 * @author Mikko Hilpinen
 * @since 15.12.2026, v0.2
 */
case class NamedItem(id: Int, name: String, description: String = "") extends ModelConvertible
{
	override def toModel: Model =
		Model.from("id" -> id, "name" -> name, "description" -> description).withoutEmptyValues
}
