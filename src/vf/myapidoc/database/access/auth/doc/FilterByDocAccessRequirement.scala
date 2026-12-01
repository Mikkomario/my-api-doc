package vf.myapidoc.database.access.auth.doc

import utopia.vault.nosql.view.{FilterableView, FilterableViewWrapper}

/**
  * An interface that provides doc access requirement -based filtering for other types of access 
  * points.
  * @param wrapped Wrapped access point. Expected to include doc_access_requirement.
  * @tparam A Type of the wrapped access class
  * @author Mikko Hilpinen
  * @since 01.12.2026, v0.2
  */
case class FilterByDocAccessRequirement[+A <: FilterableView[A]](wrapped: A) 
	extends FilterDocAccessRequirements[A] with FilterableViewWrapper[A]
{
	// IMPLEMENTED	--------------------
	
	override def table = model.table
}

