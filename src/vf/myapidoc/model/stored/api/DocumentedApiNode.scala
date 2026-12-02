package vf.myapidoc.model.stored.api

import utopia.vault.store.StandardStoredFactory
import vf.myapidoc.database.access.api.node.AccessDocumentedApiNode
import vf.myapidoc.model.factory.api.DocumentedApiNodeFactoryWrapper
import vf.myapidoc.model.partial.api.{DocumentedApiNodeData, VersionedDocElementData}

object DocumentedApiNode extends StandardStoredFactory[DocumentedApiNodeData, DocumentedApiNode]
{
	// ATTRIBUTES	--------------------
	
	override val dataFactory = DocumentedApiNodeData
	
	
	// OTHER	--------------------
	
	/**
	  * Creates a new api node
	  * @param id   ID of this api node in the database
	  * @param data Wrapped api node data
	  * @return api node with the specified id and wrapped data
	  */
	def apply(id: Int, data: DocumentedApiNodeData): DocumentedApiNode = _DocumentedApiNode(id, data)
	
	
	// NESTED	--------------------
	
	/**
	  * Concrete implementation of the api node trait
	  * @param id   ID of this api node in the database
	  * @param data Wrapped api node data
	  * @author Mikko Hilpinen
	  * @since 15.10.2026
	  */
	private case class _DocumentedApiNode(id: Int, data: DocumentedApiNodeData) extends DocumentedApiNode
	{
		// IMPLEMENTED	--------------------
		
		override def withId(id: Int) = copy(id = id)
		override def wrap(data: DocumentedApiNodeData) = copy(data = data)
	}
}

/**
  * Represents a api node that has already been stored in the database. 
  * Represents an individual API node implementation
  * @author Mikko Hilpinen
  * @since 15.10.2026, v0.1
  */
trait DocumentedApiNode
	extends DocumentedApiNodeFactoryWrapper[DocumentedApiNodeData, DocumentedApiNode] with VersionedDocElementData
		with StoredVersionedDocElementLike[DocumentedApiNodeData, DocumentedApiNode]
{
	// COMPUTED	--------------------
	
	/**
	  * An access point to this api node in the database
	  */
	def access = AccessDocumentedApiNode(id)
}

