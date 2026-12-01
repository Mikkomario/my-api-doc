package vf.myapidoc.model.stored.auth

import utopia.vault.store.StandardStoredFactory
import vf.myapidoc.database.access.auth.scope.AccessDocumentedScope
import vf.myapidoc.model.factory.auth.DocumentedScopeFactoryWrapper
import vf.myapidoc.model.partial.api.VersionedDocElementData
import vf.myapidoc.model.partial.auth.DocumentedScopeData
import vf.myapidoc.model.stored.api.StoredVersionedDocElementLike

object DocumentedScope extends StandardStoredFactory[DocumentedScopeData, DocumentedScope]
{
	// ATTRIBUTES	--------------------
	
	override val dataFactory = DocumentedScopeData
}

/**
  * Represents a scope that has already been stored in the database. 
  * Represents an authorization scope in the documented API.
  * @param id   ID of this scope in the database
  * @param data Wrapped scope data
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
case class DocumentedScope(id: Int, data: DocumentedScopeData)
	extends DocumentedScopeFactoryWrapper[DocumentedScopeData, DocumentedScope] with VersionedDocElementData
		with StoredVersionedDocElementLike[DocumentedScopeData, DocumentedScope]
{
	// COMPUTED	--------------------
	
	/**
	  * An access point to this scope in the database
	  */
	def access = AccessDocumentedScope(id)
	
	
	// IMPLEMENTED	--------------------
	
	override def withId(id: Int) = copy(id = id)
	override def wrap(data: DocumentedScopeData) = copy(data = data)
}

