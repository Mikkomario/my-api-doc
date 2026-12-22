package vf.myapidoc.model.combined.schema

import utopia.flow.collection.immutable.{Empty, Pair, Single}
import utopia.flow.generic.model.immutable.{Model, Value}
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.util.UncertainBoolean
import utopia.flow.util.UncertainBoolean.CertainlyTrue
import vf.myapidoc.model.factory.schema.PropertySchemaFactoryWrapper
import vf.myapidoc.model.partial.schema.PropertySchemaData
import vf.myapidoc.model.stored.api.StoredVersionedDocElementLike
import vf.myapidoc.model.stored.schema.{AlternativePropertyType, PossiblePropertyValue, PropertySchema}
import vf.myapidoc.model.template.ClientModelConvertible

/**
 * Includes alternative types and referenced model information with a property schema
 * @param id ID of this property schema
 * @param data Wrapped property data
 * @param contentType A type representing the contained object / model, if applicable
 * @param altTypes Alternative accepted content types / data types
 * @param possibleValues Possible values for this property (if an enumeration)
 * @author Mikko Hilpinen
 * @since 23.10.2026, v0.1
 */
case class DetailedPropertySchema(id: Int, data: PropertySchemaData, contentType: Option[DetailedModelSchema] = None,
                                  altTypes: Seq[AlternativePropertyType] = Empty,
                                  possibleValues: Seq[PossiblePropertyValue] = Empty)
	extends PropertySchema with PropertySchemaFactoryWrapper[PropertySchemaData, DetailedPropertySchema]
		with ClientModelConvertible with StoredVersionedDocElementLike[PropertySchemaData, DetailedPropertySchema]
{
	// IMPLEMENTED  -----------------------
	
	override def toModel = super.toModel ++ Model.from("altTypes" -> altTypes, "content" -> contentType)
	override def toClientModel: Model = _toModel(Empty) { _.toClientModel }
	
	override def wrap(factory: PropertySchemaData): DetailedPropertySchema = copy(data = factory)
	override def withId(id: Int) = copy(id = id)
	
	
	// OTHER    -------------------------
	
	/**
	 * @param examplesPerProp A map where keys are property schema IDs and values are example values (many-to-one)
	 * @return A model describing this property schema
	 */
	def toClientModelWithExamples(examplesPerProp: Map[Int, Seq[Value]]): Model =
		_toModel(examplesPerProp.getOrElse(id, Empty)) { _.toClientModelWithExamples(examplesPerProp) }
	
	private def _toModel(examples: Seq[Value])(recursive: DetailedModelSchema => Model) = {
		val baseModel = Model
			.apply(Vector.concat[(String, Value)](
				Pair("name" -> data.name, {
					if (altTypes.isEmpty)
						"type" -> data.dataType.name
					else
						"types" -> (data.dataType.name +: altTypes.map { _.altType.name })
				}),
				data.isArray match {
					case CertainlyTrue => Single("array" -> true)
					case UncertainBoolean => Single("mayBeArray" -> true)
					case _ => Empty
				},
				if (data.isOptional) Single("optional" -> true) else Empty,
				if (data.isSensitive) Single("sensitive" -> true) else Empty,
				Single("description" -> data.description),
				if (possibleValues.isEmpty) Empty else Single("possibleValues" -> possibleValues.map { _.toClientModel }),
			))
			.withoutEmptyValues
		
		// Appends the content properties, if applicable
		// Ignores overlapping properties
		val withContent = contentType match {
			case Some(content) =>
				baseModel ++ recursive(content).propertiesIterator.filterNot { prop => baseModel.contains(prop.name) }
			
			case None => baseModel
		}
		
		if (examples.isEmpty)
			withContent
		else
			withContent + ("examples" -> examples.distinct)
	}
}