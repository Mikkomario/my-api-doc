package vf.myapidoc.model.stored.auth

import utopia.vault.store.{FromIdFactory, StandardStoredFactory, StoredModelConvertible}
import vf.myapidoc.database.access.auth.doc.AccessDocAccessRequirement
import vf.myapidoc.model.factory.auth.DocAccessRequirementFactoryWrapper
import vf.myapidoc.model.partial.auth.DocAccessRequirementData

object DocAccessRequirement extends StandardStoredFactory[DocAccessRequirementData, DocAccessRequirement]
{
	// ATTRIBUTES	--------------------
	
	override val dataFactory = DocAccessRequirementData
}

/**
  * Represents a doc access requirement that has already been stored in the database. 
  * Specifies an authorization requirement for accessing some part of the API documentation.
  * @param id   ID of this doc access requirement in the database
  * @param data Wrapped doc access requirement data
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
case class DocAccessRequirement(id: Int, data: DocAccessRequirementData) 
	extends StoredModelConvertible[DocAccessRequirementData] with FromIdFactory[Int, DocAccessRequirement] 
		with DocAccessRequirementFactoryWrapper[DocAccessRequirementData, DocAccessRequirement]
{
	// COMPUTED	--------------------
	
	/**
	  * An access point to this doc access requirement in the database
	  */
	def access = AccessDocAccessRequirement(id)
	
	
	// IMPLEMENTED	--------------------
	
	override def withId(id: Int) = copy(id = id)
	
	override def wrap(data: DocAccessRequirementData) = copy(data = data)
}

