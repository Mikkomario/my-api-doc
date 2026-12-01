package vf.myapidoc.model.stored.auth

import utopia.vault.store.{FromIdFactory, StandardStoredFactory, StoredModelConvertible}
import vf.myapidoc.database.access.auth.token.AccessDocumentedAuthTokenType
import vf.myapidoc.model.factory.auth.DocumentedAuthTokenTypeFactoryWrapper
import vf.myapidoc.model.partial.api.VersionedDocElementData
import vf.myapidoc.model.partial.auth.DocumentedAuthTokenTypeData
import vf.myapidoc.model.stored.api.StoredVersionedDocElementLike

object DocumentedAuthTokenType extends StandardStoredFactory[DocumentedAuthTokenTypeData, DocumentedAuthTokenType]
{
	// ATTRIBUTES	--------------------
	
	override val dataFactory = DocumentedAuthTokenTypeData
}

/**
  * Represents a auth token type that has already been stored in the database. 
  * Represents some (custom) token type used by the documented API.
  * @param id   ID of this auth token type in the database
  * @param data Wrapped auth token type data
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
case class DocumentedAuthTokenType(id: Int, data: DocumentedAuthTokenTypeData)
	extends DocumentedAuthTokenTypeFactoryWrapper[DocumentedAuthTokenTypeData, DocumentedAuthTokenType] with VersionedDocElementData
		with StoredVersionedDocElementLike[DocumentedAuthTokenTypeData, DocumentedAuthTokenType]
{
	// COMPUTED	--------------------
	
	/**
	  * An access point to this auth token type in the database
	  */
	def access = AccessDocumentedAuthTokenType(id)
	
	
	// IMPLEMENTED	--------------------
	
	override def withId(id: Int) = copy(id = id)
	override def wrap(data: DocumentedAuthTokenTypeData) = copy(data = data)
}

