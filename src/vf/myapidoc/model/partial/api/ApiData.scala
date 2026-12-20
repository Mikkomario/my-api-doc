package vf.myapidoc.model.partial.api

import utopia.flow.collection.immutable.Single
import utopia.flow.generic.casting.ValueConversions._
import utopia.flow.generic.factory.FromModelFactoryWithSchema
import utopia.flow.generic.model.immutable.{Model, ModelDeclaration, PropertyDeclaration}
import utopia.flow.generic.model.mutable.DataType.BooleanType
import utopia.flow.generic.model.mutable.DataType.InstantType
import utopia.flow.generic.model.mutable.DataType.StringType
import utopia.flow.generic.model.template.ModelConvertible
import utopia.flow.time.Now
import vf.myapidoc.model.factory.api.ApiFactory

import java.time.Instant

object ApiData extends FromModelFactoryWithSchema[ApiData]
{
	// ATTRIBUTES	--------------------
	
	override lazy val schema = 
		ModelDeclaration(Vector(
		PropertyDeclaration("name", StringType), 
		PropertyDeclaration("created", InstantType, isOptional = true), 
		PropertyDeclaration("isDefault", BooleanType, Single("is_default"), false)))
	
	
	// IMPLEMENTED	--------------------
	
	override protected def fromValidatedModel(model: Model) = 
		ApiData(name = model("name").getString, created = model("created").getInstant, 
			isDefault = model("isDefault").getBoolean)
}

/**
  * Represents a documented API
  * @param name      (Human readable) name of this API
  * @param created   Time when this api was added to the database
  * @param isDefault Whether this API is targeted by default when no API is explicitly specified
  * @author Mikko Hilpinen
  * @since 16.10.2026, v0.1
  */
case class ApiData(name: String, created: Instant = Now, isDefault: Boolean = false) 
	extends ApiFactory[ApiData] with ModelConvertible
{
	// IMPLEMENTED	--------------------
	
	override def toModel = Model(Vector("name" -> name, "created" -> created, "isDefault" -> isDefault))
	
	override def withCreated(created: Instant) = copy(created = created)
	
	override def withIsDefault(isDefault: Boolean) = copy(isDefault = isDefault)
	
	override def withName(name: String) = copy(name = name)
}

